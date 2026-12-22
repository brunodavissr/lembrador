package br.com.lembrador.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import br.com.lembrador.domain.AgendadorDeAlarme
import br.com.lembrador.domain.FormatoLembrete
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.momentoEmMillis

/**
 * Implementação de [AgendadorDeAlarme] com o `AlarmManager` do Android.
 *
 * O AlarmManager é o "despertador" do sistema: guarda um horário e acorda o app mesmo com
 * a tela apagada. Quando o horário chega, ele dispara um `PendingIntent`.
 *
 * `PendingIntent` é uma "intenção adiada": um pacote que diz "quando este horário chegar,
 * abra este BroadcastReceiver". Quem recebe é o sistema, e ele executa depois, no nosso lugar.
 */
class AlarmManagerAgendador(
    private val context: Context,
) : AgendadorDeAlarme {

    private val alarmManager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    override fun podeAgendarAlarmesExatos(): Boolean {
        // Antes do Android 12, qualquer app podia agendar alarmes exatos sem pedir permissão.
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    override fun agendar(lembrete: Lembrete) {
        // setExactAndAllowWhileIdle: dispara no horário exato, mesmo com o aparelho em economia de energia (Doze).
        // Se já existir um alarme com o mesmo id, o FLAG_UPDATE_CURRENT troca os dados dele pelos novos.
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            lembrete.momentoEmMillis(),
            criarPendingIntent(lembrete, PendingIntent.FLAG_UPDATE_CURRENT),
        )
    }

    override fun cancelar(id: Long) {
        // FLAG_NO_CREATE devolve null se o alarme não existe. Aí não há nada a cancelar.
        val pendente = PendingIntent.getBroadcast(
            context,
            id.paraRequestCode(),
            Intent(context, AlarmeReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        alarmManager.cancel(pendente)
        pendente.cancel()
    }

    /**
     * Monta o `PendingIntent` do alarme. O `requestCode` é o id do lembrete: assim cada alarme
     * tem o seu, e o cancelamento acha exatamente o alarme certo.
     *
     * `FLAG_IMMUTABLE` é obrigatório no Android 12+: impede que outro app altere o conteúdo da intenção.
     */
    private fun criarPendingIntent(lembrete: Lembrete, flagsExtras: Int): PendingIntent {
        val intent = Intent(context, AlarmeReceiver::class.java).apply {
            putExtra(AlarmeReceiver.EXTRA_ID, lembrete.id)
            putExtra(AlarmeReceiver.EXTRA_TITULO, lembrete.titulo)
            putExtra(AlarmeReceiver.EXTRA_HORA, FormatoLembrete.hora(lembrete.hora))
        }
        return PendingIntent.getBroadcast(
            context,
            lembrete.id.paraRequestCode(),
            intent,
            flagsExtras or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** O requestCode do Android é um Int. Os ids do banco cabem nele, já que são sequenciais e pequenos. */
    private fun Long.paraRequestCode(): Int = toInt()
}
