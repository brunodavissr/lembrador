package br.com.lembrador.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Implementação de [AudioRecorder] usando o `MediaRecorder` nativo do Android.
 *
 * Grava em AAC bruto (`.aac`, formato ADTS): arquivos pequenos e um formato aceito pela API do Gemini.
 * Sempre libera o `MediaRecorder` em `stop()` e em caso de erro para não prender o microfone.
 */
class AndroidAudioRecorder(
    private val context: Context,
) : AudioRecorder {

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    override fun start(outputFile: File) {
        // Garante que qualquer gravação anterior foi encerrada antes de abrir o microfone de novo.
        release()

        val mediaRecorder = createMediaRecorder()
        try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(AUDIO_BIT_RATE)
                setAudioSamplingRate(AUDIO_SAMPLING_RATE)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFile = outputFile
        } catch (error: Exception) {
            mediaRecorder.release()
            outputFile.delete()
            throw error
        }
    }

    override fun stop(): File? {
        val activeRecorder = recorder ?: return null
        val savedFile = currentFile
        recorder = null
        currentFile = null

        return try {
            activeRecorder.stop()
            savedFile
        } catch (error: RuntimeException) {
            // O MediaRecorder lança RuntimeException se o usuário parar rápido demais (sem dados gravados).
            savedFile?.delete()
            throw error
        } finally {
            activeRecorder.release()
        }
    }

    override fun release() {
        val activeRecorder = recorder
        recorder = null
        currentFile = null

        if (activeRecorder != null) {
            try {
                activeRecorder.stop()
            } catch (_: RuntimeException) {
                // Ignora erro ao parar durante uma limpeza de emergência.
            } finally {
                activeRecorder.release()
            }
        }
    }

    /**
     * A partir do Android 12 (API 31), `MediaRecorder(context)` substituiu o construtor sem parâmetros.
     * Mantemos o fallback porque o app suporta a partir do Android 8.0 (API 26).
     */
    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
    }

    companion object {
        private const val AUDIO_BIT_RATE = 128_000
        private const val AUDIO_SAMPLING_RATE = 44_100
    }
}
