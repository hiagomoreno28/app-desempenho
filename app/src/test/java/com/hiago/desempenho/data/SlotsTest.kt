package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotsTest {
    private fun item(slots: String = "", milestones: String = "", reminder: Boolean = false, goal: Double? = null) =
        Item(id = 1, name = "Água", type = ItemType.Counter, slots = slots, milestones = milestones, slotReminder = reminder, goal = goal, createdDay = 0)

    @Test fun lerEGravarHorarios() {
        val s = Slots.parse("1200-1230, 840-900,lixo,900-800,840-900")
        assertEquals(listOf(Slots.Slot(840, 900), Slots.Slot(1200, 1230)), s)
        assertEquals("840-900,1200-1230", Slots.format(s))
        assertEquals("14:00–15:00 · 20:00–20:30", Slots.label(s))
        assertEquals(emptyList<Slots.Slot>(), Slots.parse(""))
    }

    @Test fun lerEGravarMetasParciais() {
        val m = Slots.parseMilestones("1260=1;900=0.5;x=2;600=1.5")
        assertEquals(listOf(Slots.Milestone(900, 0.5), Slots.Milestone(1260, 1.0)), m)
        assertEquals("900=0.5;1260=1", Slots.formatMilestones(m))
        assertEquals("600=0.25", Slots.formatMilestones(listOf(Slots.Milestone(600, 0.25))))
    }

    @Test fun blocoAtualEProximo() {
        val s = Slots.parse("840-900,1200-1230")
        assertEquals(Slots.Slot(840, 900), Slots.current(s, 850))
        assertNull(Slots.current(s, 900))
        assertEquals(1200, Slots.nextStart(s, 900))
        assertNull(Slots.nextStart(s, 1220))
    }

    @Test fun metaParcialAtrasada() {
        val m = Slots.parseMilestones("900=0.5;1260=1")
        assertFalse(Slots.behind(m, 2.0, 0.0, 800)) // antes da primeira meta
        assertTrue(Slots.behind(m, 2.0, 0.5, 910)) // esperado 1
        assertFalse(Slots.behind(m, 2.0, 1.0, 910))
        assertEquals(1260 to 2.0, Slots.nextMilestone(m, 2.0, 910))
        assertFalse(Slots.behind(m, null, 0.0, 1300))
    }

    @Test fun proximoAlarme() {
        val items = listOf(item("840-900,1200-1230", reminder = true), item("600-660", reminder = false))
        assertEquals(0 to 840, Slots.nextAlarm(items, 700))
        assertEquals(1 to 840, Slots.nextAlarm(items, 1300))
        assertNull(Slots.nextAlarm(listOf(item("600-660")), 0))
        assertEquals(1, Slots.startingNow(items, 845).size)
        assertEquals(0, Slots.startingNow(items, 870).size)
    }
}
