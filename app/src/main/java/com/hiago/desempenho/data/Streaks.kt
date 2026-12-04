package com.hiago.desempenho.data

/** Cálculos de sequência. `days` são epoch days em que o hábito foi feito. */
object Streaks {
    /**
     * Sequência atual: dias seguidos feitos terminando hoje.
     * Se hoje ainda não foi feito, conta até ontem (a sequência não "quebra" antes do fim do dia).
     */
    fun current(days: Set<Long>, today: Long): Int {
        var day = if (today in days) today else today - 1
        var count = 0
        while (day in days) {
            count++
            day--
        }
        return count
    }

    /** Maior sequência de dias seguidos já feita. */
    fun best(days: Set<Long>): Int {
        if (days.isEmpty()) return 0
        val sorted = days.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] == sorted[i - 1] + 1) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /** Fração (0..1) dos últimos `window` dias (incluindo hoje) em que o hábito foi feito,
     *  contando só a partir do dia em que foi criado. */
    fun rate(days: Set<Long>, today: Long, createdDay: Long, window: Int = 30): Float {
        val start = maxOf(today - window + 1, minOf(createdDay, today))
        val total = (today - start + 1).toInt()
        if (total <= 0) return 0f
        val done = (start..today).count { it in days }
        return done.toFloat() / total
    }
}
