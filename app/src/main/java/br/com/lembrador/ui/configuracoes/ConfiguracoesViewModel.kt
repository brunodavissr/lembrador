package br.com.lembrador.ui.configuracoes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.lembrador.domain.ConfiguracoesRepository
import br.com.lembrador.domain.TemaApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado da aba Configurações.
 *
 * [tema] é `null` enquanto o usuário não escolheu; nesse caso a tela mostra a opção que
 * corresponde ao tema do aparelho. [chaveApi] é o que está sendo digitado e [chaveApiSalva]
 * é o que já está guardado, para saber se há alteração pendente.
 */
data class ConfiguracoesUiState(
    val tema: TemaApp? = null,
    val chaveApi: String = "",
    val chaveApiSalva: String = "",
    val salvandoChave: Boolean = false,
    val chaveFoiSalva: Boolean = false,
    val erroAoSalvarChave: Boolean = false,
)

/**
 * ViewModel da aba Configurações. Conversa com o [ConfiguracoesRepository] e expõe um
 * `StateFlow` para a tela apenas observar e enviar eventos.
 */
class ConfiguracoesViewModel(
    private val repositorio: ConfiguracoesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfiguracoesUiState())
    val uiState: StateFlow<ConfiguracoesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val temaSalvo = repositorio.tema.first()
            val chaveSalva = repositorio.chaveApi.first()
            _uiState.update { estado ->
                estado.copy(
                    tema = temaSalvo,
                    chaveApi = chaveSalva,
                    chaveApiSalva = chaveSalva,
                )
            }
        }
    }

    fun selecionarTema(tema: TemaApp) {
        if (_uiState.value.tema == tema) return
        _uiState.update { estado -> estado.copy(tema = tema) }
        viewModelScope.launch {
            try {
                repositorio.definirTema(tema)
            } catch (cancelamento: CancellationException) {
                throw cancelamento
            } catch (_: Exception) {
                // Sem o SharedPreferences, o tema volta ao anterior na próxima abertura do app.
            }
        }
    }

    fun alterarChaveApi(valor: String) {
        _uiState.update { estado ->
            estado.copy(
                chaveApi = valor,
                chaveFoiSalva = false,
                erroAoSalvarChave = false,
            )
        }
    }

    fun salvarChaveApi() {
        val estadoAtual = _uiState.value
        if (estadoAtual.salvandoChave) return

        val chaveLimpa = estadoAtual.chaveApi.trim()
        _uiState.update { estado ->
            estado.copy(
                chaveApi = chaveLimpa,
                salvandoChave = true,
                chaveFoiSalva = false,
                erroAoSalvarChave = false,
            )
        }

        viewModelScope.launch {
            try {
                repositorio.salvarChaveApi(chaveLimpa)
                _uiState.update { estado ->
                    estado.copy(
                        chaveApiSalva = chaveLimpa,
                        salvandoChave = false,
                        chaveFoiSalva = true,
                    )
                }
            } catch (cancelamento: CancellationException) {
                throw cancelamento
            } catch (_: Exception) {
                _uiState.update { estado ->
                    estado.copy(
                        salvandoChave = false,
                        erroAoSalvarChave = true,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repositorio: ConfiguracoesRepository) = viewModelFactory {
            initializer { ConfiguracoesViewModel(repositorio) }
        }
    }
}
