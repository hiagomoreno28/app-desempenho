package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DisciplineTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()
    private val seg = d(2026, 11, 30)

    @Test fun placarPonderado() {
        val leitura = Item(id = 1, name = "Leitura", createdDay = 0)
        val academia = Item(id = 2, name = "Academia", frequency = Frequency.TimesPerWeek, timesPerWeek = 4, createdDay = 0)
        val entries = mapOf(
            1L to (0..6).filter { it != 3 }.associate { (seg + it) to Entry(1, seg + it, 1.0) },
            2L to listOf(0, 2, 4).associate { (seg + it) to Entry(2, seg + it, 1.0) },
        )
        val reviews = (0..6).map { Review(seg + it, ReviewKind.Evening, good = "x") } + Review(seg, ReviewKind.Morning, intention = "y")
        val w = Discipline.week(listOf(leitura, academia), entries, reviews, budgetShare = 1.0, start = seg, today = seg + 6)
        val byLabel = w.parts.associateBy { it.label }
        // hábitos: leitura 6/7, academia 3/4
        assertEquals((6.0 / 7 + 0.75) / 2, byLabel.getValue("Hábitos cumpridos").value, 1e-9)
        assertEquals(0.75, byLabel.getValue("Treinos").value, 1e-9)
        assertEquals("3 de 4", byLabel.getValue("Treinos").detail)
        assertEquals(8.0 / 14, byLabel.getValue("Revisões feitas").value, 1e-9)
        val expected = (((6.0 / 7 + 0.75) / 2) * 40 + 0.75 * 25 + 8.0 / 14 * 20 + 15) / 100 * 100
        assertEquals(Math.round(expected).toInt(), w.score)
    }

    @Test fun semAcademiaNemOrcamentoOPesoSeRedistribui() {
        val w = Discipline.week(emptyList(), emptyMap(), listOf(Review(seg, ReviewKind.Morning, intention = "a")), null, seg, seg)
        assertEquals(listOf("Revisões feitas"), w.parts.map { it.label })
        assertEquals(50, w.score)
        assertNull(Discipline.week(emptyList(), emptyMap(), emptyList(), null, seg, seg - 1).score)
    }

    @Test fun orcamentoNoRitmo() {
        val cats = listOf(MoneyCategory(id = 1, name = "A", budget = 3100.0))
        val dez = java.time.YearMonth.of(2026, 12)
        val ok = Money.summary(listOf(MoneyEntry(day = d(2026, 12, 2), amount = 900.0, categoryId = 1)), cats, dez, d(2026, 12, 10))
        assertEquals(1.0, Discipline.budgetShare(ok)!!, 1e-9)
        val alto = Money.summary(listOf(MoneyEntry(day = d(2026, 12, 2), amount = 1500.0, categoryId = 1)), cats, dez, d(2026, 12, 10))
        assertEquals(0.5, Discipline.budgetShare(alto)!!, 1e-9)
        assertNull(Discipline.budgetShare(Money.summary(emptyList(), emptyList(), dez, d(2026, 12, 10))))
    }
}
