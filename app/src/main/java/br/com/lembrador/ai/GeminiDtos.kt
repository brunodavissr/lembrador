package br.com.lembrador.ai

import kotlinx.serialization.Serializable

/*
 * DTOs (Data Transfer Objects): classes que espelham o JSON da API do Gemini.
 * `@Serializable` pede ao plugin do kotlinx.serialization que gere o código de conversão.
 * Os nomes seguem o JSON da API (camelCase), por isso não precisamos de @SerialName.
 */

/** Corpo enviado ao Gemini: o conteúdo (áudio + prompt) e a configuração da resposta. */
@Serializable
data class GeminiRequest(
    val contents: List<Conteudo>,
    val generationConfig: ConfiguracaoGeracao,
)

/** `responseMimeType = "application/json"` pede ao Gemini uma resposta em JSON. */
@Serializable
data class ConfiguracaoGeracao(
    val responseMimeType: String,
)

/** Um turno de conteúdo, formado por partes (texto e/ou arquivo). */
@Serializable
data class Conteudo(
    val parts: List<Parte>,
)

/** Uma parte do conteúdo: ou texto, ou dados binários em base64. Só uma delas vem preenchida. */
@Serializable
data class Parte(
    val text: String? = null,
    val inlineData: DadosInline? = null,
)

/** Arquivo embutido na requisição: o tipo (MIME) e o conteúdo em base64. */
@Serializable
data class DadosInline(
    val mimeType: String,
    val data: String,
)

/** Resposta do Gemini. Os campos que não usamos são ignorados na leitura. */
@Serializable
data class GeminiResponse(
    val candidates: List<Candidato> = emptyList(),
)

/** Uma possível resposta gerada pelo modelo (normalmente existe só uma). */
@Serializable
data class Candidato(
    val content: Conteudo? = null,
)

/**
 * O modelo 2.5 pode devolver várias partes: uma de pensamento (sem texto útil) e outra com a resposta.
 * Ficamos com o último texto preenchido, que é a resposta de verdade.
 */
fun textoDaResposta(resposta: GeminiResponse): String? {
    return resposta.candidates
        .firstOrNull()
        ?.content
        ?.parts
        ?.mapNotNull { parte -> parte.text?.takeIf { it.isNotBlank() } }
        ?.lastOrNull()
}
