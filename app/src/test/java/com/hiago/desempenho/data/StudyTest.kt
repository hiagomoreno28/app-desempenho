package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StudyTest {
    private val d = LocalDate.of(2026, 12, 7).toEpochDay()
    private val novo = Card(id = 1, deckId = 1, front = "dog", back = "cachorro", dueDay = d, createdDay = d)

    @Test fun sm2Acertos() {
        val a = Study.review(novo, Study.Grade.Good, d)
        assertEquals(1, a.interval)
        assertEquals(d + 1, a.dueDay)
        val b = Study.review(a, Study.Grade.Good, d + 1)
        assertEquals(6, b.interval)
        val c = Study.review(b, Study.Grade.Good, d + 7)
        assertEquals(15, c.interval) // 6 × 2,5
        assertEquals(3, c.reps)
        assertEquals(2.5, c.ease, 0.0001)
    }

    @Test fun sm2Erro() {
        val b = novo.copy(interval = 20, reps = 4)
        val e = Study.review(b, Study.Grade.Again, d)
        assertEquals(1, e.interval)
        assertEquals(0, e.reps)
        assertEquals(1, e.lapses)
        assertTrue(e.ease < 2.5)
        assertTrue(Study.review(novo, Study.Grade.Hard, d).ease < 2.5)
        assertTrue(Study.review(novo, Study.Grade.Easy, d).ease > 2.5)
        assertEquals(4, Study.review(novo, Study.Grade.Easy, d).interval)
    }

    @Test fun facilidadeTemPiso() {
        var c = novo
        repeat(20) { c = Study.review(c, Study.Grade.Again, d) }
        assertEquals(1.3, c.ease, 0.0001)
    }

    @Test fun filaEContas() {
        val cards = listOf(novo, novo.copy(id = 2, dueDay = d + 3), novo.copy(id = 3, dueDay = d - 2, deckId = 2), novo.copy(id = 4, interval = 30))
        assertEquals(listOf(3L, 1L, 4L), Study.due(cards, d).map { it.id })
        assertEquals(listOf(1L, 4L), Study.due(cards, d, deckId = 1).map { it.id })
        assertEquals(1, Study.mature(cards))
        assertEquals("1 dia", Study.span(1))
        assertEquals("2 m", Study.span(60))
        assertEquals("1,5 a", Study.span(548))
    }

    @Test fun cursosEIdiomas() {
        val course = Course(id = 5, name = "Kotlin", totalHours = 10.0)
        val sessions = listOf(StudySession(courseId = 5, day = d, minutes = 120), StudySession(courseId = 5, day = d - 1, minutes = 60), StudySession(day = d, minutes = 30))
        assertEquals(180, Study.courseMinutes(sessions, 5))
        assertEquals(0.3f, Study.courseProgress(course, sessions)!!, 0.001f)
        val langs = listOf(LanguageEntry(language = "Inglês", day = d, minutes = 20, words = "dog = cachorro\n\ncat = gato"), LanguageEntry(language = "Espanhol", day = d - 3))
        assertEquals(2, langs[0].wordList.size)
        assertEquals(170, Study.minutes(sessions, langs, d, d))
        assertEquals(listOf("Inglês", "Espanhol"), Study.languages(langs))
        assertEquals(2, Study.streak(setOf(d, d - 1, d - 3), d))
    }

    @Test fun backupIdaEVolta() {
        val c = Backup.Content(
            listOf(Area(id = 3, name = "Estudos")), emptyList(), emptyList(), emptyList(),
            decks = listOf(Deck(id = 8, name = "Inglês")),
            cards = listOf(novo.copy(id = 50, deckId = 8, ease = 2.2, interval = 6, reps = 2, dueDay = d + 6)),
            courses = listOf(Course(id = 4, name = "Kotlin", areaId = 3, totalHours = 12.0, status = CourseStatus.Doing, startedDay = d - 5)),
            studySessions = listOf(StudySession(id = 2, courseId = 4, day = d, minutes = 45, note = "coroutines")),
            languages = listOf(LanguageEntry(id = 1, language = "Inglês", day = d, text = "Today I...", words = "dog = cachorro", minutes = 15)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 7)))
        assertTrue(back.hasStudy)
        assertEquals(1L, back.cards.single().deckId)
        assertEquals(2.2, back.cards.single().ease, 0.0001)
        assertEquals(d + 6, back.cards.single().dueDay)
        assertEquals(1L, back.courses.single().areaId)
        assertEquals(1L, back.studySessions.single().courseId)
        assertEquals("dog = cachorro", back.languages.single().words)
    }
}
