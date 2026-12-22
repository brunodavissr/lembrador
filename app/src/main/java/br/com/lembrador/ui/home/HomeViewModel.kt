package br.com.lembrador.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.lembrador.audio.AudioRecorder
import br.com.lembrador.domain.InterpretadorDeAudio
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.LembreteRepository
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoInterpretacao
import br.com.lembrador.domain.ResultadoSalvamento
import java.io.File
import java.time.LocalDateTime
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
 * Estados possíveis da tela de gravação e interpretação.
 *
 * Usar `sealed interface` garante que a tela trate todos os cenários no `when`.
 * O fluxo feliz é: Idle → Recording → Recorded → Interpreting → Interpreted → Saved.
 */
sealed interface RecordingUiState {
    /** Aguardando o usuário tocar para gravar. */
    data object Idle : RecordingUiState

    /** Gravando áudio no momento, com o contador de segundos decorridos. */
    data class Recording(val elapsedSeconds: Int) : RecordingUiState

    /** Gravação concluída. O usuário decide se quer interpretar o áudio. */
    data class Recorded(val durationSeconds: Int) : RecordingUiState

    /** O Gemini está analisando o áudio. */
    data object Interpreting : RecordingUiState

    /** Lembrete interpretado. O usuário confirma antes de salvar. */
    data class Interpreted(val lembrete: Lembrete) : RecordingUiState

    /** A interpretação falhou. O áudio continua disponível para tentar de novo. */
    data class InterpretationFailed(val motivo: MotivoFalhaInterpretacao) : RecordingUiState

    /**
     * Lembrete salvo no banco. [resultadoAlarme] diz se o alarme foi agendado,
     * para a tela avisar quando não foi (sem permissão ou horário passado).
     */
    data class Saved(
        val lembrete: Lembrete,
        val resultadoAlarme: ResultadoSalvamento,
    ) : RecordingUiState

    /** O usuário negou a permissão de microfone. */
    data object PermissionDenied : RecordingUiState

    /** Erro ao gravar ou salvar. */
    data class Error(val reason: RecordingError) : RecordingUiState
}

/** Motivos de erro de gravação e salvamento. */
sealed interface RecordingError {
    data object StartFailed : RecordingError
    data object StopFailed : RecordingError
    data object SaveFailed : RecordingError
}

/**
 * ViewModel da tela de gravação: grava, interpreta com a IA e salva depois da confirmação.
 *
 * Ele não recebe `Context` de Activity. Depende só de interfaces ([AudioRecorder],
 * [InterpretadorDeAudio], [LembreteRepository]), o que permite testar tudo com versões falsas.
 */
class HomeViewModel(
    private val audioRecorder: AudioRecorder,
    private val outputDirectory: File,
    private val interpretador: InterpretadorDeAudio,
    private val repositorio: LembreteRepository,
    private val agora: () -> LocalDateTime = { LocalDateTime.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecordingUiState>(RecordingUiState.Idle)
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private val arquivoAudio = File(outputDirectory, AUDIO_FILE_NAME)

    private var timerJob: Job? = null
    private var elapsedSeconds: Int = 0

    /** Inicia a gravação em uma thread de I/O e liga o cronômetro na tela. */
    fun startRecording() {
        if (_uiState.value is RecordingUiState.Recording) return

        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    audioRecorder.start(arquivoAudio)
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

    /** Para a gravação, libera o microfone e avança para o estado [RecordingUiState.Recorded]. */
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
                    _uiState.value = RecordingUiState.Recorded(durationSeconds = duration)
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

    /**
     * Envia o áudio para a IA. Pode ser chamado de [RecordingUiState.Recorded] ou de
     * [RecordingUiState.InterpretationFailed], para tentar de novo com o mesmo áudio.
     */
    fun interpretarGravacao() {
        val estadoAtual = _uiState.value
        val podeInterpretar = estadoAtual is RecordingUiState.Recorded ||
            estadoAtual is RecordingUiState.InterpretationFailed
        if (!podeInterpretar) return

        _uiState.value = RecordingUiState.Interpreting

        viewModelScope.launch {
            try {
                when (val resultado = interpretador.interpretar(arquivoAudio, agora())) {
                    is ResultadoInterpretacao.Sucesso -> {
                        apagarAudio()
                        _uiState.value = RecordingUiState.Interpreted(resultado.lembrete)
                    }
                    is ResultadoInterpretacao.Falha -> {
                        _uiState.value = RecordingUiState.InterpretationFailed(resultado.motivo)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.value = RecordingUiState.InterpretationFailed(MotivoFalhaInterpretacao.ErroInesperado)
            }
        }
    }

    /** O usuário confirmou o lembrete interpretado: salva no banco. */
    fun confirmarLembrete() {
        val estadoAtual = _uiState.value as? RecordingUiState.Interpreted ?: return
        val lembrete = estadoAtual.lembrete

        viewModelScope.launch {
            try {
                val resultadoAlarme = repositorio.salvar(lembrete)
                _uiState.value = RecordingUiState.Saved(lembrete, resultadoAlarme)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.value = RecordingUiState.Error(RecordingError.SaveFailed)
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

    /** Apaga o áudio depois de interpretado: ele contém a voz do usuário e não precisa ficar guardado. */
    private suspend fun apagarAudio() {
        withContext(ioDispatcher) {
            arquivoAudio.delete()
        }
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
        private const val AUDIO_FILE_NAME = "lembrete_audio.aac"
        private const val ONE_SECOND_MS = 1_000L

        fun factory(
            audioRecorder: AudioRecorder,
            outputDirectory: File,
            interpretador: InterpretadorDeAudio,
            repositorio: LembreteRepository,
        ) = viewModelFactory {
            initializer {
                HomeViewModel(
                    audioRecorder = audioRecorder,
                    outputDirectory = outputDirectory,
                    interpretador = interpretador,
                    repositorio = repositorio,
                )
            }
        }
    }
}
