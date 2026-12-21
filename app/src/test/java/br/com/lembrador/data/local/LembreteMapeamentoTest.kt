package br.com.lembrador.data.local

import br.com.lembrador.domain.Lembrete
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LembreteMapeamentoTest {

    @Test
    fun `converte para o formato do banco com data ISO e hora HH-mm`() {
        val lembrete = Lembrete(
            id = 3,
            titulo = "Pagar conta de luz",
            data = LocalDate.of(2026, 12, 9),
            hora = LocalTime.of(10, 0),
        )

        val entidade = lembrete.toEntity()

        assertEquals(
            LembreteEntity(id = 3, titulo = "Pagar conta de luz", data = "2026-12-09", hora = "10:00"),
            entidade,
        )
    }

    @Test
    fun `ida e volta preserva todos os campos`() {
        val original = Lembrete(
            id = 7,
            titulo = "Ligar para o dentista",
            data = LocalDate.of(2027, 1, 15),
            hora = LocalTime.of(14, 30),
        )

        assertEquals(original, original.toEntity().toDomain())
    }
}
