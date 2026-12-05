package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class InsightsTest {
    private val today = LocalDate.of(2026, 12, 3).toEpochDay()
    private val sono = Item(id = 1, name = "Sono", type = ItemType.Counter, aggregation = Aggregation.Average, unit = "h", createdDay = today - 60)
    private val prod = Item(id = 2, name = "Produtividade", type = ItemType.Rating, aggregation = Aggregation.Average, createdDay = today - 60)
    private val peso = Item(id = 3, name = "Peso", type = ItemType.Number, aggregation = Aggregation.Last, createdDay = today - 60)

    /** Sono alterna entre 5,5 e 8 h; a produtividade do dia seguinte acompanha. */
    private fun data(days: Int): Insights.Data {
        val s = mutableMapOf<Long, Entry>()
        val p = mutableMapOf<Long, Entry>()
        for (k in days downTo 0) {
            val d = today - k
            val h = if ((k / 3) % 2 == 0) 8.0 else 5.5
            s[d] = Entry(1, d, h)
            val prev = s[d - 1]?.value
            p[d] = Entry(2, d, if (prev == null) 3.0 else if (prev >= 7) 4.0 else 2.0)
        }
        return Insights.Data(mapOf(1L to s, 2L to p), (s.keys + p.keys).toSet())
    }

    @Test fun achaOPadraoComAtraso() {
        val d = data(40)
        val f = Insights.findings(listOf(sono, prod, peso), d, today - 29, today)
        val best = f.first { it.x.id == 1L && it.y.id == 2L }
        assertTrue(best.lag)
        assertTrue(best.r > 0.5)
        assertEquals(Insights.Strength.Strong, Insights.strength(best.r))
        assertTrue(best.meanHigh > best.meanLow)
        // peso (último valor) nunca entra
        assertTrue(f.none { it.x.id == 3L || it.y.id == 3L })
        val g = Insights.bottleneck(f)
        assertNotNull(g)
        assertEquals(1L, g!!.x.id)
    }

    @Test fun poucosDiasNaoMostraNada() {
        val d = data(6)
        assertNull(Insights.split(sono, prod, true, d, today - 29, today))
        assertTrue(Insights.findings(listOf(sono, prod), d, today - 29, today).isEmpty())
    }
}
