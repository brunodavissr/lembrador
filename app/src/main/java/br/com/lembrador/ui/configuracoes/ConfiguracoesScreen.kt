package br.com.lembrador.ui.configuracoes

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.lembrador.LembradorApplication
import br.com.lembrador.R
import br.com.lembrador.domain.TemaApp
import br.com.lembrador.ui.tema.Dimensoes

/** Conecta a tela de Configurações ao ViewModel e ao repositório do app. */
@Composable
fun ConfiguracoesRoute() {
    val aplicativo = LocalContext.current.applicationContext as LembradorApplication
    val viewModel: ConfiguracoesViewModel = viewModel(
        factory = ConfiguracoesViewModel.factory(aplicativo.configuracoesRepositorio),
    )
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    val temaDoSistema = if (isSystemInDarkTheme()) TemaApp.ESCURO else TemaApp.CLARO
    ConfiguracoesScreen(
        estado = estado,
        temaAtual = estado.tema ?: temaDoSistema,
        onTemaAlterado = viewModel::selecionarTema,
        onChaveApiAlterada = viewModel::alterarChaveApi,
        onSalvarChaveApi = viewModel::salvarChaveApi,
    )
}

/**
 * Tela sem lógica própria: mostra as opções de tema e o campo da chave da API.
 * Recebe o estado e avisa as ações por funções (`onXxx`).
 */
@Composable
fun ConfiguracoesScreen(
    estado: ConfiguracoesUiState,
    temaAtual: TemaApp,
    onTemaAlterado: (TemaApp) -> Unit,
    onChaveApiAlterada: (String) -> Unit,
    onSalvarChaveApi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimensoes.EspacamentoGrande),
        verticalArrangement = Arrangement.spacedBy(Dimensoes.EspacamentoPadrao),
    ) {
        Text(
            text = stringResource(R.string.configuracoes_titulo),
            style = MaterialTheme.typography.headlineMedium,
        )

        Text(
            text = stringResource(R.string.configuracoes_tema_titulo),
            style = MaterialTheme.typography.titleMedium,
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Dimensoes.EspacamentoPequeno),
        ) {
            OpcaoTema(
                rotulo = stringResource(R.string.configuracoes_tema_claro),
                selecionado = temaAtual == TemaApp.CLARO,
                onClick = { onTemaAlterado(TemaApp.CLARO) },
            )
            OpcaoTema(
                rotulo = stringResource(R.string.configuracoes_tema_escuro),
                selecionado = temaAtual == TemaApp.ESCURO,
                onClick = { onTemaAlterado(TemaApp.ESCURO) },
            )
        }

        HorizontalDivider()

        Text(
            text = stringResource(R.string.configuracoes_chave_titulo),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.configuracoes_chave_descricao),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = estado.chaveApi,
            onValueChange = onChaveApiAlterada,
            label = { Text(text = stringResource(R.string.configuracoes_chave_campo)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onSalvarChaveApi,
            enabled = !estado.salvandoChave,
        ) {
            Text(
                text = stringResource(
                    if (estado.salvandoChave) {
                        R.string.configuracoes_chave_salvando
                    } else {
                        R.string.configuracoes_chave_salvar
                    },
                ),
            )
        }
        if (estado.chaveFoiSalva) {
            Text(
                text = stringResource(R.string.configuracoes_chave_salva),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (estado.erroAoSalvarChave) {
            Text(
                text = stringResource(R.string.configuracoes_chave_erro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
    }
}

@Composable
private fun OpcaoTema(
    rotulo: String,
    selecionado: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selecionado,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selecionado,
            // O clique é tratado pela Row inteira, para a área de toque ser maior.
            onClick = null,
        )
        Text(
            text = rotulo,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = Dimensoes.EspacamentoPequeno),
        )
    }
}
