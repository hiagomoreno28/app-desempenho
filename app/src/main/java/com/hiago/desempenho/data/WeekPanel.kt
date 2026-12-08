package com.hiago.desempenho.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Séries diárias que cruzam módulos (sono, foco, humor, gastos, leitura, água, itens feitos),
 * usadas no painel semanal, nas correlações entre áreas e no relatório do mês.
 */
object WeekPanel {
    enum class Series(
        val label: String,
        /** Maior é melhor? (gastos: menor) */
        val higherIsBetter: Boolean,
        /** Somar na semana (true) ou tirar a média dos dias com registro (false). */
        val sum: Boolean,
    ) {
        Sleep("Sono", true, false),
        Done("Itens feitos", true, false),
        Focus("Foco", true, true),
        Reading("Leitura", true, true),
        Mood("Humor", true, false),
        Water("Água", true, false),
        Spent("Gastos", false, true),
    }

    /** Dados de entrada, já separados por dia. */
    data class Input(
        val sleepMinutes: Map<Long, Int> = emptyMap(),
        /** Fração de itens programados que foram feitos (0 a 1), só dos dias com algum item. */
        val doneShare: Map<Long, Double> = emptyMap(),
        val focusMinutes: Map<Long, Int> = emptyMap(),
        val pages: Map<Long, Int> = emptyMap(),
        val mood: Map<Long, Int> = emptyMap(),
        val waterMl: Map<Long, Int> = emptyMap(),
        val spent: Map<Long, Double> = emptyMap(),
    ) {
        /** Valor do dia; null = sem registro. Foco, leitura e gastos contam 0 nos dias sem registro. */
        fun value(s: Series, day: Long, logged: Boolean = true): Double? = when (s) {
            Series.Sleep -> sleepMinutes[day]?.toDouble()
            Series.Done -> doneShare[day]
            Series.Focus -> focusMinutes[day]?.toDouble() ?: if (logged) 0.0 else null
            Series.Reading -> pages[day]?.toDouble() ?: if (logged) 0.0 else null
            Series.Mood -> mood[day]?.toDouble()
            Series.Water -> waterMl[day]?.toDouble()
            Series.Spent -> spent[day] ?: if (logged) 0.0 else null
        }

        fun has(s: Series): Boolean = when (s) {
            Series.Sleep -> sleepMinutes.isNotEmpty()
            Series.Done -> doneShare.isNotEmpty()
            Series.Focus -> focusMinutes.isNotEmpty()
            Series.Reading -> pages.isNotEmpty()
            Series.Mood -> mood.isNotEmpty()
            Series.Water -> waterMl.isNotEmpty()
            Series.Spent -> spent.isNotEmpty()
        }
    }

    /** Monta as séries a partir dos dados do app, entre [from] e [to]. */
    fun input(
        items: List<Item>,
        entries: Map<Long, Map<Long, Entry>>,
        sleep: List<SleepLog>,
        pomodoros: List<Pomodoro>,
        sessions: List<ReadingSession>,
        moods: List<MoodLog>,
        water: Map<Long, Int>,
        money: List<MoneyEntry>,
        from: Long,
        to: Long,
    ): Input {
        val range = from..to
        val logged = entries.values.flatMap { it.keys }.filter { it in range }.toSet()
        val done = logged.mapNotNull { d ->
            val sched = items.filter { it.createdDay <= d && (Logic.isScheduled(it, d) || entries[it.id]?.get(d) != null) }
            if (sched.isEmpty()) null else d to sched.count { Logic.isHandled(it, entries[it.id]?.get(d)) && entries[it.id]?.get(d)?.skipped != true }.toDouble() / sched.size
        }.toMap()
        return Input(
            sleepMinutes = sleep.filter { it.day in range }.associate { it.day to it.minutes },
            doneShare = done,
            focusMinutes = pomodoros.filter { it.day in range }.groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.minutes } },
            pages = sessions.filter { it.day in range && it.pages > 0 }.groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.pages } },
            mood = moods.filter { it.day in range }.associate { it.day to it.mood },
            waterMl = water.filterKeys { it in range }.filterValues { it > 0 },
            spent = money.filter { it.day in range && it.kind == MoneyKind.Expense }.groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.amount } },
        )
    }

    data class Metric(val series: Series, val now: Double?, val before: Double?) {
        val delta: Double? get() = if (now != null && before != null) now - before else null
        /** +1 melhorou, -1 caiu, 0 igual ou sem comparação. */
        val trend: Int
            get() {
                val d = delta ?: return 0
                val tol = when (series) {
                    Series.Sleep -> 10.0
                    Series.Done -> 0.05
                    Series.Focus -> 15.0
                    Series.Reading -> 5.0
                    Series.Mood -> 0.2
                    Series.Water -> 150.0
                    Series.Spent -> maxOf(20.0, (before ?: 0.0) * 0.05)
                }
                if (abs(d) < tol) return 0
                val up = d > 0
                return if (up == series.higherIsBetter) 1 else -1
            }
    }

    /** Valor da semana que começa em [start] (até [today]). */
    fun weekValue(input: Input, s: Series, start: Long, today: Long): Double? {
        val days = (start..minOf(start + 6, today)).toList()
        if (days.isEmpty()) return null
        return if (s.sum) {
            if (!input.has(s)) null else days.sumOf { input.value(s, it) ?: 0.0 }
        } else {
            val vals = days.mapNotNull { input.value(s, it, logged = false) }
            if (vals.isEmpty()) null else vals.average()
        }
    }

    /** Esta semana contra a passada, só das séries com algum registro. */
    fun metrics(input: Input, weekStart: Long, today: Long): List<Metric> =
        Series.entries.filter { input.has(it) }.map { s ->
            // semana passada: os mesmos dias da semana (até o dia de hoje), para comparar igual com igual
            val upTo = (today - weekStart).coerceIn(0, 6)
            Metric(s, weekValue(input, s, weekStart, today), weekValue(input, s, weekStart - 7, weekStart - 7 + upTo))
        }.filter { it.now != null || it.before != null }

    /** "Melhorou: sono e foco. Caiu: gastos." (vazio se nada mudou). */
    fun verdict(metrics: List<Metric>): String {
        val up = metrics.filter { it.trend > 0 }.map { it.series.label.lowercase() }
        val down = metrics.filter { it.trend < 0 }.map { it.series.label.lowercase() }
        return listOfNotNull(
            up.takeIf { it.isNotEmpty() }?.let { "Melhorou: ${join(it)}." },
            down.takeIf { it.isNotEmpty() }?.let { "Caiu: ${join(it)}." },
        ).joinToString(" ").ifEmpty { "Semana parecida com a anterior." }
    }

    fun join(list: List<String>): String = when (list.size) {
        0 -> ""
        1 -> list[0]
        else -> list.dropLast(1).joinToString(", ") + " e " + list.last()
    }

    // ---------- textos ----------

    private val br = Locale.forLanguageTag("pt-BR")

    fun hm(minutes: Double): String {
        val m = minutes.roundToInt()
        return if (m < 60) "$m min" else "${m / 60} h" + if (m % 60 != 0) " %02d".format(m % 60) else ""
    }

    fun format(s: Series, v: Double): String = when (s) {
        Series.Sleep, Series.Focus -> hm(v)
        Series.Done -> "${(v * 100).roundToInt()}%"
        Series.Reading -> "${v.roundToInt()} págs"
        Series.Mood -> String.format(br, "%.1f", v)
        Series.Water -> String.format(br, "%.1f L", v / 1000)
        Series.Spent -> "R$ " + String.format(br, "%,.0f", v)
    }

    fun formatDelta(s: Series, d: Double): String {
        val sign = if (d > 0) "+" else "−"
        val a = abs(d)
        return when (s) {
            Series.Mood -> if (a < 0.05) "igual" else sign + String.format(br, "%.1f", a)
            else -> if (a < 1e-9) "igual" else sign + format(s, a)
        }
    }

    // ---------- correlações entre áreas ----------

    data class Link(
        val x: Series,
        val y: Series,
        val r: Double,
        val n: Int,
        /** Limite de X (mediana) e diferença média de Y acima contra abaixo. */
        val threshold: Double,
        val diff: Double,
    )

    fun pearson(xs: List<Double>, ys: List<Double>): Double? {
        val n = xs.size
        if (n < 3) return null
        val mx = xs.average()
        val my = ys.average()
        var sxy = 0.0; var sxx = 0.0; var syy = 0.0
        for (i in 0 until n) {
            val dx = xs[i] - mx; val dy = ys[i] - my
            sxy += dx * dy; sxx += dx * dx; syy += dy * dy
        }
        if (sxx == 0.0 || syy == 0.0) return null
        return sxy / sqrt(sxx * syy)
    }

    private fun median(v: List<Double>): Double {
        val s = v.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    /** Pares de séries com |r| ≥ [minR] em pelo menos [minDays] dias com as duas registradas. */
    fun links(input: Input, from: Long, to: Long, minDays: Int = 14, minR: Double = 0.3): List<Link> {
        val days = (from..to).toList()
        val series = Series.entries.filter { input.has(it) }
        val out = mutableListOf<Link>()
        for (i in series.indices) for (j in series.indices) {
            if (i == j) continue
            val x = series[i]; val y = series[j]
            // cada par uma vez, na ordem do enum: sono e itens explicam foco e humor; gastos ficam sempre do lado do efeito
            if (x.ordinal >= y.ordinal) continue
            val pairs = days.mapNotNull { d ->
                val a = input.value(x, d, logged = false) ?: return@mapNotNull null
                val b = input.value(y, d, logged = false) ?: return@mapNotNull null
                a to b
            }
            if (pairs.size < minDays) continue
            val r = pearson(pairs.map { it.first }, pairs.map { it.second }) ?: continue
            if (abs(r) < minR) continue
            val t = median(pairs.map { it.first })
            val hi = pairs.filter { it.first >= t }.map { it.second }
            val lo = pairs.filter { it.first < t }.map { it.second }
            if (hi.isEmpty() || lo.isEmpty()) continue
            out += Link(x, y, r, pairs.size, t, hi.average() - lo.average())
        }
        return out.sortedByDescending { abs(it.r) }.distinctBy { setOf(it.x, it.y) }
    }

    /** "Dormindo 7 h ou mais, você faz +42 min de foco". */
    fun phrase(l: Link): String {
        val cond = when (l.x) {
            Series.Sleep -> "Dormindo ${hm(l.threshold)} ou mais"
            Series.Done -> "Em dias com ${(l.threshold * 100).roundToInt()}% ou mais dos itens feitos"
            Series.Focus -> "Com ${hm(l.threshold)} ou mais de foco"
            Series.Reading -> "Lendo ${l.threshold.roundToInt()} págs ou mais"
            Series.Mood -> "Com humor ${String.format(br, "%.0f", l.threshold)} ou mais"
            Series.Water -> "Bebendo ${String.format(br, "%.1f", l.threshold / 1000)} L ou mais"
            Series.Spent -> "Gastando ${format(Series.Spent, l.threshold)} ou mais"
        }
        val d = formatDelta(l.y, l.diff)
        val effect = when (l.y) {
            Series.Sleep -> "você dorme $d"
            Series.Done -> "você completa $d dos itens"
            Series.Focus -> "você faz $d de foco"
            Series.Reading -> "você lê $d"
            Series.Mood -> "o humor fica $d"
            Series.Water -> "você bebe $d de água"
            Series.Spent -> "você gasta $d"
        }
        return "$cond, $effect"
    }
}
