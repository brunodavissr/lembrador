package br.com.lembrador.domain

/**
 * Contrato para agendar o alarme de um lembrete.
 *
 * O domínio só conhece esta interface. A implementação que usa o AlarmManager fica na
 * pasta `alarm/`, e os testes do repositório usam uma versão falsa.
 *
 * Por que uma interface? O repositório precisa agendar alarmes, mas não deve depender
 * do Android. Com a interface, a regra "salvou, então agenda" fica testável na JVM.
 */
interface AgendadorDeAlarme {
    /** `false` quando o usuário ainda não permitiu alarmes exatos (exigido no Android 12+). */
    fun podeAgendarAlarmesExatos(): Boolean

    /** Agenda o alarme. O lembrete precisa já estar salvo, porque o alarme usa o id dele. */
    fun agendar(lembrete: Lembrete)

    /** Cancela o alarme do lembrete. Se ele não tiver alarme, não faz nada. */
    fun cancelar(id: Long)
}
