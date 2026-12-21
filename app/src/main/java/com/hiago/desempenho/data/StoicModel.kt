package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Revisão da manhã ou da noite. */
enum class ReviewKind { Morning, Evening }

/** Como foi com o obstáculo previsto de manhã. */
enum class ObstacleOutcome(val label: String) { Won("Venci"), Partly("Em parte"), Gave("Cedi") }

/**
 * Revisão estoica do dia. Saiu das telas em 21/12/2026: o que já foi escrito continua no banco,
 * no backup, na busca do Diário e no relatório. Manhã: intenção, obstáculo previsto e resposta planejada.
 * Noite: as três perguntas de Sêneca (o que fiz bem, onde errei, o que faltou) e como foi o obstáculo.
 */
@Entity(tableName = "stoic_reviews", primaryKeys = ["day", "kind"])
data class Review(
    val day: Long,
    val kind: ReviewKind,
    val intention: String = "",
    val obstacle: String = "",
    val response: String = "",
    val good: String = "",
    val bad: String = "",
    val missed: String = "",
    val outcome: ObstacleOutcome? = null,
    /** Hora em que foi salva (epoch ms). */
    val savedAt: Long = 0,
) {
    val isEmpty: Boolean
        get() = listOf(intention, obstacle, response, good, bad, missed).all { it.isBlank() } && outcome == null
}

/** Frase do dia salva nas favoritas (id de [Stoic.quotes]). */
@Entity(tableName = "stoic_favorites")
data class FavoriteQuote(
    @PrimaryKey val quoteId: Int,
    val savedDay: Long,
)

/** Dicotomia do controle: o que incomoda, separado em "depende de mim" e "não depende". */
@Entity(tableName = "stoic_control")
data class ControlNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val text: String,
    val mine: String = "",
    val notMine: String = "",
)

/** Revisão de domingo: semana que começa em [weekStart] (segunda, epochDay). */
@Entity(tableName = "stoic_weekly")
data class WeeklyReview(
    @PrimaryKey val weekStart: Long,
    val win: String = "",
    val fail: String = "",
    val rule: String = "",
    /** Placar de disciplina da semana no momento da revisão (0–100). */
    val score: Int? = null,
)
