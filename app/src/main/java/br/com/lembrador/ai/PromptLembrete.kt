package br.com.lembrador.ai

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val LOCALE_BRASIL: Locale = Locale.forLanguageTag("pt-BR")

/**
 * Monta a instrução enviada ao Gemini junto com o áudio.
 *
 * A data de hoje vai dentro do prompt. Sem ela, o modelo não sabe o que é "amanhã" ou
 * "sexta que vem" e pode chutar uma data errada.
 */
fun construirPrompt(agora: LocalDateTime): String {
    val hoje = agora.toLocalDate()
    val diaDaSemana = hoje.dayOfWeek.getDisplayName(TextStyle.FULL, LOCALE_BRASIL)
    val horaAtual = agora.format(FORMATO_HORA)

    return """
        Você extrai lembretes de um áudio em português do Brasil.
        Hoje é $diaDaSemana, ${hoje}, e agora são $horaAtual (datas no formato AAAA-MM-DD).

        Responda APENAS com um JSON no formato:
        {"titulo": "...", "data": "AAAA-MM-DD", "hora": "HH:mm"}

        Regras:
        - "titulo" é curto e descreve só a ação, por exemplo "Pagar conta de luz". Não inclua data, hora nem expressões como "amanhã" ou "às 10h".
        - Converta expressões relativas ("amanhã", "sexta que vem", "daqui a 2 dias") usando a data de hoje.
        - Use a hora no formato de 24 horas.
        - Se o áudio não disser a hora, use "09:00".
        - Se o áudio não tiver um lembrete compreensível, use "titulo" vazio.
    """.trimIndent()
}
