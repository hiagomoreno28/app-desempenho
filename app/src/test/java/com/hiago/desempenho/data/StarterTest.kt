package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterTest {
    private val today = 20_000L

    @Test fun padraoTemCincoAreas() {
        val d = Starter.defaults()
        assertEquals(listOf("saude", "trabalho", "estudos", "dinheiro", "disciplina"), d.keys.toList())
        assertTrue("academia" in d.getValue("saude"))
        assertTrue("alimentacao" !in d.getValue("saude"))
    }

    @Test fun conteudoDaEscolha() {
        val c = Starter.content(mapOf("estudos" to setOf("leitura"), "saude" to setOf("academia", "sono"), "relacoes" to emptySet()), today)
        // ordem dos pacotes, não da escolha
        assertEquals(listOf("Saúde", "Estudos", "Relações"), c.areas.map { it.name })
        assertEquals(listOf(1L, 2L, 3L), c.areas.map { it.id })
        assertEquals(listOf("Academia", "Sono", "Leitura"), c.items.map { it.name })
        assertEquals(listOf(1L, 2L, 3L), c.items.map { it.id })
        assertEquals(listOf(1L, 1L, 2L), c.items.map { it.areaId })
        val academia = c.items[0]
        assertEquals(Frequency.TimesPerWeek, academia.frequency)
        assertEquals(4, academia.timesPerWeek)
        val sono = c.items[1]
        assertEquals(ItemType.Counter, sono.type)
        assertEquals(Aggregation.Average, sono.aggregation)
        assertEquals(7.5, sono.goal!!, 0.0)
        assertEquals("págs", c.items[2].unit)
        assertTrue(c.items.all { it.createdDay == today })
        assertEquals(3, Starter.count(mapOf("a" to setOf("x", "y"), "b" to setOf("z"))))
    }

    @Test fun chavesUnicas() {
        val keys = Starter.packs.flatMap { p -> p.suggestions.map { it.key } }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(Starter.packs.size, Starter.packs.map { it.key }.toSet().size)
    }
}
