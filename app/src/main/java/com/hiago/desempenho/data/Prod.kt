package com.hiago.desempenho.data

/** Contas da Produtividade: tarefas do dia e da semana, prazos e foco por área. Sem Android, para testar. */
object Prod {
    /** Abertas com prazo até hoje: atrasadas primeiro, depois as importantes. */
    fun dueToday(tasks: List<Task>, today: Long): List<Task> =
        tasks.filter { !it.done && it.dueDay != null && it.dueDay <= today }.sortedWith(order)

    /** Abertas planejadas para a semana de [today] e sem prazo até hoje. */
    fun thisWeek(tasks: List<Task>, today: Long): List<Task> {
        val week = Stoic.weekStart(today)
        return tasks.filter { !it.done && it.weekStart == week && (it.dueDay == null || it.dueDay > today) }.sortedWith(order)
    }

    /** Ordem padrão das abertas: atrasadas/prazo mais cedo, importantes, sem prazo por último. */
    val order: Comparator<Task> = compareBy<Task>({ it.dueDay ?: Long.MAX_VALUE }, { !it.important }, { it.id })

    /** "Atrasada 2 dias", "Hoje", "Amanhã", "Em 5 dias". */
    fun dueLabel(due: Long, today: Long): String = when {
        due < today -> { val n = today - due; if (n == 1L) "Atrasada 1 dia" else "Atrasada $n dias" }
        due == today -> "Hoje"
        due == today + 1 -> "Amanhã"
        else -> "Em ${due - today} dias"
    }

    /** Feitas / total das tarefas do projeto. */
    fun progress(tasks: List<Task>, projectId: Long): Pair<Int, Int> {
        val p = tasks.filter { it.projectId == projectId }
        return p.count { it.done } to p.size
    }

    /** Minutos de foco por área (null = sem área) de [from] até [to]. */
    fun focusByArea(pomodoros: List<Pomodoro>, from: Long, to: Long): Map<Long?, Int> =
        pomodoros.filter { it.day in from..to }.groupBy { it.areaId }.mapValues { (_, l) -> l.sumOf { it.minutes } }

    /** Quanto vale 1 minuto na unidade do item: min = 1, h = 1/60. null se a unidade não for de tempo. */
    fun minutesFactor(unit: String): Double? = when (unit.trim().lowercase().removeSuffix(".")) {
        "min", "mins", "minuto", "minutos", "m" -> 1.0
        "h", "hr", "hrs", "hora", "horas" -> 1.0 / 60
        else -> null
    }

    /** O item soma tempo (contador ou número em min/h, somando no dia). */
    fun countsTime(it: Item): Boolean =
        minutesFactor(it.unit) != null && (it.type == ItemType.Counter || it.type == ItemType.Number) && it.aggregation == Aggregation.Sum

    /**
     * Onde o pomodoro pode contar: itens que somam tempo e hábitos de Sim/Não (o foco marca como feito).
     * Com área escolhida, só os da área; sem área, os de todas as áreas.
     */
    fun focusItems(items: List<Item>, areaId: Long?): List<Item> =
        items.filter {
            !it.archived && (areaId == null || it.areaId == areaId) && (countsTime(it) || it.type == ItemType.YesNo)
        }.sortedWith(compareBy<Item>({ !countsTime(it) }, { it.areaId ?: Long.MAX_VALUE }, { it.position }))

    /** Item escolhido para a área: o salvo ([saved] 0 = não contar), senão o primeiro que soma tempo. Sem área, nenhum. */
    fun focusItem(items: List<Item>, areaId: Long?, saved: Long?): Long? {
        if (areaId == null) return null
        val options = focusItems(items, areaId)
        return when {
            saved == 0L -> null
            saved != null && options.any { it.id == saved } -> saved
            else -> options.firstOrNull { countsTime(it) }?.id
        }
    }

    /** Valor do dia depois do foco: soma [minutes] na unidade do item (2 casas); Sim/Não fica feito. */
    fun addFocus(item: Item, current: Double?, minutes: Int): Double? {
        if (item.type == ItemType.YesNo) return 1.0
        if (!countsTime(item)) return null
        val f = minutesFactor(item.unit) ?: return null
        return Math.round(((current ?: 0.0) + minutes * f) * 100) / 100.0
    }

    /** Semana que o planejamento de [today] mira: a próxima no sábado e no domingo, senão a atual. */
    fun planWeek(today: Long): Long {
        val week = Stoic.weekStart(today)
        return if (today - week >= 5) week + 7 else week
    }
}
