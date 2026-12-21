package br.com.lembrador.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * `sealed interface` é um conjunto fechado de tipos. O `when` que a usa é obrigado
 * a tratar cada caso: se um dia existir um erro novo, o compilador aponta onde falta.
 *
 * `data object` é um valor único (não carrega campos) que também pode entrar nesse conjunto.
 */
sealed interface ErroDeLembrete {
    data object TituloVazio : ErroDeLembrete
    data object HorarioNoPassado : ErroDeLembrete
    data object FalhaAoSalvar : ErroDeLembrete
}

/**
 * Devolve o primeiro problema encontrado, ou `null` quando o lembrete pode ser salvo.
 * Recebe [agora] de fora para o teste não depender do relógio do computador.
 */
fun validarNovoLembrete(
    titulo: String,
    data: LocalDate,
    hora: LocalTime,
    agora: LocalDateTime,
): ErroDeLembrete? {
    if (titulo.trim().isEmpty()) {
        return ErroDeLembrete.TituloVazio
    }
    val escolhido = LocalDateTime.of(data, hora)
    if (!escolhido.isAfter(agora)) {
        return ErroDeLembrete.HorarioNoPassado
    }
    return null
}
