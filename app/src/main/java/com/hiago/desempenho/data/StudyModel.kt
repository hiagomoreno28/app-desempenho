package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Baralho de flashcards. */
@Entity(tableName = "decks")
data class Deck(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int = 4,
    val position: Int = 0,
)

/**
 * Flashcard com repetição espaçada (SM-2): [dueDay] é quando volta; [interval] em dias;
 * [ease] começa em 2,5 e cai quando erro.
 */
@Entity(tableName = "cards")
data class Card(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long,
    val front: String,
    val back: String,
    val ease: Double = 2.5,
    val interval: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val dueDay: Long,
    val createdDay: Long,
)

enum class CourseStatus(val label: String) { Doing("Fazendo"), Want("Quero fazer"), Paused("Pausado"), Done("Concluído") }

/** Curso, livro técnico, faculdade… com horas previstas (opcional). */
@Entity(tableName = "courses")
data class Course(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val platform: String = "",
    val areaId: Long? = null,
    /** Horas previstas no total (0 = não sei). */
    val totalHours: Double = 0.0,
    val status: CourseStatus = CourseStatus.Doing,
    val startedDay: Long? = null,
    val finishedDay: Long? = null,
    val position: Int = 0,
    val note: String = "",
)

/** Tempo de estudo num dia, ligado a um curso (ou não). */
@Entity(tableName = "study_sessions")
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long? = null,
    val day: Long,
    val minutes: Int,
    val note: String = "",
)

/** Diário de idiomas: o que escrevi no idioma, palavras novas e tempo praticado. */
@Entity(tableName = "language_entries")
data class LanguageEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val language: String,
    val day: Long,
    val text: String = "",
    /** Palavras novas, uma por linha ("palavra = tradução"). */
    val words: String = "",
    val minutes: Int = 0,
) {
    val wordList: List<String> get() = words.lines().map { it.trim() }.filter { it.isNotEmpty() }
}
