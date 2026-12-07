package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MindTest {
    private val d = LocalDate.of(2026, 12, 7).toEpochDay()

    @Test fun emojis() {
        assertEquals("😞", Mind.emoji(1))
        assertEquals("😄", Mind.emoji(5))
        assertEquals("😄", Mind.emoji(9))
    }

    @Test fun faseDaRespiracao() {
        val box = Mind.cycle(BreathKind.Box)
        assertEquals("Inspire", Mind.phaseAt(BreathKind.Box, 0)!!.phase.text)
        assertEquals(4, Mind.phaseAt(BreathKind.Box, 0)!!.left)
        val hold1 = Mind.phaseAt(BreathKind.Box, 5)!!
        assertEquals("Segure", hold1.phase.text)
        assertEquals(true, hold1.full(box)) // segura cheio
        val hold2 = Mind.phaseAt(BreathKind.Box, 13)!!
        assertEquals(3, hold2.index)
        assertEquals(false, hold2.full(box)) // segura vazio
        assertEquals("Inspire", Mind.phaseAt(BreathKind.Box, 16)!!.phase.text) // recomeça
        assertEquals("Solte", Mind.phaseAt(BreathKind.Relax, 11)!!.phase.text)
        assertNull(Mind.phaseAt(BreathKind.Meditation, 10))
    }

    @Test fun mediaESequencia() {
        val moods = listOf(MoodLog(d, 5), MoodLog(d - 1, 3), MoodLog(d - 20, 1))
        assertEquals(4.0, Mind.average(moods, d - 6, d)!!, 0.001)
        assertEquals(2, Mind.gratitudeStreak(setOf(d - 1, d - 2, d - 4), d))
        assertEquals(3, Mind.gratitudeStreak(setOf(d, d - 1, d - 2), d))
    }

    @Test fun humorCruzadoComHabito() {
        val treino = Item(id = 1, name = "Treino", createdDay = d - 30)
        val entries = mapOf(1L to (0 until 5).associate { (d - it) to Entry(1, d - it, 1.0) })
        val moods = (0 until 10).map { MoodLog(d - it, if (it < 5) 5 else 2) }
        val links = Mind.links(moods, listOf(treino), entries)
        assertEquals(1, links.size)
        assertEquals(5.0, links[0].withMood, 0.001)
        assertEquals(2.0, links[0].withoutMood, 0.001)
        assertTrue(links[0].diff > 2.9)
        // poucos dias: não mostra
        assertTrue(Mind.links(moods.take(6), listOf(treino), entries).isEmpty())
    }

    @Test fun backupDaMenteIdaEVolta() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            moods = listOf(MoodLog(d, 4, "dia bom", 123L)),
            gratitude = listOf(Gratitude(id = 7, day = d, text = "café")),
            breath = listOf(BreathSession(id = 3, day = d, seconds = 300, kind = BreathKind.Relax, startedAt = 9L)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 7)))
        assertEquals(c.moods, back.moods)
        assertEquals(listOf("café"), back.gratitude.map { it.text })
        assertEquals(listOf(BreathKind.Relax to 300), back.breath.map { it.kind to it.seconds })
        assertTrue(back.hasMind)
    }
}
