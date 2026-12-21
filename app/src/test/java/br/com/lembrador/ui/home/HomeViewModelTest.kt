package br.com.lembrador.ui.home

import br.com.lembrador.audio.AudioRecorder
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
 * Testes do [HomeViewModel] usando um gravador falso em memória.
 *
 * Com o `StandardTestDispatcher`, controlamos o tempo do cronômetro com `advanceTimeBy`
 * sem precisar esperar segundos reais durante o teste.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val tempDir = File(System.getProperty("java.io.tmpdir"))
    private lateinit var fakeRecorder: FakeAudioRecorder

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        fakeRecorder = FakeAudioRecorder()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = HomeViewModel(
        audioRecorder = fakeRecorder,
        outputDirectory = tempDir,
        ioDispatcher = dispatcher,
    )

    @Test
    fun `estado inicial e Idle`() {
        val viewModel = createViewModel()

        assertEquals(RecordingUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `iniciar gravacao muda para Recording e incrementa os segundos`() = runTest(dispatcher) {
        val viewModel = createViewModel()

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
    fun `parar gravacao muda para Recorded com o arquivo e a duracao`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.startRecording()
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()

        viewModel.stopRecording()
        advanceUntilIdle()

        val state = viewModel.uiState.value as RecordingUiState.Recorded
        assertEquals(2, state.durationSeconds)
        assertTrue(state.filePath.endsWith("lembrete_audio.m4a"))
    }

    @Test
    fun `permissao negada atualiza o estado para PermissionDenied`() {
        val viewModel = createViewModel()

        viewModel.onPermissionDenied()

        assertEquals(RecordingUiState.PermissionDenied, viewModel.uiState.value)
    }

    @Test
    fun `falha ao iniciar gravacao muda para Error StartFailed`() = runTest(dispatcher) {
        fakeRecorder.failOnStart = true
        val viewModel = createViewModel()

        viewModel.startRecording()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Error(RecordingError.StartFailed), viewModel.uiState.value)
    }

    @Test
    fun `falha ao parar gravacao muda para Error StopFailed`() = runTest(dispatcher) {
        fakeRecorder.failOnStop = true
        val viewModel = createViewModel()

        viewModel.startRecording()
        runCurrent()

        viewModel.stopRecording()
        advanceUntilIdle()

        assertEquals(RecordingUiState.Error(RecordingError.StopFailed), viewModel.uiState.value)
    }

    @Test
    fun `reset volta para Idle`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onPermissionDenied()

        viewModel.reset()

        assertEquals(RecordingUiState.Idle, viewModel.uiState.value)
    }

    private class FakeAudioRecorder : AudioRecorder {
        var failOnStart = false
        var failOnStop = false
        private var currentFile: File? = null

        override fun start(outputFile: File) {
            if (failOnStart) throw IOException("falha simulada ao iniciar")
            currentFile = outputFile
        }

        override fun stop(): File? {
            val file = currentFile
            currentFile = null
            if (failOnStop) throw RuntimeException("falha simulada ao parar")
            return file
        }

        override fun release() {
            currentFile = null
        }
    }
}
