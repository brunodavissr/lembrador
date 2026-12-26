package br.com.lembrador.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.rememberNavController
import br.com.lembrador.R
import br.com.lembrador.alarm.abrirConfiguracoesTelaCheia
import br.com.lembrador.alarm.podeUsarTelaCheia
import br.com.lembrador.ui.componentes.BarraNavegacaoInferior
import br.com.lembrador.ui.navigation.LembradorNavHost
import br.com.lembrador.ui.tema.Dimensoes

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
    val contexto = LocalContext.current

    PedirPermissaoDeNotificacao()
    val podeUsarTelaCheia = rememberPodeUsarTelaCheia()

    Scaffold(
        bottomBar = { BarraNavegacaoInferior(navController = navController) }
    ) { espacamentoInterno ->
        // espacamentoInterno evita que o conteúdo fique escondido atrás da barra inferior.
        Column(modifier = Modifier.padding(espacamentoInterno)) {
            if (!podeUsarTelaCheia) {
                AvisoTelaCheia(onConfigurar = { contexto.abrirConfiguracoesTelaCheia() })
            }
            LembradorNavHost(
                navController = navController,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Diz se a permissão de tela cheia está concedida e atualiza o valor quando o app volta para a frente.
 * Isso é necessário porque o usuário muda a permissão na tela de configurações, fora do app.
 *
 * `LifecycleEventObserver` escuta o ciclo de vida da tela. `ON_RESUME` acontece quando ela volta a aparecer.
 */
@Composable
private fun rememberPodeUsarTelaCheia(): Boolean {
    val contexto = LocalContext.current
    val cicloDeVida = LocalLifecycleOwner.current.lifecycle
    var podeUsar by remember { mutableStateOf(podeUsarTelaCheia(contexto)) }

    DisposableEffect(cicloDeVida) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                podeUsar = podeUsarTelaCheia(contexto)
            }
        }
        cicloDeVida.addObserver(observador)
        // onDispose remove o observador quando a tela sai da composição, para não vazar memória.
        onDispose { cicloDeVida.removeObserver(observador) }
    }

    return podeUsar
}

/** Aviso fixo no topo: sem a tela cheia, o alarme toca mas não abre a tela de toque. */
@Composable
private fun AvisoTelaCheia(onConfigurar: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimensoes.EspacamentoPadrao),
    ) {
        Column(modifier = Modifier.padding(Dimensoes.EspacamentoPadrao)) {
            Text(
                text = stringResource(R.string.aviso_tela_cheia),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
            TextButton(onClick = onConfigurar) {
                Text(text = stringResource(R.string.aviso_tela_cheia_acao))
            }
        }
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
