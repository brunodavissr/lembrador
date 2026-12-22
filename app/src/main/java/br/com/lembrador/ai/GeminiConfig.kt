package br.com.lembrador.ai

/**
 * Constantes da integração com o Gemini. Ficam em um lugar só para trocar o modelo ou os tempos
 * sem procurar pelo código.
 *
 * `const val` guarda o valor na compilação: é uma constante de verdade, não uma variável.
 */
object GeminiConfig {
    /** Modelo Flash Lite: rápido, barato e indicado pela API do Google para novas chaves. */
    const val MODELO = "gemini-3.5-flash-lite"

    const val URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODELO:generateContent"

    /** Cabeçalho que leva a chave. Usamos cabeçalho (e não `?key=` na URL) para a chave não aparecer em logs. */
    const val CABECALHO_API_KEY = "x-goog-api-key"

    /** Tipo do áudio gravado (AAC bruto, o formato que o MediaRecorder grava na Fase 2). */
    const val MIME_AUDIO = "audio/aac"

    const val TIMEOUT_REQUISICAO_MS = 60_000L
    const val TIMEOUT_CONEXAO_MS = 15_000L
}
