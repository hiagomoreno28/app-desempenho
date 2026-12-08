package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextActionTest {
    private val wake = 6 * 60 + 30
    private val sleep = 23 * 60
    private fun item(id: Long, name: String, period: DayPeriod = DayPeriod.Anytime, slots: String = "", milestones: String = "", goal: Double? = null, type: ItemType = ItemType.YesNo) =
        Item(id = id, name = name, dayPeriod = period, slots = slots, milestones = milestones, goal = goal, type = type, createdDay = 0)

    private fun pick(minute: Int, pending: List<NextAction.Pending>, tasks: List<Task> = emptyList(), morning: Boolean = true, evening: Boolean = false) =
        NextAction.pick(minute, wake, sleep, morning, evening, pending, tasks, 100)

    @Test fun manhaVemPrimeiro() {
        val p = listOf(NextAction.Pending(item(1, "Meditar", DayPeriod.Morning), null))
        val a = pick(7 * 60, p, morning = false)
        assertEquals(NextAction.Kind.Morning, a[0].kind)
        assertEquals("Meditar", a[1].title)
    }

    @Test fun blocoDeAgoraAntesDoResto() {
        val p = listOf(
            NextAction.Pending(item(1, "Ler", DayPeriod.Afternoon), null),
            NextAction.Pending(item(2, "Estudar", slots = "840-900"), null),
        )
        val a = pick(850, p)
        assertEquals(NextAction.Kind.Slot, a[0].kind)
        assertEquals(2L, a[0].itemId)
        // o mesmo item não aparece de novo como pendente
        assertEquals(1, a.count { it.itemId == 2L })
    }

    @Test fun metaParcialAtrasada() {
        val agua = item(3, "Água", type = ItemType.Counter, goal = 2.0, milestones = "900=0.5")
        val a = pick(16 * 60, listOf(NextAction.Pending(agua, 0.4)))
        assertEquals(NextAction.Kind.Behind, a[0].kind)
        assertTrue(a[0].detail.contains("15:00"))
    }

    @Test fun revisaoDaNoiteETarefas() {
        val t = Task(id = 9, title = "Pagar luz", dueDay = 99, createdDay = 90)
        val a = pick(22 * 60, emptyList(), listOf(t))
        assertEquals(NextAction.Kind.Evening, a[0].kind)
        assertEquals("Tarefa atrasada", a[1].detail)
        // revisão feita: a tarefa sobe
        assertEquals(NextAction.Kind.Task, NextAction.pick(22 * 60, wake, sleep, true, true, emptyList(), listOf(t), 100)[0].kind)
    }

    @Test fun periodoAtualAntesDeQualquerHora() {
        val p = listOf(
            NextAction.Pending(item(1, "Livre"), null),
            NextAction.Pending(item(2, "Tarde", DayPeriod.Afternoon), null),
            NextAction.Pending(item(3, "Noite", DayPeriod.Night), null),
        )
        assertEquals(listOf("Tarde", "Livre"), pick(15 * 60, p).map { it.title })
    }

    @Test fun resumoDoDia() {
        val a = item(1, "Ler"); val b = item(2, "Treinar")
        val entries = mapOf(1L to mapOf(5L to Entry(1, 5, 1.0)))
        val t = Task(id = 3, title = "Ligar", dueDay = 5, createdDay = 1)
        val d = DayDigest.of(5, listOf(a, b), entries, listOf(t), listOf(Pomodoro(day = 5, minutes = 25)), 30.0)
        assertEquals(1, d.done); assertEquals(2, d.total)
        assertEquals("Fiz: Ler", d.goodText)
        assertEquals("Ficou para trás: Treinar, Ligar", d.missedText)
        assertEquals(listOf("Treinar", "Ligar"), d.carry)
        assertEquals(25, d.focusMinutes)
    }
}
