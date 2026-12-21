package com.hiago.desempenho.data

import java.time.DayOfWeek
import java.time.LocalDate

/** Regras de registro, sequência e metas. Funções puras, testadas em `LogicTest`. */
object Logic {

    /** Segunda-feira (ou [firstDay]) da semana de [day]. */
    fun weekStart(day: Long, firstDay: DayOfWeek = DayOfWeek.MONDAY): Long {
        var d = LocalDate.ofEpochDay(day)
        while (d.dayOfWeek != firstDay) d = d.minusDays(1)
        return d.toEpochDay()
    }

    /** 0 = segunda ... 6 = domingo. */
    fun weekdayIndex(day: Long): Int = LocalDate.ofEpochDay(day).dayOfWeek.value - 1

    /** O item está programado para este dia? (vezes por semana: todo dia, até bater a meta) */
    fun isScheduled(item: Item, day: Long): Boolean = when (item.frequency) {
        Frequency.Daily, Frequency.TimesPerWeek -> true
        Frequency.Weekdays -> item.weekdays and (1 shl weekdayIndex(day)) != 0
    }

    /**
     * O item é para este dia? Igual a [isScheduled], mas o de "X vezes por semana" descansa nos dias
     * depois de bater a meta da semana. Com registro no dia, ele continua contando.
     */
    fun isDue(item: Item, byDay: Map<Long, Entry>, day: Long): Boolean {
        if (byDay[day] != null) return true
        if (!isScheduled(item, day)) return false
        if (item.frequency != Frequency.TimesPerWeek || item.timesPerWeek <= 0) return true
        return (weekStart(day) until day).count { isDone(item, byDay[it]) } < item.timesPerWeek
    }

    /** O item conta como resolvido no dia (sai da lista de pendentes). */
    fun isHandled(item: Item, e: Entry?): Boolean {
        if (e == null) return false
        if (e.skipped) return true
        val v = e.value ?: return false
        return when (item.type) {
            ItemType.YesNo -> v >= 1.0
            ItemType.Counter -> {
                val g = item.goal
                if (g != null && !item.goalWeekly) v >= g else v > 0
            }
            ItemType.Rating, ItemType.Number -> true
        }
    }

    /** Feito de verdade (para sequência e calendário): resolvido e não pulado. */
    fun isDone(item: Item, e: Entry?): Boolean = e != null && !e.skipped && isHandled(item, e)

    /**
     * Sequência atual em dias. Dias pulados de propósito e dias fora da programação
     * não contam nem quebram. Se hoje ainda não foi feito, conta até ontem.
     */
    fun currentStreak(item: Item, byDay: Map<Long, Entry>, today: Long): Int {
        if (item.frequency == Frequency.TimesPerWeek) return weekStreak(item, byDay, today)
        var day = today
        var count = 0
        val start = item.createdDay.coerceAtMost(byDay.keys.minOrNull() ?: item.createdDay)
        while (day >= start) {
            val e = byDay[day]
            when {
                isDone(item, e) -> count++
                e?.skipped == true -> {}
                !isScheduled(item, day) -> {}
                item.frequency == Frequency.TimesPerWeek -> {} // sequência semanal não se mede por dia
                day == today -> {}
                else -> return count
            }
            day--
        }
        return count
    }

    /**
     * Para "X vezes por semana": semanas seguidas em que a meta foi batida.
     * A semana atual só entra se já bateu.
     */
    fun weekStreak(item: Item, byDay: Map<Long, Entry>, today: Long): Int {
        val target = item.timesPerWeek.coerceAtLeast(1)
        var ws = weekStart(today)
        if (timesThisWeek(item, byDay, ws) < target) ws -= 7
        var count = 0
        while (ws + 6 >= item.createdDay && timesThisWeek(item, byDay, ws) >= target) {
            count++
            ws -= 7
        }
        return count
    }

    /** Maior sequência já feita (mesmas regras da atual). */
    fun bestStreak(item: Item, byDay: Map<Long, Entry>, today: Long): Int {
        if (byDay.isEmpty()) return 0
        val start = minOf(item.createdDay, byDay.keys.min())
        var best = 0
        var run = 0
        for (day in start..today) {
            val e = byDay[day]
            when {
                isDone(item, e) -> { run++; if (run > best) best = run }
                e?.skipped == true -> {}
                !isScheduled(item, day) -> {}
                item.frequency == Frequency.TimesPerWeek -> {}
                day == today -> {}
                else -> run = 0
            }
        }
        return best
    }

    /** Fração (0..1) dos dias programados nos últimos [window] dias em que foi feito. Pulados saem da conta. */
    fun rate(item: Item, byDay: Map<Long, Entry>, today: Long, window: Int = 30): Float {
        val start = maxOf(today - window + 1, minOf(item.createdDay, today))
        var total = 0
        var done = 0
        for (d in start..today) {
            val e = byDay[d]
            if (e?.skipped == true || !isScheduled(item, d)) continue
            if (d == today && !isDone(item, e)) continue
            total++
            if (isDone(item, e)) done++
        }
        return if (total == 0) 0f else done.toFloat() / total
    }

    /** Vezes feitas na semana de [day]. */
    fun timesThisWeek(item: Item, byDay: Map<Long, Entry>, day: Long): Int {
        val ws = weekStart(day)
        return (ws..ws + 6).count { isDone(item, byDay[it]) }
    }

    /** Soma dos valores na semana de [day]. */
    fun sumThisWeek(byDay: Map<Long, Entry>, day: Long): Double {
        val ws = weekStart(day)
        return (ws..ws + 6).sumOf { d -> byDay[d]?.takeIf { !it.skipped }?.value ?: 0.0 }
    }

    /** Último valor lançado até [day] (para "Repetir último"). */
    fun lastValue(byDay: Map<Long, Entry>, day: Long): Entry? =
        byDay.values.filter { it.day <= day && !it.skipped && it.value != null }.maxByOrNull { it.day }

    /**
     * Sequência de registro: dias seguidos com pelo menos um registro (qualquer item, pulado também conta).
     * Se hoje ainda está em branco, conta até ontem.
     */
    fun loggingStreak(daysWithEntries: Set<Long>, today: Long): Int {
        var day = if (today in daysWithEntries) today else today - 1
        var count = 0
        while (day in daysWithEntries) {
            count++
            day--
        }
        return count
    }

    /** Valor de um contador depois de [delta] passos, nunca negativo. */
    fun stepped(current: Double?, step: Double, delta: Int): Double =
        ((current ?: 0.0) + step * delta).coerceAtLeast(0.0)
}
