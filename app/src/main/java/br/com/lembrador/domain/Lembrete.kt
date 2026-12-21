package br.com.lembrador.domain

import java.time.LocalDate
import java.time.LocalTime

/**
 * Lembrete como o restante do app enxerga, sem saber de banco nem de tela.
 *
 * `data class` gera `equals`, `hashCode`, `copy` e `toString`. Serve para modelos
 * que só carregam dados.
 *
 * [id] zero significa "ainda não foi salvo". O banco troca esse zero por um número ao inserir.
 */
data class Lembrete(
    val id: Long = 0,
    val titulo: String,
    val data: LocalDate,
    val hora: LocalTime,
)
