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
        player?.let { ativo ->
            try {
                if (ativo.isPlaying) ativo.stop()
            } catch (_: IllegalStateException) {
                // O player pode já ter sido encerrado pelo sistema.
            } finally {
                try {
                    ativo.release()
                } catch (_: RuntimeException) {
                    // Nada mais a liberar.
                }
            }
        }
        player = null
        try {
            context.getSystemService(Vibrator::class.java)?.cancel()
        } catch (_: RuntimeException) {
            // Sem vibrador acessível, o som já foi parado.
        }
    }

    private fun criarPlayer(): MediaPlayer? {
        val novoPlayer = MediaPlayer()
        return try {
            novoPlayer.apply {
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
            novoPlayer
        } catch (_: IOException) {
            // Sem som o alarme ainda aparece na tela. Não deixamos o app travar por causa disso.
            liberarSemErro(novoPlayer)
            null
        } catch (_: RuntimeException) {
            // Ringtone ausente ou player em estado inválido: mesmo tratamento.
            liberarSemErro(novoPlayer)
            null
        }
    }

    private fun liberarSemErro(player: MediaPlayer) {
        try {
            player.release()
        } catch (_: RuntimeException) {
            // Se nem liberar dá certo, não há o que fazer.
        }
    }

    /**
     * Padrão de vibração: 800 ms ligado, 800 ms desligado. O `0` no fim repete o padrão
     * desde o começo, então a vibração não para até o `cancel`.
     */
    private fun iniciarVibracao() {
        val vibrador = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrador.hasVibrator()) return

        try {
            vibrador.vibrate(VibrationEffect.createWaveform(PADRAO_VIBRACAO_MS, 0))
        } catch (_: RuntimeException) {
            // Sem permissão ou sem suporte à vibração, o alarme pode continuar só com som.
        }
    }

    private companion object {
        val PADRAO_VIBRACAO_MS = longArrayOf(0, 800, 800)
    }
}
