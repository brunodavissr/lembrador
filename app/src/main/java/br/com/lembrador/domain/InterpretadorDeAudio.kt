package br.com.lembrador.domain

import java.io.File
import java.time.LocalDateTime

/**
 * Contrato de interpretação de áudio: recebe a gravação e devolve um lembrete.
 *
 * O ViewModel depende só desta interface, sem saber que é o Gemini. Assim os testes usam uma
 * versão falsa e trocar de IA não mexe na tela.
 *
 * @param agora data e hora atuais, usadas para converter "amanhã" ou "sexta que vem" em datas exatas.
 */
interface InterpretadorDeAudio {
    suspend fun interpretar(audio: File, agora: LocalDateTime): ResultadoInterpretacao
}

/**
 * Resultado da interpretação. Como é `sealed`, quem usa precisa tratar sucesso e falha.
 */
sealed interface ResultadoInterpretacao {
    data class Sucesso(val lembrete: Lembrete) : ResultadoInterpretacao

    data class Falha(val motivo: MotivoFalhaInterpretacao) : ResultadoInterpretacao
}

/** Motivos tipados de falha. A mensagem para o usuário fica na camada de interface. */
sealed interface MotivoFalhaInterpretacao {
    /** A chave da API não foi configurada no `local.properties`. */
    data object ChaveAusente : MotivoFalhaInterpretacao

    /** A API recusou a chave (401 ou 403). */
    data object ChaveInvalida : MotivoFalhaInterpretacao

    /** Sem internet ou tempo de espera esgotado. */
    data object SemConexao : MotivoFalhaInterpretacao

    /** O serviço respondeu com erro (5xx ou outro 4xx). */
    data object ErroDoServico : MotivoFalhaInterpretacao

    /** A API respondeu, mas sem texto algum. */
    data object RespostaVazia : MotivoFalhaInterpretacao

    /** O texto não é o JSON esperado, faltam campos ou a data/hora são inválidas. */
    data object RespostaInvalida : MotivoFalhaInterpretacao

    /** Qualquer outro problema inesperado. */
    data object ErroInesperado : MotivoFalhaInterpretacao
}
