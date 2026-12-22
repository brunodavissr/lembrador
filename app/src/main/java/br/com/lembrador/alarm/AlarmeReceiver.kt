package br.com.lembrador.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * `BroadcastReceiver` é um "ouvinte" de eventos do sistema ou do app. Aqui ele espera o
 * AlarmManager disparar: quando o horário chega, o `onReceive` roda e mostra a notificação.
 *
 * `exported="false"` no manifesto: só o próprio app pode disparar este receiver.
 */
class AlarmeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, 0L)
        val titulo = intent.getStringExtra(EXTRA_TITULO).orEmpty()
        val hora = intent.getStringExtra(EXTRA_HORA).orEmpty()

        NotificacaoLembrete.mostrar(context, id, titulo, hora)
    }

    companion object {
        const val EXTRA_ID = "br.com.lembrador.EXTRA_ID"
        const val EXTRA_TITULO = "br.com.lembrador.EXTRA_TITULO"
        const val EXTRA_HORA = "br.com.lembrador.EXTRA_HORA"
    }
}
