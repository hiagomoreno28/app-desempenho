package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NudgesTest {
    private val d = LocalDate.of(2026, 12, 9).toEpochDay() // quarta
    private val monday = LocalDate.of(2026, 12, 7).toEpochDay()

    private fun item(id: Long, name: String = "i$id") = Item(id = id, name = name, createdDay = d - 30, position = id.toInt())

    @Test fun pendentes() {
        val items = listOf(
            item(1, "Academia"),
            item(2, "Leitura").copy(type = ItemType.Counter, goal = 20.0),
            item(3).copy(frequency = Frequency.Weekdays, weekdays = 0b0000001), // só segunda
            item(4).copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 2),
            item(5).copy(archived = true),
            item(6, "Meditar"),
            item(7).copy(createdDay = d + 1),
        )
        val entries = listOf(
            Entry(1, d, 1.0),
            Entry(2, d, 10.0), // abaixo da meta diária: ainda pendente
            Entry(4, monday, 1.0), Entry(4, monday + 1, 1.0), // já fez 2x na semana
            Entry(6, d, null, skipped = true),
        )
        assertEquals(listOf(2L), Nudges.pendingHabits(items, entries, d).map { it.id })
        assertEquals(listOf(1L, 2L, 3L, 4L, 6L), Nudges.pendingHabits(items, emptyList(), monday).map { it.id })
    }

    @Test fun nomes() {
        val l = listOf(item(1, "A"), item(2, "B"), item(3, "C"), item(4, "D"))
        assertEquals("", Nudges.names(emptyList()))
        assertEquals("A", Nudges.names(l.take(1)))
        assertEquals("A e B", Nudges.names(l.take(2)))
        assertEquals("A, B e mais 2", Nudges.names(l))
    }

    @Test fun revisaoELeitura() {
        assertTrue(Nudges.eveningDone(listOf(Review(d, ReviewKind.Evening)), d))
        assertFalse(Nudges.eveningDone(listOf(Review(d, ReviewKind.Morning), Review(d - 1, ReviewKind.Evening)), d))
        assertTrue(Nudges.readToday(listOf(ReadingSession(day = d, seconds = 600)), d))
        assertFalse(Nudges.readToday(listOf(ReadingSession(day = d - 1, seconds = 600)), d))
    }

    @Test fun silencioDaNoite() {
        val sleep = 23 * 60; val wake = 6 * 60 + 30
        assertTrue(Nudges.quiet(23 * 60 + 30, sleep, wake))
        assertTrue(Nudges.quiet(2 * 60, sleep, wake))
        assertFalse(Nudges.quiet(6 * 60 + 30, sleep, wake))
        assertFalse(Nudges.quiet(12 * 60, sleep, wake))
        assertTrue(Nudges.quiet(3 * 60, 1 * 60, 7 * 60)) // dorme depois da meia-noite
        assertFalse(Nudges.quiet(23 * 60, 1 * 60, 7 * 60))
        assertFalse(Nudges.quiet(5, 0, 0))
    }
}
