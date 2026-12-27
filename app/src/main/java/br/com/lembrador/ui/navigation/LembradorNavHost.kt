package br.com.lembrador.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import br.com.lembrador.ui.configuracoes.ConfiguracoesRoute
import br.com.lembrador.ui.home.HomeRoute
import br.com.lembrador.ui.lista.ListaLembretesRoute

/**
 * Mapa de navegação: associa cada rota (texto) à tela correspondente.
 * O NavHost mostra a tela da rota atual e controla o "voltar".
 */
@Composable
fun LembradorNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Destino.HOME.rota,
        modifier = modifier
    ) {
        composable(route = Destino.HOME.rota) {
            HomeRoute()
        }
        composable(route = Destino.LISTA.rota) {
            ListaLembretesRoute()
        }
        composable(route = Destino.CONFIGURACOES.rota) {
            ConfiguracoesRoute()
        }
    }
}
