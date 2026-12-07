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

    /** Semana que o planejamento de [today] mira: a próxima no sábado e no domingo, senão a atual. */
    fun planWeek(today: Long): Long {
        val week = Stoic.weekStart(today)
        return if (today - week >= 5) week + 7 else week
    }
}
