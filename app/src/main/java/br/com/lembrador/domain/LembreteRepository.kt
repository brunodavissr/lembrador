package br.com.lembrador.domain

import kotlinx.coroutines.flow.Flow

/**
 * Contrato de acesso aos lembretes.
 *
 * O ViewModel depende desta interface, não do Room. Assim a tela não sabe se os dados
 * vêm do banco, e os testes usam uma implementação falsa em memória.
 *
 * `Flow` é uma sequência de valores que pode emitir de novo quando os dados mudam
 * (a lista inteira, cada vez que alguém salva ou exclui).
 * `suspend fun` é uma função que pode pausar sem travar a tela, usada para uma ação única.
 */
interface LembreteRepository {
    fun observar(): Flow<List<Lembrete>>

    suspend fun salvar(lembrete: Lembrete)

    suspend fun excluir(id: Long)
}
