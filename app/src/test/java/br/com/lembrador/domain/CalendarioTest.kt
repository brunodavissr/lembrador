package br.com.lembrador.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `formata mes e ano em portugues para o calendario`() {
        assertEquals("Dezembro de 2026", FormatoLembrete.mes(YearMonth.of(2026, 12)))
    }

    @Test
    fun `momento do lembrete em millis respeita o fuso informado`() {
        val lembrete = Lembrete(titulo = "Pagar conta", data = LocalDate.of(2026, 12, 22), hora = LocalTime.of(10, 0))
        // Brasília é UTC-3 em dezembro: 10:00 local são 13:00 em UTC.
        val fusoBrasilia = ZoneOffset.of("-03:00")

        val millis = lembrete.momentoEmMillis(fusoBrasilia)

        assertEquals(Instant.parse("2026-12-22T13:00:00Z").toEpochMilli(), millis)
    }

    @Test
    fun `lembrete no mesmo instante ou antes nao esta no futuro`() {
        val agora = LocalDateTime.of(2026, 12, 21, 10, 0)

        assertFalse(Lembrete(titulo = "a", data = LocalDate.of(2026, 12, 21), hora = LocalTime.of(9, 59)).estaNoFuturo(agora))
        assertFalse(Lembrete(titulo = "b", data = LocalDate.of(2026, 12, 21), hora = LocalTime.of(10, 0)).estaNoFuturo(agora))
        assertTrue(Lembrete(titulo = "c", data = LocalDate.of(2026, 12, 21), hora = LocalTime.of(10, 1)).estaNoFuturo(agora))
    }
}
