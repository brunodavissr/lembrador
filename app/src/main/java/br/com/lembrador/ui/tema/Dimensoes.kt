package br.com.lembrador.ui.tema

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Medidas padronizadas do app. Centralizar os valores evita "números mágicos" espalhados
 * pelo código e mantém o espaçamento consistente em todas as telas.
 *
 * `object` em Kotlin cria um singleton: existe uma única instância, acessada direto por `Dimensoes.X`.
 * `dp` (density-independent pixels) é a unidade que se adapta à densidade de cada tela.
 */
object Dimensoes {
    val EspacamentoPequeno: Dp = 8.dp
    val EspacamentoPadrao: Dp = 16.dp
    val EspacamentoGrande: Dp = 24.dp
}
