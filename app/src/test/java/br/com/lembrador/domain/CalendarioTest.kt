package br.com.lembrador.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarioTest {

    @Test
    fun `horario sugerido e a proxima hora cheia`() {
        val sugerido = horarioSugerido(LocalDateTime.of(2026, 12, 8, 11, 34))

        assertEquals(DataEHora(LocalDate.of(2026, 12, 8), LocalTime.of(12, 0)), sugerido)
    }

    @Test
    fun `horario sugerido passa para o dia seguinte depois das 23h`() {
        val sugerido = horarioSugerido(LocalDateTime.of(2026, 12, 8, 23, 30))

        assertEquals(DataEHora(LocalDate.of(2026, 12, 9), LocalTime.of(0, 0)), sugerido)
    }

    @Test
    fun `data sobrevive a ida e volta pelo seletor em UTC`() {
        val original = LocalDate.of(2026, 12, 9)

        val millis = original.paraMillisUtc()

        assertEquals(original, millisUtcParaLocalDate(millis))
    }

    @Test
    fun `formata data e hora no padrao brasileiro`() {
        assertEquals("09/12/2026", FormatoLembrete.data(LocalDate.of(2026, 12, 9)))
        assertEquals("08:05", FormatoLembrete.hora(LocalTime.of(8, 5)))
    }
}
