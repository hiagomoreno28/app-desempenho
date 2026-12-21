package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ForjaTest {
    private val zone = ZoneOffset.ofHours(-3)
    private fun ms(day: Int, h: Int, m: Int = 0) = LocalDate.of(2026, 12, day).atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun d(day: Int) = LocalDate.of(2026, 12, day).toEpochDay()
    private val items = listOf(
        Item(id = 1, name = "Academia", type = ItemType.YesNo, createdDay = 0),
        Item(id = 2, name = "Treino", type = ItemType.Counter, unit = "min", createdDay = 0),
        Item(id = 3, name = "Peso", type = ItemType.Number, unit = "kg", archived = true, createdDay = 0),
        Item(id = 4, name = "Leitura", type = ItemType.Counter, unit = "págs", createdDay = 0),
    )

    @Test fun escolheItensPeloNome() {
        assertEquals(Forja.Links(1, 2, 3), Forja.autoLinks(items))
        assertEquals(Forja.Links(null, null, null), Forja.autoLinks(items.drop(3)))
    }

    @Test fun treinoMarcaAcademiaEMinutos() {
        val w = listOf(
            Forja.Workout("Treino B", ms(4, 19, 0), ms(4, 19, 52), 18),
            Forja.Workout("Treino A", ms(3, 7, 0), ms(3, 8, 0), 20),
            Forja.Workout("Corrida", ms(3, 20, 0), ms(3, 20, 30), 0),
        )
        val out = Forja.merge(w, emptyList(), Forja.Links(1, 2, null), emptyMap(), zone)
        val gym4 = out.first { it.itemId == 1L && it.day == d(4) }
        assertEquals(1.0, gym4.value!!, 0.0)
        assertEquals("Treino B · 52 min", Forja.label(gym4))
        assertEquals(90.0, out.first { it.itemId == 2L && it.day == d(3) }.value!!, 0.0)
        assertEquals("Treino A + Corrida · 90 min", Forja.label(out.first { it.itemId == 2L && it.day == d(3) }))
    }

    @Test fun naoSobrescreveRegistroManual() {
        val w = listOf(Forja.Workout("Treino B", ms(4, 19), ms(4, 20), 10))
        val manual = mapOf(2L to mapOf(d(4) to Entry(2, d(4), 45.0)))
        val out = Forja.merge(w, emptyList(), Forja.Links(1, 2, null), manual, zone)
        assertTrue(out.none { it.itemId == 2L })
        assertEquals(1, out.size)
    }

    @Test fun releituraIgualNaoMudaNadaEPesoUsaOUltimo() {
        val w = listOf(Forja.Workout("Treino B", ms(4, 19), ms(4, 20), 10))
        val kg = listOf(Forja.Weight(ms(4, 7), 80.0), Forja.Weight(ms(4, 21), 79.4))
        val links = Forja.Links(1, null, 3)
        val first = Forja.merge(w, kg, links, emptyMap(), zone)
        assertEquals(79.4, first.first { it.itemId == 3L }.value!!, 0.0)
        assertEquals("79,4 kg", Forja.label(first.first { it.itemId == 3L }))
        val existing = first.groupBy { it.itemId }.mapValues { (_, l) -> l.associateBy { it.day } }
        assertTrue(Forja.merge(w, kg, links, existing, zone).isEmpty())
        assertNull(Forja.label(Entry(1, d(4), 1.0, note = "minha nota")))
    }

    @Test fun registroCorrigidoNaoVoltaNaReleitura() {
        val w = listOf(Forja.Workout("Treino B", ms(4, 19), ms(4, 20), 10))
        val existing = mapOf(
            1L to mapOf(d(4) to Entry(1, d(4), null, note = Forja.MANUAL)), // desmarcado
            2L to mapOf(d(4) to Entry(2, d(4), 45.0, note = Forja.MANUAL)),
        )
        assertTrue(existing.values.none { m -> m.values.any(Forja::isFromForja) })
        assertTrue(Forja.merge(w, emptyList(), Forja.Links(1, 2, null), existing, zone).isEmpty())
    }
}
