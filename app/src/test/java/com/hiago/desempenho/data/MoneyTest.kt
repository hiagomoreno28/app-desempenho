package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MoneyTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day).toEpochDay()
    private val dez = YearMonth.of(2026, 12)
    private val cats = Money.defaultCategories.mapIndexed { i, c -> if (i < 2) c.copy(budget = 500.0) else c }

    @Test fun resumoDoMes() {
        val e = listOf(
            MoneyEntry(day = d(2026, 12, 1), amount = 100.0, categoryId = 1),
            MoneyEntry(day = d(2026, 12, 3), amount = 50.0, categoryId = 2, installmentGroup = 9, installment = 1, installments = 3),
            MoneyEntry(day = d(2026, 12, 2), kind = MoneyKind.Income, amount = 1000.0),
            MoneyEntry(day = d(2026, 12, 2), kind = MoneyKind.Investment, amount = 200.0, categoryId = 9),
            MoneyEntry(day = d(2026, 11, 30), amount = 999.0, categoryId = 1),
        )
        val s = Money.summary(e, cats, dez, d(2026, 12, 4))
        assertEquals(350.0, s.spent, 0.001)
        assertEquals(150.0, s.expenses, 0.001)
        assertEquals(1000.0, s.budget!!, 0.001)
        assertEquals(4.0 / 31, s.pace, 0.0001)
        assertEquals(28, s.daysLeft)
        assertEquals(650.0 / 28, s.perDay!!, 0.001)
        assertEquals(0.85, s.savedShare!!, 0.0001)
        assertEquals(0.05, s.installmentShare!!, 0.0001)
        assertEquals(200.0, s.invested, 0.001)
        assertEquals(200.0, Money.byCategory(Money.inMonth(e, dez))[9L]!!, 0.001)
    }

    @Test fun mesPassadoNaoTemDiasRestantes() {
        val s = Money.summary(emptyList(), Money.defaultCategories, YearMonth.of(2026, 11), d(2026, 12, 4))
        assertEquals(1.0, s.pace, 0.0)
        assertEquals(0, s.daysLeft)
        assertNull(s.budget)
        assertNull(s.perDay)
        assertNull(s.savedShare)
    }

    @Test fun parcelasSomamOTotal() {
        val base = MoneyEntry(day = d(2026, 1, 31), amount = 0.0, categoryId = 6, description = "Fone")
        val p = Money.splitInstallments(base, 100.0, 3, group = 7)
        assertEquals(3, p.size)
        assertEquals(100.0, p.sumOf { it.amount }, 0.0001)
        assertEquals(33.34, p[0].amount, 0.0001)
        assertEquals(d(2026, 2, 28), p[1].day) // fevereiro curto
        assertEquals(d(2026, 3, 31), p[2].day)
        assertTrue(p.all { it.installmentGroup == 7L && it.installments == 3 })
        assertEquals(listOf(1, 2, 3), p.map { it.installment })
        val single = Money.splitInstallments(base, 80.0, 1, group = 7)
        assertEquals(80.0, single.single().amount, 0.0)
        assertNull(single.single().installmentGroup)
    }

    @Test fun contasFixasEntramNoVencimento() {
        val r = listOf(
            Recurring(id = 1, name = "Aluguel", amount = 900.0, categoryId = 2, dayOfMonth = 5),
            Recurring(id = 2, name = "Internet", amount = 100.0, categoryId = 1, dayOfMonth = 31),
            Recurring(id = 3, name = "Já lançada", amount = 10.0, dayOfMonth = 1, lastMonth = 202612),
            Recurring(id = 4, name = "Pausada", amount = 10.0, dayOfMonth = 1, active = false),
        )
        val (before, _) = Money.dueRecurring(r, d(2026, 12, 4))
        assertTrue(before.isEmpty())
        val (entries, updated) = Money.dueRecurring(r, d(2026, 12, 5))
        assertEquals(listOf("Aluguel"), entries.map { it.description })
        assertEquals(false, entries[0].confirmed)
        assertEquals(202612, updated.single().lastMonth)
        // dia 31 em fevereiro vale no dia 28
        val (fev, _) = Money.dueRecurring(r, d(2027, 2, 28))
        assertEquals(setOf("Aluguel", "Internet", "Já lançada"), fev.map { it.description }.toSet())
    }

    @Test fun maisUsadaERepetir() {
        val e = listOf(
            MoneyEntry(id = 1, day = d(2026, 12, 1), amount = 10.0, categoryId = 4),
            MoneyEntry(id = 2, day = d(2026, 12, 2), amount = 10.0, categoryId = 4),
            MoneyEntry(id = 3, day = d(2026, 12, 3), amount = 30.0, categoryId = 3),
            MoneyEntry(id = 4, day = d(2026, 12, 4), amount = 900.0, categoryId = 2, recurringId = 1),
        )
        assertEquals(4L, Money.mostUsed(e, d(2026, 12, 4)))
        assertEquals(3L, Money.lastManual(e)!!.id)
    }

    @Test fun valoresDigitados() {
        assertEquals(1234.56, Money.parseAmount("1.234,56")!!, 0.0)
        assertEquals(12.5, Money.parseAmount("R$ 12,5")!!, 0.0)
        assertEquals(12.5, Money.parseAmount("12.5")!!, 0.0)
        assertNull(Money.parseAmount("0"))
        assertNull(Money.parseAmount("abc"))
        assertEquals(12.34, Money.fromCents("1234"), 0.0)
    }

    @Test fun backupLevaODinheiro() {
        val c = Backup.Content(
            emptyList(), emptyList(), emptyList(), emptyList(),
            moneyCategories = listOf(MoneyCategory(id = 5, name = "Moradia", budget = 900.0), MoneyCategory(id = 8, name = "Lazer")),
            money = listOf(
                MoneyEntry(id = 1, day = d(2026, 12, 1), amount = 12.5, categoryId = 8, description = "Café", payment = "Pix"),
                MoneyEntry(id = 2, day = d(2026, 12, 5), amount = 900.0, categoryId = 5, recurringId = 3, confirmed = false),
                MoneyEntry(id = 3, day = d(2026, 12, 2), kind = MoneyKind.Income, amount = 1000.0),
            ),
            recurring = listOf(Recurring(id = 3, name = "Aluguel", amount = 900.0, categoryId = 5, dayOfMonth = 5, lastMonth = 202612)),
            wealth = listOf(WealthSnapshot(d(2026, 11, 30), 1234.56)),
        )
        val back = Backup.fromJson(Backup.toJson(c, LocalDate.of(2026, 12, 5)))
        assertEquals(listOf("Moradia", "Lazer"), back.moneyCategories.map { it.name })
        assertEquals(900.0, back.moneyCategories[0].budget!!, 0.0)
        assertNull(back.moneyCategories[1].budget)
        val cafe = back.money.first { it.description == "Café" }
        assertEquals("Lazer", back.moneyCategories.first { it.id == cafe.categoryId }.name)
        assertEquals("Pix", cafe.payment)
        val aluguel = back.money.first { it.recurringId != null }
        assertEquals(false, aluguel.confirmed)
        assertEquals("Aluguel", back.recurring.first { it.id == aluguel.recurringId }.name)
        assertEquals(MoneyKind.Income, back.money.first { it.amount == 1000.0 }.kind)
        assertEquals(1234.56, back.wealth.single().value, 0.0)
    }

    @Test fun situacaoEPagarContaFixa() {
        val r = Recurring(id = 1, name = "Internet", amount = 100.0, categoryId = 1, dayOfMonth = 10)
        assertEquals(Money.RecurringState.Upcoming, Money.recurringState(r, emptyList(), d(2026, 12, 5)))
        assertEquals(Money.RecurringState.Late, Money.recurringState(r, emptyList(), d(2026, 12, 15)))
        assertEquals(Money.RecurringState.Paused, Money.recurringState(r.copy(active = false), emptyList(), d(2026, 12, 5)))
        val (entry, updated) = Money.payNow(r, d(2026, 12, 5))
        assertEquals(d(2026, 12, 5), entry.day)
        assertEquals(true, entry.confirmed)
        assertEquals(1L, entry.recurringId)
        assertEquals(202612, updated.lastMonth)
        assertEquals(Money.RecurringState.Paid, Money.recurringState(updated, listOf(entry), d(2026, 12, 5)))
        assertEquals(Money.RecurringState.ToCheck, Money.recurringState(r, listOf(entry.copy(confirmed = false)), d(2026, 12, 5)))
        // depois de pagar, não entra de novo sozinha neste mês
        assertTrue(Money.dueRecurring(listOf(updated), d(2026, 12, 20)).first.isEmpty())
        // apagou o lançamento: deixa de estar paga, pode pagar de novo, e não volta sozinha
        assertEquals(Money.RecurringState.Skipped, Money.recurringState(updated, emptyList(), d(2026, 12, 20)))
        assertTrue(Money.canPay(Money.recurringState(updated, emptyList(), d(2026, 12, 20))))
        assertTrue(!Money.canPay(Money.RecurringState.Paid))
        // lançamento de outro mês não conta
        assertEquals(Money.RecurringState.Skipped, Money.recurringState(updated, listOf(entry.copy(day = d(2026, 11, 10))), d(2026, 12, 20)))
    }

    @Test fun rendaEsperadaViraBaseDasMetas() {
        val e = listOf(
            MoneyEntry(day = d(2026, 12, 1), amount = 300.0, categoryId = 1),
            MoneyEntry(day = d(2026, 12, 2), amount = 200.0, categoryId = 6, installmentGroup = 1, installment = 1, installments = 2),
        )
        val s = Money.summary(e, cats, dez, d(2026, 12, 4))
        assertNull(s.incomeBase(null))
        assertEquals(4000.0, s.incomeBase(4000.0)!!, 0.001)
        assertEquals(3500.0, s.saved(4000.0)!!, 0.001)
        assertEquals(0.875, s.savedShareOf(4000.0)!!, 0.0001)
        assertEquals(0.05, s.installmentShareOf(4000.0)!!, 0.0001)
        // renda lançada no mês vale mais que a esperada
        val s2 = Money.summary(e + MoneyEntry(day = d(2026, 12, 5), kind = MoneyKind.Income, amount = 5000.0), cats, dez, d(2026, 12, 6))
        assertEquals(5000.0, s2.incomeBase(4000.0)!!, 0.001)
    }
}
