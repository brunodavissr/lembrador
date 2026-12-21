package br.com.lembrador.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.lembrador.audio.AudioRecorder
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estados possíveis da tela de gravação.
 *
 * Usar `sealed interface` garante que a tela trate todos os cenários no `when`.
 */
sealed interface RecordingUiState {
    /** Aguardando o usuário tocar para gravar. */
    data object Idle : RecordingUiState

    /** Gravando áudio no momento, com o contador de segundos decorridos. */
    data class Recording(val elapsedSeconds: Int) : RecordingUiState

    /** Gravação concluída com sucesso. Na Fase 3 este arquivo será enviado ao Gemini. */
    data class Recorded(val filePath: String, val durationSeconds: Int) : RecordingUiState

    /** O usuário negou a permissão de microfone. */
    data object PermissionDenied : RecordingUiState

    /** Ocorreu um erro ao iniciar ou encerrar a gravação. */
    data class Error(val reason: RecordingError) : RecordingUiState
}

/** Motivos de erro tipados para que os textos visíveis fiquem em `strings.xml`. */
sealed interface RecordingError {
    data object StartFailed : RecordingError
    data object StopFailed : RecordingError
}

/**
 * ViewModel da tela inicial (gravação de voz).
 *
 * Não recebe `Context` de Activity: depende só de [AudioRecorder] e de um diretório de saída,
 * mantendo a lógica fácil de testar com um gravador falso em memória.
 */
class HomeViewModel(
    private val audioRecorder: AudioRecorder,
    private val outputDirectory: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecordingUiState>(RecordingUiState.Idle)
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var elapsedSeconds: Int = 0

    /** Inicia a gravação em uma thread de I/O e liga o cronômetro na tela. */
    fun startRecording() {
        if (_uiState.value is RecordingUiState.Recording) return

        val outputFile = File(outputDirectory, AUDIO_FILE_NAME)
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    audioRecorder.start(outputFile)
                }
                elapsedSeconds = 0
                _uiState.value = RecordingUiState.Recording(elapsedSeconds = 0)
                startTimer()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.value = RecordingUiState.Error(RecordingError.StartFailed)
            }
        }
    }

    /** Para a gravação, libera o microfone e expõe o arquivo gerado. */
    fun stopRecording() {
        if (_uiState.value !is RecordingUiState.Recording) return

        stopTimer()
        val duration = elapsedSeconds

        viewModelScope.launch {
            try {
                val savedFile = withContext(ioDispatcher) {
                    audioRecorder.stop()
                }
                if (savedFile != null) {
                    _uiState.value = RecordingUiState.Recorded(
                        filePath = savedFile.absolutePath,
                        durationSeconds = duration,
                    )
                } else {
                    _uiState.value = RecordingUiState.Idle
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.value = RecordingUiState.Error(RecordingError.StopFailed)
            }
        }
    }

    /** Chamado pela UI quando o usuário nega a permissão `RECORD_AUDIO`. */
    fun onPermissionDenied() {
        _uiState.value = RecordingUiState.PermissionDenied
    }

    /** Volta para o estado inicial para permitir uma nova gravação. */
    fun reset() {
        stopTimer()
        _uiState.value = RecordingUiState.Idle
    }

    /** Garante que o microfone seja liberado se o ViewModel for destruído no meio de uma gravação. */
    override fun onCleared() {
        super.onCleared()
        stopTimer()
        audioRecorder.release()
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(ONE_SECOND_MS)
                elapsedSeconds += 1
                if (_uiState.value is RecordingUiState.Recording) {
                    _uiState.value = RecordingUiState.Recording(elapsedSeconds = elapsedSeconds)
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    companion object {
        private const val AUDIO_FILE_NAME = "lembrete_audio.m4a"
        private const val ONE_SECOND_MS = 1_000L

        fun factory(
            audioRecorder: AudioRecorder,
            outputDirectory: File,
        ) = viewModelFactory {
            initializer {
                HomeViewModel(
                    audioRecorder = audioRecorder,
                    outputDirectory = outputDirectory,
                )
            }
        }
    }
}
