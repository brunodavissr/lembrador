package br.com.lembrador.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import br.com.lembrador.ui.componentes.BarraNavegacaoInferior
import br.com.lembrador.ui.navigation.LembradorNavHost

/**
 * Raiz da interface: monta o "esqueleto" do app (Scaffold) com a barra de navegação inferior
 * e a área onde as telas são exibidas.
 *
 * Um @Composable é uma função que DESCREVE a interface. Quando os dados mudam, o Compose
 * executa a função de novo e atualiza só o que mudou (chamamos isso de "recomposição").
 */
@Composable
fun LembradorApp() {
    // rememberNavController guarda o controlador de navegação entre recomposições.
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { BarraNavegacaoInferior(navController = navController) }
    ) { espacamentoInterno ->
        // espacamentoInterno evita que o conteúdo fique escondido atrás da barra inferior.
        LembradorNavHost(
            navController = navController,
            modifier = Modifier.padding(espacamentoInterno)
        )
    }
}
