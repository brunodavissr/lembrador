package br.com.lembrador.ai

import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoInterpretacao
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserRespostaLembreteTest {

    private val agora = LocalDateTime.of(2026, 12, 21, 10, 0)

    @Test
    fun `interpreta um JSON valido no futuro`() {
        val texto = """{"titulo": "Pagar conta de luz", "data": "2026-12-22", "hora": "10:00"}"""

        val resultado = interpretarResposta(texto, agora, jsonGemini)

        assertEquals(
            ResultadoInterpretacao.Sucesso(
                Lembrete(
                    titulo = "Pagar conta de luz",
                    data = LocalDate.of(2026, 12, 22),
                    hora = LocalTime.of(10, 0),
                ),
            ),
            resultado,
        )
    }

    @Test
    fun `remove espacos extras do titulo`() {
        val texto = """{"titulo": "  Ligar para o dentista  ", "data": "2026-12-22", "hora": "14:30"}"""

        val resultado = interpretarResposta(texto, agora, jsonGemini) as ResultadoInterpretacao.Sucesso

        assertEquals("Ligar para o dentista", resultado.lembrete.titulo)
    }

    @Test
    fun `resposta nula ou em branco e vazia`() {
        assertEquals(
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaVazia),
            interpretarResposta(null, agora, jsonGemini),
        )
        assertEquals(
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaVazia),
            interpretarResposta("   ", agora, jsonGemini),
        )
    }

    @Test
    fun `texto que nao e JSON e resposta invalida`() {
        val resultado = interpretarResposta("isto não é json", agora, jsonGemini)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida), resultado)
    }

    @Test
    fun `data em formato errado e resposta invalida`() {
        val texto = """{"titulo": "Pagar conta", "data": "22/12/2026", "hora": "10:00"}"""

        assertEquals(
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida),
            interpretarResposta(texto, agora, jsonGemini),
        )
    }

    @Test
    fun `hora em formato errado e resposta invalida`() {
        val texto = """{"titulo": "Pagar conta", "data": "2026-12-22", "hora": "10h"}"""

        assertEquals(
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida),
            interpretarResposta(texto, agora, jsonGemini),
        )
    }

    @Test
    fun `titulo vazio e resposta invalida`() {
        val texto = """{"titulo": "", "data": "2026-12-22", "hora": "10:00"}"""

        assertEquals(
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida),
            interpretarResposta(texto, agora, jsonGemini),
        )
    }

    @Test
    fun `data no passado e resposta invalida`() {
        val texto = """{"titulo": "Pagar conta", "data": "2026-12-01", "hora": "10:00"}"""

        assertEquals(
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida),
            interpretarResposta(texto, agora, jsonGemini),
        )
    }

    @Test
    fun `campos extras no JSON sao ignorados`() {
        val texto = """{"titulo": "Pagar conta", "data": "2026-12-22", "hora": "10:00", "extra": 1}"""

        val resultado = interpretarResposta(texto, agora, jsonGemini)

        assertTrue(resultado is ResultadoInterpretacao.Sucesso)
    }
}
