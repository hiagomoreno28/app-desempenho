package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Humor do dia, de 1 (péssimo) a 5 (ótimo). */
@Entity(tableName = "mind_mood")
data class MoodLog(
    @PrimaryKey val day: Long,
    val mood: Int,
    val note: String = "",
    /** Hora em que foi salvo (epoch ms). */
    val savedAt: Long = 0,
)

/** Uma coisa pela qual sou grato no dia. */
@Entity(tableName = "mind_gratitude")
data class Gratitude(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val text: String,
)

/** Tipo de prática: meditação livre ou um ritmo de respiração guiada. */
enum class BreathKind(val label: String, val emoji: String, val description: String) {
    Meditation("Meditação", "🧘", "Silêncio com sino no fim"),
    Box("Respiração quadrada", "⬜", "Inspira 4 · segura 4 · solta 4 · segura 4"),
    Relax("4-7-8", "🌙", "Inspira 4 · segura 7 · solta 8, para desacelerar"),
    Coherent("Coerente", "🌊", "Inspira 5 · solta 5, ritmo calmo e constante"),
}

/** Sessão de meditação ou respiração. */
@Entity(tableName = "mind_breath")
data class BreathSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val seconds: Int,
    val kind: BreathKind = BreathKind.Meditation,
    /** Início (epoch ms); 0 = não sei. */
    val startedAt: Long = 0,
)
