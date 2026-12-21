package br.com.lembrador.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Ponto de entrada do Room. `@Database` lista as tabelas e a versão do esquema.
 *
 * Quando a tabela mudar no futuro, a versão sobe e a gente escreve uma migração.
 * Sem isso o app perderia os lembretes já salvos. Por isso não usamos
 * "apagar o banco se mudar" (`fallbackToDestructiveMigration`).
 *
 * `exportSchema = false` dispensa o arquivo de histórico do esquema. Serve neste
 * projeto de estudo; num app publicado o histórico ajuda a revisar cada migração.
 */
@Database(
    entities = [LembreteEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class LembradorDatabase : RoomDatabase() {
    abstract fun lembreteDao(): LembreteDao

    companion object {
        private const val NOME_ARQUIVO = "lembrador.db"

        fun criar(context: Context): LembradorDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LembradorDatabase::class.java,
                NOME_ARQUIVO,
            ).build()
        }
    }
}
