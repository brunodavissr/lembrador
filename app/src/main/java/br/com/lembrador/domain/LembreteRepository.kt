package br.com.lembrador.domain

import kotlinx.coroutines.flow.Flow

/**
 * O que aconteceu com o alarme depois de salvar um lembrete.
 * O lembrete é salvo em todos os casos; o resultado só diz se o alarme foi agendado.
 */
sealed interface ResultadoSalvamento {
    /** Lembrete salvo e alarme agendado. */
    data object AlarmeAgendado : ResultadoSalvamento

    /** Lembrete salvo, mas o usuário ainda não permitiu alarmes exatos. */
    data object SemPermissaoDeAlarme : ResultadoSalvamento

    /** Lembrete salvo, mas o horário já passou. Não faz sentido agendar um alarme para o passado. */
    data object HorarioJaPassou : ResultadoSalvamento

    /** Lembrete salvo, mas o sistema recusou o agendamento do alarme por um erro inesperado. */
    data object FalhaAoAgendarAlarme : ResultadoSalvamento
}

/**
 * Contrato de acesso aos lembretes.
 *
 * O ViewModel depende desta interface, não do Room. Assim a tela não sabe se os dados
 * vêm do banco, e os testes usam uma implementação falsa em memória.
 *
 * `Flow` é uma sequência de valores que pode emitir de novo quando os dados mudam
 * (a lista inteira, cada vez que alguém salva ou exclui).
 * `suspend fun` é uma função que pode pausar sem travar a tela, usada para uma ação única.
 *
 * O repositório é quem decide quando agendar e cancelar alarmes. A tela só pede "salve" ou "exclua".
 */
interface LembreteRepository {
    fun observar(): Flow<List<Lembrete>>

    suspend fun salvar(lembrete: Lembrete): ResultadoSalvamento

    /** Cancela o alarme e apaga o lembrete. */
    suspend fun excluir(id: Long)

    /**
     * Agenda de novo os lembretes que ainda não aconteceram. Chamado depois que o aparelho reinicia,
     * porque o Android apaga todos os alarmes no desligamento.
     */
    suspend fun reagendarFuturos()
}
