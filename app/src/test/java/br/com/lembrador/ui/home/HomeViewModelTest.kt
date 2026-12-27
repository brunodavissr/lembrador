package br.com.lembrador.ui.home

import br.com.lembrador.audio.AudioRecorder
import br.com.lembrador.domain.InterpretadorDeAudio
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.LembreteRepository
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoInterpretacao
import br.com.lembrador.domain.ResultadoSalvamento
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Testes do [HomeViewModel] com gravador, interpretador e repositório falsos (em memória).
 *
 * Com o `StandardTestDispatcher`, controlamos o tempo do cronômetro com `advanceTimeBy`
 * sem esperar segundos reais.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val pastaTemporaria: File = File(requireNotNull(System.getProperty("java.io.tmpdir")))
    private val agora = LocalDateTime.of(2026, 12, 21, 10, 0)

    private lateinit var gravadorFalso: GravadorFalso
    private lateinit var interpretadorFalso: InterpretadorFalso
    private lateinit var repositorioFalso: RepositorioFalso

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        gravadorFalso = GravadorFalso()
        interpretadorFalso = InterpretadorFalso()
        repositorioFalso = RepositorioFalso()
    }

    @After
    fun limpar() {
        Dispatchers.resetMain()
    }

    private fun criarViewModel() = HomeViewModel(
        audioRecorder = gravadorFalso,
        outputDirectory = pastaTemporaria,
        interpretador = interpretadorFalso,
        repositorio = repositorioFalso,
        agora = { agora },
        ioDispatcher = dispatcher,
    )

    private fun lembreteDeTeste() = Lembrete(
        titulo = "Pagar conta de luz",
        data = LocalDate.of(2026, 12, 22),
        hora = LocalTime.of(10, 0),
    )

    @Test
    fun `estado inicial e Idle`() {
        val viewModel = criarViewModel()

        assertEquals(RecordingUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `iniciar gravacao muda para Recording e incrementa os segundos`() = runTest(dispatcher) {
        val viewModel = criarViewModel()

        viewModel.startRecording()
        runCurrent()
        assertEquals(RecordingUiState.Recording(elapsedSeconds = 0), viewModel.uiState.value)

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(RecordingUiState.Recording(elapsedSeconds = 3), viewModel.uiState.value)

        // Encerra a coroutine do cronômetro antes do fim do teste.
        viewModel.stopRecording()
        advanceUntilIdle()
    }

    @Test
    fun `soltar o botao ja interpreta o audio automaticamente`() = runTest(dispatcher) {
        interpretadorFalso.resultado = ResultadoInterpretacao.Sucesso(lembreteDeTeste())
        val viewModel = criarViewModel()

        viewModel.startRecording()
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()

        viewModel.stopRecording()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Interpreted(lembreteDeTeste()), viewModel.uiState.value)
        assertEquals(agora, interpretadorFalso.agoraRecebido)
    }

    @Test
    fun `soltar o botao antes de o microfone abrir cancela a gravacao`() = runTest(dispatcher) {
        val viewModel = criarViewModel()

        viewModel.startRecording()
        viewModel.stopRecording()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `permissao negada atualiza o estado para PermissionDenied`() {
        val viewModel = criarViewModel()

        viewModel.onPermissionDenied()

        assertEquals(RecordingUiState.PermissionDenied, viewModel.uiState.value)
    }

    @Test
    fun `falha ao iniciar gravacao muda para Error StartFailed`() = runTest(dispatcher) {
        gravadorFalso.falharAoIniciar = true
        val viewModel = criarViewModel()

        viewModel.startRecording()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Error(RecordingError.StartFailed), viewModel.uiState.value)
    }

    @Test
    fun `falha ao parar gravacao muda para Error StopFailed`() = runTest(dispatcher) {
        gravadorFalso.falharAoParar = true
        val viewModel = criarViewModel()

        viewModel.startRecording()
        runCurrent()

        viewModel.stopRecording()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Error(RecordingError.StopFailed), viewModel.uiState.value)
    }

    @Test
    fun `falha na interpretacao mostra o motivo e permite tentar de novo`() = runTest(dispatcher) {
        interpretadorFalso.resultado = ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.SemConexao)
        val viewModel = criarViewModel()
        levarAoEstadoInterpretationFailed(viewModel)

        assertEquals(
            RecordingUiState.InterpretationFailed(MotivoFalhaInterpretacao.SemConexao),
            viewModel.uiState.value,
        )

        interpretadorFalso.resultado = ResultadoInterpretacao.Sucesso(lembreteDeTeste())
        viewModel.interpretarGravacao()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Interpreted(lembreteDeTeste()), viewModel.uiState.value)
    }

    @Test
    fun `excecao inesperada na interpretacao vira ErroInesperado`() = runTest(dispatcher) {
        interpretadorFalso.lancarExcecao = true
        val viewModel = criarViewModel()

        viewModel.startRecording()
        runCurrent()
        viewModel.stopRecording()
        advanceUntilIdle()

        assertEquals(
            RecordingUiState.InterpretationFailed(MotivoFalhaInterpretacao.ErroInesperado),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `confirmar salva o lembrete no repositorio`() = runTest(dispatcher) {
        val viewModel = criarViewModel()
        levarAoEstadoInterpreted(viewModel)

        viewModel.confirmarLembrete()
        advanceUntilIdle()

        assertEquals(
            RecordingUiState.Saved(lembreteDeTeste(), ResultadoSalvamento.AlarmeAgendado),
            viewModel.uiState.value,
        )
        assertEquals(listOf(lembreteDeTeste()), repositorioFalso.salvos())
    }

    @Test
    fun `dois toques em confirmar salvam o lembrete uma vez so`() = runTest(dispatcher) {
        val viewModel = criarViewModel()
        levarAoEstadoInterpreted(viewModel)

        viewModel.confirmarLembrete()
        assertEquals(
            RecordingUiState.Interpreted(lembreteDeTeste(), salvando = true),
            viewModel.uiState.value,
        )
        viewModel.confirmarLembrete()
        advanceUntilIdle()

        assertEquals(1, repositorioFalso.salvos().size)
        assertEquals(
            RecordingUiState.Saved(lembreteDeTeste(), ResultadoSalvamento.AlarmeAgendado),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `falha ao salvar mostra erro SaveFailed`() = runTest(dispatcher) {
        repositorioFalso.falharAoSalvar = true
        val viewModel = criarViewModel()
        levarAoEstadoInterpreted(viewModel)

        viewModel.confirmarLembrete()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Error(RecordingError.SaveFailed), viewModel.uiState.value)
        assertTrue(repositorioFalso.salvos().isEmpty())
    }

    @Test
    fun `reset volta para Idle`() {
        val viewModel = criarViewModel()
        viewModel.onPermissionDenied()

        viewModel.reset()

        assertEquals(RecordingUiState.Idle, viewModel.uiState.value)
    }

    /**
     * Atalho de teste: leva o ViewModel ao estado InterpretationFailed pelo caminho real
     * (segurar, soltar e deixar a interpretação falhar).
     *
     * Paramos a gravação antes de `advanceUntilIdle()`: enquanto o cronômetro roda, sempre há
     * um próximo segundo agendado, e o teste nunca terminaria esperando a fila ficar vazia.
     */
    private fun TestScope.levarAoEstadoInterpretationFailed(viewModel: HomeViewModel) {
        viewModel.startRecording()
        runCurrent()
        viewModel.stopRecording()
        advanceUntilIdle()
        check(viewModel.uiState.value is RecordingUiState.InterpretationFailed) {
            "Esperava InterpretationFailed, veio ${viewModel.uiState.value}"
        }
    }

    /** Atalho de teste: grava, solta e espera a interpretação dar certo. */
    private fun TestScope.levarAoEstadoInterpreted(viewModel: HomeViewModel) {
        interpretadorFalso.resultado = ResultadoInterpretacao.Sucesso(lembreteDeTeste())
        viewModel.startRecording()
        runCurrent()
        viewModel.stopRecording()
        advanceUntilIdle()
        check(viewModel.uiState.value is RecordingUiState.Interpreted) {
            "Esperava Interpreted, veio ${viewModel.uiState.value}"
        }
    }

    private class GravadorFalso : AudioRecorder {
        var falharAoIniciar = false
        var falharAoParar = false
        private var arquivoAtual: File? = null

        override fun start(outputFile: File) {
            if (falharAoIniciar) throw IOException("falha simulada ao iniciar")
            arquivoAtual = outputFile
        }

        override fun stop(): File? {
            val arquivo = arquivoAtual
            arquivoAtual = null
            if (falharAoParar) throw RuntimeException("falha simulada ao parar")
            return arquivo
        }

        override fun release() {
            arquivoAtual = null
        }
    }

    private class InterpretadorFalso : InterpretadorDeAudio {
        var resultado: ResultadoInterpretacao = ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroInesperado)
        var lancarExcecao = false
        var agoraRecebido: LocalDateTime? = null

        override suspend fun interpretar(audio: File, agora: LocalDateTime): ResultadoInterpretacao {
            agoraRecebido = agora
            if (lancarExcecao) throw IllegalStateException("falha simulada")
            return resultado
        }
    }

    private class RepositorioFalso : LembreteRepository {
        private val lembretes = MutableStateFlow<List<Lembrete>>(emptyList())
        var falharAoSalvar = false

        override fun observar(): Flow<List<Lembrete>> = lembretes

        override suspend fun salvar(lembrete: Lembrete): ResultadoSalvamento {
            if (falharAoSalvar) throw IOException("falha simulada")
            lembretes.update { atual -> atual + lembrete }
            return ResultadoSalvamento.AlarmeAgendado
        }

        override suspend fun excluir(id: Long) {
            lembretes.update { atual -> atual.filter { it.id != id } }
        }

        override suspend fun reagendarFuturos() = Unit

        fun salvos(): List<Lembrete> = lembretes.value
    }
}
