package com.hiago.desempenho.data

import java.util.Locale

/**
 * "Próxima ação" no topo de Hoje: uma coisa só, escolhida por regras fixas e explicáveis.
 * Ordem: rotina da manhã, bloco de horário de agora, meta parcial atrasada, revisão da noite,
 * tarefa que vence hoje (ou atrasada) e, por fim, o que falta no período do dia.
 */
object NextAction {
    enum class Kind { Morning, Slot, Behind, Evening, Task, Item }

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

    /** Dentro da janela [from, from+length) no relógio de 24 h, cruzando a meia-noite. */
    private fun within(minute: Int, from: Int, length: Int): Boolean {
        val d = ((minute - from) % 1440 + 1440) % 1440
        return d < length
    }

    /** Lista em ordem: a primeira é a próxima ação, a segunda vira o "Depois:". */
    fun pick(
        minute: Int,
        wake: Int,
        sleep: Int,
        morningDone: Boolean,
        eveningDone: Boolean,
        pending: List<Pending>,
        tasks: List<Task>,
        today: Long,
    ): List<Action> {
        val out = mutableListOf<Action>()
        if (!morningDone && within(minute, wake, 4 * 60)) {
            out += Action(Kind.Morning, "Começar a manhã", "Frase, hábitos da manhã e a intenção do dia", "Começar")
        }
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
        if (!eveningDone && within(minute, sleep - 120, 120 + 60)) {
            out += Action(Kind.Evening, "Revisão da noite", "Já vem com o seu dia em números", "Abrir")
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

/** O dia em números, para a revisão da noite já vir preenchida. */
data class DayDigest(
    val done: Int,
    val total: Int,
    val doneNames: List<String>,
    val missedNames: List<String>,
    val tasksDone: Int,
    val focusMinutes: Int,
    val spent: Double,
    /** O que pode virar tarefa de amanhã: itens que faltaram e tarefas de hoje abertas. */
    val carry: List<String>,
) {
    val goodText: String get() =
        if (doneNames.isEmpty()) "" else "Fiz: " + doneNames.take(6).joinToString(", ") + if (doneNames.size > 6) " e mais ${doneNames.size - 6}" else ""
    val missedText: String get() =
        if (missedNames.isEmpty()) "" else "Ficou para trás: " + missedNames.take(6).joinToString(", ")

    companion object {
        fun of(
            day: Long,
            scheduled: List<Item>,
            entries: Map<Long, Map<Long, Entry>>,
            tasks: List<Task>,
            pomodoros: List<Pomodoro>,
            spent: Double,
        ): DayDigest {
            val handled = scheduled.filter { Logic.isHandled(it, entries[it.id]?.get(day)) }
            val missed = scheduled - handled.toSet()
            val doneNames = handled.filter { entries[it.id]?.get(day)?.skipped != true }.map { it.name }
            val openTasks = tasks.filter { !it.done && it.dueDay == day }.map { it.title }
            return DayDigest(
                done = handled.size,
                total = scheduled.size,
                doneNames = doneNames,
                missedNames = missed.map { it.name } + openTasks,
                tasksDone = tasks.count { it.doneDay == day },
                focusMinutes = pomodoros.filter { it.day == day }.sumOf { it.minutes },
                spent = spent,
                carry = (missed.map { it.name } + openTasks).distinct(),
            )
        }
    }
}
