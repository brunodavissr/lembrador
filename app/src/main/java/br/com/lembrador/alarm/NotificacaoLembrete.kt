package br.com.lembrador.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import br.com.lembrador.R
import br.com.lembrador.system.abrirTelaDeConfiguracao

/**
 * Notificação que avisa o lembrete quando o alarme dispara.
 *
 * Um canal de notificação é uma "categoria" que o usuário pode configurar (som, vibração) nas
 * configurações do aparelho. Ele precisa existir antes de a primeira notificação aparecer.
 */
object NotificacaoLembrete {

    /**
     * Canal sem som nem vibração: o toque fica por conta da [AlarmeActivity], que repete até o usuário
     * dispensar. Se o canal tivesse som, o alarme tocaria duas vezes ao mesmo tempo.
     *
     * O id mudou da versão anterior de propósito. O Android guarda as configurações do canal no aparelho
     * e não as atualiza quando o código muda, então um canal novo é a forma de trocar o comportamento.
     */
    private const val ID_CANAL = "alarmes_de_lembretes_v2"

    /** Id do canal criado na Fase 4, com som. É apagado para o usuário não ouvir o alarme duas vezes. */
    private const val ID_CANAL_ANTIGO = "alarmes_de_lembretes"

    /**
     * Cria o canal com importância alta, que faz a notificação aparecer por cima de tudo.
     * Chamado uma vez na inicialização do app. Chamar de novo não causa problema.
     */
    fun criarCanal(context: Context) {
        val gerenciador = context.getSystemService(NotificationManager::class.java)
        gerenciador.deleteNotificationChannel(ID_CANAL_ANTIGO)

        val canal = NotificationChannel(
            ID_CANAL,
            context.getString(R.string.canal_alarmes_nome),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.canal_alarmes_descricao)
            setSound(null, null)
            enableVibration(false)
        }

        gerenciador.createNotificationChannel(canal)
    }

    /**
     * Diz se o alarme consegue mostrar a notificação: a permissão precisa estar concedida,
     * as notificações do app precisam estar ligadas e o canal de alarmes não pode estar bloqueado.
     * Sem isso o Android descartaria a notificação e o usuário não saberia do lembrete.
     */
    fun notificacoesPermitidas(context: Context): Boolean {
        val permissaoConcedida = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        if (!permissaoConcedida) return false

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

        val canal = context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(ID_CANAL)
        return canal == null || canal.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Mostra a notificação do lembrete. Se o usuário não permitiu notificações, não mostra nada,
     * porque o Android bloquearia de qualquer forma.
     *
     * `setFullScreenIntent` faz a notificação abrir a [AlarmeActivity] por cima da tela bloqueada,
     * como um despertador de verdade.
     */
    fun mostrar(context: Context, id: Long, titulo: String, hora: String) {
        if (!notificacoesPermitidas(context)) return

        val intentDaTela = PendingIntent.getActivity(
            context,
            id.toInt(),
            Intent(context, AlarmeActivity::class.java).apply {
                putExtra(AlarmeReceiver.EXTRA_ID, id)
                putExtra(AlarmeReceiver.EXTRA_TITULO, titulo)
                putExtra(AlarmeReceiver.EXTRA_HORA, hora)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notificacao = NotificationCompat.Builder(context, ID_CANAL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(titulo)
            .setContentText(context.getString(R.string.notificacao_lembrete_hora, hora))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(intentDaTela, true)
            .setContentIntent(intentDaTela)
            .setAutoCancel(true)
            .build()

        try {
            // A checagem de permissão acima cobre o `notify`, mas o lint não reconhece essa ligação.
            @Suppress("MissingPermission")
            NotificationManagerCompat.from(context).notify(id.toInt(), notificacao)
        } catch (_: SecurityException) {
            // A permissão pode ser revogada no instante do disparo; não deixamos o app travar.
        }
    }
}

/** Abre as configurações de notificação do Lembrador, inclusive quando o canal está bloqueado. */
fun Context.abrirConfiguracoesDeNotificacao() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }
    abrirTelaDeConfiguracao(intent)
}
