package br.com.lembrador

import android.app.Application
import br.com.lembrador.ai.GeminiInterpretadorDeAudio
import br.com.lembrador.ai.criarClienteGemini
import br.com.lembrador.alarm.AlarmManagerAgendador
import br.com.lembrador.alarm.NotificacaoLembrete
import br.com.lembrador.audio.AndroidAudioRecorder
import br.com.lembrador.audio.AudioRecorder
import br.com.lembrador.data.LembreteRepositoryImpl
import br.com.lembrador.data.local.LembradorDatabase
import br.com.lembrador.domain.AgendadorDeAlarme
import br.com.lembrador.domain.InterpretadorDeAudio
import br.com.lembrador.domain.LembreteRepository
import io.ktor.client.HttpClient

/**
 * Classe [Application]: é criada uma única vez, antes de qualquer tela, e vive enquanto o app estiver
 * em execução. Por isso é o lugar ideal para inicializar coisas "globais".
 *
 * Aqui montamos as dependências compartilhadas (um "container" simples, sem biblioteca de injeção).
 * `by lazy` cria cada objeto só na primeira vez que alguém pede, para o app abrir mais rápido.
 */
class LembradorApplication : Application() {

    private val banco: LembradorDatabase by lazy {
        LembradorDatabase.criar(this)
    }

    /** Agendador dos alarmes, feito com o AlarmManager do Android. */
    private val agendadorDeAlarme: AgendadorDeAlarme by lazy {
        AlarmManagerAgendador(this)
    }

    /** Ponto único de acesso aos lembretes para a camada de interface. */
    val repositorioLembretes: LembreteRepository by lazy {
        LembreteRepositoryImpl(banco.lembreteDao(), agendadorDeAlarme)
    }

    /** Gravador de áudio compartilhado (usa o MediaRecorder do Android). */
    val audioRecorder: AudioRecorder by lazy {
        AndroidAudioRecorder(this)
    }

    /** Cliente HTTP compartilhado. Criar um cliente é caro, então guardamos uma única instância. */
    private val clienteGemini: HttpClient by lazy {
        criarClienteGemini()
    }

    /**
     * Interpretador que usa o Gemini. A chave vem do `local.properties` via `BuildConfig`
     * e nunca aparece no código-fonte.
     */
    val interpretadorDeAudio: InterpretadorDeAudio by lazy {
        GeminiInterpretadorDeAudio(
            apiKey = BuildConfig.GEMINI_API_KEY,
            httpClient = clienteGemini,
        )
    }

    /** `onCreate` roda uma vez quando o processo do app começa. O canal de notificação precisa existir antes de qualquer alarme. */
    override fun onCreate() {
        super.onCreate()
        NotificacaoLembrete.criarCanal(this)
    }
}
