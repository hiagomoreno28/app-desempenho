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
}
