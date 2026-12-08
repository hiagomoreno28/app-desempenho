package com.hiago.desempenho.data

import java.util.Locale

/** Contas dos treinos: resumo de cada exercício, comparação com a última vez e evolução da carga. */
object Train {
    private val br = Locale.forLanguageTag("pt-BR")

    fun kg(v: Double): String = if (v == Math.floor(v)) "${v.toLong()} kg" else String.format(br, "%.1f kg", v)

    /** Exercícios do treino, na ordem em que apareceram. */
    fun exercises(sets: List<WorkoutSet>): List<String> = sets.sortedBy { it.position }.map { it.exercise }.distinct()

    /** Resumo de um exercício: séries × repetições mais comuns, maior carga. */
    data class Line(val exercise: String, val sets: Int, val reps: Int, val top: Double) {
        val text: String get() = "$sets × $reps" + if (top > 0) " · ${kg(top)}" else ""
    }

    fun line(exercise: String, sets: List<WorkoutSet>): Line? {
        val l = sets.filter { it.exercise == exercise }
        if (l.isEmpty()) return null
        val reps = l.groupingBy { it.reps }.eachCount().maxWith(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key }).key
        return Line(exercise, l.size, reps, l.maxOf { it.weight })
    }

    /** A última vez que o exercício foi feito antes de [day] (resumo), para comparar. */
    fun previous(exercise: String, workouts: List<Workout>, sets: List<WorkoutSet>, day: Long): Line? {
        val ids = workouts.filter { it.day < day }.sortedByDescending { it.day }.map { it.id }
        for (id in ids) {
            line(exercise, sets.filter { it.workoutId == id })?.let { return it }
        }
        return null
    }

    /** "+2,5" / "−5" / "igual" contra a última vez (pela maior carga). */
    fun delta(now: Line, before: Line?): String? {
        if (before == null) return null
        val d = now.top - before.top
        return when {
            Math.abs(d) < 1e-9 -> "igual"
            d > 0 -> "+" + kg(d).removeSuffix(" kg")
            else -> "−" + kg(-d).removeSuffix(" kg")
        }
    }

    /** Evolução da maior carga do exercício nas últimas [weeks] semanas: (primeira, última, semanas entre elas). */
    data class Progress(val exercise: String, val from: Double, val to: Double, val weeks: Int) {
        val text: String get() = "${exercise.substringBefore(' ')}: ${kg(from).removeSuffix(" kg")} → ${kg(to)} em " +
            if (weeks == 1) "1 semana" else "$weeks semanas"
    }

    fun progress(exercise: String, workouts: List<Workout>, sets: List<WorkoutSet>, today: Long, weeks: Int = 12): Progress? {
        val byWorkout = workouts.filter { it.day in (today - weeks * 7L + 1)..today }.sortedBy { it.day }
            .mapNotNull { w -> line(exercise, sets.filter { it.workoutId == w.id })?.takeIf { it.top > 0 }?.let { w.day to it.top } }
        if (byWorkout.size < 2) return null
        val (d0, w0) = byWorkout.first()
        val (d1, w1) = byWorkout.last()
        if (w1 <= w0) return null
        return Progress(exercise, w0, w1, maxOf(1, ((d1 - d0) / 7).toInt()))
    }

    /** O exercício com maior ganho de carga (para o destaque do cartão). */
    fun bestProgress(workouts: List<Workout>, sets: List<WorkoutSet>, today: Long): Progress? =
        sets.map { it.exercise }.distinct().mapNotNull { progress(it, workouts, sets, today) }.maxByOrNull { it.to - it.from }

    /** Volume (repetições × carga) do treino. */
    fun volume(sets: List<WorkoutSet>): Double = sets.sumOf { it.reps * it.weight }
}

/** Peso e medidas: último valor de cada medida e a variação do peso. */
object Measures {
    enum class Kind(val label: String, val unit: String) {
        Weight("Peso", "kg"), Waist("Cintura", "cm"), Chest("Peito", "cm"), Arm("Braço", "cm"), Hip("Quadril", "cm"), Fat("Gordura", "%");

        fun of(m: BodyMeasure): Double? = when (this) {
            Weight -> m.weight
            Waist -> m.waist
            Chest -> m.chest
            Arm -> m.arm
            Hip -> m.hip
            Fat -> m.fat
        }
    }

    /** Último valor registrado da medida (dia e valor). */
    fun latest(list: List<BodyMeasure>, kind: Kind): Pair<Long, Double>? =
        list.sortedByDescending { it.day }.firstNotNullOfOrNull { m -> kind.of(m)?.let { m.day to it } }

    /** Variação do peso em [days] dias: último menos o valor mais próximo de [days] dias antes. */
    fun weightChange(list: List<BodyMeasure>, today: Long, days: Int = 30): Double? {
        val last = latest(list, Kind.Weight) ?: return null
        val target = last.first - days
        val before = list.filter { it.weight != null && it.day <= last.first - 7 }
            .minByOrNull { Math.abs(it.day - target) } ?: return null
        return last.second - before.weight!!
    }

    /** Série do peso (dia, kg) em ordem. */
    fun weightSeries(list: List<BodyMeasure>, from: Long): List<Pair<Long, Double>> =
        list.filter { it.day >= from && it.weight != null }.sortedBy { it.day }.map { it.day to it.weight!! }
}
