package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ProgressoTest {
    private val today = LocalDate.of(2026, 12, 8).toEpochDay()
    private val monday = LocalDate.of(2026, 12, 7).toEpochDay()

    @Test fun metaComPrazo() {
        val (a, b) = Goals.monthRange(today)
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), a)
        assertEquals(LocalDate.of(2026, 12, 31).toEpochDay(), b)
        val item = Item(id = 1, name = "Estudo", type = ItemType.Counter, unit = "h", createdDay = 0)
        val g = AreaGoal(areaId = 1, title = "Estudar 20 h", itemId = 1, target = 20.0, startDay = a, endDay = b)
        val byDay = (a..today).associateWith { Entry(1, it, 1.0) } + (b to Entry(1, b, 9.0))
        val done = Goals.done(g, item, byDay, today)
        assertEquals(8.0, done, 1e-9) // 1 a 8 de dezembro; o dia 31 ainda não conta
        val p = Goals.progress(g, done, today)
        assertEquals(31, p.totalDays); assertEquals(8, p.elapsed); assertEquals(24, p.daysLeft)
        assertEquals(0.5, p.neededPerDay!!, 1e-9)
        assertEquals(1.0, p.pacePerDay, 1e-9)
        assertEquals(32.0, p.projected, 1e-9)
        assertTrue(p.onTrack)
        val manual = g.copy(itemId = null, manual = 20.0)
        assertTrue(Goals.progress(manual, Goals.done(manual, null, emptyMap(), today), today).reached)
        assertNull(Goals.progress(manual, 20.0, today).neededPerDay)
    }

    @Test fun simNaoContaDias() {
        val item = Item(id = 2, name = "Treino", createdDay = 0)
        val g = AreaGoal(areaId = 1, title = "12 treinos", itemId = 2, target = 12.0, startDay = monday, endDay = monday + 30)
        val byDay = mapOf(monday to Entry(2, monday, 1.0), today to Entry(2, today, null, skipped = true))
        assertEquals(1.0, Goals.done(g, item, byDay, today), 1e-9)
    }

    @Test fun painelSemanal() {
        val input = WeekPanel.Input(
            sleepMinutes = mapOf(monday to 420, today to 440, monday - 7 to 400, monday - 6 to 400),
            focusMinutes = mapOf(monday to 60, monday - 7 to 30),
            spent = mapOf(today to 100.0, monday - 6 to 300.0),
        )
        val m = WeekPanel.metrics(input, monday, today)
        val sleep = m.first { it.series == WeekPanel.Series.Sleep }
        assertEquals(430.0, sleep.now!!, 1e-9); assertEquals(400.0, sleep.before!!, 1e-9)
        assertEquals(1, sleep.trend)
        assertEquals(1, m.first { it.series == WeekPanel.Series.Spent }.trend) // gastou menos: melhorou
        assertEquals("Melhorou: sono, foco e gastos.", WeekPanel.verdict(m))
        assertEquals("+30 min", WeekPanel.formatDelta(WeekPanel.Series.Sleep, 30.0))
        assertEquals("7 h 05", WeekPanel.hm(425.0))
    }

    @Test fun correlacaoEntreAreas() {
        val days = (0L until 30L).map { monday - it }
        // dormiu bem (8 h) nos dias pares, mal (6 h) nos ímpares; foco acompanha
        val sleep = days.associateWith { if (it % 2 == 0L) 480 else 360 }
        val focus = days.associateWith { if (it % 2 == 0L) 120 else 60 }
        val input = WeekPanel.Input(sleepMinutes = sleep, focusMinutes = focus)
        val links = WeekPanel.links(input, days.min(), days.max())
        assertEquals(1, links.size)
        val l = links[0]
        assertEquals(WeekPanel.Series.Sleep, l.x); assertEquals(WeekPanel.Series.Focus, l.y)
        assertEquals("Dormindo 7 h ou mais, você faz +1 h de foco", WeekPanel.phrase(l))
        assertTrue(WeekPanel.links(input, days.min(), days.min() + 5).isEmpty()) // poucos dias
    }

    @Test fun heatmapDoAno() {
        val item = Item(id = 1, name = "Água", type = ItemType.Counter, goal = 2.0, createdDay = today - 3)
        val byDay = mapOf(today to Entry(1, today, 2.0), today - 1 to Entry(1, today - 1, 1.0), today - 2 to Entry(1, today - 2, 0.5))
        val y = Heatmap.year(item, byDay, today)
        assertEquals(Logic.weekStart(today) - 7 * 52, y.start)
        assertEquals(4, y.levels.last())
        assertEquals(2, y.levels[y.levels.size - 2])
        assertEquals(1, y.levels[y.levels.size - 3])
        assertNull(y.levels.first())
        assertEquals(53, y.weeks)
    }

    @Test fun planilhaDoMes() {
        val item = Item(id = 1, name = "Ler; muito", createdDay = 0)
        val d = Report.Data(
            items = listOf(item), entries = mapOf(1L to mapOf(today to Entry(1, today, 1.0))),
            sleep = listOf(SleepLog(today, 23 * 60, 7 * 60)), water = emptyMap(), moods = listOf(MoodLog(today, 4)),
            pomodoros = emptyList(), sessions = emptyList(), books = emptyList(),
            money = listOf(MoneyEntry(day = today, amount = 30.0)), categories = emptyList(),
            reviews = emptyList(), notes = emptyMap(), goals = emptyList(), areas = emptyList(),
        )
        val csv = Report.csv(d, YearMonth.of(2026, 12), today, Report.Section.entries.toSet())
        val lines = csv.trimEnd().split("\r\n")
        assertEquals(9, lines.size) // cabeçalho + 8 dias
        assertTrue(lines[0].contains("\"Ler; muito\""))
        assertTrue(lines.last().startsWith("2026-12-08;100;1;"))
        val c = Report.cover(d, YearMonth.of(2026, 12), today)
        assertEquals(480.0, c.sleepAvg!!, 1e-9)
        assertEquals(30.0, c.expenses, 1e-9)
        assertEquals("Dezembro de 2026", Report.monthName(YearMonth.of(2026, 12)))
        assertFalse(csv.contains("null"))
    }

    @Test fun metaNoBackup() {
        val area = Area(id = 7, name = "Estudos")
        val item = Item(id = 9, areaId = 7, name = "Estudo", type = ItemType.Counter, unit = "h", createdDay = 0)
        val goal = AreaGoal(id = 3, areaId = 7, title = "Estudar 20 h", itemId = 9, target = 20.0, unit = "h", startDay = today - 7, endDay = today + 23)
        val json = Backup.toJson(Backup.Content(listOf(area), listOf(item), emptyList(), emptyList(), areaGoals = listOf(goal)), LocalDate.of(2026, 12, 8))
        val back = Backup.fromJson(json)
        assertEquals(1, back.areaGoals.size)
        val g = back.areaGoals[0]
        assertEquals(back.areas[0].id, g.areaId)
        assertEquals(back.items[0].id, g.itemId)
        assertEquals(goal.copy(id = g.id, areaId = g.areaId, itemId = g.itemId), g)
    }
}
