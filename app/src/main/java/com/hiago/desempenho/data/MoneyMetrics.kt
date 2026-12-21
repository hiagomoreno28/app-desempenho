package com.hiago.desempenho.data

/**
 * Métricas automáticas do Dinheiro, para Áreas e Insights: "Gasto do dia" (gastos variáveis,
 * sem contas fixas nem aportes) e "Dentro do orçamento" (gasto do dia até o limite diário).
 * São itens virtuais, com id negativo: não ficam no banco e não aparecem em Hoje.
 */
object MoneyMetrics {
    const val SPENT_ID = -101L
    const val WITHIN_ID = -102L

    fun isVirtual(itemId: Long) = itemId < 0

    /** Limite diário para gastos variáveis: (orçamento − contas fixas do mês) / dias do mês. */
    fun dailyLimit(categories: List<MoneyCategory>, recurring: List<Recurring>, day: Long): Double? {
        val budget = Money.budget(categories) ?: return null
        val fixed = recurring.filter { it.active && it.kind != MoneyKind.Income }.sumOf { it.amount }
        val len = Money.month(day).lengthOfMonth()
        return ((budget - fixed) / len).takeIf { it > 0 }
    }

    /** Gasto que conta no limite do dia: sem contas fixas (já descontadas do limite) nem aportes. */
    fun isVariable(e: MoneyEntry): Boolean = e.kind == MoneyKind.Expense && e.recurringId == null

    /** Gasto variável de cada dia, de [from] a [to] (dias sem gasto valem 0). */
    fun dailySpent(money: List<MoneyEntry>, from: Long, to: Long): Map<Long, Double> {
        val byDay = money.filter { isVariable(it) && it.day in from..to }
            .groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.amount } }
        return (from..to).associateWith { byDay[it] ?: 0.0 }
    }

    data class Result(val items: List<Item>, val entries: Map<Long, Map<Long, Entry>>)

    fun build(
        money: List<MoneyEntry>,
        categories: List<MoneyCategory>,
        recurring: List<Recurring>,
        areaId: Long?,
        today: Long,
    ): Result {
        val variable = money.filter { isVariable(it) && it.day <= today }
        val first = variable.minOfOrNull { it.day } ?: return Result(emptyList(), emptyMap())
        val spent = dailySpent(variable, first, today)
        val limit = dailyLimit(categories, recurring, today)
        val spentItem = Item(
            id = SPENT_ID, areaId = areaId, name = "Gasto do dia", icon = "💸", colorIndex = 1,
            type = ItemType.Counter, unit = "R$", step = 10.0, goal = limit, aggregation = Aggregation.Sum,
            goalWeekly = false, betterWhen = BetterWhen.Lower, bottleneck = false, createdDay = first, position = 10_000,
        )
        val items = mutableListOf(spentItem)
        val entries = mutableMapOf(SPENT_ID to spent.mapValues { (d, v) -> Entry(SPENT_ID, d, v) })
        if (limit != null) {
            items += Item(
                id = WITHIN_ID, areaId = areaId, name = "Dentro do orçamento", icon = "🎯", colorIndex = 1,
                type = ItemType.YesNo, createdDay = first, position = 10_001, bottleneck = true,
            )
            entries[WITHIN_ID] = spent.filter { (d, v) -> v <= (dailyLimit(categories, recurring, d) ?: limit) }
                .mapValues { (d, _) -> Entry(WITHIN_ID, d, 1.0) }
        }
        return Result(items, entries)
    }
}
