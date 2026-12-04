package com.hiago.desempenho.data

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

/** As 8 cores de área do plano de design (ARGB, tom do tema claro), na ordem do índice da paleta. */
val HabitColors: List<Long> = listOf(
    0xFF2E9E6A, 0xFF3B7BE0, 0xFF8A5CD6, 0xFFE0483E,
    0xFFD9527F, 0xFFE8833A, 0xFFC9971A, 0xFF1E9BB0,
)
