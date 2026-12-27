package br.com.lembrador.data

import br.com.lembrador.data.local.LembreteDao
import br.com.lembrador.data.local.LembreteEntity
import br.com.lembrador.domain.AgendadorDeAlarme
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.ResultadoSalvamento
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes das regras do repositório: quando agendar, quando cancelar e o que reagendar.
 * O banco e o AlarmManager são substituídos por versões falsas, então o teste roda na JVM.
 */
class LembreteRepositoryImplTest {

    private val agora = LocalDateTime.of(2026, 12, 21, 20, 0)

    private fun criarRepositorio(
        dao: DaoFalso,
        agendador: AgendadorFalso,
    ) = LembreteRepositoryImpl(dao, agendador) { agora }

    @Test
    fun `salvar com horario futuro e permissao agenda o alarme com o id gerado`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true)
        val repositorio = criarRepositorio(dao, agendador)

        val resultado = repositorio.salvar(lembreteEm(data = LocalDate.of(2026, 12, 22), hora = LocalTime.of(10, 0)))

        assertEquals(ResultadoSalvamento.AlarmeAgendado, resultado)
        assertEquals(listOf(1L), agendador.agendados.map { it.id })
    }

    @Test
    fun `salvar sem permissao de alarme grava o lembrete mas nao agenda`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = false)
        val repositorio = criarRepositorio(dao, agendador)

        val resultado = repositorio.salvar(lembreteEm(data = LocalDate.of(2026, 12, 22), hora = LocalTime.of(10, 0)))

        assertEquals(ResultadoSalvamento.SemPermissaoDeAlarme, resultado)
        assertTrue(agendador.agendados.isEmpty())
        assertEquals(1, dao.listarTodos().size)
    }

    @Test
    fun `salvar horario que ja passou grava o lembrete mas nao agenda`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true)
        val repositorio = criarRepositorio(dao, agendador)

        val resultado = repositorio.salvar(lembreteEm(data = LocalDate.of(2026, 12, 21), hora = LocalTime.of(8, 0)))

        assertEquals(ResultadoSalvamento.HorarioJaPassou, resultado)
        assertTrue(agendador.agendados.isEmpty())
        assertEquals(1, dao.listarTodos().size)
    }

    @Test
    fun `excluir cancela o alarme e remove o lembrete`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true)
        val repositorio = criarRepositorio(dao, agendador)
        repositorio.salvar(lembreteEm(data = LocalDate.of(2026, 12, 22), hora = LocalTime.of(10, 0)))

        repositorio.excluir(1L)

        assertEquals(listOf(1L), agendador.cancelados)
        assertTrue(dao.listarTodos().isEmpty())
    }

    @Test
    fun `reagendar agenda so os lembretes que ainda nao aconteceram`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true)
        val repositorio = criarRepositorio(dao, agendador)
        dao.inserir(LembreteEntity(titulo = "Passado", data = "2026-12-20", hora = "10:00"))
        dao.inserir(LembreteEntity(titulo = "Futuro", data = "2026-12-22", hora = "10:00"))

        repositorio.reagendarFuturos()

        assertEquals(listOf("Futuro"), agendador.agendados.map { it.titulo })
    }

    @Test
    fun `reagendar sem permissao nao agenda nada`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = false)
        val repositorio = criarRepositorio(dao, agendador)
        dao.inserir(LembreteEntity(titulo = "Futuro", data = "2026-12-22", hora = "10:00"))

        repositorio.reagendarFuturos()

        assertTrue(agendador.agendados.isEmpty())
    }

    @Test
    fun `salvar com SecurityException ao agendar devolve SemPermissaoDeAlarme`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true).apply {
            falharAoAgendar = { SecurityException("permissão revogada") }
        }
        val repositorio = criarRepositorio(dao, agendador)

        val resultado = repositorio.salvar(
            lembreteEm(data = LocalDate.of(2026, 12, 22), hora = LocalTime.of(10, 0)),
        )

        assertEquals(ResultadoSalvamento.SemPermissaoDeAlarme, resultado)
        assertEquals(1, dao.listarTodos().size)
    }

    @Test
    fun `salvar com falha inesperada ao agendar devolve FalhaAoAgendarAlarme`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true).apply {
            falharAoAgendar = { IllegalStateException("falha simulada") }
        }
        val repositorio = criarRepositorio(dao, agendador)

        val resultado = repositorio.salvar(
            lembreteEm(data = LocalDate.of(2026, 12, 22), hora = LocalTime.of(10, 0)),
        )

        assertEquals(ResultadoSalvamento.FalhaAoAgendarAlarme, resultado)
        assertEquals(1, dao.listarTodos().size)
    }

    @Test
    fun `reagendar continua depois de falhar em um lembrete`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true).apply {
            falharAoAgendar = { lembrete ->
                if (lembrete.titulo == "Com erro") IllegalStateException("falha simulada") else null
            }
        }
        val repositorio = criarRepositorio(dao, agendador)
        dao.inserir(LembreteEntity(titulo = "Com erro", data = "2026-12-22", hora = "10:00"))
        dao.inserir(LembreteEntity(titulo = "Futuro", data = "2026-12-22", hora = "11:00"))

        repositorio.reagendarFuturos()

        assertEquals(listOf("Futuro"), agendador.agendados.map { it.titulo })
    }

    @Test
    fun `reagendar para quando a permissao e revogada no meio`() = runTest {
        val dao = DaoFalso()
        val agendador = AgendadorFalso(permitido = true).apply {
            falharAoAgendar = { SecurityException("permissão revogada") }
        }
        val repositorio = criarRepositorio(dao, agendador)
        dao.inserir(LembreteEntity(titulo = "Primeiro", data = "2026-12-22", hora = "10:00"))
        dao.inserir(LembreteEntity(titulo = "Segundo", data = "2026-12-22", hora = "11:00"))

        repositorio.reagendarFuturos()

        assertTrue(agendador.agendados.isEmpty())
    }

    private fun lembreteEm(data: LocalDate, hora: LocalTime) = Lembrete(
        titulo = "Pagar conta",
        data = data,
        hora = hora,
    )

    /** DAO falso em memória. Gera ids sequenciais, como o SQLite faz com `autoGenerate`. */
    private class DaoFalso : LembreteDao {
        private val linhas = MutableStateFlow<List<LembreteEntity>>(emptyList())
        private var proximoId = 1L

        override fun observarTodos(): Flow<List<LembreteEntity>> = linhas

        override suspend fun listarTodos(): List<LembreteEntity> = linhas.value

        override suspend fun inserir(lembrete: LembreteEntity): Long {
            val id = proximoId++
            linhas.update { atual -> atual + lembrete.copy(id = id) }
            return id
        }

        override suspend fun excluir(id: Long) {
            linhas.update { atual -> atual.filter { it.id != id } }
        }
    }

    /** Agendador falso: guarda o que foi pedido, sem tocar no AlarmManager. */
    private class AgendadorFalso(
        private val permitido: Boolean,
    ) : AgendadorDeAlarme {
        val agendados = mutableListOf<Lembrete>()
        val cancelados = mutableListOf<Long>()
        var falharAoAgendar: (Lembrete) -> Throwable? = { null }

        override fun podeAgendarAlarmesExatos(): Boolean = permitido

        override fun agendar(lembrete: Lembrete) {
            falharAoAgendar(lembrete)?.let { erro -> throw erro }
            agendados += lembrete
        }

        override fun cancelar(id: Long) {
            cancelados += id
        }
    }
}
