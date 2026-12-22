package br.com.lembrador.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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

    PedirPermissaoDeNotificacao()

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

/**
 * Pede permissão de notificações assim que o app abre, no Android 13+. Sem ela, o alarme do lembrete
 * toca, mas nenhuma notificação aparece. `rememberLauncherForActivityResult` registra o pedido
 * para o Android devolver a resposta à tela.
 */
@Composable
private fun PedirPermissaoDeNotificacao() {
    val contexto = LocalContext.current
    val lancadorPermissao = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    // LaunchedEffect com `Unit` roda uma vez, quando a tela aparece pela primeira vez.
    LaunchedEffect(Unit) {
        val precisaPedir = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (precisaPedir) {
            lancadorPermissao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
