package br.com.lembrador.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.Vibrator
import java.io.IOException

/**
 * Som e vibração que tocam em loop enquanto a tela do alarme está aberta.
 *
 * Diferente de uma notificação, que toca o som uma vez só, aqui o som repete até o usuário
 * dispensar, como um despertador de verdade. [MediaPlayer] é o player de áudio do Android;
 * `isLooping = true` faz ele recomeçar sozinho.
 *
 * O som usa `USAGE_ALARM`, então toca mesmo com o volume de notificações baixo ou no silencioso.
 */
class ToqueDoAlarme(
    private val context: Context,
) {
    private var player: MediaPlayer? = null

    /** Começa o som e a vibração. Chamar de novo não duplica o toque. */
    fun iniciar() {
        if (player != null) return

        player = criarPlayer()
        iniciarVibracao()
    }

    /** Para o som, libera o player e cancela a vibração. Chamado quando o alarme é dispensado. */
    fun parar() {
        player?.apply {
            if (isPlaying) stop()
            release()
        }
        player = null
        context.getSystemService(Vibrator::class.java)?.cancel()
    }

    private fun criarPlayer(): MediaPlayer? {
        return try {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                isLooping = true
                prepare()
                start()
            }
        } catch (erro: IOException) {
            // Sem som o alarme ainda aparece na tela. Não deixamos o app travar por causa disso.
            null
        } catch (erro: IllegalStateException) {
            null
        }
    }

    /**
     * Padrão de vibração: 800 ms ligado, 800 ms desligado. O `0` no fim repete o padrão
     * desde o começo, então a vibração não para até o `cancel`.
     */
    private fun iniciarVibracao() {
        val vibrador = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrador.hasVibrator()) return

        vibrador.vibrate(VibrationEffect.createWaveform(PADRAO_VIBRACAO_MS, 0))
    }

    private companion object {
        val PADRAO_VIBRACAO_MS = longArrayOf(0, 800, 800)
    }
}
