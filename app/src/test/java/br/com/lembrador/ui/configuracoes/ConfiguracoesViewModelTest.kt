package br.com.lembrador.ui.configuracoes

import br.com.lembrador.domain.ConfiguracoesRepository
import br.com.lembrador.domain.TemaApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConfiguracoesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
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

    @Test
    fun `carrega tema e chave que ja estavam salvos`() = runTest(dispatcher) {
        repositorio.temaSalvo.value = TemaApp.ESCURO
        repositorio.chaveSalva.value = "chave-antiga"

        val viewModel = ConfiguracoesViewModel(repositorio)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertEquals(TemaApp.ESCURO, estado.tema)
        assertEquals("chave-antiga", estado.chaveApi)
        assertEquals("chave-antiga", estado.chaveApiSalva)
    }

    @Test
    fun `escolher tema atualiza estado e repositorio`() = runTest(dispatcher) {
        val viewModel = ConfiguracoesViewModel(repositorio)
        advanceUntilIdle()

        viewModel.selecionarTema(TemaApp.ESCURO)
        advanceUntilIdle()

        assertEquals(TemaApp.ESCURO, viewModel.uiState.value.tema)
        assertEquals(TemaApp.ESCURO, repositorio.temaSalvo.value)
    }

    @Test
    fun `salvar chave remove espacos e confirma para o usuario`() = runTest(dispatcher) {
        val viewModel = ConfiguracoesViewModel(repositorio)
        advanceUntilIdle()

        viewModel.alterarChaveApi("  chave-nova  ")
        viewModel.salvarChaveApi()
        advanceUntilIdle()

        assertEquals("chave-nova", repositorio.chaveSalva.value)
        val estado = viewModel.uiState.value
        assertEquals("chave-nova", estado.chaveApi)
        assertEquals("chave-nova", estado.chaveApiSalva)
        assertTrue(estado.chaveFoiSalva)
        assertFalse(estado.salvandoChave)
        assertFalse(estado.erroAoSalvarChave)
    }

    private class RepositorioFalso : ConfiguracoesRepository {
        val temaSalvo = MutableStateFlow<TemaApp?>(null)
        val chaveSalva = MutableStateFlow("")

        override val tema: Flow<TemaApp?> = temaSalvo
        override val chaveApi: Flow<String> = chaveSalva

        override fun chaveApiAtual(): String = chaveSalva.value

        override suspend fun definirTema(tema: TemaApp) {
            temaSalvo.value = tema
        }

        override suspend fun salvarChaveApi(chave: String) {
            chaveSalva.value = chave.trim()
        }
    }
}
