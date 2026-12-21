package br.com.lembrador

import android.app.Application
import br.com.lembrador.audio.AndroidAudioRecorder
import br.com.lembrador.audio.AudioRecorder
import br.com.lembrador.data.LembreteRepositoryImpl
import br.com.lembrador.data.local.LembradorDatabase
import br.com.lembrador.domain.LembreteRepository

/**
 * Classe [Application]: é criada uma única vez, antes de qualquer tela, e vive enquanto o app estiver
 * em execução. Por isso é o lugar ideal para inicializar coisas "globais".
 *
 * Aqui montamos as dependências compartilhadas (um "container" simples, sem biblioteca de injeção).
 * `by lazy` cria o objeto só na primeira vez que alguém pede: o banco não é aberto à toa
 * quando o app inicia.
 *
 * Nas próximas fases ela também vai criar o canal de notificação usado pelo alarme.
 */
class LembradorApplication : Application() {

    private val banco: LembradorDatabase by lazy {
        LembradorDatabase.criar(this)
    }

    /** Ponto único de acesso aos lembretes para a camada de interface. */
    val repositorioLembretes: LembreteRepository by lazy {
        LembreteRepositoryImpl(banco.lembreteDao())
    }

    /** Gravador de áudio compartilhado (usa o MediaRecorder do Android). */
    val audioRecorder: AudioRecorder by lazy {
        AndroidAudioRecorder(this)
    }
}
