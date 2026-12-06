package com.hiago.desempenho.data

import java.time.YearMonth

/** Contas das caixinhas de investimento. Tudo puro (sem banco), para testar. */
object Invest {
    /** Caixinhas criadas na primeira vez (a pessoa pode renomear, apagar e criar outras). */
    val defaults: List<MoneyAccount> = listOf(
        MoneyAccount(name = "Reserva de emergência", icon = "🛟", targetMonths = 6, position = 0),
        MoneyAccount(name = "Ações", icon = "📈", position = 1),
    )

    /** Aporte soma, resgate subtrai; o resto não mexe na caixinha. */
    fun flow(e: MoneyEntry): Double = when (e.kind) {
        MoneyKind.Investment -> e.amount
        MoneyKind.Withdrawal -> -e.amount
        else -> 0.0
    }

    data class Status(
        val account: MoneyAccount,
        /** Saldo hoje: último valor informado + aportes e resgates depois dele. */
        val balance: Double,
        /** Quanto foi posto (saldo de partida + aportes − resgates). */
        val contributed: Double,
        /** Aportes − resgates no mês de hoje. */
        val monthNet: Double,
        /** Dia do último saldo informado (null = nunca, saldo só pelos lançamentos). */
        val lastUpdate: Long?,
        /** Há algum dado (saldo ou lançamento) até o dia pedido. */
        val hasData: Boolean,
    ) {
        /** Rendimento: o que o saldo tem além do que foi posto. */
        val gain: Double get() = balance - contributed
    }

    /**
     * Situação da caixinha no dia [day]. O saldo informado num dia já inclui os lançamentos
     * daquele dia; o que vem depois soma por cima.
     */
    fun status(
        account: MoneyAccount,
        entries: List<MoneyEntry>,
        balances: List<AccountBalance>,
        day: Long,
    ): Status {
        val mine = entries.filter { it.accountId == account.id && it.kind.movesAccount && it.day <= day }
        val snaps = balances.filter { it.accountId == account.id && it.day <= day }.sortedBy { it.day }
        val last = snaps.lastOrNull()
        val first = snaps.firstOrNull()
        val balance = (last?.value ?: 0.0) + mine.filter { last == null || it.day > last.day }.sumOf { flow(it) }
        val contributed = (first?.value ?: 0.0) + mine.filter { first == null || it.day > first.day }.sumOf { flow(it) }
        val m = Money.month(day)
        val monthNet = Money.inMonth(mine, m).sumOf { flow(it) }
        return Status(account, balance, contributed, monthNet, last?.day, hasData = last != null || mine.isNotEmpty())
    }

    /** Gasto médio por mês nos últimos 3 meses fechados que têm gasto (para a meta da reserva). */
    fun monthlyExpenses(entries: List<MoneyEntry>, today: Long): Double? {
        val m = Money.month(today)
        val totals = (1..3).map { k -> Money.total(Money.inMonth(entries, m.minusMonths(k.toLong()))) }.filter { it > 0 }
        return if (totals.isEmpty()) null else totals.average()
    }

    data class Goal(val target: Double, val months: Double, val share: Double)

    /** Meta da reserva em reais e quantos meses de gasto o saldo cobre. */
    fun goal(status: Status, monthly: Double?): Goal? {
        val n = status.account.targetMonths ?: return null
        if (monthly == null || monthly <= 0 || n <= 0) return null
        val target = n * monthly
        return Goal(target, status.balance / monthly, (status.balance / target).coerceIn(0.0, 1.0))
    }

    /** Patrimônio no fim de cada um dos últimos [months] meses (o atual vai até hoje). */
    fun history(
        accounts: List<MoneyAccount>,
        entries: List<MoneyEntry>,
        balances: List<AccountBalance>,
        legacy: List<WealthSnapshot>,
        today: Long,
        months: Int = 12,
    ): List<Pair<YearMonth, Double>> {
        val now = Money.month(today)
        return (months - 1 downTo 0).mapNotNull { k ->
            val m = now.minusMonths(k.toLong())
            val day = minOf(Money.last(m), today)
            total(accounts, entries, balances, legacy, day)?.let { m to it }
        }
    }

    /**
     * Patrimônio no dia: soma das caixinhas com dados até lá; antes das caixinhas existirem,
     * vale o último total informado à mão naquele mês (histórico antigo). null = sem dado.
     */
    fun total(
        accounts: List<MoneyAccount>,
        entries: List<MoneyEntry>,
        balances: List<AccountBalance>,
        legacy: List<WealthSnapshot>,
        day: Long,
    ): Double? {
        val st = accounts.map { status(it, entries, balances, day) }.filter { it.hasData }
        if (st.isNotEmpty()) return st.sumOf { it.balance }
        val m = Money.month(day)
        return legacy.filter { it.day in Money.first(m)..day }.maxByOrNull { it.day }?.value
    }
}
