package com.hiago.desempenho.data

import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Ligação com o app Forja (treino). O Forja expõe treinos e peso só para leitura; aqui vira registro:
 * treino terminado marca Academia (com nome e duração), soma os minutos no item de minutos de treino
 * e o peso vai para o item Peso. Registros vindos do Forja levam a nota "Forja · ..." e são
 * refeitos a cada leitura; um registro feito à mão nunca é sobrescrito.
 */
object Forja {
    const val PACKAGE = "com.hiago.forja"
    const val AUTHORITY = "com.hiago.forja.dados"
    const val TAG = "Forja"
    /** Nota de um registro do Forja que a pessoa corrigiu ou desmarcou: passa a valer o que ela deixou. */
    const val MANUAL = "Corrigido à mão"
    /** Quantos dias para trás são lidos a cada abertura. */
    const val DAYS = 30

    data class Workout(val title: String, val start: Long, val end: Long, val sets: Int)
    data class Weight(val date: Long, val kg: Double)

    /** Itens que recebem os dados do Forja (null = nenhum). */
    data class Links(val gym: Long?, val minutes: Long?, val weight: Long?)

    fun isFromForja(e: Entry?): Boolean = e?.note?.startsWith(TAG) == true

    /** O texto depois de "Forja · " ("Treino B · 52 min"). */
    fun label(e: Entry?): String? = e?.note?.takeIf { it.startsWith(TAG) }?.removePrefix(TAG)?.removePrefix(" · ")?.ifBlank { null }

    /** Escolhe os itens pelo nome: Academia (Sim/não), Treino (contador em min) e Peso (número). */
    fun autoLinks(items: List<Item>): Links {
        val active = items.filter { !it.archived }
        fun find(type: ItemType, vararg names: String) = active.firstOrNull { i ->
            i.type == type && names.any { i.name.equals(it, ignoreCase = true) }
        }?.id
        return Links(
            gym = find(ItemType.YesNo, "Academia", "Treino", "Treinar", "Musculação"),
            minutes = active.firstOrNull { it.type == ItemType.Counter && it.unit.trim() == "min" && it.name.contains("trein", true) }?.id,
            weight = items.firstOrNull { it.type == ItemType.Number && it.name.equals("Peso", true) }?.id,
        )
    }

    fun dayOf(ms: Long, zone: ZoneId = ZoneId.systemDefault()): Long = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()

    /**
     * Registros a gravar a partir dos dados do Forja. [existing] = registros atuais (itemId → dia → registro).
     * Devolve só o que muda.
     */
    fun merge(
        workouts: List<Workout>,
        weights: List<Weight>,
        links: Links,
        existing: Map<Long, Map<Long, Entry>>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Entry> {
        val out = mutableListOf<Entry>()
        fun put(itemId: Long, day: Long, value: Double, label: String) {
            val cur = existing[itemId]?.get(day)
            if (cur != null && !isFromForja(cur)) return // feito à mão: não mexe
            val next = Entry(itemId, day, value, skipped = false, note = "$TAG · $label")
            if (cur != next) out += next
        }
        val byDay = workouts.filter { it.end > it.start }.groupBy { dayOf(it.start, zone) }
        byDay.forEach { (day, list) ->
            val minutes = list.sumOf { (it.end - it.start) / 60_000.0 }.roundToInt()
            val label = list.joinToString(" + ") { it.title.ifBlank { "Treino" } } + " · $minutes min"
            links.gym?.let { put(it, day, 1.0, label) }
            links.minutes?.let { put(it, day, minutes.toDouble(), label) }
        }
        links.weight?.let { id ->
            weights.groupBy { dayOf(it.date, zone) }.forEach { (day, list) ->
                val kg = list.maxBy { it.date }.kg
                put(id, day, kg, "${"%.1f".format(kg).replace('.', ',')} kg")
            }
        }
        return out
    }
}
