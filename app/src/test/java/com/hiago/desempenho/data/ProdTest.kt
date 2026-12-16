package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProdTest {
    private val d = LocalDate.of(2026, 12, 9).toEpochDay() // quarta
    private val monday = LocalDate.of(2026, 12, 7).toEpochDay()

    private fun t(id: Long, due: Long? = null, done: Long? = null, important: Boolean = false, week: Long? = null) =
        Task(id = id, title = "t$id", dueDay = due, doneDay = done, important = important, createdDay = d - 10, weekStart = week)

    @Test fun tarefasDeHoje() {
        val tasks = listOf(t(1, d), t(2, d - 2), t(3, d + 1), t(4, d, done = d), t(5, d, important = true), t(6))
        assertEquals(listOf(2L, 5L, 1L), Prod.dueToday(tasks, d).map { it.id })
    }

    @Test fun semanaPlanejada() {
        val tasks = listOf(t(1, week = monday), t(2, d, week = monday), t(3, d + 2, week = monday), t(4, week = monday - 7), t(5, week = monday, done = d))
        assertEquals(listOf(3L, 1L), Prod.thisWeek(tasks, d).map { it.id })
    }

    @Test fun rotulosDePrazo() {
        assertEquals("Atrasada 1 dia", Prod.dueLabel(d - 1, d))
        assertEquals("Atrasada 3 dias", Prod.dueLabel(d - 3, d))
        assertEquals("Hoje", Prod.dueLabel(d, d))
        assertEquals("Amanhã", Prod.dueLabel(d + 1, d))
        assertEquals("Em 4 dias", Prod.dueLabel(d + 4, d))
    }

    @Test fun progressoEFoco() {
        val tasks = listOf(t(1, done = d).copy(projectId = 7), t(2).copy(projectId = 7), t(3))
        assertEquals(1 to 2, Prod.progress(tasks, 7))
        val p = listOf(Pomodoro(day = d, minutes = 25, areaId = 1), Pomodoro(day = d - 1, minutes = 50, areaId = 1), Pomodoro(day = d, minutes = 25), Pomodoro(day = d - 9, minutes = 90, areaId = 1))
        assertEquals(mapOf(1L to 75, null to 25), Prod.focusByArea(p, monday, d))
    }

    @Test fun semanaDoPlanejamento() {
        assertEquals(monday, Prod.planWeek(d))
        assertEquals(monday + 7, Prod.planWeek(monday + 6)) // domingo planeja a próxima
        assertEquals(monday + 7, Prod.planWeek(monday + 5)) // sábado também
    }

    @Test fun backupIdaEVolta() {
        val areas = listOf(Area(id = 40, name = "Trabalho"))
        val c = Backup.Content(
            areas, emptyList(), emptyList(), emptyList(),
            projects = listOf(Project(id = 9, name = "Site", areaId = 40, dueDay = d + 10)),
            tasks = listOf(Task(id = 30, title = "Logo", projectId = 9, areaId = 40, dueDay = d, important = true, createdDay = d - 1, weekStart = monday)),
            pomodoros = listOf(Pomodoro(day = d, minutes = 25, areaId = 40, taskId = 30)),
            weekPlans = listOf(WeekPlan(monday, "Lançar site\nTreinar 4x", "viagem sexta")),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 9)))
        assertTrue(back.hasProd)
        assertEquals(1L, back.projects[0].id)
        assertEquals(1L, back.projects[0].areaId)
        val task = back.tasks.single()
        assertEquals(1L, task.projectId)
        assertEquals(1L, task.areaId)
        assertEquals(monday, task.weekStart)
        assertEquals(true, task.important)
        assertEquals(task.id, back.pomodoros.single().taskId)
        assertEquals(listOf("Lançar site", "Treinar 4x"), back.weekPlans.single().priorities)
    }

    private fun item(id: Long, area: Long?, unit: String, type: ItemType = ItemType.Counter, agg: Aggregation = Aggregation.Sum, archived: Boolean = false) =
        Item(id = id, areaId = area, name = "i$id", type = type, unit = unit, aggregation = agg, archived = archived, createdDay = d, position = id.toInt())

    @Test fun unidadesDeTempo() {
        assertEquals(1.0, Prod.minutesFactor("min")!!, 0.0)
        assertEquals(1.0, Prod.minutesFactor(" Minutos ")!!, 0.0)
        assertEquals(1.0 / 60, Prod.minutesFactor("h")!!, 1e-9)
        assertEquals(1.0 / 60, Prod.minutesFactor("horas")!!, 1e-9)
        assertEquals(null, Prod.minutesFactor("págs"))
        assertEquals(null, Prod.minutesFactor(""))
    }

    @Test fun itensDoFoco() {
        val items = listOf(
            item(1, 3, "h"), item(2, 3, "págs"), item(3, 3, "min"), item(4, 2, "h"),
            item(5, 3, "h", archived = true), item(6, 3, "h", ItemType.Rating), item(7, 3, "h", ItemType.Number, Aggregation.Last),
        )
        assertEquals(listOf(1L, 3L), Prod.focusItems(items, 3).map { it.id })
        // sem área: todos os que contam tempo, de todas as áreas
        assertEquals(listOf(4L, 1L, 3L), Prod.focusItems(items, null).map { it.id })
        assertEquals(null, Prod.focusItem(items, null, null))
        assertEquals(1L, Prod.focusItem(items, 3, null)) // primeiro em min/h
        assertEquals(3L, Prod.focusItem(items, 3, 3)) // o escolhido
        assertEquals(null, Prod.focusItem(items, 3, 0)) // "não contar"
        assertEquals(1L, Prod.focusItem(items, 3, 4)) // escolhido de outra área: volta ao primeiro
        assertEquals(null, Prod.focusItem(items, 1, null))
    }

    @Test fun habitoSimNaoEntraNoFoco() {
        val items = listOf(item(1, 3, "h"), item(2, 3, "", ItemType.YesNo), item(3, 2, "", ItemType.YesNo))
        assertEquals(listOf(1L, 2L), Prod.focusItems(items, 3).map { it.id }) // tempo primeiro
        assertEquals(listOf(1L, 3L, 2L), Prod.focusItems(items, null).map { it.id })
        assertEquals(1L, Prod.focusItem(items, 3, null)) // padrão continua sendo o de tempo
        assertEquals(2L, Prod.focusItem(items, 3, 2)) // mas dá para escolher o Sim/Não
        assertEquals(null, Prod.focusItem(listOf(item(2, 3, "", ItemType.YesNo)), 3, null)) // só Sim/Não: não escolhe sozinho
        assertEquals(1.0, Prod.addFocus(item(2, 3, "", ItemType.YesNo), null, 25)!!, 0.0)
    }

    @Test fun somaOFocoNoDia() {
        assertEquals(0.42, Prod.addFocus(item(1, 3, "h"), null, 25)!!, 1e-9)
        assertEquals(1.5, Prod.addFocus(item(1, 3, "h"), 1.0, 30)!!, 1e-9)
        assertEquals(70.0, Prod.addFocus(item(3, 3, "min"), 45.0, 25)!!, 1e-9)
        assertEquals(null, Prod.addFocus(item(2, 3, "págs"), 10.0, 25))
    }
}
