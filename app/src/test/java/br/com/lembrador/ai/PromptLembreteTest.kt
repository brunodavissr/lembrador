package br.com.lembrador.ai

import java.time.LocalDateTime
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptLembreteTest {

    @Test
    fun `prompt inclui a data de hoje e o dia da semana para converter amanha`() {
        // 21/12/2026 é uma segunda-feira.
        val prompt = construirPrompt(LocalDateTime.of(2026, 12, 21, 17, 15))

        assertTrue(prompt.contains("2026-12-21"))
        assertTrue(prompt.contains("segunda-feira"))
        assertTrue(prompt.contains("17:15"))
    }

    @Test
    fun `prompt pede resposta somente em JSON com os tres campos`() {
        val prompt = construirPrompt(LocalDateTime.of(2026, 12, 21, 9, 0))

        assertTrue(prompt.contains("APENAS"))
        assertTrue(prompt.contains("\"titulo\""))
        assertTrue(prompt.contains("\"data\""))
        assertTrue(prompt.contains("\"hora\""))
    }
}
