package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Projeto: junta tarefas, pode ter prazo e ser ligado a uma área. */
@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val areaId: Long? = null,
    val dueDay: Long? = null,
    val done: Boolean = false,
    val position: Int = 0,
    val note: String = "",
)

/**
 * Tarefa com prazo opcional. [doneDay] null = aberta. [weekStart] = semana (segunda) em que foi
 * planejada no planejamento de domingo.
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val projectId: Long? = null,
    val areaId: Long? = null,
    val dueDay: Long? = null,
    val doneDay: Long? = null,
    val important: Boolean = false,
    val createdDay: Long,
    val weekStart: Long? = null,
    val note: String = "",
) {
    val done: Boolean get() = doneDay != null
}

/** Um pomodoro concluído (ou parcial), ligado a uma área e, se quiser, a uma tarefa. */
@Entity(tableName = "pomodoros")
data class Pomodoro(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val minutes: Int,
    val areaId: Long? = null,
    val taskId: Long? = null,
    val startedAt: Long = 0,
)

/** Planejamento da semana (feito no domingo, junto da revisão): até 3 prioridades e uma nota. */
@Entity(tableName = "week_plans")
data class WeekPlan(
    @PrimaryKey val weekStart: Long,
    /** Prioridades, uma por linha. */
    val focus: String = "",
    val note: String = "",
) {
    val priorities: List<String> get() = focus.lines().map { it.trim() }.filter { it.isNotEmpty() }
}
