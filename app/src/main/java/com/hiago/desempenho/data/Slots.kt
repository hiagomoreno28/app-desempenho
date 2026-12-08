package com.hiago.desempenho.data

/**
 * Horários e metas parciais de um item.
 *
 * Horários: blocos em minutos do dia, "840-900,1200-1230" (14:00 às 15:00 e 20:00 às 20:30).
 * Metas parciais: até que hora qual fração da meta do dia, "900=0.5;1260=1"
 * (metade até 15:00, tudo até 21:00).
 */
object Slots {
    data class Slot(val start: Int, val end: Int)
    data class Milestone(val minute: Int, val fraction: Double)

    fun parse(text: String): List<Slot> = text.split(',').mapNotNull { part ->
        val bits = part.trim().split('-')
        if (bits.size != 2) return@mapNotNull null
        val s = bits[0].trim().toIntOrNull() ?: return@mapNotNull null
        val e = bits[1].trim().toIntOrNull() ?: return@mapNotNull null
        if (s !in 0 until 24 * 60 || e !in 1..24 * 60 || e <= s) null else Slot(s, e)
    }.distinct().sortedBy { it.start }

    fun format(slots: List<Slot>): String = slots.joinToString(",") { "${it.start}-${it.end}" }

    fun parseMilestones(text: String): List<Milestone> = text.split(';').mapNotNull { part ->
        val bits = part.trim().split('=')
        if (bits.size != 2) return@mapNotNull null
        val m = bits[0].trim().toIntOrNull() ?: return@mapNotNull null
        val f = bits[1].trim().toDoubleOrNull() ?: return@mapNotNull null
        if (m !in 0 until 24 * 60 || f <= 0.0 || f > 1.0) null else Milestone(m, f)
    }.distinctBy { it.minute }.sortedBy { it.minute }

    fun formatMilestones(list: List<Milestone>): String =
        list.joinToString(";") { "${it.minute}=${trim(it.fraction)}" }

    private fun trim(d: Double): String =
        if (d == Math.floor(d)) d.toLong().toString() else "%.2f".format(java.util.Locale.US, d).trimEnd('0')

    fun hhmm(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

    /** "14:00–15:00 · 20:00–20:30". */
    fun label(slots: List<Slot>): String = slots.joinToString(" · ") { "${hhmm(it.start)}–${hhmm(it.end)}" }

    /** O bloco em que estamos agora, se houver. */
    fun current(slots: List<Slot>, minute: Int): Slot? = slots.firstOrNull { minute >= it.start && minute < it.end }

    /** O próximo começo de bloco depois de [minute] (no mesmo dia). */
    fun nextStart(slots: List<Slot>, minute: Int): Int? = slots.map { it.start }.filter { it > minute }.minOrNull()

    /** Quanto já deveria estar feito agora: a última meta parcial cujo horário passou. */
    fun expected(list: List<Milestone>, goal: Double, minute: Int): Double? =
        list.lastOrNull { it.minute <= minute }?.let { goal * it.fraction }

    /** A próxima meta parcial (horário e quanto) depois de [minute]. */
    fun nextMilestone(list: List<Milestone>, goal: Double, minute: Int): Pair<Int, Double>? =
        list.firstOrNull { it.minute > minute }?.let { it.minute to goal * it.fraction }

    /** Atrasado na meta parcial: o valor está abaixo do esperado agora. */
    fun behind(list: List<Milestone>, goal: Double?, value: Double, minute: Int): Boolean {
        if (goal == null || goal <= 0) return false
        val exp = expected(list, goal, minute) ?: return false
        return value + 1e-9 < exp
    }

    /**
     * Próximo alarme dos itens com lembrete de horário: (0 = hoje, 1 = amanhã) e o minuto.
     * null = nenhum item pede lembrete.
     */
    fun nextAlarm(items: List<Item>, minute: Int): Pair<Int, Int>? {
        val starts = items.filter { it.slotReminder && !it.archived }.flatMap { parse(it.slots) }.map { it.start }
        if (starts.isEmpty()) return null
        return starts.filter { it > minute }.minOrNull()?.let { 0 to it } ?: (1 to starts.min())
    }

    /** Itens cujo bloco começa agora (com folga, porque o Android pode atrasar o alarme). */
    fun startingNow(items: List<Item>, minute: Int, slack: Int = 15): List<Item> =
        items.filter { it.slotReminder && parse(it.slots).any { s -> minute >= s.start && minute - s.start <= slack } }
}
