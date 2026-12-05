package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PainelTest {
    private val json = """
    { "app": "painel-vida", "versao": 2,
      "dias": {
        "2026-11-02": { "m": { "treino_min": 45, "sono_q": 7, "aporte": 500, "x_velho": 3 }, "notes": ["dia bom", { "t": "treino cedo" }] },
        "2026-11-03": { "m": { "treino_min": 30, "sono_q": 4 }, "notes": [] }
      },
      "config": {
        "areas": [ { "k": "saude", "n": "Saúde", "c": 0 }, { "k": "financas", "n": "Trabalho e finanças", "c": 1, "hidden": true } ],
        "metrics": [
          { "k": "treino_min", "a": "saude", "n": "Treino", "u": "min", "agg": "sum", "goal": 240, "dir": 1, "base": 1, "in": "step", "st": 5, "pr": [30, 45, 60] },
          { "k": "sono_q", "a": "saude", "n": "Qualidade do sono", "u": "/5", "agg": "avg", "goal": 4, "dir": 1, "in": "scale" },
          { "k": "peso", "a": "saude", "n": "Peso", "u": "kg", "agg": "last", "goal": 80, "dir": 0, "in": "num" },
          { "k": "aporte", "a": "financas", "n": "Aportes", "u": "R$", "agg": "sum", "dir": 1, "in": "num" }
        ] } }
    """.trimIndent()

    @Test fun leAreasItensERegistros() {
        val c = Backup.fromJson(json)
        assertEquals("painel-vida", c.origin)
        assertEquals(listOf("Saúde", "Trabalho e finanças"), c.areas.map { it.name })
        assertTrue(c.areas[1].hidden)
        val treino = c.items.first { it.name == "Treino" }
        assertEquals(ItemType.Counter, treino.type)
        assertEquals(240.0, treino.goal!!, 0.0)
        assertTrue(treino.goalWeekly)
        assertEquals(5.0, treino.step, 0.0)
        assertEquals("30,45,60", treino.shortcuts)
        assertTrue(treino.bottleneck)
        assertEquals(LocalDate.of(2026, 11, 2).toEpochDay(), treino.createdDay)

        val sono = c.items.first { it.name == "Qualidade do sono" }
        assertEquals(ItemType.Rating, sono.type)
        assertFalse(sono.goalWeekly)
        assertFalse(sono.bottleneck)
        assertEquals("", sono.unit)

        val peso = c.items.first { it.name == "Peso" }
        assertEquals(null, peso.goal) // "último valor" não tem meta
        assertEquals(BetterWhen.Neutral, peso.betterWhen)

        assertTrue(c.items.first { it.name == "Aportes" }.archived) // dinheiro fica guardado
        assertTrue(c.items.first { it.name == "x_velho" }.archived) // métrica sem configuração não se perde

        assertEquals(6, c.entries.size)
        val d1 = LocalDate.of(2026, 11, 2).toEpochDay()
        assertEquals(5.0, c.entries.first { it.itemId == sono.id && it.day == d1 }.value!!, 0.0) // nota limitada a 5
        assertEquals(1, c.dayNotes.size)
        assertEquals("dia bom\ntreino cedo", c.dayNotes[0].free)
        assertEquals(2, c.days)
    }

    @Test fun voltaPeloBackupDoApp() {
        val c = Backup.fromJson(json)
        val again = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 5)))
        assertEquals(c.items.map { it.name }, again.items.map { it.name })
        assertEquals(c.entries.size, again.entries.size)
        assertEquals("dia bom\ntreino cedo", again.dayNotes[0].free)
    }
}
