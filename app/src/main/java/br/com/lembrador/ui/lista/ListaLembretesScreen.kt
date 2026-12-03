package br.com.lembrador.ui.lista

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.com.lembrador.R
import br.com.lembrador.ui.componentes.TextoCentralizado

/**
 * Tela de lembretes agendados (placeholder da Fase 0).
 * Na Fase 1 ela exibirá a lista vinda do banco de dados Room.
 */
@Composable
fun ListaLembretesScreen() {
    TextoCentralizado(texto = stringResource(R.string.lista_placeholder))
}
