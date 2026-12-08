package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CorpoMenteTest {
    private val today = LocalDate.of(2026, 12, 8).toEpochDay()

    @Test fun treinoResumoEComparacao() {
        val w1 = Workout(id = 1, day = today - 70, name = "A")
        val w2 = Workout(id = 2, day = today - 7, name = "A")
        val w3 = Workout(id = 3, day = today, name = "A")
        val sets = listOf(
            WorkoutSet(1, 1, "Supino reto", 0, 8, 50.0),
            WorkoutSet(2, 2, "Supino reto", 0, 8, 60.0),
            WorkoutSet(3, 3, "Supino reto", 0, 8, 62.5),
            WorkoutSet(4, 3, "Supino reto", 1, 8, 62.5),
            WorkoutSet(5, 3, "Supino reto", 2, 6, 62.5),
            WorkoutSet(6, 3, "Tríceps corda", 3, 12, 30.0),
        )
        val today3 = sets.filter { it.workoutId == 3L }
        assertEquals(listOf("Supino reto", "Tríceps corda"), Train.exercises(today3))
        val line = Train.line("Supino reto", today3)!!
        assertEquals("3 × 8 · 62,5 kg", line.text)
        val prev = Train.previous("Supino reto", listOf(w1, w2, w3), sets, today)
        assertEquals(60.0, prev!!.top, 1e-9)
        assertEquals("+2,5", Train.delta(line, prev))
        assertNull(Train.delta(Train.line("Tríceps corda", today3)!!, Train.previous("Tríceps corda", listOf(w1, w2, w3), sets, today)))
        assertEquals("Supino: 50 → 62,5 kg em 10 semanas", Train.bestProgress(listOf(w1, w2, w3), sets, today)!!.text)
        assertEquals(8 * 62.5 * 2 + 6 * 62.5 + 12 * 30.0, Train.volume(today3), 1e-9)
    }

    @Test fun pesoEMedidas() {
        val list = listOf(
            BodyMeasure(today, weight = 81.4, waist = 86.0),
            BodyMeasure(today - 30, weight = 83.2),
            BodyMeasure(today - 60, weight = 84.0, arm = 35.0),
        )
        assertEquals(today to 81.4, Measures.latest(list, Measures.Kind.Weight))
        assertEquals(35.0, Measures.latest(list, Measures.Kind.Arm)!!.second, 1e-9)
        assertEquals(-1.8, Measures.weightChange(list, today)!!, 1e-9)
        assertNull(Measures.weightChange(listOf(BodyMeasure(today, weight = 80.0)), today))
    }

    @Test fun praticaDoDiaNaoRepete() {
        val first = Practices.ofDay(today, emptyList())
        val done = listOf(StoicPractice(day = today - 1, exercise = first.key))
        assertNotEquals(first.key, Practices.ofDay(today, done).key)
        assertEquals(14, Practices.all.size)
        assertEquals(14, Practices.all.map { it.key }.distinct().size)
    }

    @Test fun destaqueNaFraseDoDia() {
        val book = Book(id = 1, title = "Meditações", author = "Marco Aurélio", pages = 254, addedDay = 0)
        val notes = listOf(BookNote(id = 1, bookId = 1, day = 0, kind = NoteKind.Quote, text = "Você tem poder sobre sua mente", page = 112, daily = true))
        assertNull(DailyQuote.highlightOf(today, notes, listOf(book), DailyQuote.Mix.Stoic))
        assertEquals("Meditações", DailyQuote.highlightOf(today, notes, listOf(book), DailyQuote.Mix.Mine)!!.book!!.title)
        val both = (0L..3L).map { DailyQuote.highlightOf(today + it, notes, listOf(book), DailyQuote.Mix.Both) }
        assertEquals(2, both.count { it != null }) // alterna dia sim, dia não
        assertNull(DailyQuote.highlightOf(today, notes.map { it.copy(daily = false) }, listOf(book), DailyQuote.Mix.Mine))
    }

    @Test fun buscaNoDiario() {
        val notes = listOf(DayNote(today - 10, free = "A ansiedade antes da reunião passou quando separei o que dependia de mim."))
        val moods = listOf(MoodLog(today - 10, 2), MoodLog(today - 1, 5))
        val reviews = listOf(Review(today - 1, ReviewKind.Evening, good = "Reunião boa, falei com calma"))
        val all = DiarySearch.search("reuniao", DiarySearch.MoodFilter.All, reviews, notes, moods, emptyList(), emptyList())
        assertEquals(2, all.size)
        assertEquals(today - 1, all[0].day) // mais novo primeiro
        val low = DiarySearch.search("reunião", DiarySearch.MoodFilter.Low, reviews, notes, moods, emptyList(), emptyList())
        assertEquals(1, low.size)
        assertEquals(2, low[0].mood)
        assertTrue(low[0].snippet.contains("reunião"))
        assertEquals("Nota do dia", low[0].source)
        assertEquals(1, DiarySearch.search("", DiarySearch.MoodFilter.High, reviews, notes, moods, emptyList(), emptyList()).size)
        assertEquals("…ab…", DiarySearch.snippet("xxxxabyyyy", "ab", 0).let { it })
    }

    @Test fun treinoNoBackup() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            workouts = listOf(Workout(id = 5, day = today, name = "Treino A")),
            workoutSets = listOf(WorkoutSet(id = 9, workoutId = 5, exercise = "Supino", position = 0, reps = 8, weight = 62.5)),
            measures = listOf(BodyMeasure(today, weight = 81.4, fat = 18.0)),
            practices = listOf(StoicPractice(id = 3, day = today, exercise = "cima", note = "menor do que parecia")),
            bookNotes = listOf(BookNote(id = 1, day = today, text = "trecho", daily = true)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 8)))
        assertEquals(1, back.workouts.size)
        assertEquals(back.workouts[0].id, back.workoutSets[0].workoutId)
        assertEquals(62.5, back.workoutSets[0].weight, 1e-9)
        assertEquals(c.measures, back.measures)
        assertEquals("menor do que parecia", back.practices[0].note)
        assertTrue(back.bookNotes[0].daily)
    }
}
