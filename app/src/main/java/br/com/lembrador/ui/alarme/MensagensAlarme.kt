package br.com.lembrador.ui.alarme

import androidx.annotation.StringRes
import br.com.lembrador.R
import br.com.lembrador.domain.ResultadoSalvamento

/**
 * Texto de aviso para as telas quando o lembrete foi salvo, mas o alarme não foi agendado.
 * Devolve `null` quando não há nada a avisar.
 *
 * O `when` é exaustivo: se um novo resultado for criado, o compilador obriga a tratá-lo aqui.
 */
@StringRes
fun mensagemDoAlarme(resultado: ResultadoSalvamento): Int? {
    return when (resultado) {
        ResultadoSalvamento.AlarmeAgendado -> null
        ResultadoSalvamento.SemPermissaoDeAlarme -> R.string.aviso_sem_permissao_alarme
        ResultadoSalvamento.HorarioJaPassou -> R.string.aviso_horario_ja_passou
        ResultadoSalvamento.FalhaAoAgendarAlarme -> R.string.aviso_falha_agendar_alarme
    }
}
