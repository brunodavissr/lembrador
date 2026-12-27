package br.com.lembrador.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.lembrador.LembradorApplication
import br.com.lembrador.R
import br.com.lembrador.alarm.abrirConfiguracoesDeAlarme
import br.com.lembrador.domain.FormatoLembrete
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoSalvamento
import br.com.lembrador.system.abrirConfiguracoesDoApp
import br.com.lembrador.ui.alarme.mensagemDoAlarme
import br.com.lembrador.ui.componentes.ExecutarAoRetomar
import br.com.lembrador.ui.tema.Dimensoes

private val RECORD_BUTTON_SIZE = 96.dp
private val RECORD_ICON_SIZE = 40.dp
private const val SECONDS_PER_MINUTE = 60

/**
 * Parte da tela que conecta o [HomeViewModel] e pede a permissão de microfone em tempo de execução.
 *
 * `rememberLauncherForActivityResult` registra o pedido de permissão do Android de forma
 * segura no Compose, sobrevivendo a recomposições.
 */
@Composable
fun HomeRoute() {
    val context = LocalContext.current
    val application = context.applicationContext as LembradorApplication
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(
            audioRecorder = application.audioRecorder,
            outputDirectory = application.cacheDir,
            interpretador = application.interpretadorDeAudio,
            repositorio = application.repositorioLembretes,
        ),
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ExecutarAoRetomar { viewModel.reagendarAlarmesPendentes() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.startRecording()
        } else {
            viewModel.onPermissionDenied()
        }
    }

    val handleStartRecording = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            viewModel.startRecording()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    HomeScreen(
        uiState = uiState,
        onStartRecording = handleStartRecording,
        onStopRecording = viewModel::stopRecording,
        onReset = viewModel::reset,
        onInterpretar = viewModel::interpretarGravacao,
        onConfirmar = viewModel::confirmarLembrete,
        onAbrirConfiguracaoAlarme = { context.abrirConfiguracoesDeAlarme() },
        onAbrirConfiguracoes = { context.abrirConfiguracoesDoApp() },
    )
}

/**
 * Tela principal de gravação. Recebe apenas o estado e callbacks, sem conhecer `MediaRecorder`,
 * a IA nem o banco.
 */
@Composable
fun HomeScreen(
    uiState: RecordingUiState,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onReset: () -> Unit,
    onInterpretar: () -> Unit,
    onConfirmar: () -> Unit,
    onAbrirConfiguracaoAlarme: () -> Unit,
    onAbrirConfiguracoes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Dimensoes.EspacamentoGrande),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (uiState) {
            RecordingUiState.Idle -> IdleContent(onStartRecording = onStartRecording)

            is RecordingUiState.Recording -> RecordingContent(
                elapsedSeconds = uiState.elapsedSeconds,
                onStopRecording = onStopRecording,
            )

            is RecordingUiState.Recorded -> RecordedContent(
                durationSeconds = uiState.durationSeconds,
                onInterpretar = onInterpretar,
                onRecordAgain = onReset,
            )

            RecordingUiState.Interpreting -> InterpretingContent()

            is RecordingUiState.Interpreted -> InterpretedContent(
                lembrete = uiState.lembrete,
                salvando = uiState.salvando,
                onConfirmar = onConfirmar,
                onRecordAgain = onReset,
            )

            is RecordingUiState.InterpretationFailed -> InterpretationFailedContent(
                motivo = uiState.motivo,
                onTryAgain = onInterpretar,
                onRecordAgain = onReset,
            )

            is RecordingUiState.Saved -> SavedContent(
                resultadoAlarme = uiState.resultadoAlarme,
                onAbrirConfiguracaoAlarme = onAbrirConfiguracaoAlarme,
                onRecordAgain = onReset,
            )

            RecordingUiState.PermissionDenied -> PermissionDeniedContent(
                onTryAgain = onStartRecording,
                onAbrirConfiguracoes = onAbrirConfiguracoes,
            )

            is RecordingUiState.Error -> ErrorContent(
                reason = uiState.reason,
                onTryAgain = onReset,
            )
        }
    }
}

@Composable
private fun IdleContent(onStartRecording: () -> Unit) {
    Text(
        text = stringResource(R.string.gravacao_instrucao),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(
        onClick = onStartRecording,
        shape = CircleShape,
        modifier = Modifier.size(RECORD_BUTTON_SIZE),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = stringResource(R.string.gravacao_iniciar),
            modifier = Modifier.size(RECORD_ICON_SIZE),
        )
    }
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPadrao))
    Text(
        text = stringResource(R.string.gravacao_exemplo),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun RecordingContent(
    elapsedSeconds: Int,
    onStopRecording: () -> Unit,
) {
    Text(
        text = stringResource(R.string.gravacao_em_andamento),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.error,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    Text(
        text = formatDuration(elapsedSeconds),
        style = MaterialTheme.typography.displaySmall,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(
        onClick = onStopRecording,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.size(RECORD_BUTTON_SIZE),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_stop),
            contentDescription = stringResource(R.string.gravacao_parar),
            modifier = Modifier.size(RECORD_ICON_SIZE),
        )
    }
}

@Composable
private fun RecordedContent(
    durationSeconds: Int,
    onInterpretar: () -> Unit,
    onRecordAgain: () -> Unit,
) {
    Text(
        text = stringResource(R.string.gravacao_concluida),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    Text(
        text = stringResource(R.string.gravacao_duracao, formatDuration(durationSeconds)),
        style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(onClick = onInterpretar) {
        Text(text = stringResource(R.string.gravacao_interpretar))
    }
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    OutlinedButton(onClick = onRecordAgain) {
        Text(text = stringResource(R.string.gravacao_gravar_novamente))
    }
}

@Composable
private fun InterpretingContent() {
    CircularProgressIndicator()
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPadrao))
    Text(
        text = stringResource(R.string.gravacao_interpretando),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun InterpretedContent(
    lembrete: Lembrete,
    salvando: Boolean,
    onConfirmar: () -> Unit,
    onRecordAgain: () -> Unit,
) {
    Text(
        text = stringResource(R.string.gravacao_confirmar_titulo),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    Text(
        text = lembrete.titulo,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    Text(
        text = stringResource(
            R.string.data_hora_lembrete,
            FormatoLembrete.data(lembrete.data),
            FormatoLembrete.hora(lembrete.hora),
        ),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(onClick = onConfirmar, enabled = !salvando) {
        Text(
            text = stringResource(
                if (salvando) R.string.gravacao_salvando else R.string.gravacao_confirmar_salvar,
            ),
        )
    }
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    OutlinedButton(onClick = onRecordAgain, enabled = !salvando) {
        Text(text = stringResource(R.string.gravacao_gravar_novamente))
    }
}

@Composable
private fun InterpretationFailedContent(
    motivo: MotivoFalhaInterpretacao,
    onTryAgain: () -> Unit,
    onRecordAgain: () -> Unit,
) {
    Text(
        text = mensagemDeMotivo(motivo),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(onClick = onTryAgain) {
        Text(text = stringResource(R.string.gravacao_tentar_novamente))
    }
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    OutlinedButton(onClick = onRecordAgain) {
        Text(text = stringResource(R.string.gravacao_gravar_novamente))
    }
}

@Composable
private fun SavedContent(
    resultadoAlarme: ResultadoSalvamento,
    onAbrirConfiguracaoAlarme: () -> Unit,
    onRecordAgain: () -> Unit,
) {
    // Se o alarme foi agendado, a mensagem padrão basta. Senão, explicamos o que faltou.
    val idAviso = mensagemDoAlarme(resultadoAlarme)
    Text(
        text = stringResource(idAviso ?: R.string.gravacao_salvo),
        style = MaterialTheme.typography.titleMedium,
        color = if (idAviso != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    if (resultadoAlarme == ResultadoSalvamento.SemPermissaoDeAlarme) {
        OutlinedButton(onClick = onAbrirConfiguracaoAlarme) {
            Text(text = stringResource(R.string.aviso_permitir))
        }
        Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    }
    Button(onClick = onRecordAgain) {
        Text(text = stringResource(R.string.gravacao_gravar_outro))
    }
}

@Composable
private fun PermissionDeniedContent(
    onTryAgain: () -> Unit,
    onAbrirConfiguracoes: () -> Unit,
) {
    Text(
        text = stringResource(R.string.gravacao_permissao_negada_titulo),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    Text(
        text = stringResource(R.string.gravacao_permissao_negada_descricao),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(onClick = onTryAgain) {
        Text(text = stringResource(R.string.gravacao_tentar_novamente))
    }
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    OutlinedButton(onClick = onAbrirConfiguracoes) {
        Text(text = stringResource(R.string.abrir_configuracoes))
    }
}

@Composable
private fun ErrorContent(
    reason: RecordingError,
    onTryAgain: () -> Unit,
) {
    val message = when (reason) {
        RecordingError.StartFailed -> stringResource(R.string.gravacao_erro_iniciar)
        RecordingError.StopFailed -> stringResource(R.string.gravacao_erro_parar)
        RecordingError.SaveFailed -> stringResource(R.string.gravacao_erro_salvar)
    }

    Text(
        text = message,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(Dimensoes.EspacamentoGrande))
    Button(onClick = onTryAgain) {
        Text(text = stringResource(R.string.gravacao_tentar_novamente))
    }
}

/**
 * `when` sobre o motivo da falha: o compilador exige uma mensagem para cada motivo possível.
 */
@Composable
private fun mensagemDeMotivo(motivo: MotivoFalhaInterpretacao): String {
    return when (motivo) {
        MotivoFalhaInterpretacao.ChaveAusente -> stringResource(R.string.gravacao_erro_chave_ausente)
        MotivoFalhaInterpretacao.ChaveInvalida -> stringResource(R.string.gravacao_erro_chave_invalida)
        MotivoFalhaInterpretacao.SemConexao -> stringResource(R.string.gravacao_erro_sem_conexao)
        MotivoFalhaInterpretacao.ErroDoServico -> stringResource(R.string.gravacao_erro_servico)
        MotivoFalhaInterpretacao.RespostaVazia,
        MotivoFalhaInterpretacao.RespostaInvalida -> stringResource(R.string.gravacao_erro_resposta)
        MotivoFalhaInterpretacao.ErroInesperado -> stringResource(R.string.gravacao_erro_inesperado)
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / SECONDS_PER_MINUTE
    val seconds = totalSeconds % SECONDS_PER_MINUTE
    return "%02d:%02d".format(minutes, seconds)
}
