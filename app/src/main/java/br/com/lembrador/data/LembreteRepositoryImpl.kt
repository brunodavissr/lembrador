package br.com.lembrador.data

import br.com.lembrador.data.local.LembreteDao
import br.com.lembrador.data.local.toDomain
import br.com.lembrador.data.local.toEntity
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.LembreteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Implementação do repositório que fala com o Room.
 * Traduz entre [Lembrete] (domínio) e a linha da tabela.
 *
 * `withContext(Dispatchers.IO)` troca de thread só para a chamada de banco. `Dispatchers.IO` é um
 * conjunto de threads feito para trabalho de disco e rede, então a thread da tela nunca espera o banco.
 */
class LembreteRepositoryImpl(
    private val dao: LembreteDao,
) : LembreteRepository {

    override fun observar(): Flow<List<Lembrete>> {
        return dao.observarTodos().map { entidades ->
            entidades.map { entidade -> entidade.toDomain() }
        }
    }

    override suspend fun salvar(lembrete: Lembrete) {
        // id 0 faz o Room gerar um id novo. Sem isso, salvar de novo o mesmo objeto atualizaria a linha.
        withContext(Dispatchers.IO) {
            dao.inserir(lembrete.copy(id = 0).toEntity())
        }
    }

    override suspend fun excluir(id: Long) {
        withContext(Dispatchers.IO) {
            dao.excluir(id)
        }
    }
}
