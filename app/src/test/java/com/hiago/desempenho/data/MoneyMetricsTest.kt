package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoneyMetricsTest {
    private fun d(day: Int) = LocalDate.of(2026, 12, day).toEpochDay()
    private val cats = listOf(MoneyCategory(id = 1, name = "Moradia", budget = 1240.0), MoneyCategory(id = 2, name = "Alimentação", budget = 620.0))
    private val rec = listOf(Recurring(id = 1, name = "Aluguel", amount = 1240.0, categoryId = 1, dayOfMonth = 5))

    @Test fun limiteDiarioDescontaContasFixas() {
        assertEquals(20.0, MoneyMetrics.dailyLimit(cats, rec, d(4))!!, 0.0001)
        assertNull(MoneyMetrics.dailyLimit(cats.map { it.copy(budget = null) }, rec, d(4)))
    }

    @Test fun gastoDoDiaEDentroDoOrcamento() {
        val money = listOf(
            MoneyEntry(id = 1, day = d(1), amount = 15.0, categoryId = 2),
            MoneyEntry(id = 2, day = d(1), amount = 10.0, categoryId = 2),
            MoneyEntry(id = 3, day = d(3), amount = 12.0, categoryId = 2),
            MoneyEntry(id = 4, day = d(5), amount = 1240.0, categoryId = 1, recurringId = 1),
            MoneyEntry(id = 5, day = d(2), kind = MoneyKind.Income, amount = 3000.0),
        )
        val r = MoneyMetrics.build(money, cats, rec, areaId = 2, today = d(5))
        assertEquals(listOf(MoneyMetrics.SPENT_ID, MoneyMetrics.WITHIN_ID), r.items.map { it.id })
        val spent = r.entries.getValue(MoneyMetrics.SPENT_ID)
        assertEquals(listOf(25.0, 0.0, 12.0, 0.0, 0.0), (1..5).map { spent.getValue(d(it)).value })
        val within = r.entries.getValue(MoneyMetrics.WITHIN_ID)
        assertEquals(setOf(d(2), d(3), d(4), d(5)), within.keys)
        assertTrue(r.items.all { it.areaId == 2L && MoneyMetrics.isVirtual(it.id) })
        assertEquals(20.0, Stats.goalFor(r.items[0], 1)!!, 0.0001)
    }

    @Test fun semLancamentosNaoCriaMetricas() {
        assertTrue(MoneyMetrics.build(emptyList(), cats, rec, null, d(5)).items.isEmpty())
    }

    @Test fun porDiaReservaContaFixaQueVaiVencer() {
        val dez = java.time.YearMonth.of(2026, 12)
        val antes = Money.summary(emptyList(), cats, dez, d(1), rec)
        assertEquals(1240.0, antes.upcoming, 0.0001)
        assertEquals(20.0, antes.perDay!!, 0.0001) // igual ao limite do dia em Hoje
        val paga = listOf(MoneyEntry(id = 1, day = d(1), amount = 1240.0, categoryId = 1, recurringId = 1))
        val depois = Money.summary(paga, cats, dez, d(1), rec)
        assertEquals(0.0, depois.upcoming, 0.0001)
        assertEquals(20.0, depois.perDay!!, 0.0001)
        assertTrue(!MoneyMetrics.isVariable(paga[0]))
    }
}
