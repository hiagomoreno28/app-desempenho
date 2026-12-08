package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlanTest {
    private val d = LocalDate.of(2026, 12, 7).toEpochDay()

    @Test fun desejoComValorPorMes() {
        val w = Wish(name = "Bike", price = 3000.0, saved = 1000.0, monthly = 500.0, addedDay = d, waitDays = 30)
        val st = Plan.wishStatus(w, null, d)
        assertEquals(2000.0, st.missing, 0.001)
        assertEquals(4, st.monthsToMoney)
        assertEquals(30, st.waitLeft)
        assertEquals(LocalDate.of(2027, 4, 7).toEpochDay(), st.readyDay)
        assertEquals(1f / 3, st.progress, 0.001f)
    }

    @Test fun desejoProntoEsperaContraImpulso() {
        val w = Wish(name = "Fone", price = 300.0, saved = 400.0, addedDay = d - 10, waitDays = 30)
        val st = Plan.wishStatus(w, null, d)
        assertEquals(0, st.monthsToMoney)
        assertEquals(20, st.waitLeft)
        assertEquals(d + 20, st.readyDay)
        assertEquals(false, st.ready)
        assertTrue(Plan.wishStatus(w, null, d + 20).ready)
    }

    @Test fun desejoComCaixinhaESemPrevisao() {
        val w = Wish(name = "Viagem", price = 5000.0, saved = 999.0, accountId = 2, addedDay = d, waitDays = 0)
        val st = Plan.wishStatus(w, 1500.0, d)
        assertEquals(3500.0, st.missing, 0.001)
        assertNull(st.monthsToMoney)
        assertNull(st.readyDay)
    }

    @Test fun jurosCompostos() {
        assertEquals(0.007974, Plan.monthlyRate(10.0), 0.00001)
        val s = Plan.simulate(1000.0, 0.0, 10.0, 1)
        assertEquals(1100.0, s.final, 0.01)
        val s2 = Plan.simulate(0.0, 100.0, 0.0, 2)
        assertEquals(2400.0, s2.final, 0.001)
        assertEquals(0.0, s2.interest, 0.001)
        assertEquals(listOf(1200.0, 2400.0), s2.yearly)
        assertEquals(10, Plan.monthsTo(1000.0, 0.0, 100.0, 0.0))
        assertEquals(0, Plan.monthsTo(10.0, 50.0, 0.0, 5.0))
        assertNull(Plan.monthsTo(1e12, 0.0, 1.0, 0.0))
    }

    @Test fun assinaturas() {
        val jan31 = LocalDate.of(2027, 1, 31).toEpochDay()
        assertEquals(LocalDate.of(2027, 2, 28).toEpochDay(), Plan.advance(jan31, Cycle.Monthly))
        assertEquals(LocalDate.of(2027, 3, 31).toEpochDay(), Plan.advance(jan31, Cycle.Monthly, 2)) // não perde o dia 31
        val s = Subscription(name = "Música", amount = 120.0, cycle = Cycle.Yearly, nextDay = LocalDate.of(2025, 6, 1).toEpochDay())
        val (next, n) = Plan.catchUp(s, d)
        assertEquals(LocalDate.of(2027, 6, 1).toEpochDay(), next)
        assertEquals(2, n)
        assertEquals(10.0, Plan.monthlyCost(s), 0.001)
        val subs = listOf(
            Subscription(id = 1, name = "A", amount = 30.0, nextDay = d + 2, remindDays = 3),
            Subscription(id = 2, name = "B", amount = 30.0, nextDay = d + 5, remindDays = 3),
            Subscription(id = 3, name = "C", amount = 30.0, nextDay = d, remindDays = 0, active = false),
            Subscription(id = 4, name = "D", amount = 30.0, nextDay = d, remindDays = 0),
        )
        assertEquals(listOf(4L, 1L), Plan.renewingSoon(subs, d).map { it.id })
        assertEquals(90.0, Plan.monthlyTotal(subs), 0.001)
        assertEquals("amanhã", Plan.inDays(d + 1, d))
    }

    @Test fun backupIdaEVolta() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            moneyCategories = listOf(MoneyCategory(id = 7, name = "Lazer")),
            accounts = listOf(MoneyAccount(id = 4, name = "Reserva")),
            wishes = listOf(Wish(id = 3, name = "Bike", price = 3000.0, saved = 100.0, monthly = 200.0, accountId = 4, addedDay = d, waitDays = 7)),
            subscriptions = listOf(Subscription(id = 9, name = "Netflix", amount = 55.9, cycle = Cycle.Monthly, nextDay = d + 3, categoryId = 7, remindDays = 1, autoLog = true)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 7)))
        assertTrue(back.hasPlan)
        assertEquals(1L, back.wishes.single().accountId)
        assertEquals(7, back.wishes.single().waitDays)
        val s = back.subscriptions.single()
        assertEquals(1L, s.categoryId)
        assertEquals(d + 3, s.nextDay)
        assertEquals(true, s.autoLog)
        assertEquals(55.9, s.amount, 0.001)
    }
}
