package br.com.lembrador.ai

import br.com.lembrador.domain.InterpretadorDeAudio
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoInterpretacao
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Implementação do [InterpretadorDeAudio] que envia o áudio para o Gemini.
 *
 * Fluxo: lê o arquivo, converte para base64, envia junto com o prompt e lê o JSON de volta.
 * Cada tipo de erro vira um [MotivoFalhaInterpretacao] diferente, para a tela explicar o problema.
 *
 * @param obterChaveApi lê a chave salva nas configurações do aparelho. Vazia significa que o app ainda não foi configurado.
 */
class GeminiInterpretadorDeAudio(
    private val obterChaveApi: () -> String,
    private val httpClient: HttpClient,
    private val json: Json = jsonGemini,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : InterpretadorDeAudio {

    override suspend fun interpretar(audio: File, agora: LocalDateTime): ResultadoInterpretacao {
        val apiKey = obterChaveApi().trim()
        if (apiKey.isBlank()) {
            return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ChaveAusente)
        }

        // Ler o arquivo é trabalho de disco, então fica fora da thread principal.
        // Um erro aqui é local (arquivo apagado ou sem permissão), não falta de internet.
        val audioEmBase64 = try {
            withContext(ioDispatcher) {
                Base64.getEncoder().encodeToString(audio.readBytes())
            }
        } catch (cancelamento: CancellationException) {
            throw cancelamento
        } catch (_: IOException) {
            return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroInesperado)
        } catch (_: SecurityException) {
            return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroInesperado)
        }

        return try {
            val requisicao = montarRequisicao(audioEmBase64, agora)

            val httpResponse = httpClient.post(GeminiConfig.URL) {
                contentType(ContentType.Application.Json)
                header(GeminiConfig.CABECALHO_API_KEY, apiKey)
                setBody(requisicao)
            }

            if (!httpResponse.status.isSuccess()) {
                val status = httpResponse.status
                val motivo = if (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden) {
                    MotivoFalhaInterpretacao.ChaveInvalida
                } else {
                    MotivoFalhaInterpretacao.ErroDoServico
                }
                return ResultadoInterpretacao.Falha(motivo)
            }

            val corpo = httpResponse.bodyAsText()
            val resposta = json.decodeFromString<GeminiResponse>(corpo)
            val texto = textoDaResposta(resposta)
            interpretarResposta(texto, agora, json)
        } catch (cancelamento: CancellationException) {
            throw cancelamento
        } catch (erro: ResponseException) {
            // Respostas 4xx/5xx chegam aqui. 401 e 403 significam que a chave foi recusada.
            val status = erro.response.status
            val motivo = if (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden) {
                MotivoFalhaInterpretacao.ChaveInvalida
            } else {
                MotivoFalhaInterpretacao.ErroDoServico
            }
            ResultadoInterpretacao.Falha(motivo)
        } catch (erro: HttpRequestTimeoutException) {
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.SemConexao)
        } catch (erro: IOException) {
            // Sem internet, conexão recusada ou queda durante o envio.
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.SemConexao)
        } catch (erro: SerializationException) {
            // A resposta chegou, mas não é o JSON que a classe LembreteJson espera.
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida)
        } catch (_: Exception) {
            // Qualquer outro problema inesperado (engine HTTP, resposta estranha) vira erro tratado.
            ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.ErroInesperado)
        }
    }

    private fun montarRequisicao(audioEmBase64: String, agora: LocalDateTime): GeminiRequest {
        return GeminiRequest(
            contents = listOf(
                Conteudo(
                    parts = listOf(
                        Parte(text = construirPrompt(agora)),
                        Parte(inlineData = DadosInline(mimeType = GeminiConfig.MIME_AUDIO, data = audioEmBase64)),
                    ),
                ),
            ),
            generationConfig = ConfiguracaoGeracao(
                responseMimeType = "application/json",
            ),
        )
    }
}
