package br.com.lembrador.domain

import kotlinx.coroutines.flow.Flow

/** Temas disponíveis para a interface do aplicativo. */
enum class TemaApp {
    CLARO,
    ESCURO,
}

/**
 * Contrato das configurações do app (tema e chave da API).
 *
 * A UI não conhece o `SharedPreferences`: ela depende apenas desta interface, assim como os
 * testes usam uma versão falsa em memória.
 *
 * `Flow` é usado para que a tela e o tema reajam na hora em que a configuração muda.
 */
interface ConfiguracoesRepository {
    /** `null` enquanto o usuário ainda não escolheu um tema (nesse caso, seguimos o sistema). */
    val tema: Flow<TemaApp?>

    /** Chave da API salva no aparelho. Vazia quando ainda não foi configurada. */
    val chaveApi: Flow<String>

    /** Leitura síncrona da chave, usada no momento de enviar o áudio ao Gemini. */
    fun chaveApiAtual(): String

    suspend fun definirTema(tema: TemaApp)

    suspend fun salvarChaveApi(chave: String)
}
