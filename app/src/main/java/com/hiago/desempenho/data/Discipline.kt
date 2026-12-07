package com.hiago.desempenho.data

import kotlin.math.roundToInt

/**
 * Placar de disciplina da semana (segunda a domingo), de 0 a 100: média ponderada de
 * hábitos cumpridos (40), treinos do Forja (25), revisões feitas (20) e orçamento (15).
 * Parte sem dado (sem academia, sem orçamento) sai da conta e o peso se redistribui.
 */
object Discipline {
    data class Part(val label: String, val value: Double, val weight: Int, val detail: String)
    data class Week(val start: Long, val score: Int?, val parts: List<Part>)

    fun score(parts: List<Part>): Int? {
        val w = parts.sumOf { it.weight }
        return if (w == 0) null else (parts.sumOf { it.value.coerceIn(0.0, 1.0) * it.weight } / w * 100).roundToInt()
    }

    /** Quanto o item cumpriu na semana até [end]: dias resolvidos / dias programados, ou feitos / vezes por semana. */
    fun itemShare(item: Item, byDay: Map<Long, Entry>, start: Long, end: Long): Double? {
        val days = (maxOf(start, item.createdDay)..end).toList()
        if (days.isEmpty()) return null
        return when (item.frequency) {
            Frequency.TimesPerWeek -> {
                val target = item.timesPerWeek.takeIf { it > 0 } ?: return null
                minOf(1.0, days.count { Logic.isDone(item, byDay[it]) }.toDouble() / target)
            }
            else -> {
                val due = days.filter { Logic.isScheduled(item, it) }
                if (due.isEmpty()) null else due.count { Logic.isHandled(item, byDay[it]) }.toDouble() / due.size
            }
        }
    }

    fun week(
        items: List<Item>,
        entries: Map<Long, Map<Long, Entry>>,
        reviews: List<Review>,
        budgetShare: Double?,
        start: Long,
        today: Long,
    ): Week {
        val end = minOf(start + 6, today)
        if (end < start) return Week(start, null, emptyList())
        val real = items.filter { it.id > 0 && !it.archived && it.createdDay <= end }
        val parts = mutableListOf<Part>()
        val shares = real.mapNotNull { itemShare(it, entries[it.id].orEmpty(), start, end) }
        if (shares.isNotEmpty()) {
            val v = shares.average()
            parts += Part("Hábitos cumpridos", v, 40, "${(v * 100).roundToInt()}%")
        }
        Forja.autoLinks(real).gym?.let { id -> real.firstOrNull { it.id == id } }?.let { gym ->
            val byDay = entries[gym.id].orEmpty()
            val done = (start..end).count { Logic.isDone(gym, byDay[it]) }
            val target = if (gym.frequency == Frequency.TimesPerWeek && gym.timesPerWeek > 0) gym.timesPerWeek else 4
            parts += Part("Treinos", minOf(1.0, done.toDouble() / target), 25, "$done de $target")
        }
        val elapsed = (end - start + 1).toInt()
        val made = reviews.count { it.day in start..end }
        parts += Part("Revisões feitas", made.toDouble() / (elapsed * 2), 20, "$made de ${elapsed * 2}")
        budgetShare?.let { parts += Part("Orçamento", it, 15, if (it >= 1.0) "dentro" else "acima do ritmo") }
        return Week(start, score(parts), parts)
    }

    /**
     * Orçamento no ritmo do mês: 1 se o gasto está até o esperado para o dia, caindo até 0
     * quando passa o dobro do esperado. null = sem orçamento.
     */
    fun budgetShare(s: Money.MonthSummary): Double? {
        val b = s.budget ?: return null
        if (b <= 0) return null
        val expected = b * s.pace.coerceAtLeast(0.01)
        return if (s.spent <= expected) 1.0 else (2 - s.spent / expected).coerceIn(0.0, 1.0)
    }
}
