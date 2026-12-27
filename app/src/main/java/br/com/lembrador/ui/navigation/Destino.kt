package br.com.lembrador.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import br.com.lembrador.R

/**
 * Destinos (telas) acessíveis pela barra de navegação inferior.
 *
 * Usamos um `enum class`: um conjunto fixo e conhecido de valores. Isso evita erros de digitação
 * em "rotas" escritas como texto solto e permite percorrer todos os destinos com `Destino.entries`.
 *
 * @property rota identificador único usado pelo NavHost para saber qual tela exibir.
 * @property rotulo texto da aba (referência a strings.xml, por isso @StringRes).
 * @property icone ícone da aba (referência a um drawable, por isso @DrawableRes).
 */
enum class Destino(
    val rota: String,
    @StringRes val rotulo: Int,
    @DrawableRes val icone: Int
) {
    HOME(rota = "home", rotulo = R.string.aba_gravar, icone = R.drawable.ic_mic),
    LISTA(rota = "lista", rotulo = R.string.aba_lembretes, icone = R.drawable.ic_lista),
    CONFIGURACOES(rota = "configuracoes", rotulo = R.string.aba_configuracoes, icone = R.drawable.ic_settings)
}
