package com.hiago.desempenho.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Lê o backup do painel web (Painel da Vida):
 * { "app": "painel-vida", "versao": 2,
 *   "dias": { "2026-11-02": { "m": { "treino_min": 45 }, "notes": ["..."] } },
 *   "config": { "areas": [ { "k", "n", "c", "hidden" } ],
 *               "metrics": [ { "k", "a", "n", "u", "agg": sum|avg|last, "goal", "dir": 1|-1|0,
 *                              "in": step|scale|num, "st", "pr", "base", "hidden" } ] } }
 *
 * Cada métrica vira um item; metas de soma no painel são por semana. Métricas em R$ entram
 * arquivadas (ficam guardadas até a aba Dinheiro). As anotações do dia vão para o texto livre da nota do dia.
 */
object Painel {
    private val areaIcons = mapOf(
        "saude" to "💪", "financas" to "💼", "estudos" to "🎓", "youtube" to "🎬", "conteudo" to "🎬", "relacoes" to "❤️",
    )
    private val metricIcons = mapOf(
        "sono_h" to "😴", "sono_q" to "🛏️", "treino_min" to "🏃", "alim" to "🥗", "peso" to "⚖️", "energia" to "⚡",
        "trab_h" to "💼", "prod" to "🎯", "renda" to "💰", "aporte" to "📈", "invest" to "🏦", "bens" to "🛒",
        "est_trab" to "📚", "est_hobby" to "🧠", "leitura" to "📖", "livros" to "🎓", "yt_h" to "🎬", "yt_vid" to "📱",
        "familia_h" to "🏠", "namorada_h" to "❤️", "amigos_h" to "🗣️",
    )

    fun read(root: JSONObject, today: Long = LocalDate.now().toEpochDay()): Backup.Content {
        val dias = root.optJSONObject("dias") ?: JSONObject()
        val config = root.optJSONObject("config") ?: JSONObject()

        // dias e valores
        val days = mutableListOf<Pair<Long, JSONObject>>()
        dias.keys().forEach { key ->
            val o = dias.optJSONObject(key) ?: return@forEach
            days += Backup.parseDay(key) to o
        }
        days.sortBy { it.first }
        val firstDay = days.firstOrNull()?.first ?: today

        // áreas
        val areaArr = config.optJSONArray("areas") ?: JSONArray()
        val areaIds = mutableMapOf<String, Long>()
        val areas = mutableListOf<Area>()
        for (i in 0 until areaArr.length()) {
            val o = areaArr.optJSONObject(i) ?: continue
            val k = o.optString("k")
            if (k.isEmpty()) continue
            val id = (areas.size + 1).toLong()
            areaIds[k] = id
            areas += Area(
                id = id,
                name = o.optString("n").ifBlank { k },
                icon = areaIcons[k] ?: "⭐",
                colorIndex = o.optInt("c", areas.size).mod(8),
                position = areas.size,
                hidden = o.optBoolean("hidden", false),
            )
        }

        // métricas → itens
        val metricArr = config.optJSONArray("metrics") ?: JSONArray()
        val itemIds = mutableMapOf<String, Long>()
        val ratings = mutableSetOf<String>()
        val items = mutableListOf<Item>()
        for (i in 0 until metricArr.length()) {
            val o = metricArr.optJSONObject(i) ?: continue
            val k = o.optString("k")
            if (k.isEmpty()) continue
            val id = (items.size + 1).toLong()
            val areaId = areaIds[o.optString("a")]
            val agg = when (o.optString("agg")) {
                "avg" -> Aggregation.Average
                "last" -> Aggregation.Last
                else -> Aggregation.Sum
            }
            val unit = o.optString("u")
            val type = when (o.optString("in")) {
                "scale" -> ItemType.Rating
                "step" -> ItemType.Counter
                else -> ItemType.Number
            }
            if (type == ItemType.Rating) ratings += k
            val goal = if (agg == Aggregation.Last) null else o.optDouble("goal").takeIf { !it.isNaN() && it > 0 }
            val pr = o.optJSONArray("pr")
            val shortcuts = if (pr == null) "" else (0 until pr.length()).map { pr.optDouble(it) }
                .filter { !it.isNaN() }.joinToString(",") { fmt(it) }
            itemIds[k] = id
            items += Item(
                id = id,
                areaId = areaId,
                name = o.optString("n").ifBlank { k },
                icon = metricIcons[k] ?: areas.firstOrNull { it.id == areaId }?.icon ?: "✅",
                colorIndex = areas.firstOrNull { it.id == areaId }?.colorIndex ?: 0,
                type = type,
                unit = if (type == ItemType.Rating) "" else unit.replace("pág", "págs"),
                step = o.optDouble("st", 1.0).takeIf { !it.isNaN() && it > 0 } ?: 1.0,
                shortcuts = shortcuts,
                goal = goal,
                goalWeekly = goal != null && agg == Aggregation.Sum,
                aggregation = agg,
                betterWhen = when (o.optInt("dir", 1)) {
                    0 -> BetterWhen.Neutral
                    -1 -> BetterWhen.Lower
                    else -> BetterWhen.Higher
                },
                bottleneck = o.optInt("base", 0) == 1 || o.optBoolean("base", false),
                createdDay = firstDay,
                position = items.size,
                archived = o.optBoolean("hidden", false) || unit == "R$",
            )
        }

        // valores de métricas sem configuração viram itens Número arquivados (nada se perde)
        days.forEach { (_, o) ->
            o.optJSONObject("m")?.keys()?.forEach { k ->
                if (k !in itemIds) {
                    val id = (items.size + 1).toLong()
                    itemIds[k] = id
                    items += Item(id = id, name = k, type = ItemType.Number, aggregation = Aggregation.Last,
                        betterWhen = BetterWhen.Neutral, bottleneck = false, createdDay = firstDay,
                        position = items.size, archived = true)
                }
            }
        }

        val entries = mutableListOf<Entry>()
        val notes = mutableListOf<DayNote>()
        days.forEach { (day, o) ->
            val m = o.optJSONObject("m")
            m?.keys()?.forEach { k ->
                val v = m.optDouble(k)
                if (v.isNaN()) return@forEach
                entries += Entry(itemIds.getValue(k), day, if (k in ratings) v.coerceIn(1.0, 5.0) else v)
            }
            val text = noteText(o.opt("notes"))
            if (text.isNotBlank()) notes += DayNote(day, free = text)
        }
        return Backup.Content(areas, items, entries, notes, origin = "painel-vida")
    }

    private fun noteText(raw: Any?): String = when (raw) {
        is JSONArray -> (0 until raw.length()).mapNotNull { i ->
            when (val n = raw.opt(i)) {
                is String -> n
                is JSONObject -> n.optString("t").ifEmpty { n.optString("text") }.ifEmpty { n.optString("txt") }
                null, JSONObject.NULL -> null
                else -> n.toString()
            }?.trim()?.takeIf { it.isNotEmpty() }
        }.joinToString("\n")
        is String -> raw.trim()
        else -> ""
    }

    private fun fmt(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else v.toString()
}
