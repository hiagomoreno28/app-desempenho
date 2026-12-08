package com.hiago.desempenho.data

import kotlin.math.max
import kotlin.math.min

/** Conta de metas com prazo: quanto foi feito, ritmo necessário e onde chega no ritmo atual. */
object Goals {
    data class Progress(
        val done: Double,
        val target: Double,
        /** 0 a 1. */
        val fraction: Double,
        /** Dias que faltam contando hoje (0 = prazo passou). */
        val daysLeft: Int,
        val totalDays: Int,
        /** Dias corridos desde o começo, contando hoje. */
        val elapsed: Int,
        /** Quanto por dia falta fazer para chegar (null = já chegou ou o prazo passou). */
        val neededPerDay: Double?,
        /** Ritmo até agora, por dia. */
        val pacePerDay: Double,
        /** Onde chega no fim do prazo no ritmo atual. */
        val projected: Double,
        val reached: Boolean,
        val expired: Boolean,
    ) {
        val onTrack: Boolean get() = reached || projected + 1e-9 >= target
    }

    /** Quanto já foi feito: manual, ou a partir dos registros do item no período. */
    fun done(goal: AreaGoal, item: Item?, byDay: Map<Long, Entry>, today: Long): Double {
        if (goal.itemId == null || item == null) return goal.manual
        val last = min(goal.endDay, today)
        if (last < goal.startDay) return 0.0
        return (goal.startDay..last).sumOf { d ->
            val e = byDay[d]
            when {
                e == null || e.skipped -> 0.0
                item.type == ItemType.YesNo -> if (Logic.isDone(item, e)) 1.0 else 0.0
                else -> e.value ?: 0.0
            }
        }
    }

    fun progress(goal: AreaGoal, done: Double, today: Long): Progress {
        val total = max(1, (goal.endDay - goal.startDay + 1).toInt())
        val elapsed = ((today - goal.startDay + 1).coerceIn(0, total.toLong())).toInt()
        val left = ((goal.endDay - today + 1).coerceIn(0, total.toLong())).toInt()
        val reached = done + 1e-9 >= goal.target
        val pace = if (elapsed > 0) done / elapsed else 0.0
        return Progress(
            done = done,
            target = goal.target,
            fraction = if (goal.target <= 0) 1.0 else (done / goal.target).coerceIn(0.0, 1.0),
            daysLeft = left,
            totalDays = total,
            elapsed = elapsed,
            neededPerDay = if (reached || left == 0) null else (goal.target - done) / left,
            pacePerDay = pace,
            projected = if (elapsed == 0) done else done + pace * left,
            reached = reached,
            expired = today > goal.endDay,
        )
    }

    /** Metas de um mês: do dia 1 ao último dia do mês de [day]. */
    fun monthRange(day: Long): Pair<Long, Long> {
        val d = java.time.LocalDate.ofEpochDay(day)
        val first = d.withDayOfMonth(1)
        return first.toEpochDay() to first.plusMonths(1).minusDays(1).toEpochDay()
    }
}
