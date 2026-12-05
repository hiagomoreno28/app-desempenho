package com.hiago.desempenho.data

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Padrões entre itens, com a mesma lógica do painel web:
 * tira a média de cada dia da semana (efeito da rotina), correlaciona (Pearson) no mesmo dia
 * e com 1 dia de atraso, e só mostra com 10 ou mais dias e |r| ≥ 0,25.
 */
object Insights {
    const val MIN_DAYS = 10
    const val MIN_R = 0.25

    data class Finding(
        val x: Item,
        val y: Item,
        /** true = x na véspera, y no dia seguinte. */
        val lag: Boolean,
        val r: Double,
        /** Dias com os dois registrados. */
        val n: Int,
        /** Limite (mediana de x) que separa os dias "altos" dos "baixos". */
        val threshold: Double,
        /** Média de y nos dias com x ≥ limite. */
        val meanHigh: Double,
        /** Média de y nos dias com x < limite. */
        val meanLow: Double,
        /** Fração dos dias com x abaixo do limite. */
        val lowShare: Double,
        /** Fração dos dias com y diferente de zero. */
        val nonZero: Double,
        val points: List<Pair<Double, Double>>,
    ) {
        val lowDays: Int get() = Math.round(lowShare * n).toInt()
    }

    data class Data(val entries: Map<Long, Map<Long, Entry>>, val daysWithEntries: Set<Long>)

    /** Itens que entram nos padrões: tudo menos "último valor" (peso, patrimônio). */
    fun candidates(items: List<Item>): List<Item> = items.filter { !it.archived && isComparable(it) }

    fun isComparable(item: Item): Boolean = when (item.type) {
        ItemType.YesNo, ItemType.Rating -> true
        else -> item.aggregation != Aggregation.Last
    }

    private fun isSum(item: Item) =
        item.type == ItemType.YesNo || (item.type == ItemType.Counter && item.aggregation == Aggregation.Sum)

    /** Valor do dia; num dia com algum registro, um item de soma sem valor conta 0. */
    fun daily(item: Item, data: Data, day: Long): Double? {
        if (day !in data.daysWithEntries) return null
        val e = data.entries[item.id]?.get(day)
        if (e?.skipped == true) return null
        val v = Stats.dayValue(item, e)
        return v ?: if (isSum(item)) 0.0 else null
    }

    private fun dow(day: Long) = LocalDate.ofEpochDay(day).dayOfWeek.value % 7

    /** Média por dia da semana em [from-1, to]. */
    private fun weekdayMeans(item: Item, data: Data, from: Long, to: Long): DoubleArray {
        val s = DoubleArray(7)
        val c = IntArray(7)
        for (d in from - 1..to) {
            val v = daily(item, data, d) ?: continue
            s[dow(d)] += v
            c[dow(d)]++
        }
        return DoubleArray(7) { if (c[it] > 0) s[it] / c[it] else 0.0 }
    }

    private fun pearson(p: List<Pair<Double, Double>>): Double {
        val mx = p.map { it.first }.average()
        val my = p.map { it.second }.average()
        var a = 0.0
        var b = 0.0
        var c = 0.0
        for ((x, y) in p) {
            a += (x - mx) * (y - my)
            b += (x - mx) * (x - mx)
            c += (y - my) * (y - my)
        }
        return a / sqrt(b * c)
    }

    /** Compara x (no dia ou na véspera) com y. null se não houver dado suficiente. */
    fun split(x: Item, y: Item, lag: Boolean, data: Data, from: Long, to: Long): Finding? {
        val wx = weekdayMeans(x, data, from, to)
        val wy = weekdayMeans(y, data, from, to)
        data class P(val x: Double, val y: Double, val dx: Double, val dy: Double)
        val pts = mutableListOf<P>()
        for (d in from..to) {
            if (d !in data.daysWithEntries) continue
            val dxDay = if (lag) d - 1 else d
            val xv = daily(x, data, dxDay) ?: continue
            val yv = daily(y, data, d) ?: continue
            pts += P(xv, yv, xv - wx[dow(dxDay)], yv - wy[dow(d)])
        }
        if (pts.size < MIN_DAYS) return null
        val nz = pts.count { it.y != 0.0 }.toDouble() / pts.size
        if (nz < 0.3) return null
        val xs = pts.map { it.x }.sorted()
        var thr: Double? = xs[xs.size / 2]
        if (thr!! <= xs[0]) thr = xs.firstOrNull { it > xs[0] }
        val t = thr ?: return null
        val hi = pts.filter { it.x >= t }
        val lo = pts.filter { it.x < t }
        if (hi.size < 4 || lo.size < 4) return null
        val r = pearson(pts.map { it.dx to it.dy })
        if (r.isNaN() || r.isInfinite()) return null
        return Finding(
            x = x, y = y, lag = lag, r = r, n = pts.size, threshold = t,
            meanHigh = hi.map { it.y }.average(), meanLow = lo.map { it.y }.average(),
            lowShare = lo.size.toDouble() / pts.size, nonZero = nz,
            points = pts.map { it.x to it.y },
        )
    }

    /** Todos os padrões com |r| ≥ 0,25, do mais forte para o mais fraco. */
    fun findings(items: List<Item>, data: Data, from: Long, to: Long): List<Finding> {
        val xs = candidates(items)
        val ys = xs.filter { it.betterWhen == BetterWhen.Higher }
        val out = mutableListOf<Finding>()
        for (x in xs) for (y in ys) {
            if (x.id == y.id) continue
            val best = listOfNotNull(split(x, y, false, data, from, to), split(x, y, true, data, from, to))
                .maxByOrNull { abs(it.r) }
            if (best != null && abs(best.r) >= MIN_R) out += best
        }
        return out.sortedByDescending { abs(it.r) }
    }

    /** O gargalo: um item "base" que, quando fica baixo, derruba outro. */
    fun bottleneck(findings: List<Finding>): Finding? = findings
        .filter { it.x.bottleneck && it.nonZero >= 0.6 && it.r > 0 && it.meanHigh > 0 && it.meanHigh > it.meanLow }
        .maxByOrNull { it.lowShare * minOf(1.0, (it.meanHigh - it.meanLow) / abs(it.meanHigh)) * it.r }

    enum class Strength { Weak, Medium, Strong }

    fun strength(r: Double): Strength = when {
        abs(r) < 0.35 -> Strength.Weak
        abs(r) < 0.5 -> Strength.Medium
        else -> Strength.Strong
    }
}
