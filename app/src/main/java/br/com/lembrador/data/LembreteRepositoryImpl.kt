package br.com.lembrador.data

import br.com.lembrador.data.local.LembreteDao
import br.com.lembrador.data.local.toDomain
import br.com.lembrador.data.local.toEntity
import br.com.lembrador.domain.AgendadorDeAlarme
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.LembreteRepository
import br.com.lembrador.domain.ResultadoSalvamento
import br.com.lembrador.domain.estaNoFuturo
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Implementação do repositório que fala com o Room e com o AlarmManager.
 * Traduz entre [Lembrete] (domínio) e a linha da tabela.
 *
 * É a única fonte de verdade dos lembretes: quem salva ou exclui um lembrete também
 * cuida do alarme correspondente. A tela não precisa saber disso.
 *
 * `withContext(Dispatchers.IO)` troca de thread só para a chamada de banco. `Dispatchers.IO` é um
 * conjunto de threads feito para trabalho de disco e rede, então a thread da tela nunca espera o banco.
 *
 * @param agora relógio injetado. Nos testes, uma data fixa.
 */
class LembreteRepositoryImpl(
    private val dao: LembreteDao,
    private val agendador: AgendadorDeAlarme,
    private val agora: () -> LocalDateTime = { LocalDateTime.now() },
) : LembreteRepository {

    override fun observar(): Flow<List<Lembrete>> {
        return dao.observarTodos().map { entidades ->
            entidades.map { entidade -> entidade.toDomain() }
        }
    }

    override suspend fun salvar(lembrete: Lembrete): ResultadoSalvamento {
        // id 0 faz o Room gerar um id novo. Sem isso, salvar de novo o mesmo objeto atualizaria a linha.
        val idGerado = withContext(Dispatchers.IO) {
            dao.inserir(lembrete.copy(id = 0).toEntity())
        }
        return agendarSePossivel(lembrete.copy(id = idGerado))
    }

    override suspend fun excluir(id: Long) {
        // Cancela o alarme antes de apagar a linha, para não sobrar um alarme de um lembrete que não existe.
        agendador.cancelar(id)
        withContext(Dispatchers.IO) {
            dao.excluir(id)
        }
    }

    override suspend fun reagendarFuturos() {
        if (!agendador.podeAgendarAlarmesExatos()) return

        val lembretes = withContext(Dispatchers.IO) {
            dao.listarTodos().map { entidade -> entidade.toDomain() }
        }
        lembretes
            .filter { lembrete -> lembrete.estaNoFuturo(agora()) }
            .forEach { lembrete -> agendador.agendar(lembrete) }
    }

    /** Agenda o alarme só quando o horário é futuro e a permissão existe. Senão, explica o motivo. */
    private fun agendarSePossivel(lembrete: Lembrete): ResultadoSalvamento {
        return when {
            !lembrete.estaNoFuturo(agora()) -> ResultadoSalvamento.HorarioJaPassou
            !agendador.podeAgendarAlarmesExatos() -> ResultadoSalvamento.SemPermissaoDeAlarme
            else -> {
                agendador.agendar(lembrete)
                ResultadoSalvamento.AlarmeAgendado
            }
        }
    }
}
