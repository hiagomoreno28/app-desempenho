package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    private val d = LocalDate.of(2026, 12, 1).toEpochDay()

    @Test fun idaEVoltaV2() {
        val areas = listOf(Area(id = 5, name = "Saúde", icon = "💪", colorIndex = 0))
        val items = listOf(
            Item(id = 7, areaId = 5, name = "Treino", type = ItemType.Counter, unit = "min", step = 5.0,
                shortcuts = "30,45,60", goal = 240.0, goalWeekly = true, dayPeriod = DayPeriod.Night, createdDay = d - 10),
            Item(id = 9, name = "Água", icon = "💧", colorIndex = 7, createdDay = d, archived = true,
                frequency = Frequency.Weekdays, weekdays = 0b0011111),
            Item(id = 11, name = "Peso", type = ItemType.Number, unit = "kg", betterWhen = BetterWhen.Lower, createdDay = d),
        )
        val entries = listOf(
            Entry(7, d, 45.0), Entry(7, d - 1, null, skipped = true), Entry(9, d, 1.0), Entry(11, d, 78.4, note = "manhã"),
        )
        val notes = listOf(DayNote(d, energy = "treino", drain = "", tomorrow = "estudar"))
        val json = Backup.toJson(Backup.Content(areas, items, entries, notes), LocalDate.of(2026, 12, 4))
        val back = Backup.fromJson(json)

        assertEquals(listOf("Saúde"), back.areas.map { it.name })
        assertEquals(listOf("Treino", "Água", "Peso"), back.items.map { it.name })
        val treino = back.items[0]
        assertEquals(1L, treino.areaId)
        assertEquals(ItemType.Counter, treino.type)
        assertEquals(240.0, treino.goal!!, 0.0)
        assertEquals(listOf(30.0, 45.0, 60.0), treino.shortcutValues)
        assertEquals(DayPeriod.Night, treino.dayPeriod)
        assertNull(back.items[1].areaId)
        assertEquals(0b0011111, back.items[1].weekdays)
        assertEquals(true, back.items[1].archived)
        assertEquals(BetterWhen.Lower, back.items[2].betterWhen)
        // ids renumerados: Treino = 1, Água = 2, Peso = 3
        assertEquals(
            setOf(Entry(1, d, 45.0), Entry(1, d - 1, null, true), Entry(2, d, 1.0), Entry(3, d, 78.4, note = "manhã")),
            back.entries.toSet(),
        )
        assertEquals(notes.map { it.copy() }, back.dayNotes)
        assertEquals(2, back.days)
    }

    @Test fun leBackupDoAppHabitos() {
        val json = """
            {"app":"habitos","version":1,"habits":[
              {"name":"Ler","icon":"📚","color":"#FF4EA8FF","createdAt":"2026-11-01","position":0,"archived":false,
               "done":["2026-12-01","2026-11-30"]},
              {"name":"X","color":"#FF0000","createdAt":"2026-01-01"}]}
        """.trimIndent()
        val c = Backup.fromJson(json)
        assertEquals(listOf("Ler", "X"), c.items.map { it.name })
        assertEquals(ItemType.YesNo, c.items[0].type)
        assertEquals(1, c.items[0].colorIndex)
        assertEquals(setOf(Entry(1, d, 1.0), Entry(1, d - 1, 1.0)), c.entries.toSet())
    }

    @Test fun arquivoDeOutroApp() {
        assertThrows(IllegalArgumentException::class.java) { Backup.fromJson("""{"app":"outro","habits":[]}""") }
        assertThrows(IllegalArgumentException::class.java) { Backup.fromJson("isso não é json") }
        assertThrows(IllegalArgumentException::class.java) { Backup.fromJson("""{"app":"desempenho","version":99}""") }
    }
}
