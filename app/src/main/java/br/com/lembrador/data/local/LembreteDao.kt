package br.com.lembrador.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Dao (Data Access Object): as operações SQL desta tabela.
 * A gente escreve a consulta; o KSP gera a classe que executa isso no SQLite.
 *
 * `observarTodos` devolve `Flow` porque a lista muda ao longo do tempo.
 * `inserir` e `excluir` são `suspend` porque cada uma é uma ação única.
 */
@Dao
interface LembreteDao {
    @Query("SELECT * FROM lembretes ORDER BY data ASC, hora ASC")
    fun observarTodos(): Flow<List<LembreteEntity>>

    /** Lê todos os lembretes de uma vez. Usado para reagendar alarmes depois de reiniciar o aparelho. */
    @Query("SELECT * FROM lembretes")
    suspend fun listarTodos(): List<LembreteEntity>

    /** Devolve o id que o banco gerou para a nova linha. O alarme precisa desse id. */
    @Insert
    suspend fun inserir(lembrete: LembreteEntity): Long

    @Query("DELETE FROM lembretes WHERE id = :id")
    suspend fun excluir(id: Long)
}
