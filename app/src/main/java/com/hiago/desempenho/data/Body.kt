package com.hiago.desempenho.data

import java.time.LocalDateTime
import java.time.LocalTime

/** Contas do Corpo: sono, água, jejum e horários dos lembretes. Sem Android, para testar. */
object Body {
    /** Minutos dormidos entre deitar e acordar (atravessa a meia-noite). */
    fun sleepMinutes(bed: Int, wake: Int): Int = ((wake - bed) % 1440 + 1440) % 1440

    /** "7h30" ou "45 min". */
    fun duration(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "${h}h"
            else -> "${h}h${m.toString().padStart(2, '0')}"
        }
    }

    /** "23:30" a partir de minutos desde a meia-noite. */
    fun clock(minuteOfDay: Int): String {
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        return "%02d:%02d".format(m / 60, m % 60)
    }

    /** "1,25 L" ou "750 ml". */
    fun water(ml: Int): String =
        if (ml >= 1000) String.format(java.util.Locale.ROOT, "%.2f", ml / 1000.0).trimEnd('0').trimEnd('.', ',').replace('.', ',') + " L" else "$ml ml"

    /** Média dos minutos dormidos nas noites de [from] até [to] (só as registradas). */
    fun averageSleep(logs: List<SleepLog>, from: Long, to: Long): Int? {
        val sel = logs.filter { it.day in from..to }
        return if (sel.isEmpty()) null else sel.sumOf { it.minutes } / sel.size
    }

    /** Dias seguidos (até hoje, ou até ontem se hoje ainda não bateu) com a meta de água. */
    fun waterStreak(water: Map<Long, Int>, goal: Int, today: Long): Int {
        if (goal <= 0) return 0
        var d = if ((water[today] ?: 0) >= goal) today else today - 1
        var n = 0
        while ((water[d] ?: 0) >= goal) { n++; d-- }
        return n
    }

    /** Fase do jejum pelo tempo decorrido (só uma referência, não conselho médico). */
    fun fastPhase(elapsedMs: Long): String {
        val h = elapsedMs / 3_600_000.0
        return when {
            h < 4 -> "Digestão"
            h < 12 -> "Glicose caindo"
            h < 18 -> "Queimando gordura"
            h < 24 -> "Cetose"
            else -> "Jejum prolongado"
        }
    }

    /** "16:05:09" a partir de milissegundos. */
    fun timer(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    }

    /**
     * Próximo lembrete de água depois de [now]: de [from] a [to] horas, a cada [every] horas.
     * Depois do último do dia, volta no primeiro do dia seguinte.
     */
    fun nextWater(now: LocalDateTime, every: Int, from: Int, to: Int): LocalDateTime {
        val step = every.coerceAtLeast(1)
        val start = from.coerceIn(0, 23)
        val end = to.coerceIn(start, 23)
        var h = start
        while (h <= end) {
            val t = now.toLocalDate().atTime(h, 0)
            if (t.isAfter(now)) return t
            h += step
        }
        return now.toLocalDate().plusDays(1).atTime(start, 0)
    }

    /** Próxima vez que dá [minuteOfDay] depois de [now]. */
    fun nextDaily(now: LocalDateTime, minuteOfDay: Int): LocalDateTime {
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        val t = now.toLocalDate().atTime(LocalTime.of(m / 60, m % 60))
        return if (t.isAfter(now)) t else t.plusDays(1)
    }
}
