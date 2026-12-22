package br.com.lembrador.ai

import br.com.lembrador.domain.Lembrete
import br.com.lembrador.domain.MotivoFalhaInterpretacao
import br.com.lembrador.domain.ResultadoInterpretacao
import br.com.lembrador.domain.validarNovoLembrete
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Formato do JSON que pedimos ao Gemini. Tudo chega como texto e só depois é convertido
 * para data e hora, para que um valor errado vire erro tratado em vez de exceção.
 */
@Serializable
data class LembreteJson(
    val titulo: String = "",
    val data: String = "",
    val hora: String = "",
)

/**
 * Converte o texto devolvido pelo Gemini em um [ResultadoInterpretacao].
 *
 * É uma função pura: não faz rede nem usa Android. Por isso os testes são rápidos e simples.
 * Qualquer problema vira um motivo tipado, e o app nunca trava por causa de uma resposta ruim.
 */
fun interpretarResposta(
    texto: String?,
    agora: LocalDateTime,
    json: Json,
): ResultadoInterpretacao {
    if (texto.isNullOrBlank()) {
        return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaVazia)
    }

    val dto = try {
        json.decodeFromString<LembreteJson>(texto)
    } catch (erro: SerializationException) {
        return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida)
    }

    val titulo = dto.titulo.trim()
    val data = converterOuNull { LocalDate.parse(dto.data) }
    val hora = converterOuNull { LocalTime.parse(dto.hora) }
    if (data == null || hora == null) {
        return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida)
    }

    // Reaproveita a mesma validação da digitação manual: título vazio ou horário no passado são recusados.
    if (validarNovoLembrete(titulo, data, hora, agora) != null) {
        return ResultadoInterpretacao.Falha(MotivoFalhaInterpretacao.RespostaInvalida)
    }

    return ResultadoInterpretacao.Sucesso(Lembrete(titulo = titulo, data = data, hora = hora))
}

/** Executa a conversão e devolve `null` se o texto não estiver no formato esperado. */
private inline fun <T> converterOuNull(conversao: () -> T): T? {
    return try {
        conversao()
    } catch (erro: DateTimeParseException) {
        null
    }
}
