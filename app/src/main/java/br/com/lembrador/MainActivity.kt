package br.com.lembrador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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

        // setContent define a interface em Compose, em vez de usar arquivos XML de layout.
        setContent {
            LembradorTheme {
                LembradorApp()
            }
        }
    }
}
