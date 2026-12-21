package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BodyTest {
    private val d = LocalDate.of(2026, 12, 7).toEpochDay()

    @Test fun sonoAtravessaAMeiaNoite() {
        assertEquals(450, Body.sleepMinutes(23 * 60 + 30, 7 * 60))
        assertEquals(120, Body.sleepMinutes(60, 180))
        assertEquals(0, Body.sleepMinutes(420, 420))
    }

    @Test fun textos() {
        assertEquals("7h30", Body.duration(450))
        assertEquals("8h", Body.duration(480))
        assertEquals("45 min", Body.duration(45))
        assertEquals("23:05", Body.clock(23 * 60 + 5))
        assertEquals("00:15", Body.clock(-1425))
        assertEquals("750 ml", Body.water(750))
        assertEquals("1,25 L", Body.water(1250))
        assertEquals("2 L", Body.water(2000))
        assertEquals("1,5 L", Body.water(1500))
        assertEquals("16:05:09", Body.timer((16 * 3600 + 5 * 60 + 9) * 1000L))
    }

    @Test fun mediaDoSono() {
        val logs = listOf(SleepLog(d, 1380, 420), SleepLog(d - 1, 1410, 390), SleepLog(d - 10, 0, 600))
        assertEquals((480 + 420) / 2, Body.averageSleep(logs, d - 6, d))
        assertNull(Body.averageSleep(emptyList(), d - 6, d))
    }

    @Test fun sequenciaDeAgua() {
        val w = mapOf(d - 1 to 2000, d - 2 to 2500, d - 3 to 1000)
        assertEquals(2, Body.waterStreak(w, 2000, d)) // hoje ainda não bateu: conta até ontem
        assertEquals(3, Body.waterStreak(w + (d to 2100), 2000, d))
        assertEquals(0, Body.waterStreak(w, 0, d))
    }

    @Test fun jejum() {
        val f = Fast(startAt = 0, endAt = null, goalHours = 16)
        assertTrue(f.running)
        assertEquals(false, f.reached(15 * 3_600_000L))
        assertEquals(true, f.reached(16 * 3_600_000L))
        assertEquals("Queimando gordura", Body.fastPhase(13 * 3_600_000L))
    }

    @Test fun proximoLembreteDeAgua() {
        val day = LocalDate.of(2026, 12, 7)
        assertEquals(day.atTime(9, 0), Body.nextWater(day.atTime(7, 0), 2, 9, 21))
        assertEquals(day.atTime(13, 0), Body.nextWater(day.atTime(11, 0), 2, 9, 21))
        assertEquals(day.atTime(21, 0), Body.nextWater(LocalDateTime.of(day, java.time.LocalTime.of(19, 30)), 2, 9, 21))
        assertEquals(day.plusDays(1).atTime(9, 0), Body.nextWater(day.atTime(21, 0), 2, 9, 21))
        assertEquals(day.plusDays(1).atTime(9, 0), Body.nextWater(day.atTime(20, 0), 3, 9, 20)) // 9, 12, 15, 18
    }

    @Test fun proximoLembreteDiario() {
        val day = LocalDate.of(2026, 12, 7)
        assertEquals(day.atTime(22, 30), Body.nextDaily(day.atTime(10, 0), 22 * 60 + 30))
        assertEquals(day.plusDays(1).atTime(22, 30), Body.nextDaily(day.atTime(22, 30), 22 * 60 + 30))
    }

    @Test fun backupDoCorpoIdaEVolta() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            water = listOf(WaterDay(d, 1750), WaterDay(d - 1, 2000)),
            sleep = listOf(SleepLog(d, 1410, 420, quality = 4), SleepLog(d - 1, 1380, 400)),
            fasts = listOf(Fast(id = 9, startAt = 1_000L, endAt = 60_000_000L, goalHours = 16), Fast(id = 10, startAt = 70_000_000L, goalHours = 18)),
            bodyGoals = BodyGoals(waterMl = 2500, cupMl = 300, sleepMinutes = 450, fastHours = 18),
            photos = listOf(BodyPhoto(day = d, file = "x.jpg")),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 7)))
        assertEquals(c.water.toSet(), back.water.toSet())
        assertEquals(c.sleep.toSet(), back.sleep.toSet())
        assertEquals(listOf(1_000L to 60_000_000L, 70_000_000L to null), back.fasts.map { it.startAt to it.endAt })
        assertEquals(listOf(16, 18), back.fasts.map { it.goalHours })
        assertEquals(c.bodyGoals, back.bodyGoals)
        assertTrue(back.hasBody)
        assertEquals(listOf("x.jpg"), back.photos.map { it.file }) // só chegam aqui se a pessoa ligar as fotos no backup
    }

    @Test fun backupAntigoSemCorpo() {
        val back = Backup.fromJson("""{"app":"desempenho","version":2,"items":[]}""")
        assertEquals(false, back.hasBody)
        assertNull(back.bodyGoals)
    }

    @Test fun soUmJejumAberto() {
        val json = """{"app":"desempenho","version":2,"items":[],"body":{"fasts":[
            {"start":100,"end":null,"goalHours":16},{"start":500,"end":null,"goalHours":16}]}}"""
        val back = Backup.fromJson(json)
        assertEquals(1, back.fasts.count { it.running })
        assertEquals(500L, back.fasts.first { it.running }.startAt)
    }
}
