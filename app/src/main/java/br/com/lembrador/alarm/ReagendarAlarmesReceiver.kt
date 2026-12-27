package br.com.lembrador.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import br.com.lembrador.LembradorApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reagenda os alarmes quando eles podem ter sido apagados ou ficado com horário errado:
 * - `BOOT_COMPLETED`: o Android apaga todos os alarmes ao desligar;
 * - `MY_PACKAGE_REPLACED`: uma atualização do app também apaga os alarmes;
 * - `TIME_SET` e `TIMEZONE_CHANGED`: mudar a hora ou o fuso muda o horário real de cada lembrete.
 *
 * `goAsync()` pede mais tempo ao sistema, porque o `onReceive` tem poucos segundos e a leitura
 * do banco pode demorar mais. Só chamamos `finish()` quando o trabalho termina.
 */
class ReagendarAlarmesReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACOES_QUE_REAGENDAM) return

        val resultadoAssincrono = goAsync()
        val aplicativo = context.applicationContext as? LembradorApplication
        if (aplicativo == null) {
            resultadoAssincrono.finish()
            return
        }
        val repositorio = aplicativo.repositorioLembretes

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repositorio.reagendarFuturos()
            } catch (cancelamento: CancellationException) {
                throw cancelamento
            } catch (erro: Exception) {
                // Um erro no banco não pode derrubar o app durante a inicialização do aparelho.
                Log.w(TAG, "Falha ao reagendar alarmes", erro)
            } finally {
                resultadoAssincrono.finish()
            }
        }
    }

    private companion object {
        const val TAG = "ReagendarAlarmes"

        val ACOES_QUE_REAGENDAM = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
