package br.com.lembrador.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Data e hora juntas. `data class` de novo: só agrupa dois valores e ganha `copy` de graça.
 */
data class DataEHora(
    val data: LocalDate,
    val hora: LocalTime,
)

/**
 * Sugere a próxima hora cheia. 11:34 vira 12:00; 23:30 vira 00:00 do dia seguinte.
 * Sempre fica no futuro, então o formulário já abre com um horário que dá para salvar.
 */
fun horarioSugerido(agora: LocalDateTime): DataEHora {
    val proximaHoraCheia = agora
        .plusHours(1)
        .withMinute(0)
        .withSecond(0)
        .withNano(0)
    return DataEHora(
        data = proximaHoraCheia.toLocalDate(),
        hora = proximaHoraCheia.toLocalTime(),
    )
}

/**
 * O seletor de data do Material 3 fala em milissegundos no fuso UTC, não na data local.
 * Converter pelos dois lados evita o lembrete "pular" um dia em fusos como o de Brasília.
 */
fun LocalDate.paraMillisUtc(): Long {
    return atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

fun millisUtcParaLocalDate(millis: Long): LocalDate {
    return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}

/**
 * Momento do lembrete em milissegundos desde 1970 (UTC), o formato que o AlarmManager usa.
 * Usa o fuso do aparelho: "10:00" quer dizer 10:00 onde a pessoa está.
 */
fun Lembrete.momentoEmMillis(zona: ZoneId = ZoneId.systemDefault()): Long {
    return LocalDateTime.of(data, hora).atZone(zona).toInstant().toEpochMilli()
}

/**
 * `true` se o lembrete ainda não aconteceu. Um alarme para o passado tocaria na hora,
 * então o repositório não agenda esses casos.
 */
fun Lembrete.estaNoFuturo(agora: LocalDateTime): Boolean {
    return LocalDateTime.of(data, hora).isAfter(agora)
}

/**
 * Texto mostrado na tela. O banco guarda outro formato (ano-mês-dia) para ordenar certo.
 */
object FormatoLembrete {
    private val data: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val hora: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val mesAno: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))

    fun data(valor: LocalDate): String = valor.format(data)

    fun hora(valor: LocalTime): String = valor.format(hora)

    /** Ex.: "Dezembro de 2026", usado no cabeçalho do calendário. */
    fun mes(valor: YearMonth): String {
        val texto = valor.format(mesAno)
        return texto.replaceFirstChar { letra ->
            if (letra.isLowerCase()) letra.titlecase(Locale.forLanguageTag("pt-BR")) else letra.toString()
        }
    }
}
