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
 * O fluxo feliz é: Idle → Recording → Interpreting → Interpreted → Saved.
 */
sealed interface RecordingUiState {
    /** Aguardando o usuário segurar o botão para gravar. */
    data object Idle : RecordingUiState

    /** Gravando áudio no momento, com o contador de segundos decorridos. */
    data class Recording(val elapsedSeconds: Int) : RecordingUiState

    /** O Gemini está analisando o áudio assim que o botão foi solto. */
    data object Interpreting : RecordingUiState

    /**
     * Lembrete interpretado. O usuário confirma antes de salvar ou cancela.
     * [salvando] evita que dois toques rápidos no botão salvem o lembrete duas vezes.
     */
    data class Interpreted(
        val lembrete: Lembrete,
        val salvando: Boolean = false,
    ) : RecordingUiState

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
 * ViewModel da tela de gravação: grava enquanto o botão está pressionado, interpreta com a IA
 * ao soltar e salva depois da confirmação.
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
    private var iniciandoGravacao: Boolean = false
    private var parandoGravacao: Boolean = false
    private var manterGravacao: Boolean = false
    private var interpretacaoJob: Job? = null
    private var salvamentoJob: Job? = null
    private var limpezaJob: Job? = null
    private var jobReagendamento: Job? = null

    /** Inicia a gravação em uma thread de I/O e liga o cronômetro na tela. */
    fun startRecording() {
        if (_uiState.value is RecordingUiState.Recording || iniciandoGravacao) return
        iniciandoGravacao = true
        manterGravacao = true

        viewModelScope.launch {
            try {
                // Espera qualquer limpeza do áudio anterior terminar antes de gravar por cima.
                limpezaJob?.join()
                withContext(ioDispatcher) {
                    audioRecorder.start(arquivoAudio)
                }

                // Se o usuário soltou o botão antes de o microfone abrir, cancela a gravação.
                if (!manterGravacao) {
                    liberarGravador()
                    apagarAudio()
                    _uiState.value = RecordingUiState.Idle
                    return@launch
                }

                elapsedSeconds = 0
                _uiState.value = RecordingUiState.Recording(elapsedSeconds = 0)
                startTimer()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                liberarGravador()
                _uiState.value = RecordingUiState.Error(RecordingError.StartFailed)
            } finally {
                iniciandoGravacao = false
            }
        }
    }

    /**
     * Solta o botão: para a gravação, libera o microfone e já envia o áudio para a IA.
     * Não existe etapa manual de "interpretar" entre parar e analisar.
     */
    fun stopRecording() {
        manterGravacao = false
        if (_uiState.value !is RecordingUiState.Recording || parandoGravacao) return
        parandoGravacao = true

        stopTimer()

        interpretacaoJob?.cancel()
        interpretacaoJob = viewModelScope.launch {
            try {
                val savedFile = withContext(ioDispatcher) {
                    audioRecorder.stop()
                }
                if (savedFile == null) {
                    _uiState.value = RecordingUiState.Idle
                } else {
                    _uiState.value = RecordingUiState.Interpreting
                    interpretarArquivo()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.value = RecordingUiState.Error(RecordingError.StopFailed)
            } finally {
                parandoGravacao = false
            }
        }
    }

    /**
     * Tenta interpretar de novo o mesmo áudio depois de uma falha.
     * A gravação só é apagada quando a interpretação dá certo.
     */
    fun interpretarGravacao() {
        if (_uiState.value !is RecordingUiState.InterpretationFailed) return

        _uiState.value = RecordingUiState.Interpreting

        interpretacaoJob?.cancel()
        interpretacaoJob = viewModelScope.launch {
            interpretarArquivo()
        }
    }

    private suspend fun interpretarArquivo() {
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

    /** O usuário confirmou o lembrete interpretado: salva no banco. */
    fun confirmarLembrete() {
        val estadoAtual = _uiState.value as? RecordingUiState.Interpreted ?: return
        if (estadoAtual.salvando) return

        val lembrete = estadoAtual.lembrete
        // Marca "salvando" antes de iniciar a coroutine, para ignorar um segundo toque rápido.
        _uiState.value = estadoAtual.copy(salvando = true)

        salvamentoJob = viewModelScope.launch {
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

    /**
     * Reagenda os lembretes futuros ao voltar para o app. Se o usuário acabou de permitir
     * alarmes exatos nas configurações, os lembretes salvos antes passam a ser agendados.
     */
    fun reagendarAlarmesPendentes() {
        if (jobReagendamento?.isActive == true) return
        jobReagendamento = viewModelScope.launch {
            try {
                repositorio.reagendarFuturos()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Reagendar é uma tentativa de fundo; a lista de lembretes continua funcionando.
            }
        }
    }

    /** Chamado pela UI quando o usuário nega a permissão `RECORD_AUDIO`. */
    fun onPermissionDenied() {
        _uiState.value = RecordingUiState.PermissionDenied
    }

    /** Volta para o estado inicial para permitir uma nova gravação. */
    fun reset() {
        manterGravacao = false
        val estavaGravando = _uiState.value is RecordingUiState.Recording
        stopTimer()
        interpretacaoJob?.cancel()
        interpretacaoJob = null
        salvamentoJob?.cancel()
        salvamentoJob = null
        _uiState.value = RecordingUiState.Idle

        // Libera o microfone e apaga o áudio antigo: ele contém a voz do usuário e já não serve.
        limpezaJob?.cancel()
        limpezaJob = viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    if (estavaGravando) audioRecorder.release()
                    arquivoAudio.delete()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Limpeza é best-effort; não pode impedir uma nova gravação.
            }
        }
    }

    /** Garante que o microfone seja liberado se o ViewModel for destruído no meio de uma gravação. */
    override fun onCleared() {
        super.onCleared()
        manterGravacao = false
        stopTimer()
        audioRecorder.release()
    }

    /** Tenta liberar o microfone sem deixar um segundo erro esconder o erro original. */
    private suspend fun liberarGravador() {
        try {
            withContext(ioDispatcher) {
                audioRecorder.release()
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // O erro de início já será mostrado ao usuário.
        }
    }

    /** Apaga o áudio depois de interpretado: ele contém a voz do usuário e não precisa ficar guardado. */
    private suspend fun apagarAudio() {
        withContext(ioDispatcher) {
            try {
                arquivoAudio.delete()
            } catch (_: SecurityException) {
                // Se não for possível apagar, o lembrete interpretado ainda deve ser mostrado.
            }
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
