package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    // 2026-12-03 é uma quinta-feira
    private val today = LocalDate.of(2026, 12, 3).toEpochDay()
    private val habit = Item(id = 1, name = "Ler", createdDay = today - 60)

    private fun yes(vararg days: Long) = days.associateWith { Entry(1, it, 1.0) }

    @Test fun sequenciaAteHoje() {
        assertEquals(3, Logic.currentStreak(habit, yes(today, today - 1, today - 2, today - 4), today))
    }

    @Test fun hojeAindaNaoFeitoNaoQuebra() {
        assertEquals(2, Logic.currentStreak(habit, yes(today - 1, today - 2), today))
    }

    @Test fun puladoNaoQuebraNemConta() {
        val m = yes(today, today - 2).toMutableMap()
        m[today - 1] = Entry(1, today - 1, null, skipped = true)
        assertEquals(2, Logic.currentStreak(habit, m, today))
    }

    @Test fun diaForaDaProgramacaoNaoQuebra() {
        // só segunda (bit 0) e quarta (bit 2); hoje é quinta
        val item = habit.copy(frequency = Frequency.Weekdays, weekdays = 0b101)
        val wed = today - 1
        val mon = today - 3
        assertEquals(2, Logic.currentStreak(item, yes(wed, mon), today))
        assertFalse(Logic.isScheduled(item, today))
        assertTrue(Logic.isScheduled(item, wed))
    }

    @Test fun melhorSequencia() {
        assertEquals(3, Logic.bestStreak(habit, yes(today - 10, today - 9, today - 8, today - 2, today - 1), today))
    }

    @Test fun vezesPorSemana() {
        val item = habit.copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 2)
        val ws = Logic.weekStart(today)
        assertEquals(LocalDate.of(2026, 11, 30).toEpochDay(), ws)
        val m = yes(ws, ws + 1, ws - 7, ws - 5, ws - 14)
        assertEquals(2, Logic.timesThisWeek(item, m, today))
        // semana atual (2) e a anterior (2) batidas; a de antes só 1
        assertEquals(2, Logic.currentStreak(item, m, today))
    }

    @Test fun contadorComMetaDiaria() {
        val c = habit.copy(type = ItemType.Counter, goal = 60.0, step = 5.0)
        assertFalse(Logic.isHandled(c, Entry(1, today, 45.0)))
        assertTrue(Logic.isHandled(c, Entry(1, today, 60.0)))
        val weekly = c.copy(goalWeekly = true, goal = 240.0)
        assertTrue(Logic.isHandled(weekly, Entry(1, today, 30.0)))
        assertEquals(0.0, Logic.stepped(5.0, 5.0, -2), 0.0)
        assertEquals(50.0, Logic.stepped(45.0, 5.0, 1), 0.0)
    }

    @Test fun somaDaSemana() {
        val ws = Logic.weekStart(today)
        val m = mapOf(
            ws to Entry(1, ws, 30.0),
            ws + 2 to Entry(1, ws + 2, 45.0),
            ws - 1 to Entry(1, ws - 1, 99.0),
        )
        assertEquals(75.0, Logic.sumThisWeek(m, today), 0.0)
    }

    @Test fun sequenciaDeRegistro() {
        assertEquals(2, Logic.loggingStreak(setOf(today - 1, today - 2, today - 4), today))
        assertEquals(1, Logic.loggingStreak(setOf(today), today))
        assertEquals(0, Logic.loggingStreak(emptySet(), today))
    }

    @Test fun taxaIgnoraPulados() {
        val item = habit.copy(createdDay = today - 3)
        val m = yes(today - 3, today - 2).toMutableMap()
        m[today - 1] = Entry(1, today - 1, null, skipped = true)
        // dias contados: -3, -2 (feitos); -1 pulado sai; hoje não feito sai
        assertEquals(1f, Logic.rate(item, m, today), 0.001f)
    }

    @Test fun corAntigaViraIndice() {
        assertEquals(1, colorIndexFromArgb(0xFF4EA8FF))
        assertEquals(2, colorIndexFromArgb(0xFF8A5CD6))
        assertEquals(0, colorIndexFromArgb(0xFF123456))
    }

    @Test fun vezesPorSemanaDescansaDepoisDaMeta() {
        val seg = LocalDate.of(2026, 12, 7).toEpochDay()
        val item = habit.copy(frequency = Frequency.TimesPerWeek, timesPerWeek = 2, createdDay = 0)
        val done = yes(seg, seg + 2)
        assertTrue(Logic.isDue(item, done, seg + 1)) // fez 1 de 2
        assertTrue(Logic.isDue(item, done, seg + 2)) // o dia em que bateu a meta conta
        assertFalse(Logic.isDue(item, done, seg + 3))
        assertTrue(Logic.isDue(item, done + yes(seg + 4), seg + 4)) // fez a mais: aparece como feito
        assertTrue(Logic.isDue(item, done, seg + 7)) // semana nova
        assertTrue(Logic.isDue(habit, emptyMap(), seg + 3))
    }
}
