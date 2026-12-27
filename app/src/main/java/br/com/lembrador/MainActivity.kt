package br.com.lembrador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.lembrador.domain.TemaApp
import br.com.lembrador.ui.LembradorApp
import br.com.lembrador.ui.tema.LembradorTheme

/**
 * Única Activity de entrada do app. Com Jetpack Compose, uma Activity só basta:
 * as "telas" são funções @Composable que trocamos pela navegação, sem criar várias Activities.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Desenha o app por trás das barras de status e de navegação do sistema (visual moderno).
        enableEdgeToEdge()

        val aplicativo = application as LembradorApplication

        // setContent define a interface em Compose, em vez de usar arquivos XML de layout.
        setContent {
            // Observa o tema salvo nas Configurações. Enquanto o usuário não escolher,
            // seguimos o tema claro/escuro do aparelho.
            val temaSalvo by aplicativo.configuracoesRepositorio.tema
                .collectAsStateWithLifecycle(initialValue = null)
            val temaEscuro = when (temaSalvo) {
                TemaApp.CLARO -> false
                TemaApp.ESCURO -> true
                null -> isSystemInDarkTheme()
            }

            LembradorTheme(temaEscuro = temaEscuro) {
                LembradorApp()
            }
        }
    }
}
