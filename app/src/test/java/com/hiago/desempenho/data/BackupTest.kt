package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    @Test fun idaEVolta() {
        val d = LocalDate.of(2026, 12, 1).toEpochDay()
        val habits = listOf(
            Habit(id = 7, name = "Ler", icon = "📚", color = 0xFF4EA8FF, createdDay = d - 10, position = 0),
            Habit(id = 9, name = "Água", icon = "💧", color = 0xFF3DDC97, createdDay = d, position = 1, archived = true),
        )
        val checks = listOf(Check(7, d), Check(7, d - 1), Check(9, d))
        val json = Backup.toJson(habits, checks, LocalDate.of(2026, 12, 4))
        val back = Backup.fromJson(json)

        assertEquals(listOf("Ler", "Água"), back.habits.map { it.name })
        assertEquals(listOf(0xFF4EA8FF, 0xFF3DDC97), back.habits.map { it.color })
        assertEquals(listOf(d - 10, d), back.habits.map { it.createdDay })
        assertEquals(true, back.habits[1].archived)
        // ids renumerados: Ler = 1, Água = 2
        assertEquals(setOf(Check(1, d), Check(1, d - 1), Check(2, d)), back.checks.toSet())
    }

    @Test fun arquivoDeOutroApp() {
        assertThrows(IllegalArgumentException::class.java) { Backup.fromJson("""{"app":"outro","habits":[]}""") }
        assertThrows(IllegalArgumentException::class.java) { Backup.fromJson("isso não é json") }
    }

    @Test fun corSemAlfa() {
        val c = Backup.fromJson("""{"app":"habitos","version":1,"habits":[{"name":"X","color":"#FF0000","createdAt":"2026-01-01"}]}""")
        assertEquals(0xFFFF0000, c.habits[0].color)
    }
}
