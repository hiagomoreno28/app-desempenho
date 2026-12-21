package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextActionTest {
    private fun item(id: Long, name: String, period: DayPeriod = DayPeriod.Anytime, slots: String = "", milestones: String = "", goal: Double? = null, type: ItemType = ItemType.YesNo) =
        Item(id = id, name = name, dayPeriod = period, slots = slots, milestones = milestones, goal = goal, type = type, createdDay = 0)

    private fun pick(minute: Int, pending: List<NextAction.Pending>, tasks: List<Task> = emptyList()) =
        NextAction.pick(minute, pending, tasks, 100)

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

    @Test fun tarefaAtrasada() {
        val t = Task(id = 9, title = "Pagar luz", dueDay = 99, createdDay = 90)
        val a = pick(22 * 60, emptyList(), listOf(t))
        assertEquals("Tarefa atrasada", a[0].detail)
        assertEquals(NextAction.Kind.Task, a[0].kind)
    }

    @Test fun periodoAtualAntesDeQualquerHora() {
        val p = listOf(
            NextAction.Pending(item(1, "Livre"), null),
            NextAction.Pending(item(2, "Tarde", DayPeriod.Afternoon), null),
            NextAction.Pending(item(3, "Noite", DayPeriod.Night), null),
        )
        assertEquals(listOf("Tarde", "Livre"), pick(15 * 60, p).map { it.title })
    }
}
