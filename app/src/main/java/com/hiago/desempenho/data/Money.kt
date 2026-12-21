package com.hiago.desempenho.data

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

/** Contas da aba Dinheiro. Tudo puro (sem banco), para testar. */
object Money {
    /** As 10 categorias de partida (sem orçamento: a pessoa define). */
    val defaultCategories: List<MoneyCategory> = listOf(
        MoneyCategory(name = "Fixas", icon = "🧾", colorIndex = 1),
        MoneyCategory(name = "Moradia", icon = "🏠", colorIndex = 7),
        MoneyCategory(name = "Transporte", icon = "🚌", colorIndex = 5),
        MoneyCategory(name = "Alimentação", icon = "🍽️", colorIndex = 0),
        MoneyCategory(name = "Saúde", icon = "💊", colorIndex = 3),
        MoneyCategory(name = "Pessoal", icon = "🛍️", colorIndex = 4),
        MoneyCategory(name = "Educação", icon = "🎓", colorIndex = 2),
        MoneyCategory(name = "Impostos", icon = "🏛️", colorIndex = 6),
        MoneyCategory(name = "Investimentos", icon = "📈", colorIndex = 0),
        MoneyCategory(name = "Extraordinários", icon = "⚡", colorIndex = 5),
    ).mapIndexed { i, c -> c.copy(id = (i + 1).toLong(), position = i) }

    fun month(day: Long): YearMonth = YearMonth.from(LocalDate.ofEpochDay(day))
    fun first(m: YearMonth): Long = m.atDay(1).toEpochDay()
    fun last(m: YearMonth): Long = m.atEndOfMonth().toEpochDay()
    fun code(m: YearMonth): Int = m.year * 100 + m.monthValue

    fun inMonth(entries: List<MoneyEntry>, m: YearMonth): List<MoneyEntry> {
        val a = first(m)
        val b = last(m)
        return entries.filter { it.day in a..b }
    }

    fun total(entries: List<MoneyEntry>, kind: MoneyKind = MoneyKind.Expense): Double =
        entries.filter { it.kind == kind }.sumOf { it.amount }

    /** Quanto o lançamento pesa no orçamento: gasto e aporte somam, resgate desconta, entrada não conta. */
    fun budgetAmount(e: MoneyEntry): Double = when (e.kind) {
        MoneyKind.Expense, MoneyKind.Investment -> e.amount
        MoneyKind.Withdrawal -> -e.amount
        MoneyKind.Income -> 0.0
    }

    /** O que sai do orçamento: gastos e aportes líquidos (aporte − resgate, na categoria Investimentos). */
    fun outflow(entries: List<MoneyEntry>): Double = entries.filter { it.kind != MoneyKind.Income }.sumOf { budgetAmount(it) }

    fun byCategory(entries: List<MoneyEntry>): Map<Long?, Double> =
        entries.filter { it.kind != MoneyKind.Income }.groupBy { it.categoryId }.mapValues { (_, l) -> l.sumOf { budgetAmount(it) } }

    /** Aportes menos resgates. */
    fun netInvested(entries: List<MoneyEntry>): Double = total(entries, MoneyKind.Investment) - total(entries, MoneyKind.Withdrawal)

    /** Soma dos orçamentos (null se nenhuma categoria tem orçamento). */
    fun budget(categories: List<MoneyCategory>): Double? =
        categories.filter { !it.archived }.mapNotNull { it.budget }.takeIf { it.isNotEmpty() }?.sum()

    /** Resumo do mês para o topo da aba. */
    data class MonthSummary(
        val month: YearMonth,
        /** Gastos e aportes líquidos do mês (o que conta contra o orçamento). */
        val spent: Double,
        /** Só os gastos (sem aportes). */
        val expenses: Double,
        val budget: Double?,
        val income: Double,
        /** Aportes menos resgates. */
        val invested: Double,
        val installments: Double,
        /** Fração do mês já passada (0..1), para o traço na barra. */
        val pace: Double,
        /** Dias que ainda faltam, contando hoje (0 para meses passados). */
        val daysLeft: Int,
        /** Contas fixas do mês que ainda não foram lançadas (já reservadas em [perDay]). */
        val upcoming: Double = 0.0,
    ) {
        val left: Double? get() = budget?.let { it - spent }
        /** "Dá para gastar por dia": o que sobra, menos as contas fixas a vencer, dividido pelos dias restantes. */
        val perDay: Double? get() = left?.let { if (daysLeft > 0) maxOf(0.0, it - upcoming) / daysLeft else null }
        val usedShare: Double? get() = budget?.let { if (it > 0) spent / it else null }
        /** Fração poupada da renda: (entradas − gastos) / entradas. Aporte conta como poupado. */
        val savedShare: Double? get() = if (income > 0) (income - expenses) / income else null
        /** Parcelas do mês sobre a renda. */
        val installmentShare: Double? get() = if (income > 0) installments / income else null

        /** Renda usada nas metas: a lançada no mês ou, se nada foi lançado, a esperada. */
        fun incomeBase(expected: Double?): Double? = if (income > 0) income else expected?.takeIf { it > 0 }

        /** Quanto sobrou da renda (renda − gastos), com a renda de [incomeBase]. */
        fun saved(expected: Double?): Double? = incomeBase(expected)?.let { it - expenses }
        fun savedShareOf(expected: Double?): Double? = incomeBase(expected)?.let { (it - expenses) / it }
        fun installmentShareOf(expected: Double?): Double? = incomeBase(expected)?.let { installments / it }
    }

    fun summary(entries: List<MoneyEntry>, categories: List<MoneyCategory>, m: YearMonth, today: Long, recurring: List<Recurring> = emptyList()): MonthSummary {
        val list = inMonth(entries, m)
        val a = first(m)
        val b = last(m)
        val len = (b - a + 1).toInt()
        val (pace, left) = when {
            today < a -> 0.0 to len
            today > b -> 1.0 to 0
            else -> (today - a + 1).toDouble() / len to (b - today + 1).toInt()
        }
        return MonthSummary(
            month = m,
            spent = outflow(list),
            expenses = total(list),
            budget = budget(categories),
            income = total(list, MoneyKind.Income),
            invested = netInvested(list),
            installments = list.filter { it.kind == MoneyKind.Expense && it.isInstallment }.sumOf { it.amount },
            pace = pace,
            daysLeft = left,
            upcoming = if (m == month(today)) upcomingFixed(recurring, entries, today) else 0.0,
        )
    }

    /** Saídas fixas deste mês ainda não lançadas (a vencer ou atrasadas), inclusive aportes fixos. */
    fun upcomingFixed(recurring: List<Recurring>, entries: List<MoneyEntry>, today: Long): Double =
        recurring.filter { it.kind == MoneyKind.Expense || it.kind == MoneyKind.Investment }.filter {
            val s = recurringState(it, entries, today)
            s == RecurringState.Upcoming || s == RecurringState.Late
        }.sumOf { it.amount }

    /** Categoria mais usada nos últimos 60 dias (vem marcada na folha Novo gasto). */
    fun mostUsed(entries: List<MoneyEntry>, today: Long): Long? =
        entries.filter { it.kind == MoneyKind.Expense && it.day > today - 60 && it.categoryId != null }
            .groupingBy { it.categoryId }.eachCount().maxByOrNull { it.value }?.key

    /** Último gasto lançado à mão (para "Repetir último"). */
    fun lastManual(entries: List<MoneyEntry>): MoneyEntry? =
        entries.filter { it.kind == MoneyKind.Expense && it.recurringId == null && it.installment <= 1 }
            .maxWithOrNull(compareBy({ it.day }, { it.id }))

    /** Mesmo dia do mês em [m], ou o último dia se o mês for mais curto. */
    fun dayIn(m: YearMonth, dayOfMonth: Int): Long = m.atDay(dayOfMonth.coerceIn(1, m.lengthOfMonth())).toEpochDay()

    /**
     * Divide uma compra em [n] parcelas mensais a partir de [day]. Os centavos que sobram
     * vão na primeira parcela, para a soma bater com o total.
     */
    fun splitInstallments(base: MoneyEntry, total: Double, n: Int, group: Long): List<MoneyEntry> {
        if (n <= 1) return listOf(base.copy(amount = total, installmentGroup = null, installment = 0, installments = 0))
        val cents = (total * 100).roundToLong()
        val each = cents / n
        val first = cents - each * (n - 1)
        val start = month(base.day)
        val dom = LocalDate.ofEpochDay(base.day).dayOfMonth
        return (0 until n).map { i ->
            base.copy(
                id = 0,
                day = dayIn(start.plusMonths(i.toLong()), dom),
                amount = (if (i == 0) first else each) / 100.0,
                installmentGroup = group,
                installment = i + 1,
                installments = n,
            )
        }
    }

    /**
     * Contas fixas que já venceram e ainda não foram lançadas: devolve os lançamentos a criar
     * (não confirmados) e as contas com o mês atualizado. Meses perdidos para trás não são
     * recriados: lança só o mês atual.
     */
    fun dueRecurring(recurring: List<Recurring>, today: Long): Pair<List<MoneyEntry>, List<Recurring>> {
        val m = month(today)
        val code = code(m)
        val due = recurring.filter { it.active && it.lastMonth < code && today >= dayIn(m, it.dayOfMonth) }
        val entries = due.map {
            MoneyEntry(
                day = dayIn(m, it.dayOfMonth),
                kind = it.kind,
                amount = it.amount,
                categoryId = it.categoryId,
                description = it.name,
                recurringId = it.id,
                confirmed = false,
                accountId = it.accountId,
            )
        }
        return entries to due.map { it.copy(lastMonth = code) }
    }

    /**
     * Situação de uma conta fixa no mês de [today]. Paga/a conferir vem só dos lançamentos que
     * existem: apagar o lançamento desfaz o "paga". [Skipped] = o mês já foi marcado como lançado
     * (lastMonth), mas não há lançamento (foi apagado, ou a conta foi criada para começar no mês que vem).
     */
    enum class RecurringState { Paid, ToCheck, Upcoming, Late, Skipped, Paused }

    fun canPay(s: RecurringState?): Boolean =
        s == null || s == RecurringState.Upcoming || s == RecurringState.Late || s == RecurringState.Skipped

    /** Lançamentos desta conta fixa no mês de [today]. */
    fun recurringEntries(r: Recurring, entries: List<MoneyEntry>, today: Long): List<MoneyEntry> =
        inMonth(entries, month(today)).filter { it.recurringId == r.id }

    fun recurringState(r: Recurring, entries: List<MoneyEntry>, today: Long): RecurringState {
        if (!r.active) return RecurringState.Paused
        val m = month(today)
        val mine = recurringEntries(r, entries, today)
        return when {
            mine.any { !it.confirmed } -> RecurringState.ToCheck
            mine.isNotEmpty() -> RecurringState.Paid
            r.lastMonth >= code(m) -> RecurringState.Skipped
            today < dayIn(m, r.dayOfMonth) -> RecurringState.Upcoming
            else -> RecurringState.Late
        }
    }

    /** "Pagar este mês": lança a conta hoje, já conferida, e marca o mês como lançado. */
    fun payNow(r: Recurring, today: Long): Pair<MoneyEntry, Recurring> = MoneyEntry(
        day = today,
        kind = r.kind,
        amount = r.amount,
        categoryId = r.categoryId,
        description = r.name,
        recurringId = r.id,
        confirmed = true,
        accountId = r.accountId,
    ) to r.copy(lastMonth = maxOf(r.lastMonth, code(month(today))))

    /** Lê um valor digitado ("1.234,56", "12,5", "12.5"). */
    fun parseAmount(text: String): Double? {
        val t = text.trim().removePrefix("R$").trim()
        if (t.isEmpty()) return null
        val normalized = if (t.contains(',')) t.replace(".", "").replace(',', '.') else t
        return normalized.toDoubleOrNull()?.takeIf { it > 0 && !it.isNaN() && !it.isInfinite() }
    }

    /** Valores em centavos digitados no teclado: "1234" → 12,34. */
    fun fromCents(digits: String): Double = (digits.toLongOrNull() ?: 0L) / 100.0
}
