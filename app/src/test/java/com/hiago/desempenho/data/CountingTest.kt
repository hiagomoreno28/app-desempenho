package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CountingTest {
    private val d = LocalDate.of(2026, 12, 9).toEpochDay() // quarta

    private fun item(id: Long, name: String, unit: String, type: ItemType = ItemType.Counter, agg: Aggregation = Aggregation.Sum, area: Long? = 1) =
        Item(id = id, areaId = area, name = name, type = type, unit = unit, aggregation = agg, createdDay = d - 30, position = id.toInt())

    private val items = listOf(
        item(1, "Treino", "min"), item(2, "Meditação", "min"), item(3, "Leitura", "págs"),
        item(4, "Estudo", "h"), item(5, "Peso", "kg", ItemType.Number, Aggregation.Last), item(6, "Humor", "", ItemType.Rating),
    )

    @Test fun opcoes() {
        assertEquals(listOf(1L, 2L, 4L), Counting.options(items, Counting.Kind.Breath).map { it.id })
        assertEquals(listOf(1L, 2L, 3L, 4L), Counting.options(items, Counting.Kind.Reading).map { it.id })
        assertTrue(Counting.isPages("Páginas"))
        assertFalse(Counting.isPages("kg"))
    }

    @Test fun escolha() {
        assertEquals(2L, Counting.pick(items, Counting.Kind.Breath, null)) // pelo nome
        assertEquals(3L, Counting.pick(items, Counting.Kind.Reading, null))
        assertEquals(4L, Counting.pick(items, Counting.Kind.Breath, 4)) // o escolhido
        assertEquals(null, Counting.pick(items, Counting.Kind.Breath, 0)) // não contar
        assertEquals(2L, Counting.pick(items, Counting.Kind.Breath, 3)) // págs não vale para respiração
        assertEquals(null, Counting.pick(listOf(item(1, "Treino", "min")), Counting.Kind.Breath, null)) // nada com o nome
    }

    @Test fun quantidade() {
        assertEquals(10.0, Counting.amount(item(2, "M", "min"), 10.0, 0)!!, 1e-9)
        assertEquals(0.5, Counting.amount(item(4, "E", "h"), 30.0, 0)!!, 1e-9)
        assertEquals(12.0, Counting.amount(item(3, "L", "págs"), 20.0, 12)!!, 1e-9)
        assertEquals(null, Counting.amount(item(3, "L", "págs"), 20.0, 0)) // sessão sem páginas
        assertEquals(null, Counting.amount(item(5, "P", "kg"), 20.0, 3))
        assertEquals(1.33, Counting.add(1.0, 1.0 / 3), 1e-9)
    }
}
