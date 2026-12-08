package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Meta com prazo de uma área: "Estudar 20 h em dezembro". Ligada a um item (soma os valores,
 * ou conta os dias feitos de um sim/não, entre [startDay] e [endDay]) ou com progresso lançado à mão.
 */
@Entity(tableName = "area_goals")
data class AreaGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val areaId: Long,
    val title: String,
    val itemId: Long? = null,
    val target: Double,
    val unit: String = "",
    val startDay: Long,
    val endDay: Long,
    /** Progresso lançado à mão (quando não há item ligado). */
    val manual: Double = 0.0,
    /** Dia em que foi dada como concluída (null = em andamento). */
    val doneDay: Long? = null,
    val position: Int = 0,
)
