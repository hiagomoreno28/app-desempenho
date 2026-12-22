package com.hiago.desempenho.data

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Contas da aba Leitura: tempo por dia, sequência, ritmo, previsão de término e conquistas. */
object Reading {

    /** dia → segundos lidos. */
    fun secondsByDay(sessions: List<ReadingSession>): Map<Long, Int> =
        sessions.groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.seconds } }

    fun minutesOn(sessions: List<ReadingSession>, day: Long): Int =
        sessions.filter { it.day == day }.sumOf { it.seconds } / 60

    fun mondayOf(day: Long): Long = LocalDate.ofEpochDay(day).with(DayOfWeek.MONDAY).toEpochDay()

    /** Minutos da semana (segunda a domingo) que contém [today]. */
    fun weekMinutes(sessions: List<ReadingSession>, today: Long): Int {
        val start = mondayOf(today)
        return sessions.filter { it.day in start..today }.sumOf { it.seconds } / 60
    }

    /** Dias seguidos com leitura; hoje ainda sem leitura não quebra a sequência. */
    fun streak(sessions: List<ReadingSession>, today: Long): Int =
        Logic.loggingStreak(sessions.filter { it.seconds > 0 || it.pages > 0 }.map { it.day }.toSet(), today)

    /** Maior sequência de dias seguidos com leitura. */
    fun bestStreak(sessions: List<ReadingSession>): Int {
        val days = sessions.filter { it.seconds > 0 || it.pages > 0 }.map { it.day }.toSortedSet()
        var best = 0
        var run = 0
        var prev: Long? = null
        for (d in days) {
            run = if (prev != null && d == prev + 1) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        return best
    }

    /** Páginas por hora, só com sessões que têm tempo e páginas; null sem base. */
    fun pagesPerHour(sessions: List<ReadingSession>): Double? {
        val s = sessions.filter { it.seconds >= 60 && it.pages > 0 }
        val secs = s.sumOf { it.seconds }
        if (s.isEmpty() || secs <= 0) return null
        return s.sumOf { it.pages } * 3600.0 / secs
    }

    /**
     * Previsão de término: páginas por dia no livro nos últimos [window] dias (contando só os
     * dias desde o início). Devolve o dia previsto, ou null sem ritmo ou sem total de páginas.
     */
    fun finishForecast(book: Book, sessions: List<ReadingSession>, today: Long, window: Int = 14): Long? {
        if (book.status != BookStatus.Reading || book.pages <= 0) return null
        if (book.pagesLeft == 0) return today
        val mine = sessions.filter { it.bookId == book.id && it.day in (today - window + 1)..today }
        val pages = mine.sumOf { it.pages }
        if (pages <= 0) return null
        val first = mine.minOf { it.day }
        val days = (today - first + 1).coerceAtLeast(1)
        val perDay = pages.toDouble() / days
        return today + ceil(book.pagesLeft / perDay).toLong()
    }

    /**
     * O livro em uso: entre os que estão em "Lendo", o da sessão mais recente; sem sessões,
     * o que foi começado por último. null se não há livro em leitura.
     */
    fun currentBook(books: List<Book>, sessions: List<ReadingSession>): Book? {
        val reading = books.filter { it.status == BookStatus.Reading }
        val ids = reading.map { it.id }.toSet()
        val last = sessions.filter { it.bookId in ids }.maxWithOrNull(compareBy({ it.day }, { it.id }))
        return reading.firstOrNull { it.id == last?.bookId }
            ?: reading.maxWithOrNull(compareBy({ it.startedDay ?: it.addedDay }, { it.id }))
    }

    /** Ritmo em páginas por hora para as sugestões: o do próprio livro ou, sem base, o de todos. */
    fun paceFor(bookId: Long?, sessions: List<ReadingSession>): Double? =
        pagesPerHour(sessions.filter { it.bookId == bookId }) ?: pagesPerHour(sessions)

    /** Página em que deve ter parado depois de [seconds] no ritmo dele; null sem ritmo ou sem avanço. */
    fun guessEndPage(book: Book, startPage: Int, seconds: Int, sessions: List<ReadingSession>): Int? {
        val pace = paceFor(book.id, sessions) ?: return null
        val page = startPage + (pace * seconds / 3600).roundToInt()
        return (if (book.pages > 0) page.coerceAtMost(book.pages) else page).takeIf { it > startPage }
    }

    /** Minutos que [pages] páginas devem ter levado no ritmo dele; null sem ritmo. */
    fun guessMinutes(bookId: Long?, pages: Int, sessions: List<ReadingSession>): Int? {
        if (pages <= 0) return null
        val pace = paceFor(bookId, sessions) ?: return null
        return (pages * 60 / pace).roundToInt().coerceIn(1, 600)
    }

    /** Páginas por dia que faltam para terminar até [targetDay] (inclusive). */
    fun pagesPerDayTo(book: Book, today: Long, targetDay: Long): Int? {
        if (book.pages <= 0 || targetDay < today) return null
        val days = targetDay - today + 1
        return ceil(book.pagesLeft.toDouble() / days).toInt()
    }

    fun finishedIn(books: List<Book>, year: Int): List<Book> =
        books.filter { it.status == BookStatus.Done && it.finishedDay?.let { d -> LocalDate.ofEpochDay(d).year == year } == true }

    /** Livro mudou de status: preenche (ou limpa) as datas de início e fim. */
    fun withStatus(book: Book, status: BookStatus, today: Long): Book = when (status) {
        BookStatus.Want -> book.copy(status = status, finishedDay = null)
        BookStatus.Reading -> book.copy(status = status, startedDay = book.startedDay ?: today, finishedDay = null)
        BookStatus.Done -> book.copy(
            status = status,
            startedDay = book.startedDay ?: today,
            finishedDay = book.finishedDay ?: today,
            currentPage = if (book.pages > 0) book.pages else book.currentPage,
        )
        BookStatus.Dropped -> book.copy(status = status)
    }

    /** Depois de uma sessão: avança a página, começa o livro e termina se chegou ao fim. */
    fun afterSession(book: Book, endPage: Int?, today: Long): Book {
        var b = if (book.status == BookStatus.Want || book.status == BookStatus.Dropped) withStatus(book, BookStatus.Reading, today) else book
        if (endPage != null && endPage > 0) {
            val page = if (b.pages > 0) endPage.coerceAtMost(b.pages) else endPage
            b = b.copy(currentPage = page)
            if (b.pages > 0 && page >= b.pages) b = withStatus(b, BookStatus.Done, today)
        }
        return b
    }

    // ---------- conquistas ----------

    data class Achievement(
        val emoji: String,
        val title: String,
        val text: String,
        val current: Int,
        val target: Int,
    ) {
        val unlocked: Boolean get() = current >= target
        val progress: Float get() = (current.toFloat() / target).coerceIn(0f, 1f)
    }

    fun achievements(
        books: List<Book>,
        sessions: List<ReadingSession>,
        notes: List<BookNote>,
        goals: ReadingGoals,
        today: Long,
    ): List<Achievement> {
        val hours = sessions.sumOf { it.seconds } / 3600
        val longest = (sessions.maxOfOrNull { it.seconds } ?: 0) / 60
        val done = books.count { it.status == BookStatus.Done }
        val pages = sessions.sumOf { it.pages }
        val best = bestStreak(sessions)
        val year = LocalDate.ofEpochDay(today).year
        val yearDone = finishedIn(books, year).size
        val weeksHit = weeksOnGoal(sessions, goals.weeklyMinutes, today)
        return listOf(
            Achievement("🌱", "Primeira sessão", "Registre a primeira leitura.", sessions.size, 1),
            Achievement("🔥", "Semana firme", "Leia 7 dias seguidos.", best, 7),
            Achievement("🏔️", "Mês de leitor", "Leia 30 dias seguidos.", best, 30),
            Achievement("⏳", "Foco profundo", "Uma sessão de 60 minutos.", longest, 60),
            Achievement("⏱️", "10 horas", "Some 10 horas de leitura.", hours, 10),
            Achievement("🕰️", "100 horas", "Some 100 horas de leitura.", hours, 100),
            Achievement("📗", "Primeiro livro", "Termine um livro.", done, 1),
            Achievement("📚", "Estante de 10", "Termine 10 livros.", done, 10),
            Achievement("📄", "Mil páginas", "Leia 1.000 páginas.", pages, 1000),
            Achievement("💡", "Caderno cheio", "Anote 50 aprendizados.", notes.size, 50),
            Achievement("🗓️", "Quatro semanas", "Bata a meta semanal 4 vezes.", weeksHit, 4),
            Achievement("🏆", "Meta do ano", "Termine ${goals.yearBooks} livros em $year.", yearDone, goals.yearBooks.coerceAtLeast(1)),
        )
    }

    /** Quantas semanas já fechadas (antes da atual) bateram a meta semanal. */
    fun weeksOnGoal(sessions: List<ReadingSession>, weeklyMinutes: Int, today: Long): Int {
        if (weeklyMinutes <= 0) return 0
        val thisMonday = mondayOf(today)
        return sessions.filter { it.day < thisMonday }
            .groupBy { mondayOf(it.day) }
            .count { (_, l) -> l.sumOf { it.seconds } / 60 >= weeklyMinutes }
    }

    /** "1h 05min", "25min", "40s". */
    fun duration(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        return when {
            h > 0 -> "${h}h ${"%02d".format(m)}min"
            m > 0 -> "${m}min"
            else -> "${seconds}s"
        }
    }

    /** "12:05" ou "1:02:05" para o cronômetro. */
    fun clock(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
}
