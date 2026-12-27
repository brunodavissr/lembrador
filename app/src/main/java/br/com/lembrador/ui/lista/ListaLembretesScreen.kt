package br.com.lembrador.ui.lista

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.lembrador.LembradorApplication
import br.com.lembrador.R
import br.com.lembrador.alarm.abrirConfiguracoesDeAlarme
import br.com.lembrador.domain.FormatoLembrete
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.ResultadoSalvamento
import br.com.lembrador.ui.alarme.mensagemDoAlarme
import br.com.lembrador.ui.componentes.ExecutarAoRetomar
import br.com.lembrador.ui.componentes.TextoCentralizado
import br.com.lembrador.ui.tema.Dimensoes
import java.time.LocalDate
import java.time.LocalTime

/**
 * "Route" é a parte da tela que conhece o ViewModel. Ela lê os estados e repassa os eventos.
 * A tela de verdade fica em [ListaLembretesScreen], que não sabe de onde vêm os dados.
 *
 * `collectAsStateWithLifecycle` transforma um `StateFlow` em estado do Compose: quando o valor
 * muda, a tela é redesenhada. Ele para de observar quando o app vai para segundo plano.
 */
@Composable
fun ListaLembretesRoute() {
    val aplicativo = LocalContext.current.applicationContext as LembradorApplication
    val viewModel: ListaLembretesViewModel = viewModel(
        factory = ListaLembretesViewModel.factory(aplicativo.repositorioLembretes),
    )

    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val erroExclusao by viewModel.erroExclusao.collectAsStateWithLifecycle()
    val avisoAlarme by viewModel.avisoAlarme.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    ExecutarAoRetomar { viewModel.reagendarAlarmesPendentes() }

    ListaLembretesScreen(
        estado = estado,
        formulario = formulario,
        erroExclusao = erroExclusao,
        avisoAlarme = avisoAlarme,
        onNovoLembrete = viewModel::abrirFormulario,
        onFecharFormulario = viewModel::fecharFormulario,
        onTituloAlterado = viewModel::alterarTitulo,
        onDataAlterada = viewModel::alterarData,
        onHoraAlterada = viewModel::alterarHora,
        onSalvar = viewModel::salvar,
        onExcluir = viewModel::excluir,
        onErroExclusaoExibido = viewModel::dispensarErroExclusao,
        onAvisoAlarmeExibido = viewModel::dispensarAvisoAlarme,
        onTentarNovamente = viewModel::tentarNovamenteCarregamento,
        onAbrirConfiguracaoAlarme = { contexto.abrirConfiguracoesDeAlarme() },
    )
}

/**
 * Tela sem lógica própria: recebe o estado e avisa os eventos por funções (`onXxx`).
 * Por não depender do ViewModel, ela pode ser testada e visualizada isoladamente.
 */
@Composable
fun ListaLembretesScreen(
    estado: ListaLembretesUiState,
    formulario: FormularioLembrete?,
    erroExclusao: Boolean,
    avisoAlarme: ResultadoSalvamento?,
    onNovoLembrete: () -> Unit,
    onFecharFormulario: () -> Unit,
    onTituloAlterado: (String) -> Unit,
    onDataAlterada: (LocalDate) -> Unit,
    onHoraAlterada: (LocalTime) -> Unit,
    onSalvar: () -> Unit,
    onExcluir: (Long) -> Unit,
    onErroExclusaoExibido: () -> Unit,
    onAvisoAlarmeExibido: () -> Unit,
    onTentarNovamente: () -> Unit,
    onAbrirConfiguracaoAlarme: () -> Unit,
) {
    val mensagemErroExclusao = stringResource(R.string.erro_excluir)
    val rotuloPermitir = stringResource(R.string.aviso_permitir)
    val contexto = LocalContext.current
    val estadoSnackbar = remember { SnackbarHostState() }

    // LaunchedEffect executa o bloco quando `erroExclusao` vira true. Ele é o lugar certo para
    // disparar efeitos, como mostrar uma mensagem, sem fazer isso a cada recomposição.
    LaunchedEffect(erroExclusao) {
        if (erroExclusao) {
            estadoSnackbar.showSnackbar(mensagemErroExclusao)
            onErroExclusaoExibido()
        }
    }

    // Aviso de alarme não agendado. Quando falta permissão, o botão de ação leva às configurações.
    LaunchedEffect(avisoAlarme) {
        val resultado = avisoAlarme ?: return@LaunchedEffect
        val idMensagem = mensagemDoAlarme(resultado) ?: return@LaunchedEffect
        // Dentro de LaunchedEffect não dá para usar stringResource (é @Composable), então usamos o Context.
        val acao = estadoSnackbar.showSnackbar(
            message = contexto.getString(idMensagem),
            actionLabel = if (resultado == ResultadoSalvamento.SemPermissaoDeAlarme) rotuloPermitir else null,
        )
        if (acao == SnackbarResult.ActionPerformed) {
            onAbrirConfiguracaoAlarme()
        }
        onAvisoAlarmeExibido()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = estadoSnackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNovoLembrete,
                icon = { Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(text = stringResource(R.string.novo_lembrete)) },
            )
        },
    ) { espacamentoInterno ->
        when (estado) {
            ListaLembretesUiState.Carregando -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(espacamentoInterno),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is ListaLembretesUiState.Pronta -> ConteudoPronto(
                lembretes = estado.lembretes,
                onExcluir = onExcluir,
                modifier = Modifier.padding(espacamentoInterno),
            )

            ListaLembretesUiState.Erro -> ErroCarregamento(
                onTentarNovamente = onTentarNovamente,
                modifier = Modifier.padding(espacamentoInterno),
            )
        }
    }

    if (formulario != null) {
        FormularioLembreteDialog(
            formulario = formulario,
            onFechar = onFecharFormulario,
            onTituloAlterado = onTituloAlterado,
            onDataAlterada = onDataAlterada,
            onHoraAlterada = onHoraAlterada,
            onSalvar = onSalvar,
        )
    }
}

@Composable
private fun ErroCarregamento(
    onTentarNovamente: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.erro_carregar_lembretes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPadrao))
            Button(onClick = onTentarNovamente) {
                Text(text = stringResource(R.string.tentar_novamente))
            }
        }
    }
}

@Composable
private fun ConteudoPronto(
    lembretes: List<Lembrete>,
    onExcluir: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (lembretes.isEmpty()) {
        TextoCentralizado(
            texto = stringResource(R.string.lista_vazia),
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimensoes.EspacamentoPadrao),
        verticalArrangement = Arrangement.spacedBy(Dimensoes.EspacamentoPequeno),
    ) {
        // `key` diz ao Compose qual item é qual, para ele animar e reaproveitar corretamente.
        items(items = lembretes, key = { it.id }) { lembrete ->
            ItemLembrete(
                lembrete = lembrete,
                onExcluir = { onExcluir(lembrete.id) },
            )
        }
    }
}

@Composable
private fun ItemLembrete(
    lembrete: Lembrete,
    onExcluir: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimensoes.EspacamentoPadrao),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lembrete.titulo,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        R.string.data_hora_lembrete,
                        FormatoLembrete.data(lembrete.data),
                        FormatoLembrete.hora(lembrete.hora),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            TextButton(onClick = onExcluir) {
                Text(text = stringResource(R.string.excluir))
            }
        }
    }
}
