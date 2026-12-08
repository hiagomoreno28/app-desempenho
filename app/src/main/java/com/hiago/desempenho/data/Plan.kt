package com.hiago.desempenho.data

import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.pow

/** Contas do planejamento no Dinheiro: desejos, juros compostos e assinaturas. Sem Android, para testar. */
object Plan {
    // ---------- desejos ----------

    data class WishStatus(
        val available: Double,
        val missing: Double,
        /** Meses até ter o dinheiro (0 = já tem; null = sem valor por mês, não dá para prever). */
        val monthsToMoney: Int?,
        /** Dias que faltam da espera. */
        val waitLeft: Int,
        /** Dia previsto para poder comprar (dinheiro e espera); null = sem previsão. */
        val readyDay: Long?,
    ) {
        val progress: Float get() = if (available + missing <= 0) 1f else (available / (available + missing)).toFloat().coerceIn(0f, 1f)
        val ready: Boolean get() = missing <= 0 && waitLeft <= 0
    }

    fun wishStatus(w: Wish, accountBalance: Double?, today: Long): WishStatus {
        val available = (if (w.accountId != null) accountBalance ?: 0.0 else w.saved).coerceAtLeast(0.0)
        val missing = (w.price - available).coerceAtLeast(0.0)
        val months = when {
            missing <= 0 -> 0
            w.monthly > 0 -> ceil(missing / w.monthly - 1e-9).toInt()
            else -> null
        }
        val waitLeft = (w.addedDay + w.waitDays - today).toInt().coerceAtLeast(0)
        val moneyDay = months?.let { LocalDate.ofEpochDay(today).plusMonths(it.toLong()).toEpochDay() }
        val ready = moneyDay?.let { maxOf(it, today + waitLeft) }
        return WishStatus(available, missing, months, waitLeft, ready)
    }

    // ---------- juros compostos ----------

    /** Taxa mensal equivalente à anual (10% a.a. → ~0,797% a.m.). */
    fun monthlyRate(annualPct: Double): Double = (1 + annualPct / 100).pow(1.0 / 12) - 1

    /** Saldo no fim de cada mês (aporte no fim do mês), de 1 a [months]. */
    fun compound(initial: Double, monthly: Double, annualPct: Double, months: Int): List<Double> {
        val r = monthlyRate(annualPct)
        var b = initial
        return (1..months).map { b = b * (1 + r) + monthly; b }
    }

    data class Simulation(val final: Double, val contributed: Double, val interest: Double, val yearly: List<Double>)

    fun simulate(initial: Double, monthly: Double, annualPct: Double, years: Int): Simulation {
        val series = compound(initial, monthly, annualPct, years * 12)
        val final = series.lastOrNull() ?: initial
        val contributed = initial + monthly * years * 12
        return Simulation(final, contributed, final - contributed, (1..years).map { series[it * 12 - 1] })
    }

    /** Meses até chegar a [target] (null se não chega em 100 anos). */
    fun monthsTo(target: Double, initial: Double, monthly: Double, annualPct: Double): Int? {
        if (initial >= target) return 0
        val r = monthlyRate(annualPct)
        var b = initial
        for (m in 1..1200) {
            b = b * (1 + r) + monthly
            if (b >= target) return m
        }
        return null
    }

    // ---------- assinaturas ----------

    /** Próxima renovação a partir de [day] (soma o ciclo; mantém o dia do mês quando dá). */
    fun advance(day: Long, cycle: Cycle, times: Int = 1): Long =
        LocalDate.ofEpochDay(day).plusMonths((cycle.months * times).toLong()).toEpochDay()

    /** Leva a renovação para hoje ou depois; devolve a nova data e quantas renovações passaram. */
    fun catchUp(s: Subscription, today: Long): Pair<Long, Int> {
        var d = s.nextDay
        var n = 0
        while (d < today && n < 1000) { d = advance(s.nextDay, s.cycle, ++n) }
        return d to n
    }

    /** Custo por mês (anual / 12 etc.). */
    fun monthlyCost(s: Subscription): Double = s.amount / s.cycle.months

    fun monthlyTotal(subs: List<Subscription>): Double = subs.filter { it.active }.sumOf { monthlyCost(it) }

    /** Ativas que renovam dentro do aviso (de hoje até hoje + remindDays). */
    fun renewingSoon(subs: List<Subscription>, today: Long): List<Subscription> =
        subs.filter { it.active && it.nextDay >= today && it.nextDay - today <= it.remindDays }.sortedBy { it.nextDay }

    /** "hoje", "amanhã", "em 3 dias". */
    fun inDays(day: Long, today: Long): String = when (val n = day - today) {
        0L -> "hoje"
        1L -> "amanhã"
        else -> if (n < 0) "há ${-n} dias" else "em $n dias"
    }
}
