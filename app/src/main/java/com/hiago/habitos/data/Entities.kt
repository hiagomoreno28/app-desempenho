package com.hiago.habitos.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Um hábito. Datas são guardadas como "epoch day" (dias desde 01/01/1970). */
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "✅",
    val color: Long = HabitColors.first(),
    val createdDay: Long,
    val position: Int = 0,
    val archived: Boolean = false,
)

/** Marca de "feito" de um hábito num dia. */
@Entity(
    tableName = "checks",
    primaryKeys = ["habitId", "day"],
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("habitId")],
)
data class Check(val habitId: Long, val day: Long)

/** Cores que o usuário pode escolher para um hábito (ARGB). */
val HabitColors: List<Long> = listOf(
    0xFF3DDC97, 0xFF4EA8FF, 0xFFFFB547, 0xFFFF6B6B,
    0xFFB28DFF, 0xFF2ED3D3, 0xFFFF8AD8, 0xFFC5E063,
)
