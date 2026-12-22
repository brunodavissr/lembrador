package br.com.lembrador.ai

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Configuração do JSON usado com o Gemini.
 * - `ignoreUnknownKeys`: a API manda muitos campos que não usamos; ignoramos em vez de falhar.
 * - `explicitNulls = false`: campos `null` não são enviados, o que a API aceita melhor.
 */
val jsonGemini: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/**
 * Cria o cliente HTTP. Um `HttpClient` é pesado para criar, então o app guarda uma única instância.
 * `ContentNegotiation` converte os objetos Kotlin em JSON automaticamente nas requisições.
 */
fun criarClienteGemini(): HttpClient {
    return HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(jsonGemini)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = GeminiConfig.TIMEOUT_REQUISICAO_MS
            connectTimeoutMillis = GeminiConfig.TIMEOUT_CONEXAO_MS
        }
    }
}
