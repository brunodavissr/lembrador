package br.com.lembrador.ui.lista

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import br.com.lembrador.domain.DataEHora
import br.com.lembrador.domain.ErroDeLembrete
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.LembreteRepository
import br.com.lembrador.domain.ResultadoSalvamento
import br.com.lembrador.domain.horarioSugerido
import br.com.lembrador.domain.validarNovoLembrete
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado da lista de lembretes. Um `sealed interface` lista todos os estados possíveis,
 * então a tela precisa tratar cada um deles no `when`.
 */
sealed interface ListaLembretesUiState {
    /** Antes da primeira leitura do banco. A tela mostra um indicador de carregamento. */
    data object Carregando : ListaLembretesUiState

    /** Lista pronta. Pode estar vazia; nesse caso a tela mostra uma mensagem. */
    data class Pronta(val lembretes: List<Lembrete>) : ListaLembretesUiState

    /** Falha ao ler o banco. A tela mostra um erro e permite tentar de novo. */
    data object Erro : ListaLembretesUiState
}

/**
 * Dados do formulário "Novo lembrete", com o erro da última tentativa de salvar (se houve).
 * É `null` no ViewModel quando o formulário está fechado.
 */
data class FormularioLembrete(
    val titulo: String = "",
    val data: LocalDate,
    val hora: LocalTime,
    val erro: ErroDeLembrete? = null,
    val salvando: Boolean = false,
)

/**
 * ViewModel da aba Lembretes. Ele guarda o estado da tela, mesmo quando a tela gira
 * ou é recriada, e conversa com o repositório. A tela só lê os `StateFlow` e chama as funções.
 *
 * Ele não recebe `Context`: depende só da interface [LembreteRepository], o que facilita os testes.
 *
 * @param agora relógio injetado. Em produção usa a hora real; nos testes, uma data fixa.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ListaLembretesViewModel(
    private val repositorio: LembreteRepository,
    private val agora: () -> LocalDateTime = { LocalDateTime.now() },
) : ViewModel() {

    /** Muda a cada tentativa de leitura, fazendo o `flatMapLatest` assinar o banco de novo. */
    private val tentativasDeLeitura = MutableStateFlow(0)

    /**
     * `stateIn` transforma o `Flow` do banco em um `StateFlow`, que sempre guarda o último valor.
     * `WhileSubscribed` mantém a conexão com o banco só enquanto a tela estiver observando.
     *
     * `catch` impede que uma falha do banco encerre o Flow e deixe a tela presa em "Carregando":
     * em vez disso, o estado vira [ListaLembretesUiState.Erro].
     */
    val estado: StateFlow<ListaLembretesUiState> = tentativasDeLeitura
        .flatMapLatest {
            repositorio.observar()
                .map<List<Lembrete>, ListaLembretesUiState> { lembretes ->
                    ListaLembretesUiState.Pronta(lembretes)
                }
                .catch { emit(ListaLembretesUiState.Erro) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(TEMPO_LIMITE_MS),
            initialValue = ListaLembretesUiState.Carregando,
        )

    private var jobReagendamento: Job? = null

    private val _formulario = MutableStateFlow<FormularioLembrete?>(null)

    /** `null` quando o formulário está fechado. */
    val formulario: StateFlow<FormularioLembrete?> = _formulario.asStateFlow()

    private val _avisoAlarme = MutableStateFlow<ResultadoSalvamento?>(null)

    /**
     * Preenchido quando o lembrete foi salvo, mas o alarme não foi agendado (sem permissão ou horário passado).
     * `null` quando não há nada a avisar. A tela mostra o aviso e chama [dispensarAvisoAlarme].
     */
    val avisoAlarme: StateFlow<ResultadoSalvamento?> = _avisoAlarme.asStateFlow()

    private val _erroExclusao = MutableStateFlow(false)

    /** `true` quando a última exclusão falhou. A tela mostra uma mensagem e chama [dispensarErroExclusao]. */
    val erroExclusao: StateFlow<Boolean> = _erroExclusao.asStateFlow()

    /** Abre o formulário já com a próxima hora cheia, para que o horário padrão seja válido. */
    fun abrirFormulario() {
        val sugerido: DataEHora = horarioSugerido(agora())
        _formulario.value = FormularioLembrete(data = sugerido.data, hora = sugerido.hora)
    }

    fun fecharFormulario() {
        _formulario.value = null
    }

    fun alterarTitulo(titulo: String) {
        atualizarFormulario { it.copy(titulo = titulo, erro = null) }
    }

    fun alterarData(data: LocalDate) {
        atualizarFormulario { it.copy(data = data, erro = null) }
    }

    fun alterarHora(hora: LocalTime) {
        atualizarFormulario { it.copy(hora = hora, erro = null) }
    }

    /**
     * Valida os campos. Se estiverem certos, salva no banco e fecha o formulário.
     * Se algo der errado, deixa o formulário aberto com a mensagem de erro.
     */
    fun salvar() {
        val atual = _formulario.value ?: return

        val erro = validarNovoLembrete(atual.titulo, atual.data, atual.hora, agora())
        if (erro != null) {
            atualizarFormulario { it.copy(erro = erro) }
            return
        }

        val novo = Lembrete(
            titulo = atual.titulo.trim(),
            data = atual.data,
            hora = atual.hora,
        )

        viewModelScope.launch {
            atualizarFormulario { it.copy(salvando = true, erro = null) }
            val resultado = executarSeguro { repositorio.salvar(novo) }
            if (resultado != null) {
                _formulario.value = null
                if (resultado != ResultadoSalvamento.AlarmeAgendado) {
                    _avisoAlarme.value = resultado
                }
            } else {
                atualizarFormulario { it.copy(salvando = false, erro = ErroDeLembrete.FalhaAoSalvar) }
            }
        }
    }

    fun excluir(id: Long) {
        viewModelScope.launch {
            val excluiu = executarSeguro { repositorio.excluir(id) } != null
            _erroExclusao.value = !excluiu
        }
    }

    fun dispensarErroExclusao() {
        _erroExclusao.value = false
    }

    fun dispensarAvisoAlarme() {
        _avisoAlarme.value = null
    }

    /** Tenta ler o banco de novo depois de um erro de carregamento. */
    fun tentarNovamenteCarregamento() {
        tentativasDeLeitura.update { it + 1 }
    }

    /**
     * Reagenda os lembretes futuros. Chamado quando o app volta para a frente, porque o usuário
     * pode ter acabado de conceder a permissão de alarmes exatos nas configurações do sistema.
     */
    fun reagendarAlarmesPendentes() {
        if (jobReagendamento?.isActive == true) return
        jobReagendamento = viewModelScope.launch {
            executarSeguro { repositorio.reagendarFuturos() }
        }
    }

    /** Altera o formulário só se ele estiver aberto. `update` troca o valor de forma segura entre threads. */
    private fun atualizarFormulario(transformacao: (FormularioLembrete) -> FormularioLembrete) {
        _formulario.update { atual -> atual?.let(transformacao) }
    }

    /**
     * Executa uma operação de banco e devolve o resultado dela. Se der erro, devolve `null`
     * para a tela mostrar uma mensagem em vez de travar o app.
     * `CancellationException` é relançada: ela avisa que a tela foi fechada e não é um erro.
     */
    private suspend fun <T> executarSeguro(operacao: suspend () -> T): T? {
        return try {
            operacao()
        } catch (cancelamento: CancellationException) {
            throw cancelamento
        } catch (erro: Exception) {
            null
        }
    }

    companion object {
        private const val TEMPO_LIMITE_MS = 5_000L

        /**
         * Fábrica que ensina ao Android como criar este ViewModel, que recebe o repositório no construtor.
         * Sem ela, o Android só saberia criar ViewModels sem parâmetros.
         */
        fun factory(repositorio: LembreteRepository) = viewModelFactory {
            initializer { ListaLembretesViewModel(repositorio) }
        }
    }
}
