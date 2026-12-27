package br.com.lembrador.alarm

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import br.com.lembrador.system.abrirTelaDeConfiguracao

/**
 * Diz se o app pode abrir a tela cheia do alarme.
 *
 * No Android 14+ (API 34), a permissão de "tela cheia" pode ser negada por padrão e precisa ser
 * concedida pelo usuário. Sem ela, o alarme vira só uma notificação, sem a tela de toque.
 */
fun podeUsarTelaCheia(context: Context): Boolean {
    // Antes do Android 14 a permissão é sempre concedida na instalação.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true

    return context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
}

/** Abre a tela do sistema onde o usuário ativa "Usar tela cheia" para o Lembrador. */
fun Context.abrirConfiguracoesTelaCheia() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return

    val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
        data = Uri.parse("package:$packageName")
    }
    abrirTelaDeConfiguracao(intent)
}
