package com.hiago.desempenho.ui

import com.hiago.desempenho.data.Entry
import com.hiago.desempenho.data.Frequency
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Slots
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.fmt

/** Textos que descrevem um item: valor com unidade, frequência, linha de apoio. */
object ItemText {
    fun value(item: Item, v: Double?): String? {
        if (v == null) return null
        val n = fmt(v, if (item.type == ItemType.Number) 2 else 1)
        return if (item.unit.isBlank()) n else "$n ${item.unit}"
    }

    fun frequency(item: Item): String = when (item.frequency) {
        Frequency.Daily -> "todo dia"
        Frequency.TimesPerWeek -> "${item.timesPerWeek} vezes por semana"
        Frequency.Weekdays -> {
            val names = listOf("seg", "ter", "qua", "qui", "sex", "sáb", "dom")
            val sel = names.filterIndexed { i, _ -> item.weekdays and (1 shl i) != 0 }
            when {
                sel.size == 7 -> "todo dia"
                item.weekdays == 0b0011111 -> "dias úteis"
                else -> sel.joinToString(", ")
            }
        }
    }

    fun goal(item: Item): String? {
        val g = item.goal ?: return null
        val unit = if (item.unit.isBlank()) "" else " ${item.unit}"
        return "${fmt(g)}$unit por ${if (item.goalWeekly) "semana" else "dia"}"
    }

    /**
     * Complemento de horário na linha de Hoje: " · 14:00–15:00" ou " · meta parcial 1 L até 15:00".
     * Fora de hoje, só os blocos.
     */
    fun schedule(item: Item, current: Double?, today: Boolean): String {
        val slots = Slots.parse(item.slots)
        val parts = mutableListOf<String>()
        if (slots.isNotEmpty()) parts += Slots.label(slots)
        val g = item.goal
        if (today && g != null && !item.goalWeekly) {
            val now = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
            val ms = Slots.parseMilestones(item.milestones)
            Slots.nextMilestone(ms, g, now)?.let { (at, amount) ->
                if ((current ?: 0.0) < amount) parts += "${value(item, amount)} até ${Slots.hhmm(at)}"
            }
        }
        return parts.joinToString("") { " · $it" }
    }

    private fun semanas(n: Int) = if (n == 1) "1 semana" else "$n semanas"

    /**
     * Linha de apoio em Hoje: "sequência de 12 dias", "3 de 4 nesta semana",
     * "45 de 240 min na semana", "último: 78,4 kg".
     */
    fun support(item: Item, byDay: Map<Long, Entry>, day: Long, today: Long): String {
        val e = byDay[day]
        if (e?.skipped == true) return "pulado · não quebra a sequência"
        return when (item.type) {
            ItemType.YesNo -> when (item.frequency) {
                Frequency.TimesPerWeek ->
                    "${Logic.timesThisWeek(item, byDay, day)} de ${item.timesPerWeek} nesta semana"
                else -> {
                    val s = Logic.currentStreak(item, byDay, today)
                    if (s > 0) {
                        "sequência de ${diasText(s)}"
                    } else {
                        val best = Logic.bestStreak(item, byDay, today)
                        if (best > 0) "nova sequência começa hoje" else frequency(item)
                    }
                }
            }
            ItemType.Counter -> {
                val unit = if (item.unit.isBlank()) "" else " ${item.unit}"
                val g = item.goal
                when {
                    g != null && item.goalWeekly -> "${fmt(Logic.sumThisWeek(byDay, day))} de ${fmt(g)}$unit na semana"
                    g != null -> "${fmt(e?.value ?: 0.0)} de ${fmt(g)}$unit hoje"
                    else -> "${fmt(Logic.sumThisWeek(byDay, day))}$unit na semana"
                }
            }
            ItemType.Rating -> {
                val ws = Logic.weekStart(day)
                val vals = (ws..ws + 6).mapNotNull { byDay[it]?.takeIf { x -> !x.skipped }?.value }
                if (vals.isEmpty()) "nota de 1 a 5" else "média da semana: ${fmt(vals.average())}"
            }
            ItemType.Number -> {
                val last = Logic.lastValue(byDay, day - 1)
                if (last == null) "toque para lançar" else "último: ${value(item, last.value)}"
            }
        }
    }
}
