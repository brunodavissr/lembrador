package br.com.lembrador.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Abre uma tela de configurações do sistema. Se o aparelho não tiver essa tela
 * (alguns fabricantes mudam ou removem telas), cai na tela de detalhes do app.
 * Assim, uma diferença do sistema não derruba o aplicativo.
 */
fun Context.abrirTelaDeConfiguracao(intent: Intent) {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        abrirConfiguracoesDoApp()
    }
}

/** Abre as configurações do Lembrador, onde ficam as permissões do app. */
fun Context.abrirConfiguracoesDoApp() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:$packageName"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Sem a tela de detalhes não há mais o que tentar; apenas evita um crash.
    }
}
