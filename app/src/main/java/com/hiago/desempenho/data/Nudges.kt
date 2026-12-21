package com.hiago.desempenho.data

/** Lembretes diários fora do Corpo: hábitos da manhã, hábitos pendentes e leitura (horário em minutos do dia). */
data class DailyReminders(
    val habits: Boolean = false,
    val habitsAt: Int = 20 * 60,
    val reading: Boolean = false,
    val readingAt: Int = 21 * 60,
    val morning: Boolean = false,
    val morningAt: Int = 7 * 60,
)

/** O que os lembretes diários conferem antes de avisar. Sem Android, para testar. */
object Nudges {
    /** Itens programados para [day] e ainda não resolvidos (os de "x vezes por semana" já cumpridos saem). */
    fun pendingHabits(items: List<Item>, entries: List<Entry>, day: Long): List<Item> {
        val byItem = entries.groupBy { it.itemId }.mapValues { (_, l) -> l.associateBy { it.day } }
        return items.filter { item ->
            val byDay = byItem[item.id].orEmpty()
            !item.archived && item.createdDay <= day && Logic.isScheduled(item, day) && !Logic.isHandled(item, byDay[day]) &&
                !(item.frequency == Frequency.TimesPerWeek && item.timesPerWeek > 0 && Logic.timesThisWeek(item, byDay, day) >= item.timesPerWeek)
        }.sortedBy { it.position }
    }

    /** "Academia", "Academia e Leitura", "Academia, Leitura e mais 2". */
    fun names(items: List<Item>): String = when (items.size) {
        0 -> ""
        1 -> items[0].name
        2 -> "${items[0].name} e ${items[1].name}"
        else -> "${items[0].name}, ${items[1].name} e mais ${items.size - 2}"
    }

    /** Está no silêncio da noite: entre dormir e acordar (minutos do dia; atravessa a meia-noite). */
    fun quiet(minute: Int, sleep: Int, wake: Int): Boolean =
        if (sleep == wake) false else if (sleep < wake) minute in sleep until wake else minute >= sleep || minute < wake

    /** Itens da manhã ainda pendentes (para o lembrete da manhã). */
    fun morningItems(pending: List<Item>): List<Item> = pending.filter { it.dayPeriod == DayPeriod.Morning }

    fun readToday(sessions: List<ReadingSession>, day: Long): Boolean = sessions.any { it.day == day && it.seconds > 0 }
}
