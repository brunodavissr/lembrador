package br.com.lembrador.ai

import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoInterpretacao
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Testa a integração com o Gemini sem rede: o `MockEngine` devolve respostas prontas.
 * Assim conferimos cada caminho (sucesso, chave recusada, erro do servidor...) de forma repetível.
 */
class GeminiInterpretadorDeAudioTest {

    private val agora = LocalDateTime.of(2026, 12, 21, 10, 0)
    private lateinit var audio: File

    @Before
    fun preparar() {
        audio = File.createTempFile("audio-teste", ".aac").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
    }

    @After
    fun limpar() {
        audio.delete()
    }

    /** Cria um cliente cujo servidor falso responde sempre com [status] e [corpo]. */
    private fun criarInterpretador(
        corpo: String,
        status: HttpStatusCode = HttpStatusCode.OK,
        apiKey: String = "chave-de-teste",
        aoReceber: (String?) -> Unit = {},
    ): GeminiInterpretadorDeAudio {
        val servidorFalso = MockEngine { requisicao ->
            aoReceber(requisicao.headers[GeminiConfig.CABECALHO_API_KEY])
            respond(
                content = corpo,
                status = status,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val cliente = HttpClient(servidorFalso) {
            install(ContentNegotiation) { json(jsonGemini) }
        }
        return GeminiInterpretadorDeAudio(
            obterChaveApi = { apiKey },
            httpClient = cliente,
            json = jsonGemini,
        )
    }

    /** Monta a resposta exatamente como o Gemini a devolve, com o JSON do lembrete dentro do texto. */
    private fun respostaComTexto(texto: String?): String {
        val partes = listOf(Parte(text = texto))
        val resposta = GeminiResponse(candidates = listOf(Candidato(content = Conteudo(parts = partes))))
        return jsonGemini.encodeToString(GeminiResponse.serializer(), resposta)
    }

    @Test
    fun `resposta valida vira lembrete`() = runTest {
        val corpo = respostaComTexto("""{"titulo": "Pagar conta de luz", "data": "2026-12-22", "hora": "10:00"}""")

        val resultado = criarInterpretador(corpo).interpretar(audio, agora)

        assertEquals(
            ResultadoInterpretacao.Sucesso(
                Lembrete(
                    titulo = "Pagar conta de luz",
                    data = LocalDate.of(2026, 12, 22),
                    hora = LocalTime.of(10, 0),
                ),
            ),
            resultado,
        )
    }

    @Test
    fun `usa o ultimo texto quando a primeira parte vem vazia`() = runTest {
        val jsonLembrete = """{"titulo": "Pagar conta de luz", "data": "2026-12-22", "hora": "10:00"}"""
        val partes = listOf(Parte(text = null), Parte(text = jsonLembrete))
        val corpo = jsonGemini.encodeToString(
            GeminiResponse.serializer(),
            GeminiResponse(candidates = listOf(Candidato(content = Conteudo(parts = partes)))),
        )

        val resultado = criarInterpretador(corpo).interpretar(audio, agora)

        assertEquals(
            ResultadoInterpretacao.Sucesso(
                Lembrete(
                    titulo = "Pagar conta de luz",
                    data = LocalDate.of(2026, 12, 22),
                    hora = LocalTime.of(10, 0),
                ),
            ),
            resultado,
        )
    }

    @Test
    fun `envia a chave no cabecalho e nao na URL`() = runTest {
        var cabecalhoRecebido: String? = null
        val corpo = respostaComTexto("""{"titulo": "Teste", "data": "2026-12-22", "hora": "10:00"}""")

        criarInterpretador(corpo, apiKey = "minha-chave") { cabecalhoRecebido = it }
            .interpretar(audio, agora)

        assertEquals("minha-chave", cabecalhoRecebido)
    }

    @Test
    fun `chave vazia nao chama a API e devolve ChaveAusente`() = runTest {
        var chamadas = 0
        val interpretador = criarInterpretador(corpo = "", apiKey = "") { chamadas++ }

        val resultado = interpretador.interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ChaveAusente), resultado)
        assertEquals(0, chamadas)
    }

    @Test
    fun `status 403 vira ChaveInvalida`() = runTest {
        val resultado = criarInterpretador(corpo = "{}", status = HttpStatusCode.Forbidden)
            .interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ChaveInvalida), resultado)
    }

    @Test
    fun `status 401 vira ChaveInvalida`() = runTest {
        val resultado = criarInterpretador(corpo = "{}", status = HttpStatusCode.Unauthorized)
            .interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ChaveInvalida), resultado)
    }

    @Test
    fun `status 500 vira ErroDoServico`() = runTest {
        val resultado = criarInterpretador(corpo = "{}", status = HttpStatusCode.InternalServerError)
            .interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroDoServico), resultado)
    }

    @Test
    fun `resposta sem candidatos vira RespostaVazia`() = runTest {
        val corpo = jsonGemini.encodeToString(GeminiResponse.serializer(), GeminiResponse())

        val resultado = criarInterpretador(corpo).interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaVazia), resultado)
    }

    @Test
    fun `texto da IA que nao e o JSON esperado vira RespostaInvalida`() = runTest {
        val corpo = respostaComTexto("Desculpe, não entendi o áudio.")

        val resultado = criarInterpretador(corpo).interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida), resultado)
    }

    @Test
    fun `arquivo de audio ausente vira ErroInesperado`() = runTest {
        val ausente = File(audio.parentFile, "nao-existe-${System.nanoTime()}.aac")

        val resultado = criarInterpretador("").interpretar(ausente, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroInesperado), resultado)
    }

    @Test
    fun `excecao inesperada no cliente vira ErroInesperado`() = runTest {
        val servidorFalso = MockEngine {
            throw IllegalStateException("falha simulada")
        }
        val cliente = HttpClient(servidorFalso) {
            install(ContentNegotiation) { json(jsonGemini) }
        }
        val interpretador = GeminiInterpretadorDeAudio(
            obterChaveApi = { "chave-de-teste" },
            httpClient = cliente,
            json = jsonGemini,
        )

        val resultado = interpretador.interpretar(audio, agora)

        assertEquals(ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroInesperado), resultado)
    }
}
