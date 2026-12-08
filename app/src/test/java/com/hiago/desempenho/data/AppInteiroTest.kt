package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppInteiroTest {
    @Test fun pinHashChecksAndNeverStoresPin() {
        val h = AppLock.hash("2580")
        assertFalse(h.contains("2580"))
        assertTrue(AppLock.check("2580", h))
        assertFalse(AppLock.check("2581", h))
        assertFalse(AppLock.check("2580", null))
        assertFalse(AppLock.check("2580", "lixo"))
        // sal diferente, hash diferente
        assertTrue(AppLock.hash("2580") != h)
    }

    @Test fun pinRules() {
        assertTrue(AppLock.validPin("1234"))
        assertTrue(AppLock.validPin("123456"))
        assertFalse(AppLock.validPin("123"))
        assertFalse(AppLock.validPin("12a4"))
    }

    @Test fun locksAfterOneMinuteAway() {
        assertTrue(AppLock.shouldLock(true, null, 1000))
        assertFalse(AppLock.shouldLock(true, 0, 59_000))
        assertTrue(AppLock.shouldLock(true, 0, 60_000))
        assertFalse(AppLock.shouldLock(false, null, 0))
    }

    @Test fun waitGrowsAfterFailures() {
        assertEquals(0, AppLock.waitMs(4))
        assertEquals(30_000, AppLock.waitMs(5))
        assertEquals(60_000, AppLock.waitMs(10))
        assertEquals(600_000, AppLock.waitMs(100))
    }

    @Test fun globalSearchIgnoresAccentsAndGroups() {
        val input = GlobalSearch.Input(
            areas = listOf(Area(id = 1, name = "Saúde")),
            items = listOf(Item(id = 5, areaId = 1, name = "Leitura", createdDay = 0), Item(id = 6, name = "Água", createdDay = 0)),
            books = listOf(Book(id = 2, title = "Meditações", author = "Marco Aurélio", addedDay = 0)),
            bookNotes = listOf(BookNote(id = 3, bookId = 2, day = 10, text = "o que dependia de mim, a leitura", page = 41)),
            notes = listOf(DayNote(day = 20, free = "retomei a leitura antes de dormir")),
            money = listOf(MoneyEntry(id = 7, day = 30, amount = 89.9, description = "Livraria leitura")),
            tasks = listOf(Task(id = 8, title = "Terminar leitura do relatório", createdDay = 0)),
        )
        val hits = GlobalSearch.search("LEITURA", input)
        assertEquals(
            listOf(GlobalSearch.Group.Items, GlobalSearch.Group.Books, GlobalSearch.Group.Diary, GlobalSearch.Group.Money, GlobalSearch.Group.Tasks),
            hits.map { it.group }.distinct(),
        )
        assertEquals("Saúde", hits.first().subtitle)
        assertEquals(-89.9, hits.first { it.group == GlobalSearch.Group.Money }.amount!!, 0.001)
        assertEquals(GlobalSearch.Target.Book(2), hits.first { it.title.startsWith("“") }.target)

        assertEquals(1, GlobalSearch.search("meditacoes", input).size)
        assertEquals(1, GlobalSearch.search("agua", input).size)
        assertTrue(GlobalSearch.search("a", input).isEmpty())
    }
}
