package com.hiago.desempenho.data

import java.util.Locale

/**
 * "Próxima ação" no topo de Hoje: uma coisa só, escolhida por regras fixas e explicáveis.
 * Ordem: bloco de horário de agora, meta parcial atrasada,
 * tarefa que vence hoje (ou atrasada) e, por fim, o que falta no período do dia.
 */
object NextAction {
    enum class Kind { Slot, Behind, Task, Item }

    data class Action(
        val kind: Kind,
        val title: String,
        val detail: String,
        val button: String,
        val itemId: Long? = null,
        val taskId: Long? = null,
    )

    /** Item programado para hoje que ainda falta, com o valor de hoje (se houver). */
    data class Pending(val item: Item, val value: Double?)

    fun periodOf(minute: Int): DayPeriod = when {
        minute < 12 * 60 -> DayPeriod.Morning
        minute < 18 * 60 -> DayPeriod.Afternoon
        else -> DayPeriod.Night
    }

    /** Lista em ordem: a primeira é a próxima ação, a segunda vira o "Depois:". */
    fun pick(
        minute: Int,
        pending: List<Pending>,
        tasks: List<Task>,
        today: Long,
    ): List<Action> {
        val out = mutableListOf<Action>()
        pending.forEach { p ->
            val slots = Slots.parse(p.item.slots)
            val now = Slots.current(slots, minute) ?: return@forEach
            out += Action(
                Kind.Slot, p.item.name,
                "Bloco de agora, ${Slots.hhmm(now.start)} às ${Slots.hhmm(now.end)}",
                if (p.item.type == ItemType.YesNo) "Marcar" else "Registrar",
                itemId = p.item.id,
            )
        }
        pending.forEach { p ->
            val goal = p.item.goal?.takeIf { !p.item.goalWeekly } ?: return@forEach
            val ms = Slots.parseMilestones(p.item.milestones)
            if (!Slots.behind(ms, goal, p.value ?: 0.0, minute)) return@forEach
            val exp = Slots.expected(ms, goal, minute) ?: return@forEach
            val at = ms.last { it.minute <= minute }.minute
            out += Action(
                Kind.Behind, p.item.name,
                "Meta parcial: ${num(exp)}${unit(p.item)} até ${Slots.hhmm(at)}, agora ${num(p.value ?: 0.0)}",
                "Registrar",
                itemId = p.item.id,
            )
        }
        tasks.filter { !it.done && it.dueDay != null && it.dueDay <= today }
            .sortedWith(compareByDescending<Task> { it.important }.thenBy { it.dueDay })
            .forEach { t ->
                out += Action(
                    Kind.Task, t.title,
                    if (t.dueDay!! < today) "Tarefa atrasada" else "Tarefa para hoje",
                    "Concluir",
                    taskId = t.id,
                )
            }
        val period = periodOf(minute)
        pending.filter { it.item.dayPeriod == period || it.item.dayPeriod == DayPeriod.Anytime }
            .sortedBy { if (it.item.dayPeriod == period) 0 else 1 }
            .forEach { p ->
                out += Action(
                    Kind.Item, p.item.name,
                    if (p.item.dayPeriod == period) "Falta na ${period.label.lowercase()}" else "Falta hoje",
                    if (p.item.type == ItemType.YesNo) "Marcar" else "Registrar",
                    itemId = p.item.id,
                )
            }
        return out.distinctBy { listOf(it.itemId, it.taskId, if (it.itemId == null && it.taskId == null) it.kind else null) }
    }

    private fun unit(item: Item) = if (item.unit.isBlank()) "" else " ${item.unit}"

    fun num(d: Double): String =
        if (d == Math.floor(d)) d.toLong().toString()
        else String.format(Locale("pt", "BR"), "%.1f", d)
}
