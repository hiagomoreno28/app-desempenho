package com.hiago.desempenho.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Em que pé está o livro na estante. */
enum class BookStatus(val label: String) {
    Reading("Lendo"), Want("Quero ler"), Done("Lido"), Dropped("Abandonado"),
}

/** Tipo de anotação de leitura. */
enum class NoteKind(val label: String, val emoji: String) {
    Insight("Aprendizado", "💡"),
    Quote("Trecho", "❝"),
    Question("Pergunta", "❓"),
    Action("Para aplicar", "🎯"),
}

/** Livro da estante. [pages] = 0 quando o total não foi informado. */
@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "",
    val pages: Int = 0,
    val currentPage: Int = 0,
    val status: BookStatus = BookStatus.Want,
    val colorIndex: Int = 1,
    val addedDay: Long,
    val startedDay: Long? = null,
    val finishedDay: Long? = null,
    /** Nota de 1 a 5 (null = sem nota). */
    val rating: Int? = null,
    /** O que achei do livro. */
    val review: String = "",
    val position: Int = 0,
    @ColumnInfo(defaultValue = "") val isbn: String = "",
    /** Endereço da capa; o arquivo baixado fica guardado no celular ("" = sem capa). */
    @ColumnInfo(defaultValue = "") val cover: String = "",
) {
    /** Fração lida (0–1); null quando o total de páginas não é conhecido. */
    val progress: Float?
        get() = when {
            status == BookStatus.Done -> 1f
            pages <= 0 -> null
            else -> (currentPage.toFloat() / pages).coerceIn(0f, 1f)
        }

    val pagesLeft: Int get() = (pages - currentPage).coerceAtLeast(0)
}

/** Uma sessão de leitura: tempo (pelo cronômetro ou lançado à mão) e páginas lidas. */
@Entity(tableName = "reading_sessions")
data class ReadingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long? = null,
    val day: Long,
    val seconds: Int,
    val pages: Int = 0,
    /** Página em que parou (atualiza o livro). */
    val endPage: Int? = null,
    /** Veio do cronômetro (modo foco) e não foi lançada à mão. */
    val timed: Boolean = false,
    /** Início (epoch ms); 0 = não sei. */
    val startedAt: Long = 0,
) {
    val minutes: Int get() = seconds / 60
}

/** Aprendizado, trecho, pergunta ou ação tirada de um livro. */
@Entity(tableName = "book_notes")
data class BookNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long? = null,
    val day: Long,
    val kind: NoteKind = NoteKind.Insight,
    val text: String,
    val page: Int? = null,
    val favorite: Boolean = false,
    /** Trecho que pode aparecer como frase do dia em Hoje. */
    @ColumnInfo(defaultValue = "0") val daily: Boolean = false,
)

/** Metas de leitura (ficam nos ajustes do celular e vão no backup). */
data class ReadingGoals(
    val dailyMinutes: Int = 20,
    val weeklyMinutes: Int = 120,
    val yearBooks: Int = 12,
)
