package br.com.lembrador.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Executa [acao] quando a tela aparece e toda vez que o app volta para a frente
 * (por exemplo, ao retornar das configurações do sistema).
 *
 * `rememberUpdatedState` guarda sempre a versão mais nova da lambda, para o observador
 * não ficar preso à primeira composição.
 */
@Composable
fun ExecutarAoRetomar(acao: () -> Unit) {
    val cicloDeVida = LocalLifecycleOwner.current.lifecycle
    val acaoAtual by rememberUpdatedState(acao)

    LaunchedEffect(Unit) {
        acaoAtual()
    }

    DisposableEffect(cicloDeVida) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                acaoAtual()
            }
        }
        cicloDeVida.addObserver(observador)
        onDispose { cicloDeVida.removeObserver(observador) }
    }
}
