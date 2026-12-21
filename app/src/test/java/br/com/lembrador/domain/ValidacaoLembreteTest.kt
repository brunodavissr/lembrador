package br.com.lembrador.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacaoLembreteTest {

    private val agora: LocalDateTime = LocalDateTime.of(2026, 12, 8, 10, 0)

    @Test
    fun `aceita um lembrete valido no futuro`() {
        val erro = validarNovoLembrete(
            titulo = "Pagar conta de luz",
            data = LocalDate.of(2026, 12, 9),
            hora = LocalTime.of(10, 0),
            agora = agora,
        )

        assertNull(erro)
    }

    @Test
    fun `recusa titulo vazio`() {
        val erro = validarNovoLembrete("", LocalDate.of(2026, 12, 9), LocalTime.of(10, 0), agora)

        assertEquals(ErroDeLembrete.TituloVazio, erro)
    }

    @Test
    fun `recusa titulo formado so por espacos`() {
        val erro = validarNovoLembrete("   ", LocalDate.of(2026, 12, 9), LocalTime.of(10, 0), agora)

        assertEquals(ErroDeLembrete.TituloVazio, erro)
    }

    @Test
    fun `recusa horario no passado`() {
        val erro = validarNovoLembrete("Teste", LocalDate.of(2026, 12, 8), LocalTime.of(9, 0), agora)

        assertEquals(ErroDeLembrete.HorarioNoPassado, erro)
    }

    @Test
    fun `recusa exatamente o horario atual`() {
        val erro = validarNovoLembrete("Teste", LocalDate.of(2026, 12, 8), LocalTime.of(10, 0), agora)

        assertEquals(ErroDeLembrete.HorarioNoPassado, erro)
    }
}
