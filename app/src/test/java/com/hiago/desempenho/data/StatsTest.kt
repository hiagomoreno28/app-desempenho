package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    private val today = LocalDate.of(2026, 12, 3).toEpochDay() // quinta
    private val ws = LocalDate.of(2026, 11, 30).toEpochDay() // segunda

    private fun entries(vararg pairs: Pair<Long, Double>) = pairs.associate { (d, v) -> d to Entry(1, d, v) }

    @Test fun contadorSomaNaSemana() {
        val item = Item(id = 1, name = "Estudo", type = ItemType.Counter, goal = 240.0, goalWeekly = true, createdDay = ws - 30)
        val m = entries(ws to 30.0, ws + 1 to 45.0, ws - 1 to 99.0)
        assertEquals(75.0, Stats.periodValue(item, m, ws, ws + 6)!!, 0.0)
        assertEquals(240.0, Stats.goalFor(item, 7)!!, 0.0)
        assertEquals(1028.57, Stats.goalFor(item, 30)!!, 0.01)
        assertEquals(listOf(99.0, 75.0), Stats.series(item, m, today, 2))
    }

    @Test fun mediaEUltimo() {
        val peso = Item(id = 1, name = "Peso", type = ItemType.Number, aggregation = Aggregation.Last, createdDay = ws)
        val m = entries(ws to 80.0, ws + 2 to 79.0)
        assertEquals(79.0, Stats.periodValue(peso, m, ws, today)!!, 0.0)
        val sono = peso.copy(aggregation = Aggregation.Average)
        assertEquals(79.5, Stats.periodValue(sono, m, ws, today)!!, 0.0)
        assertNull(Stats.periodValue(sono, m, ws - 10, ws - 1))
    }

    @Test fun simNaoContaDiasFeitos() {
        val h = Item(id = 1, name = "Ler", createdDay = ws - 30)
        val m = entries(ws to 1.0, ws + 1 to 1.0)
        assertEquals(2.0, Stats.periodValue(h, m, ws, today)!!, 0.0)
        assertEquals(7.0, Stats.goalFor(h, 7)!!, 0.0)
        assertEquals(2.0, Stats.goalFor(h.copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 2), 7)!!, 0.0)
    }

    @Test fun variacaoEMelhorSemana() {
        val item = Item(id = 1, name = "Estudo", type = ItemType.Counter, createdDay = ws - 30)
        val m = entries(ws to 60.0, ws - 7 to 30.0, ws - 14 to 90.0)
        assertEquals(ws - 14 to 90.0, Stats.bestWeek(item, m, today))
        // últimos 7 dias (sex 27/11 a qui 03/12): 60; 7 anteriores (sex 20 a qui 26): 30
        assertEquals(30.0, Stats.change(item, m, today, 7)!!, 0.0)
        assertEquals(true, Stats.isBetter(item, 30.0))
        assertEquals(false, Stats.isBetter(item.copy(betterWhen = BetterWhen.Lower), 30.0))
    }
}

class ScoreTest {
    private val today = LocalDate.of(2026, 12, 3).toEpochDay()

    @Test fun pontuacaoComoNoPainel() {
        // treino 240 min/semana, sono média 7,5 h, peso sem meta (fica de fora)
        val treino = Item(id = 1, name = "Treino", type = ItemType.Counter, goal = 240.0, goalWeekly = true, createdDay = today - 30)
        val sono = Item(id = 2, name = "Sono", type = ItemType.Counter, aggregation = Aggregation.Average, goal = 7.5, createdDay = today - 30)
        val peso = Item(id = 3, name = "Peso", type = ItemType.Number, aggregation = Aggregation.Last, createdDay = today - 30)
        val from = today - 6
        val entries = mapOf(
            1L to mapOf(from to Entry(1, from, 60.0), from + 1 to Entry(1, from + 1, 60.0)), // 120 de 240 → 0,5
            2L to mapOf(from to Entry(2, from, 7.5), from + 1 to Entry(2, from + 1, 6.0)), // média 6,75 / 7,5 → 0,9
            3L to mapOf(from to Entry(3, from, 80.0)),
        )
        val days = setOf(from, from + 1)
        assertEquals(70, Stats.score(listOf(treino, sono, peso), entries, days, from, today))
        assertNull(Stats.score(listOf(treino), entries, emptySet(), from, today))
    }

    @Test fun menorEhMelhor() {
        val tela = Item(id = 1, name = "Tela", type = ItemType.Counter, goal = 2.0, aggregation = Aggregation.Average,
            betterWhen = BetterWhen.Lower, createdDay = today - 30)
        val m = mapOf(today to Entry(1, today, 4.0))
        assertEquals(0.5, Stats.goalRatio(tela, m, today, today)!!, 0.0001)
    }
}
