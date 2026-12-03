package br.com.lembrador.ui.tema

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val EsquemaDeCoresClaro = lightColorScheme(
    primary = PrimariaClara,
    secondary = SecundariaClara,
    tertiary = TerciariaClara
)

private val EsquemaDeCoresEscuro = darkColorScheme(
    primary = PrimariaEscura,
    secondary = SecundariaEscura,
    tertiary = TerciariaEscura
)

/**
 * Tema Material 3 do Lembrador. Tudo o que for desenhado dentro dele herda cores e tipografia.
 *
 * @param temaEscuro por padrão, segue a configuração do aparelho.
 * @param corDinamica no Android 12+ (API 31), usa as cores extraídas do papel de parede do usuário.
 */
@Composable
fun LembradorTheme(
    temaEscuro: Boolean = isSystemInDarkTheme(),
    corDinamica: Boolean = true,
    conteudo: @Composable () -> Unit
) {
    val esquemaDeCores = when {
        corDinamica && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val contexto = LocalContext.current
            if (temaEscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
        }
        temaEscuro -> EsquemaDeCoresEscuro
        else -> EsquemaDeCoresClaro
    }

    MaterialTheme(
        colorScheme = esquemaDeCores,
        typography = Tipografia,
        content = conteudo
    )
}
