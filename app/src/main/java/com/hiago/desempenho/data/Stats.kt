package com.hiago.desempenho.data

/** Valores de um item por período (Detalhe, Áreas, Insights). Funções puras. */
object Stats {
    /** Valor de um dia: Sim/não feito = 1, não feito = 0 (só em dias programados); pulado = null. */
    fun dayValue(item: Item, e: Entry?): Double? {
        if (e?.skipped == true) return null
        return when (item.type) {
            ItemType.YesNo -> if (Logic.isDone(item, e)) 1.0 else null
            else -> e?.value
        }
    }

    /**
     * Valor do período [from]..[to] (inclusive) conforme a agregação do item.
     * Sim/não: quantidade de dias feitos. Nota: média. Sem nenhum registro: null.
     */
    fun periodValue(item: Item, byDay: Map<Long, Entry>, from: Long, to: Long): Double? {
        val vals = (from..to).mapNotNull { d -> dayValue(item, byDay[d])?.let { d to it } }
        if (vals.isEmpty()) return if (item.type == ItemType.YesNo) 0.0 else null
        return when {
            item.type == ItemType.YesNo -> vals.size.toDouble()
            item.type == ItemType.Rating -> vals.map { it.second }.average()
            item.aggregation == Aggregation.Sum -> vals.sumOf { it.second }
            item.aggregation == Aggregation.Average -> vals.map { it.second }.average()
            else -> vals.maxBy { it.first }.second
        }
    }

    /** A meta do item convertida para um período de [days] dias (null se não houver meta). */
    fun goalFor(item: Item, days: Int): Double? {
        if (item.type == ItemType.YesNo) {
            return when (item.frequency) {
                Frequency.Daily -> days.toDouble()
                Frequency.TimesPerWeek -> item.timesPerWeek * days / 7.0
                Frequency.Weekdays -> Integer.bitCount(item.weekdays) * days / 7.0
            }
        }
        val g = item.goal ?: return null
        val summed = item.type == ItemType.Counter && item.aggregation == Aggregation.Sum
        if (!summed) return g // média/último: a meta é a mesma em qualquer período
        return if (item.goalWeekly) g * days / 7.0 else g * days
    }

    /** Barras semanais (soma) ou pontos diários (média/último). */
    fun weeklyBars(item: Item): Boolean =
        item.type == ItemType.YesNo || (item.type == ItemType.Counter && item.aggregation == Aggregation.Sum)

    /** Série do gráfico: [n] semanas terminando na semana de [today], ou [n] dias terminando hoje. */
    fun series(item: Item, byDay: Map<Long, Entry>, today: Long, n: Int): List<Double?> =
        if (weeklyBars(item)) {
            val ws = Logic.weekStart(today)
            (n - 1 downTo 0).map { k -> periodValue(item, byDay, ws - 7L * k, ws - 7L * k + 6) }
        } else {
            (n - 1 downTo 0).map { k -> dayValue(item, byDay[today - k]) }
        }

    /** Variação do período atual contra o anterior do mesmo tamanho (null se faltar dado). */
    fun change(item: Item, byDay: Map<Long, Entry>, today: Long, days: Int): Double? {
        val cur = periodValue(item, byDay, today - days + 1, today) ?: return null
        val prev = periodValue(item, byDay, today - 2 * days + 1, today - days) ?: return null
        return cur - prev
    }

    /** A variação é boa? true = melhorou, false = piorou, null = tanto faz/igual. */
    fun isBetter(item: Item, delta: Double): Boolean? = when {
        delta == 0.0 -> null
        item.betterWhen == BetterWhen.Neutral -> null
        item.betterWhen == BetterWhen.Higher -> delta > 0
        else -> delta < 0
    }

    /** Melhor semana (segunda a domingo) já registrada: início da semana e valor. */
    fun bestWeek(item: Item, byDay: Map<Long, Entry>, today: Long): Pair<Long, Double>? {
        if (byDay.isEmpty()) return null
        val first = Logic.weekStart(byDay.keys.min())
        val last = Logic.weekStart(today)
        var best: Pair<Long, Double>? = null
        var ws = first
        while (ws <= last) {
            val v = periodValue(item, byDay, ws, ws + 6)
            if (v != null && (item.type == ItemType.YesNo && v > 0 || item.type != ItemType.YesNo)) {
                val better = best == null || if (item.betterWhen == BetterWhen.Lower) v < best.second else v > best.second
                if (better) best = ws to v
            }
            ws += 7
        }
        return best
    }

    /** Dias com registro (não pulado) no total. */
    fun loggedDays(item: Item, byDay: Map<Long, Entry>): Int = byDay.values.count { dayValue(item, it) != null }

    /**
     * Quanto da meta o item cumpriu no período (0..1), como no painel web:
     * maior é melhor → valor/meta; menor é melhor → meta/valor. Sem meta ou "último valor": null.
     */
    fun goalRatio(item: Item, byDay: Map<Long, Entry>, from: Long, to: Long): Double? {
        val days = (to - from + 1).toInt()
        val goal = goalFor(item, days)?.takeIf { it > 0 } ?: return null
        if (item.type != ItemType.YesNo && item.aggregation == Aggregation.Last && item.type != ItemType.Rating) return null
        val v = periodValue(item, byDay, from, to)
        if (v == null && (item.type == ItemType.Rating || item.aggregation == Aggregation.Average)) return null
        val value = v ?: 0.0
        return if (item.betterWhen == BetterWhen.Lower) minOf(1.0, goal / maxOf(value, 1e-9)) else minOf(1.0, value / goal)
    }

    /**
     * Pontuação de 0 a 100 de um conjunto de itens no período: média de [goalRatio].
     * null se nenhum item tiver meta ou se não houver registro nenhum no período.
     */
    fun score(items: List<Item>, entries: Map<Long, Map<Long, Entry>>, daysWithEntries: Set<Long>, from: Long, to: Long): Int? {
        if (daysWithEntries.none { it in from..to }) return null
        val ratios = items.mapNotNull { goalRatio(it, entries[it.id].orEmpty(), from, to) }
        if (ratios.isEmpty()) return null
        return Math.round(ratios.average() * 100).toInt()
    }
}
