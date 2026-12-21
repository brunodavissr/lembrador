package br.com.lembrador.audio

import java.io.File

/**
 * Contrato de gravação de áudio.
 *
 * Usar uma interface aqui desacopla o ViewModel do `MediaRecorder` do Android:
 * em produção usamos o microfone real; nos testes unitários usamos uma implementação falsa.
 */
interface AudioRecorder {
    /** Inicia a gravação salvando no [outputFile]. */
    fun start(outputFile: File)

    /**
     * Para a gravação, libera o microfone e devolve o arquivo gravado
     * (ou `null` se não havia gravação ativa).
     */
    fun stop(): File?

    /** Libera os recursos imediatamente (ex.: quando o usuário sai da tela no meio da gravação). */
    fun release()
}
