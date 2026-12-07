package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StoicTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()

    @Test fun frasesTemIdsUnicosETodasAsVirtudes() {
        assertEquals(Stoic.quotes.size, Stoic.quotes.map { it.id }.toSet().size)
        Stoic.Virtue.entries.forEach { v -> assertTrue(v.label, Stoic.quotes.count { it.virtue == v } >= 7) }
        assertTrue(Stoic.quotes.all { it.text.isNotBlank() && it.source.isNotBlank() })
    }

    @Test fun virtudeMudaPorSemanaEFraseMudaPorDia() {
        val seg = d(2026, 12, 7)
        // a semana inteira tem a mesma virtude
        assertTrue((0..6).all { Stoic.virtueOf(seg + it) == Stoic.virtueOf(seg) })
        // as quatro aparecem em quatro semanas seguidas
        assertEquals(4, (0..3).map { Stoic.virtueOf(seg + 7L * it) }.toSet().size)
        // a frase do dia é da virtude da semana, estável, e muda de um dia para o outro
        val q = Stoic.quoteOf(seg)
        assertEquals(Stoic.virtueOf(seg), q.virtue)
        assertEquals(q, Stoic.quoteOf(seg))
        assertTrue(Stoic.quoteOf(seg + 1) != q)
        assertEquals(seg, Stoic.weekStart(d(2026, 12, 13)))
    }

    @Test fun backupLevaOEstoico() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            reviews = listOf(
                Review(d(2026, 12, 7), ReviewKind.Morning, intention = "Estudar", obstacle = "Celular", response = "Gaveta"),
                Review(d(2026, 12, 7), ReviewKind.Evening, good = "Estudei", outcome = ObstacleOutcome.Partly, savedAt = 99),
            ),
            favorites = listOf(FavoriteQuote(11, d(2026, 12, 7))),
            control = listOf(ControlNote(5, d(2026, 12, 6), "Prazo", "Avisar", "Decisão do chefe")),
            weekly = listOf(WeeklyReview(d(2026, 11, 30), "Treinei 4x", "Celular", "Gaveta", 78)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 7)))
        assertEquals(c.reviews, back.reviews)
        assertEquals(c.favorites, back.favorites)
        assertEquals("Decisão do chefe", back.control.single().notMine)
        assertEquals(c.weekly, back.weekly)
        assertTrue(back.hasStoic)
    }

    @Test fun desafiosViramHabitosNaArea() {
        val items = Stoic.challengeItems(setOf("Banho frio", "Jejum de 16 h", "Inexistente"), areaId = 9, today = 100, startPosition = 5)
        assertEquals(listOf("Banho frio", "Jejum de 16 h"), items.map { it.name })
        assertTrue(items.all { it.areaId == 9L && it.type == ItemType.YesNo && it.createdDay == 100L })
        assertEquals(Frequency.TimesPerWeek, items[1].frequency)
        assertEquals(1, items[1].timesPerWeek)
        assertEquals(listOf(5, 6), items.map { it.position })
    }

    @Test fun gradeDaVida() {
        val life = Stoic.life(d(1999, 3, 10), d(2026, 12, 7))!!
        assertEquals(27, life.years)
        assertEquals(((d(2026, 12, 7) - d(2026, 3, 10)) / 7).toInt(), life.weekOfYear)
        assertEquals((d(2026, 12, 7) - d(1999, 3, 10)) / 7, life.weeksLived)
        assertEquals(80 * 52L - life.weeksLived, life.weeksLeft)
        assertEquals(null, Stoic.life(d(2027, 1, 1), d(2026, 12, 7)))
        // no dia do aniversário começa a linha nova
        assertEquals(0, Stoic.life(d(2000, 12, 7), d(2026, 12, 7))!!.weekOfYear)
    }
}
