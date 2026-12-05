package com.hiago.desempenho.data

import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Dados de exemplo para conhecer o app: as áreas padrão com 9 semanas de registros inventados,
 * com algumas relações de propósito (sono → energia e produtividade, treino → energia no dia seguinte)
 * para os Insights terem o que mostrar. Nada disto vai para o banco.
 */
object Sample {
    const val WEEKS = 9

    fun content(today: Long, seed: Int = 7): Backup.Content {
        val base = Defaults.content(today - WEEKS * 7)
        val show = setOf("Sono", "Qualidade do sono", "Energia e humor")
        val items = base.items.map { if (it.name in show) it.copy(archived = false) else it }
        val id = items.associate { it.name to it.id }
        val r = Random(seed)
        val entries = mutableListOf<Entry>()
        val notes = mutableListOf<DayNote>()
        fun put(name: String, day: Long, v: Double?) {
            if (v != null) entries += Entry(id.getValue(name), day, v)
        }
        fun noise(s: Double) = (r.nextDouble() - 0.5) * 2 * s
        fun rate(v: Double) = v.roundToInt().coerceIn(1, 5).toDouble()
        fun half(v: Double) = (v * 2).roundToInt() / 2.0

        var trainedYesterday = false
        var weight = 79.0
        for (day in today - WEEKS * 7 + 1..today) {
            val wd = Logic.weekdayIndex(day) // 0 = segunda
            val weekend = wd >= 5
            if (day == today && r.nextBoolean()) continue // hoje às vezes ainda vazio
            val sleep = half((6.9 + (if (weekend) 0.6 else 0.0) + noise(1.1)).coerceIn(5.0, 9.0))
            val good = (sleep - 7.0) / 1.5
            put("Sono", day, sleep)
            put("Qualidade do sono", day, rate(3.4 + good * 1.2 + noise(0.8)))
            val trained = r.nextDouble() < (if (weekend) 0.35 else 0.62) + good * 0.1
            if (trained) put("Academia", day, 1.0)
            put("Treino", day, if (trained) (45 + r.nextInt(7) * 5).toDouble() else if (r.nextDouble() < 0.2) 30.0 else null)
            put("Energia e humor", day, rate(3.1 + good + (if (trainedYesterday) 0.7 else 0.0) + noise(0.8)))
            if (r.nextDouble() < 0.7 + good * 0.15) put("Evitei maus hábitos", day, 1.0)
            put("Alimentação", day, rate(3.4 + (if (trained) 0.5 else 0.0) + noise(1.2)))
            if (!weekend) {
                put("Horas de trabalho", day, half(8 + noise(1.2)))
                put("Produtividade", day, rate(3.2 + good * 1.1 + noise(0.9)))
                if (r.nextDouble() < 0.55 + good * 0.2) put("Estudo para trabalho", day, half(1 + noise(0.6)).coerceAtLeast(0.5))
            } else if (r.nextDouble() < 0.6) {
                put("Estudo por hobby", day, half(1.3 + noise(0.8)).coerceAtLeast(0.5))
            }
            if (r.nextDouble() < 0.65 + good * 0.2) put("Leitura", day, (10 + r.nextInt(5) * 5).toDouble())
            if (day % 30 == 0L) put("Livros concluídos", day, 1.0)
            if (r.nextDouble() < (if (weekend) 0.6 else 0.3)) put("Produção de conteúdo", day, half(1.5 + noise(0.8)).coerceAtLeast(0.5))
            if (wd == 4 || (wd == 1 && r.nextBoolean())) put("Posts publicados", day, 1.0)
            if (weekend) put("Família", day, half(2.5 + noise(1.2)).coerceAtLeast(0.5))
            if (r.nextDouble() < 0.75) put("Namoro", day, half(1.5 + noise(1.0)).coerceAtLeast(0.5))
            if (weekend && r.nextDouble() < 0.6) put("Amigos", day, half(2.0 + noise(1.0)).coerceAtLeast(0.5))
            if (wd == 0) {
                weight += noise(0.5) - 0.1
                put("Peso", day, (weight * 10).roundToInt() / 10.0)
            }
            if (r.nextDouble() < 0.15) {
                notes += DayNote(day, energy = "Treino cedo e almoço leve", drain = "Muitas reuniões", tomorrow = "Dormir antes das 23h")
            }
            trainedYesterday = trained
        }
        return Backup.Content(base.areas, items, entries, notes, origin = "exemplo")
    }
}
