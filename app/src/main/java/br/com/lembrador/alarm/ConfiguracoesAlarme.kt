package br.com.lembrador.alarm

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import br.com.lembrador.system.abrirTelaDeConfiguracao

/**
 * Abre a tela do sistema em que o usuário permite "alarmes e lembretes" para este app.
 * O app não pode conceder essa permissão sozinho: ela sempre depende de uma ação do usuário.
 */
fun Context.abrirConfiguracoesDeAlarme() {
    // A tela só existe no Android 12+. Em versões antigas, a permissão nem é necessária.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:$packageName")
    }
    abrirTelaDeConfiguracao(intent)
}
