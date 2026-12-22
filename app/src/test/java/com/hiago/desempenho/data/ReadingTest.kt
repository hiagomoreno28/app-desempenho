package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReadingTest {
    private val today = LocalDate.of(2026, 12, 7).toEpochDay() // segunda

    private fun s(day: Long, min: Int, pages: Int = 0, book: Long? = 1) =
        ReadingSession(bookId = book, day = day, seconds = min * 60, pages = pages)

    @Test fun sequenciaNaoQuebraHojeSemLeitura() {
        val list = listOf(s(today - 1, 10), s(today - 2, 5), s(today - 4, 30))
        assertEquals(2, Reading.streak(list, today))
        assertEquals(3, Reading.streak(list + s(today, 1), today))
        assertEquals(0, Reading.streak(listOf(s(today - 2, 10)), today))
    }

    @Test fun melhorSequencia() {
        val list = listOf(s(today - 10, 1), s(today - 9, 1), s(today - 8, 1), s(today - 2, 1), s(today - 1, 1), s(today - 1, 5))
        assertEquals(3, Reading.bestStreak(list))
    }

    @Test fun minutosDoDiaEDaSemana() {
        val list = listOf(s(today, 10), s(today, 15), s(today - 1, 40), s(today - 3, 20))
        assertEquals(25, Reading.minutesOn(list, today))
        // semana começa hoje (segunda): só as de hoje contam
        assertEquals(25, Reading.weekMinutes(list, today))
        // domingo: semana anterior (seg a dom) tem 40 + 20
        assertEquals(60, Reading.weekMinutes(list, today - 1))
    }

    @Test fun paginasPorHora() {
        assertNull(Reading.pagesPerHour(listOf(s(today, 30))))
        assertEquals(40.0, Reading.pagesPerHour(listOf(s(today, 30, 20), s(today - 1, 30, 20)))!!, 0.001)
    }

    @Test fun previsaoDeTermino() {
        val book = Book(id = 1, title = "X", pages = 300, currentPage = 100, status = BookStatus.Reading, addedDay = today - 20)
        // 20 páginas por dia nos últimos 5 dias → faltam 200 → 10 dias
        val list = (0 until 5).map { s(today - it, 20, 20) }
        assertEquals(today + 10, Reading.finishForecast(book, list, today))
        assertNull(Reading.finishForecast(book.copy(pages = 0), list, today))
        assertNull(Reading.finishForecast(book, emptyList(), today))
        assertEquals(15, Reading.pagesPerDayTo(book, today, today + 13))
    }

    @Test fun sessaoAvancaETerminaOLivro() {
        val want = Book(id = 1, title = "X", pages = 100, currentPage = 0, status = BookStatus.Want, addedDay = today - 3)
        val started = Reading.afterSession(want, 40, today)
        assertEquals(BookStatus.Reading, started.status)
        assertEquals(today, started.startedDay)
        assertEquals(40, started.currentPage)
        val done = Reading.afterSession(started, 120, today + 2)
        assertEquals(BookStatus.Done, done.status)
        assertEquals(100, done.currentPage)
        assertEquals(today + 2, done.finishedDay)
        assertEquals(today, done.startedDay)
    }

    @Test fun mudarStatusLimpaFimAoVoltarALer() {
        val done = Reading.withStatus(Book(id = 1, title = "X", pages = 50, addedDay = today), BookStatus.Done, today)
        assertEquals(50, done.currentPage)
        val again = Reading.withStatus(done, BookStatus.Reading, today + 1)
        assertNull(again.finishedDay)
        assertEquals(today, again.startedDay)
    }

    @Test fun conquistas() {
        val sessions = (0 until 7).map { s(today - it, 60, 30) }
        val books = listOf(Book(id = 1, title = "X", status = BookStatus.Done, finishedDay = today, addedDay = today - 10))
        val a = Reading.achievements(books, sessions, emptyList(), ReadingGoals(yearBooks = 1), today).associateBy { it.title }
        assertTrue(a.getValue("Primeira sessão").unlocked)
        assertTrue(a.getValue("Semana firme").unlocked)
        assertTrue(a.getValue("Foco profundo").unlocked)
        assertTrue(a.getValue("Primeiro livro").unlocked)
        assertTrue(a.getValue("Meta do ano").unlocked)
        assertEquals(7, a.getValue("10 horas").current)
        assertEquals(210, a.getValue("Mil páginas").current)
    }

    @Test fun semanasNaMeta() {
        val lastWeek = Reading.mondayOf(today) - 7
        val list = listOf(s(lastWeek, 60), s(lastWeek + 2, 70), s(lastWeek - 7, 30), s(today, 500))
        assertEquals(1, Reading.weeksOnGoal(list, 120, today))
    }

    @Test fun livroEmUso() {
        val a = Book(id = 1, title = "A", status = BookStatus.Reading, addedDay = today - 9, startedDay = today - 9)
        val b = Book(id = 2, title = "B", status = BookStatus.Reading, addedDay = today - 5, startedDay = today - 5)
        val lido = Book(id = 3, title = "C", status = BookStatus.Done, addedDay = today - 5)
        fun de(book: Long, day: Long) = ReadingSession(id = day, bookId = book, day = day, seconds = 600)
        assertEquals(2L, Reading.currentBook(listOf(a, b, lido), emptyList())?.id)
        assertEquals(1L, Reading.currentBook(listOf(a, b, lido), listOf(de(3, today), de(1, today - 1), de(2, today - 2)))?.id)
        assertNull(Reading.currentBook(listOf(lido), listOf(de(3, today))))
    }

    @Test fun sugestoesPeloRitmo() {
        val book = Book(id = 1, title = "A", pages = 100, currentPage = 50, status = BookStatus.Reading, addedDay = today)
        val ritmo = listOf(ReadingSession(bookId = 1, day = today, seconds = 3600, pages = 30))
        assertEquals(65, Reading.guessEndPage(book, 50, 1800, ritmo))
        assertEquals(100, Reading.guessEndPage(book, 95, 3600, ritmo))
        assertNull(Reading.guessEndPage(book, 50, 1800, emptyList()))
        assertEquals(20, Reading.guessMinutes(1, 10, ritmo))
        assertNull(Reading.guessMinutes(1, 0, ritmo))
        assertNull(Reading.guessMinutes(1, 10, emptyList()))
    }

    @Test fun trechoFotografado() {
        assertEquals("A disciplina é liberdade.", PageText.join(listOf("A disci-", "plina é", "liberdade.", "42")))
        assertEquals("", PageText.join(listOf(" ", "17")))
    }

    @Test fun formatos() {
        assertEquals("25min", Reading.duration(25 * 60))
        assertEquals("1h 05min", Reading.duration(65 * 60))
        assertEquals("40s", Reading.duration(40))
        assertEquals("02:05", Reading.clock(125))
        assertEquals("1:00:01", Reading.clock(3601))
    }

    @Test fun backupIdaEVolta() {
        val books = listOf(
            Book(id = 9, title = "Meditações", author = "Marco Aurélio", pages = 250, currentPage = 80, status = BookStatus.Reading,
                colorIndex = 3, addedDay = today - 5, startedDay = today - 4, isbn = "9788543105758",
                cover = "https://covers.openlibrary.org/b/id/1-M.jpg"),
            Book(id = 12, title = "Outro", status = BookStatus.Done, addedDay = today - 30, finishedDay = today - 1, rating = 4, review = "bom"),
        )
        val sessions = listOf(
            ReadingSession(id = 3, bookId = 9, day = today, seconds = 1500, pages = 18, endPage = 80, timed = true, startedAt = 123),
            ReadingSession(id = 4, bookId = null, day = today - 1, seconds = 600),
        )
        val notes = listOf(BookNote(id = 2, bookId = 12, day = today, kind = NoteKind.Quote, text = "trecho", page = 10, favorite = true))
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            books = books, sessions = sessions, bookNotes = notes, readingGoals = ReadingGoals(15, 90, 6),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 7)))
        assertTrue(back.hasReading)
        assertEquals(listOf("Meditações", "Outro"), back.books.map { it.title })
        assertEquals(listOf(1L, 2L), back.books.map { it.id })
        assertEquals(BookStatus.Reading, back.books[0].status)
        assertEquals(today - 4, back.books[0].startedDay)
        assertEquals(4, back.books[1].rating)
        assertEquals("9788543105758", back.books[0].isbn)
        assertEquals("https://covers.openlibrary.org/b/id/1-M.jpg", back.books[0].cover)
        assertEquals("", back.books[1].cover)
        // sessões e anotações apontam para os ids novos
        assertEquals(1L, back.sessions.first { it.seconds == 1500 }.bookId)
        assertNull(back.sessions.first { it.seconds == 600 }.bookId)
        assertEquals(true, back.sessions.first { it.seconds == 1500 }.timed)
        assertEquals(2L, back.bookNotes[0].bookId)
        assertEquals(NoteKind.Quote, back.bookNotes[0].kind)
        assertEquals(ReadingGoals(15, 90, 6), back.readingGoals)
    }

    @Test fun backupAntigoSemLeitura() {
        val back = Backup.fromJson("""{"app":"desempenho","version":2,"items":[]}""")
        assertEquals(false, back.hasReading)
        assertNull(back.readingGoals)
    }
}
