package br.com.lembrador.data

import android.content.Context
import br.com.lembrador.domain.ConfiguracoesRepository
import br.com.lembrador.domain.TemaApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Guarda as configurações no `SharedPreferences`, um arquivo privado do app no aparelho.
 *
 * O tema e a chave ficam em `StateFlow` na memória para a interface reagir na hora em que
 * o usuário muda uma opção. O `SharedPreferences` mantém os valores depois de fechar o app.
 *
 * A chave da API não vai para o código-fonte nem para o repositório Git: ela é digitada pelo
 * usuário na aba Configurações e fica salva apenas neste aparelho.
 */
class ConfiguracoesRepositoryImpl(context: Context) : ConfiguracoesRepository {

    private val preferencias = context.applicationContext.getSharedPreferences(
        NOME_ARQUIVO,
        Context.MODE_PRIVATE,
    )

    private val _tema = MutableStateFlow(lerTema())
    override val tema: StateFlow<TemaApp?> = _tema.asStateFlow()

    private val _chaveApi = MutableStateFlow(
        preferencias.getString(CHAVE_API_GEMINI, "").orEmpty(),
    )
    override val chaveApi: StateFlow<String> = _chaveApi.asStateFlow()

    override fun chaveApiAtual(): String = _chaveApi.value

    override suspend fun definirTema(tema: TemaApp) {
        preferencias.edit().putString(CHAVE_TEMA, tema.name).apply()
        _tema.value = tema
    }

    override suspend fun salvarChaveApi(chave: String) {
        val chaveLimpa = chave.trim()
        preferencias.edit().putString(CHAVE_API_GEMINI, chaveLimpa).apply()
        _chaveApi.value = chaveLimpa
    }

    private fun lerTema(): TemaApp? {
        val salvo = preferencias.getString(CHAVE_TEMA, null) ?: return null
        return TemaApp.entries.firstOrNull { tema -> tema.name == salvo }
    }

    private companion object {
        const val NOME_ARQUIVO = "lembrador_configuracoes"
        const val CHAVE_TEMA = "tema"
        const val CHAVE_API_GEMINI = "gemini_api_key"
    }
}
