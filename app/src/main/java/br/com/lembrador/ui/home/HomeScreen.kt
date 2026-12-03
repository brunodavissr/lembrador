package br.com.lembrador.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.com.lembrador.R
import br.com.lembrador.ui.componentes.TextoCentralizado

/**
 * Tela principal (placeholder da Fase 0).
 * Na Fase 2 ela receberá o botão grande de gravar voz.
 */
@Composable
fun HomeScreen() {
    TextoCentralizado(texto = stringResource(R.string.home_placeholder))
}
