package br.com.lembrador.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Linha da tabela `lembretes`. É o formato do banco, separado do [br.com.lembrador.domain.Lembrete]
 * para a regra de negócio não ficar presa ao Room.
 *
 * `data` e `hora` são texto ISO (`2026-12-09` e `10:00`). Nesse formato, ordem alfabética
 * e ordem cronológica são a mesma, e o `ORDER BY` do SQL funciona sem converter data.
 *
 * `@Entity` marca a classe como tabela. `@PrimaryKey(autoGenerate = true)` pede ao SQLite
 * um id novo a cada inserção quando o id vem zero.
 */
@Entity(tableName = "lembretes")
data class LembreteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val titulo: String,
    val data: String,
    val hora: String,
)
