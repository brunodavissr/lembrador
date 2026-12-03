package br.com.lembrador.ui.componentes

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import br.com.lembrador.ui.navigation.Destino

/**
 * Barra de navegação inferior (Material 3) com uma aba para cada [Destino].
 */
@Composable
fun BarraNavegacaoInferior(navController: NavHostController) {
    // "by" + State: sempre que a tela atual muda, esta função é recomposta e a aba selecionada se atualiza.
    val entradaAtual by navController.currentBackStackEntryAsState()
    val rotaAtual = entradaAtual?.destination?.route

    NavigationBar {
        Destino.entries.forEach { destino ->
            NavigationBarItem(
                selected = rotaAtual == destino.rota,
                onClick = {
                    navController.navigate(destino.rota) {
                        // Evita empilhar telas repetidas: volta sempre ao início do grafo
                        // e guarda/restaura o estado de cada aba ao alternar entre elas.
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                // contentDescription nulo: o ícone é decorativo, pois o texto do rótulo já o descreve (acessibilidade).
                icon = { Icon(painter = painterResource(destino.icone), contentDescription = null) },
                label = { Text(text = stringResource(destino.rotulo)) }
            )
        }
    }
}
