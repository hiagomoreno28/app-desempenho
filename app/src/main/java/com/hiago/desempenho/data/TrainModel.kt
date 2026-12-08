package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Um treino do dia ("Treino A · Peito e tríceps"). */
@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val name: String,
    val note: String = "",
)

/** Uma série de um exercício: repetições e carga (kg; 0 = peso do corpo). */
@Entity(tableName = "workout_sets")
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exercise: String,
    /** Ordem dentro do treino. */
    val position: Int = 0,
    val reps: Int,
    val weight: Double = 0.0,
)

/** Peso e medidas de um dia (cm e %); campos vazios = não medido. */
@Entity(tableName = "body_measures")
data class BodyMeasure(
    @PrimaryKey val day: Long,
    val weight: Double? = null,
    val waist: Double? = null,
    val chest: Double? = null,
    val arm: Double? = null,
    val hip: Double? = null,
    val fat: Double? = null,
) {
    val isEmpty: Boolean get() = listOf(weight, waist, chest, arm, hip, fat).all { it == null }
}

/** Um exercício estoico feito no dia, com o que ficou dele. */
@Entity(tableName = "stoic_practices")
data class StoicPractice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    /** Chave do exercício em [Practices.all]. */
    val exercise: String,
    val note: String = "",
)
