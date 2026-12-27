package br.com.lembrador.ui.lista

import app.cash.turbine.test
import br.com.lembrador.domain.ErroDeLembrete
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.LembreteRepository
import br.com.lembrador.domain.ResultadoSalvamento
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Testes do ViewModel. Usamos um repositório falso em memória, para testar a lógica
 * sem banco de dados e sem emulador.
 *
 * `setMain` troca a thread principal por um dispatcher de teste, porque o `viewModelScope`
 * usa `Dispatchers.Main`, que não existe em um teste comum na JVM.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ListaLembretesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val agora = LocalDateTime.of(2026, 12, 8, 10, 0)
    private lateinit var repositorio: RepositorioFalso

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        repositorio = RepositorioFalso()
    }

    @After
    fun limpar() {
        Dispatchers.resetMain()
    }

    private fun criarViewModel() = ListaLembretesViewModel(repositorio) { agora }

    @Test
    fun `estado comeca em carregando e depois mostra a lista vazia`() = runTest(dispatcher) {
        val viewModel = criarViewModel()

        viewModel.estado.test {
            assertEquals(ListaLembretesUiState.Carregando, awaitItem())
            assertEquals(ListaLembretesUiState.Pronta(emptyList()), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `estado mostra os lembretes que o repositorio tem`() = runTest(dispatcher) {
        repositorio.salvar(Lembrete(titulo = "Pagar conta", data = LocalDate.of(2026, 12, 9), hora = LocalTime.of(10, 0)))
        val viewModel = criarViewModel()

        viewModel.estado.test {
            awaitItem()
            val pronta = awaitItem() as ListaLembretesUiState.Pronta
            assertEquals(listOf("Pagar conta"), pronta.lembretes.map { it.titulo })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `abrir formulario sugere a proxima hora cheia`() = runTest(dispatcher) {
        val viewModel = criarViewModel()

        viewModel.abrirFormulario()

        val formulario = viewModel.formulario.value
        assertEquals(LocalDate.of(2026, 12, 8), formulario?.data)
        assertEquals(LocalTime.of(11, 0), formulario?.hora)
    }

    @Test
    fun `salvar com titulo vazio mostra erro e nao grava nada`() = runTest(dispatcher) {
        val viewModel = criarViewModel()
        viewModel.abrirFormulario()

        viewModel.salvar()
        advanceUntilIdle()

        assertEquals(ErroDeLembrete.TituloVazio, viewModel.formulario.value?.erro)
        assertTrue(repositorio.lembretesSalvos().isEmpty())
    }

    @Test
    fun `salvar com horario no passado mostra erro`() = runTest(dispatcher) {
        val viewModel = criarViewModel()
        viewModel.abrirFormulario()
        viewModel.alterarTitulo("Teste")
        viewModel.alterarData(LocalDate.of(2026, 12, 7))

        viewModel.salvar()
        advanceUntilIdle()

        assertEquals(ErroDeLembrete.HorarioNoPassado, viewModel.formulario.value?.erro)
    }

    @Test
    fun `salvar dados validos grava o lembrete e fecha o formulario`() = runTest(dispatcher) {
        val viewModel = criarViewModel()
        viewModel.abrirFormulario()
        viewModel.alterarTitulo("  Pagar conta de luz  ")
        viewModel.alterarData(LocalDate.of(2026, 12, 9))
        viewModel.alterarHora(LocalTime.of(10, 0))

        viewModel.salvar()
        advanceUntilIdle()

        assertNull(viewModel.formulario.value)
        val salvo = repositorio.lembretesSalvos().single()
        assertEquals("Pagar conta de luz", salvo.titulo)
        assertEquals(LocalDate.of(2026, 12, 9), salvo.data)
        assertEquals(LocalTime.of(10, 0), salvo.hora)
    }

    @Test
    fun `falha ao salvar mantem o formulario aberto com erro`() = runTest(dispatcher) {
        repositorio.falharAoSalvar = true
        val viewModel = criarViewModel()
        viewModel.abrirFormulario()
        viewModel.alterarTitulo("Teste")
        viewModel.alterarData(LocalDate.of(2026, 12, 9))

        viewModel.salvar()
        advanceUntilIdle()

        val formulario = viewModel.formulario.value
        assertTrue(formulario != null)
        assertEquals(ErroDeLembrete.FalhaAoSalvar, formulario?.erro)
        assertFalse(formulario?.salvando ?: true)
    }

    @Test
    fun `excluir remove o lembrete do repositorio`() = runTest(dispatcher) {
        repositorio.salvar(Lembrete(titulo = "Apagar", data = LocalDate.of(2026, 12, 9), hora = LocalTime.of(10, 0)))
        val viewModel = criarViewModel()
        val id = repositorio.lembretesSalvos().single().id

        viewModel.excluir(id)
        advanceUntilIdle()

        assertTrue(repositorio.lembretesSalvos().isEmpty())
        assertFalse(viewModel.erroExclusao.value)
    }

    @Test
    fun `salvar sem permissao de alarme fecha o formulario e mostra aviso`() = runTest(dispatcher) {
        repositorio.resultadoDoAlarme = ResultadoSalvamento.SemPermissaoDeAlarme
        val viewModel = criarViewModel()
        viewModel.abrirFormulario()
        viewModel.alterarTitulo("Teste")
        viewModel.alterarData(LocalDate.of(2026, 12, 9))

        viewModel.salvar()
        advanceUntilIdle()

        assertNull(viewModel.formulario.value)
        assertEquals(ResultadoSalvamento.SemPermissaoDeAlarme, viewModel.avisoAlarme.value)
    }

    @Test
    fun `falha ao excluir liga o aviso de erro`() = runTest(dispatcher) {
        repositorio.falharAoExcluir = true
        val viewModel = criarViewModel()

        viewModel.excluir(1L)
        advanceUntilIdle()

        assertTrue(viewModel.erroExclusao.value)
    }

    @Test
    fun `falha ao observar o banco vira estado Erro e permite tentar de novo`() = runTest(dispatcher) {
        repositorio.falharAoObservar = true
        val viewModel = criarViewModel()

        viewModel.estado.test {
            assertEquals(ListaLembretesUiState.Carregando, awaitItem())
            assertEquals(ListaLembretesUiState.Erro, awaitItem())

            repositorio.falharAoObservar = false
            viewModel.tentarNovamenteCarregamento()

            assertEquals(ListaLembretesUiState.Pronta(emptyList()), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reagendarAlarmesPendentes chama o repositorio`() = runTest(dispatcher) {
        val viewModel = criarViewModel()

        viewModel.reagendarAlarmesPendentes()
        advanceUntilIdle()

        assertEquals(1, repositorio.reagendamentos)
    }

    /** Repositório falso em memória. Simula o comportamento do banco sem tocar em disco. */
    private class RepositorioFalso : LembreteRepository {
        private val lembretes = MutableStateFlow<List<Lembrete>>(emptyList())
        private var proximoId = 1L

        var falharAoSalvar = false
        var falharAoExcluir = false
        var falharAoObservar = false
        var reagendamentos = 0
        var resultadoDoAlarme: ResultadoSalvamento = ResultadoSalvamento.AlarmeAgendado

        override fun observar(): Flow<List<Lembrete>> = flow {
            if (falharAoObservar) throw IOException("falha simulada")
            emitAll(lembretes)
        }

        override suspend fun salvar(lembrete: Lembrete): ResultadoSalvamento {
            if (falharAoSalvar) throw IOException("falha simulada")
            lembretes.update { atual -> atual + lembrete.copy(id = proximoId++) }
            return resultadoDoAlarme
        }

        override suspend fun excluir(id: Long) {
            if (falharAoExcluir) throw IOException("falha simulada")
            lembretes.update { atual -> atual.filter { it.id != id } }
        }

        override suspend fun reagendarFuturos() {
            reagendamentos += 1
        }

        fun lembretesSalvos(): List<Lembrete> = lembretes.value
    }
}
