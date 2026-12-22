package br.com.lembrador.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.com.lembrador.LembradorApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Roda quando o aparelho termina de ligar (`BOOT_COMPLETED`). O Android apaga todos os alarmes
 * no desligamento, então este receiver agenda de novo os lembretes que ainda não aconteceram.
 *
 * `goAsync()` pede mais tempo ao sistema, porque o `onReceive` tem poucos segundos e a leitura
 * do banco pode demorar mais. Só chamamos `finish()` quando o trabalho termina.
 */
class ReagendarAlarmesReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val resultadoAssincrono = goAsync()
        val repositorio = (context.applicationContext as LembradorApplication).repositorioLembretes

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repositorio.reagendarFuturos()
            } finally {
                resultadoAssincrono.finish()
            }
        }
    }
}
