package com.hiago.desempenho.data

/** Contas da Mente: humor, respiração guiada e humor cruzado com os hábitos. Sem Android, para testar. */
object Mind {
    val moods = listOf("😞", "🙁", "😐", "🙂", "😄")
    val moodLabels = listOf("Péssimo", "Ruim", "Normal", "Bem", "Ótimo")

    fun emoji(mood: Int): String = moods[(mood - 1).coerceIn(0, 4)]
    fun label(mood: Int): String = moodLabels[(mood - 1).coerceIn(0, 4)]

    /** Uma fase da respiração: texto e duração em segundos. */
    data class Phase(val text: String, val seconds: Int, val grow: Boolean?)

    /** Ciclo de respiração; vazio para meditação livre. grow: true enche, false esvazia, null segura. */
    fun cycle(kind: BreathKind): List<Phase> = when (kind) {
        BreathKind.Meditation -> emptyList()
        BreathKind.Box -> listOf(Phase("Inspire", 4, true), Phase("Segure", 4, null), Phase("Solte", 4, false), Phase("Segure", 4, null))
        BreathKind.Relax -> listOf(Phase("Inspire", 4, true), Phase("Segure", 7, null), Phase("Solte", 8, false))
        BreathKind.Coherent -> listOf(Phase("Inspire", 5, true), Phase("Solte", 5, false))
    }

    /** Fase em andamento: posição no ciclo e segundos que faltam nela. */
    data class PhaseAt(val phase: Phase, val left: Int, val index: Int) {
        /** Tamanho do círculo: cheio ao inspirar (e segurar cheio), vazio ao soltar (e segurar vazio). */
        fun full(cycle: List<Phase>): Boolean {
            var i = index
            while (cycle[i].grow == null) i = (i - 1 + cycle.size) % cycle.size
            return cycle[i].grow == true
        }
    }

    /** Fase em andamento após [elapsed] segundos (null = meditação livre). */
    fun phaseAt(kind: BreathKind, elapsed: Int): PhaseAt? {
        val c = cycle(kind)
        if (c.isEmpty()) return null
        var t = elapsed % c.sumOf { it.seconds }
        c.forEachIndexed { i, p ->
            if (t < p.seconds) return PhaseAt(p, p.seconds - t, i)
            t -= p.seconds
        }
        return PhaseAt(c.last(), 0, c.lastIndex)
    }

    /** Média do humor nas datas de [from] a [to] (só os dias registrados). */
    fun average(moods: List<MoodLog>, from: Long, to: Long): Double? {
        val sel = moods.filter { it.day in from..to }
        return if (sel.isEmpty()) null else sel.sumOf { it.mood }.toDouble() / sel.size
    }

    /** Dias seguidos (até hoje, ou ontem se hoje ainda não teve) com gratidão anotada. */
    fun gratitudeStreak(days: Set<Long>, today: Long): Int {
        var d = if (today in days) today else today - 1
        var n = 0
        while (d in days) { n++; d-- }
        return n
    }

    /** Humor médio nos dias em que fiz o hábito e nos dias em que não fiz. */
    data class MoodLink(val item: Item, val withMood: Double, val withoutMood: Double, val daysWith: Int, val daysWithout: Int) {
        val diff: Double get() = withMood - withoutMood
    }

    const val MIN_DAYS_EACH = 4

    /**
     * Cruza o humor com cada hábito de sim/não: só os dias com humor registrado e em que o hábito
     * estava programado entram; precisa de [MIN_DAYS_EACH] dias de cada lado. Maior diferença primeiro.
     */
    fun links(moods: List<MoodLog>, items: List<Item>, entries: Map<Long, Map<Long, Entry>>): List<MoodLink> {
        val byDay = moods.associate { it.day to it.mood }
        return items.filter { it.type == ItemType.YesNo && !it.archived }.mapNotNull { item ->
            val with = mutableListOf<Int>()
            val without = mutableListOf<Int>()
            byDay.forEach { (day, mood) ->
                if (day < item.createdDay || !Logic.isScheduled(item, day)) return@forEach
                val e = entries[item.id]?.get(day)
                if (e?.skipped == true) return@forEach
                if (Logic.isDone(item, e)) with += mood else without += mood
            }
            if (with.size < MIN_DAYS_EACH || without.size < MIN_DAYS_EACH) null
            else MoodLink(item, with.average(), without.average(), with.size, without.size)
        }.sortedByDescending { kotlin.math.abs(it.diff) }
    }
}
