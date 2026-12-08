package com.hiago.desempenho.data

/** Mapa do ano de um item: um quadrado por dia, de 0 (nada) a 4 (meta batida ou mais). */
object Heatmap {
    data class Year(
        /** Primeiro dia da grade (uma segunda-feira). */
        val start: Long,
        /** Nível de cada dia, de [start] até hoje; null = antes de o item existir. */
        val levels: List<Int?>,
        val loggedDays: Int,
        val bestStreak: Int,
    ) {
        val weeks: Int get() = (levels.size + 6) / 7
    }

    /** Nível de um dia. Sim/não: 0 ou 4. Com meta: fração da meta em 4 degraus. Sem meta: quartis dos valores do período. */
    fun level(item: Item, e: Entry?, cuts: List<Double>): Int {
        if (e == null || e.skipped) return 0
        if (item.type == ItemType.YesNo) return if (Logic.isDone(item, e)) 4 else 0
        val v = e.value ?: return 0
        if (v <= 0) return 0
        val g = item.goal?.takeIf { !item.goalWeekly && it > 0 }
        if (g != null) {
            val f = if (item.betterWhen == BetterWhen.Lower) g / v else v / g
            return when {
                f >= 1.0 -> 4
                f >= 0.66 -> 3
                f >= 0.33 -> 2
                else -> 1
            }
        }
        return 1 + cuts.count { v > it }
    }

    fun year(item: Item, byDay: Map<Long, Entry>, today: Long, weeks: Int = 53): Year {
        val start = Logic.weekStart(today) - 7L * (weeks - 1)
        val values = (start..today).mapNotNull { byDay[it]?.takeIf { e -> !e.skipped }?.value }.filter { it > 0 }.sorted()
        val cuts = if (values.isEmpty()) emptyList() else listOf(0.25, 0.5, 0.75).map { values[((values.size - 1) * it).toInt()] }
        val levels = (start..today).map { d ->
            if (d < item.createdDay && byDay[d] == null) null else level(item, byDay[d], cuts)
        }
        return Year(
            start = start,
            levels = levels,
            loggedDays = (start..today).count { byDay[it]?.let { e -> !e.skipped && Logic.isHandled(item, e) } == true },
            bestStreak = Logic.bestStreak(item, byDay, today),
        )
    }
}
