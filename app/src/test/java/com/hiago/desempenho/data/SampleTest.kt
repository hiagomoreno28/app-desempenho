package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SampleTest {
    private val today = LocalDate.of(2026, 12, 5).toEpochDay()

    @Test fun padraoTemAreasEItens() {
        val c = Defaults.content(today)
        assertEquals(5, c.areas.size)
        assertEquals(c.items.size, c.items.map { it.id }.toSet().size)
        assertTrue(c.items.all { it.areaId in c.areas.map { a -> a.id } })
        assertTrue(c.items.first { it.name == "Peso" }.archived)
    }

    @Test fun exemploTemNoveSemanasEInsights() {
        val c = Sample.content(today)
        assertEquals(c, Sample.content(today)) // sempre igual
        assertTrue(c.entries.all { it.day <= today && it.day > today - Sample.WEEKS * 7 })
        assertTrue(c.days >= Sample.WEEKS * 7 - 1)
        val data = Insights.Data(
            c.entries.groupBy { it.itemId }.mapValues { (_, l) -> l.associateBy { it.day } },
            c.entries.map { it.day }.toSet(),
        )
        val found = Insights.findings(c.items, data, today - 89, today)
        assertTrue("poucos padrões: ${found.size}", found.size >= 3)
        assertNotNull(Insights.bottleneck(found))
        assertEquals(10, c.moneyCategories.size)
        assertTrue(c.money.isNotEmpty() && c.money.all { it.day <= today })
        assertEquals(c.money.size, c.money.map { it.id }.toSet().size)
        assertTrue(c.wealth.all { it.day < today })
    }
}
