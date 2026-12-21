package br.com.lembrador.data.local

import br.com.lembrador.domain.Lembrete
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val formatoData: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
private val formatoHora: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun Lembrete.toEntity(): LembreteEntity {
    return LembreteEntity(
        id = id,
        titulo = titulo,
        data = data.format(formatoData),
        hora = hora.format(formatoHora),
    )
}

fun LembreteEntity.toDomain(): Lembrete {
    return Lembrete(
        id = id,
        titulo = titulo,
        data = LocalDate.parse(data, formatoData),
        hora = LocalTime.parse(hora, formatoHora),
    )
}
