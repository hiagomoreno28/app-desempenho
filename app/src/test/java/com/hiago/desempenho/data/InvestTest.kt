package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class InvestTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()
    private val reserva = MoneyAccount(id = 1, name = "Reserva", targetMonths = 6)
    private val acoes = MoneyAccount(id = 2, name = "Ações")

    private fun aporte(day: Long, v: Double, acc: Long) = MoneyEntry(day = day, kind = MoneyKind.Investment, amount = v, categoryId = 9, accountId = acc)
    private fun resgate(day: Long, v: Double, acc: Long) = MoneyEntry(day = day, kind = MoneyKind.Withdrawal, amount = v, categoryId = 9, accountId = acc)

    @Test fun reservaSoPelosLancamentos() {
        val e = listOf(aporte(d(2026, 11, 6), 300.0, 1), aporte(d(2026, 12, 6), 300.0, 1), resgate(d(2026, 12, 10), 100.0, 1))
        val s = Invest.status(reserva, e, emptyList(), d(2026, 12, 15))
        assertEquals(500.0, s.balance, 0.001)
        assertEquals(500.0, s.contributed, 0.001)
        assertEquals(0.0, s.gain, 0.001)
        assertEquals(200.0, s.monthNet, 0.001)
        assertNull(s.lastUpdate)
        // lançamento futuro ainda não conta
        assertEquals(300.0, Invest.status(reserva, e, emptyList(), d(2026, 12, 1)).balance, 0.001)
    }

    @Test fun acoesComValorInformado() {
        val e = listOf(aporte(d(2026, 11, 6), 200.0, 2), aporte(d(2026, 12, 6), 200.0, 2), aporte(d(2026, 12, 6), 50.0, 1))
        val b = listOf(AccountBalance(2, d(2026, 10, 31), 1000.0), AccountBalance(2, d(2026, 11, 30), 1300.0))
        val s = Invest.status(acoes, e, b, d(2026, 12, 15))
        assertEquals(1500.0, s.balance, 0.001) // 1300 informado + 200 depois
        assertEquals(1400.0, s.contributed, 0.001) // 1000 de partida + 400 aportados
        assertEquals(100.0, s.gain, 0.001)
        assertEquals(d(2026, 11, 30), s.lastUpdate)
    }

    @Test fun metaDaReserva() {
        val e = listOf(
            MoneyEntry(day = d(2026, 9, 10), amount = 2000.0),
            MoneyEntry(day = d(2026, 10, 10), amount = 1000.0),
            MoneyEntry(day = d(2026, 11, 10), amount = 2000.0),
            MoneyEntry(day = d(2026, 12, 2), amount = 9999.0), // mês atual não entra na média
            aporte(d(2026, 12, 6), 4500.0, 1),
        )
        val monthly = Invest.monthlyExpenses(e, d(2026, 12, 15))!!
        assertEquals(5000.0 / 3, monthly, 0.001)
        val g = Invest.goal(Invest.status(reserva, e, emptyList(), d(2026, 12, 15)), monthly)!!
        assertEquals(10000.0, g.target, 0.001)
        assertEquals(2.7, g.months, 0.001)
        assertEquals(0.45, g.share, 0.001)
        assertNull(Invest.goal(Invest.status(acoes, e, emptyList(), d(2026, 12, 15)), monthly))
    }

    @Test fun orcamentoEAporteLiquido() {
        val e = listOf(
            MoneyEntry(day = d(2026, 12, 1), amount = 100.0, categoryId = 1),
            aporte(d(2026, 12, 2), 500.0, 1),
            resgate(d(2026, 12, 3), 200.0, 1),
        )
        val s = Money.summary(e, Money.defaultCategories, YearMonth.of(2026, 12), d(2026, 12, 4))
        assertEquals(300.0, s.invested, 0.001)
        assertEquals(400.0, s.spent, 0.001)
        assertEquals(300.0, Money.byCategory(e)[9L]!!, 0.001)
    }

    @Test fun historicoUsaTotalAntigoAntesDasCaixinhas() {
        val legacy = listOf(WealthSnapshot(d(2026, 9, 30), 5000.0), WealthSnapshot(d(2026, 10, 31), 5400.0))
        val b = listOf(AccountBalance(1, d(2026, 11, 15), 3000.0), AccountBalance(2, d(2026, 11, 15), 2600.0))
        val e = listOf(aporte(d(2026, 12, 6), 300.0, 1))
        val h = Invest.history(listOf(reserva, acoes), e, b, legacy, d(2026, 12, 10), months = 4)
        assertEquals(listOf(5000.0, 5400.0, 5600.0, 5900.0), h.map { it.second })
        assertEquals(YearMonth.of(2026, 9), h.first().first)
        assertNull(Invest.total(listOf(reserva), emptyList(), emptyList(), emptyList(), d(2026, 12, 10)))
    }

    @Test fun backupLevaCaixinhas() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            moneyCategories = Money.defaultCategories,
            money = listOf(aporte(d(2026, 12, 6), 300.0, 7), resgate(d(2026, 12, 7), 50.0, 7)),
            recurring = listOf(Recurring(id = 4, name = "Aporte fixo", kind = MoneyKind.Investment, amount = 100.0, dayOfMonth = 6, accountId = 7)),
            accounts = listOf(MoneyAccount(id = 7, name = "Reserva", icon = "🛟", targetMonths = 6)),
            balances = listOf(AccountBalance(7, d(2026, 11, 30), 1000.0)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 8)))
        val acc = back.accounts.single()
        assertEquals("Reserva", acc.name)
        assertEquals(6, acc.targetMonths)
        assertTrue(back.money.all { it.accountId == acc.id })
        assertEquals(MoneyKind.Withdrawal, back.money[1].kind)
        assertEquals(acc.id, back.recurring.single().accountId)
        assertEquals(AccountBalance(acc.id, d(2026, 11, 30), 1000.0), back.balances.single())
        assertEquals(1250.0, Invest.status(acc, back.money, back.balances, d(2026, 12, 8)).balance, 0.001)
    }

    @Test fun exemploTemCaixinhas() {
        val c = Sample.content(d(2026, 12, 20))
        assertEquals(2, c.accounts.size)
        assertTrue(c.money.any { it.kind == MoneyKind.Withdrawal && it.accountId == 1L })
        assertTrue(Invest.status(c.accounts[0], c.money, c.balances, d(2026, 12, 20)).balance > 6000.0)
    }
}
