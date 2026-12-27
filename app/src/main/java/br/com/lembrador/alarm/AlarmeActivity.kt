package br.com.lembrador.alarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.lembrador.LembradorApplication
import br.com.lembrador.domain.TemaApp
import br.com.lembrador.ui.alarme.AlarmeScreen
import br.com.lembrador.ui.tema.LembradorTheme

/**
 * Tela cheia que aparece quando o alarme dispara.
 *
 * No manifesto, `showWhenLocked` e `turnScreenOn` fazem ela aparecer por cima da tela bloqueada
 * e acender o aparelho, como um despertador.
 *
 * Uma `Activity` é uma tela do Android. Aqui ela só mostra o lembrete e fecha ao tocar em "Dispensar".
 */
class AlarmeActivity : ComponentActivity() {

    /** Som e vibração em loop. Ficam ligados enquanto esta tela existir. */
    private val toque by lazy { ToqueDoAlarme(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val id = intent.getLongExtra(AlarmeReceiver.EXTRA_ID, 0L)
        val titulo = intent.getStringExtra(AlarmeReceiver.EXTRA_TITULO).orEmpty()
        val hora = intent.getStringExtra(AlarmeReceiver.EXTRA_HORA).orEmpty()
        val aplicativo = application as LembradorApplication

        toque.iniciar()

        setContent {
            val temaSalvo by aplicativo.configuracoesRepositorio.tema
                .collectAsStateWithLifecycle(initialValue = null)
            val temaEscuro = when (temaSalvo) {
                TemaApp.CLARO -> false
                TemaApp.ESCURO -> true
                null -> isSystemInDarkTheme()
            }

            LembradorTheme(temaEscuro = temaEscuro) {
                AlarmeScreen(
                    titulo = titulo,
                    hora = hora,
                    onDispensar = {
                        // Remove a notificação que ficou na barra de status e fecha a tela.
                        try {
                            NotificationManagerCompat.from(this).cancel(id.toInt())
                        } catch (_: RuntimeException) {
                            // Se a notificação já sumiu, ainda assim fechamos a tela e paramos o som.
                        }
                        finish()
                    },
                )
            }
        }
    }

    /** Quando a tela fecha (dispensar, voltar ou o sistema encerrar), o som para. */
    override fun onDestroy() {
        toque.parar()
        super.onDestroy()
    }
}
