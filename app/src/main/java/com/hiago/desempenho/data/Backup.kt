package com.hiago.desempenho.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Backup em JSON, legível por humanos.
 *
 * Versão 2 (atual):
 * { "app": "desempenho", "version": 2, "exportedAt": "2026-12-04",
 *   "areas": [ { "id": 1, "name": "Saúde", "icon": "💪", "colorIndex": 0, "position": 0, "hidden": false } ],
 *   "items": [ { "id": 1, "areaId": 1, "name": "Treino", "type": "Counter", "unit": "min", "goal": 240,
 *                "goalWeekly": true, ... , "createdAt": "2026-11-01" } ],
 *   "entries": [ { "item": 1, "day": "2026-12-01", "value": 45, "skipped": false, "note": null } ],
 *   "dayNotes": [ { "day": "2026-12-01", "energy": "", "drain": "", "tomorrow": "" } ] }
 *
 * Também lê o backup do painel web (Painel da Vida, "app": "painel-vida", ver [Painel]) e a versão 1 (só hábitos com a lista "done"), do app Hábitos antigo ("app": "habitos")
 * e da primeira versão do Desempenho.
 */
object Backup {
    const val VERSION = 2

    data class Content(
        val areas: List<Area>,
        val items: List<Item>,
        val entries: List<Entry>,
        val dayNotes: List<DayNote>,
        /** De onde veio: "desempenho", "habitos" ou "painel-vida". */
        val origin: String = "desempenho",
    ) {
        val days: Int get() = entries.map { it.day }.distinct().size
        val firstDay: Long? get() = entries.minOfOrNull { it.day }
        val lastDay: Long? get() = entries.maxOfOrNull { it.day }
    }

    fun toJson(content: Content, today: LocalDate): String {
        val areas = JSONArray()
        content.areas.forEach { a ->
            areas.put(
                JSONObject().put("id", a.id).put("name", a.name).put("icon", a.icon)
                    .put("colorIndex", a.colorIndex).put("position", a.position).put("hidden", a.hidden),
            )
        }
        val items = JSONArray()
        content.items.forEach { i ->
            items.put(
                JSONObject()
                    .put("id", i.id)
                    .put("areaId", i.areaId ?: JSONObject.NULL)
                    .put("name", i.name)
                    .put("icon", i.icon)
                    .put("colorIndex", i.colorIndex)
                    .put("type", i.type.name)
                    .put("unit", i.unit)
                    .put("step", i.step)
                    .put("shortcuts", i.shortcuts)
                    .put("frequency", i.frequency.name)
                    .put("weekdays", i.weekdays)
                    .put("timesPerWeek", i.timesPerWeek)
                    .put("goal", i.goal ?: JSONObject.NULL)
                    .put("goalWeekly", i.goalWeekly)
                    .put("dayPeriod", i.dayPeriod.name)
                    .put("aggregation", i.aggregation.name)
                    .put("betterWhen", i.betterWhen.name)
                    .put("bottleneck", i.bottleneck)
                    .put("essential", i.essential)
                    .put("createdAt", LocalDate.ofEpochDay(i.createdDay).toString())
                    .put("position", i.position)
                    .put("archived", i.archived),
            )
        }
        val entries = JSONArray()
        content.entries.sortedWith(compareBy({ it.itemId }, { it.day })).forEach { e ->
            entries.put(
                JSONObject()
                    .put("item", e.itemId)
                    .put("day", LocalDate.ofEpochDay(e.day).toString())
                    .put("value", e.value ?: JSONObject.NULL)
                    .put("skipped", e.skipped)
                    .put("note", e.note ?: JSONObject.NULL),
            )
        }
        val notes = JSONArray()
        content.dayNotes.sortedBy { it.day }.forEach { n ->
            notes.put(
                JSONObject().put("day", LocalDate.ofEpochDay(n.day).toString())
                    .put("energy", n.energy).put("drain", n.drain).put("tomorrow", n.tomorrow).put("free", n.free),
            )
        }
        return JSONObject()
            .put("app", "desempenho")
            .put("version", VERSION)
            .put("exportedAt", today.toString())
            .put("areas", areas)
            .put("items", items)
            .put("entries", entries)
            .put("dayNotes", notes)
            .toString(2)
    }

    /** Lê um backup. Os ids são renumerados a partir de 1. Lança IllegalArgumentException com uma frase para a pessoa. */
    fun fromJson(text: String): Content {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException(NOT_A_BACKUP)
        }
        val app = root.optString("app")
        if (app == "painel-vida") return Painel.read(root)
        if (app != "desempenho" && app != "habitos") throw IllegalArgumentException(NOT_A_BACKUP)
        val version = root.optInt("version", 0)
        if (version > VERSION) {
            throw IllegalArgumentException("Este backup é de uma versão mais nova do app. Atualize o app primeiro.")
        }
        return if (root.has("items")) readV2(root) else readV1(root)
    }

    const val NOT_A_BACKUP = "Não deu para ler este arquivo. Ele é um backup deste app?"

    private fun readV1(root: JSONObject): Content {
        val arr = root.optJSONArray("habits") ?: JSONArray()
        val items = mutableListOf<Item>()
        val entries = mutableListOf<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = (i + 1).toLong()
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw IllegalArgumentException("Hábito sem nome na posição ${i + 1}.")
            val doneArr = o.optJSONArray("done") ?: JSONArray()
            val doneDays = (0 until doneArr.length()).map { parseDay(doneArr.getString(it)) }.toSet()
            val created = o.optString("createdAt").takeIf { it.isNotEmpty() }?.let(::parseDay)
                ?: doneDays.minOrNull()
                ?: LocalDate.now().toEpochDay()
            items += Item(
                id = id,
                name = name,
                icon = o.optString("icon").ifEmpty { "✅" },
                colorIndex = parseColor(o.optString("color")),
                type = ItemType.YesNo,
                createdDay = created,
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
            )
            doneDays.forEach { entries += Entry(id, it, 1.0) }
        }
        return Content(emptyList(), items, entries, emptyList(), origin = "habitos")
    }

    private fun readV2(root: JSONObject): Content {
        val areaIds = mutableMapOf<Long, Long>()
        val areas = mutableListOf<Area>()
        val areaArr = root.optJSONArray("areas") ?: JSONArray()
        for (i in 0 until areaArr.length()) {
            val o = areaArr.getJSONObject(i)
            val id = (i + 1).toLong()
            areaIds[o.optLong("id", id)] = id
            areas += Area(
                id = id,
                name = o.optString("name").ifBlank { "Área ${i + 1}" },
                icon = o.optString("icon").ifEmpty { "⭐" },
                colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 7),
                position = o.optInt("position", i),
                hidden = o.optBoolean("hidden", false),
            )
        }
        val itemIds = mutableMapOf<Long, Long>()
        val items = mutableListOf<Item>()
        val itemArr = root.optJSONArray("items") ?: JSONArray()
        for (i in 0 until itemArr.length()) {
            val o = itemArr.getJSONObject(i)
            val id = (i + 1).toLong()
            itemIds[o.optLong("id", id)] = id
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw IllegalArgumentException("Item sem nome na posição ${i + 1}.")
            items += Item(
                id = id,
                areaId = if (o.isNull("areaId")) null else areaIds[o.optLong("areaId")],
                name = name,
                icon = o.optString("icon").ifEmpty { "✅" },
                colorIndex = o.optInt("colorIndex", 0).coerceIn(0, 7),
                type = enumOr(o.optString("type"), ItemType.YesNo),
                unit = o.optString("unit"),
                step = o.optDouble("step", 1.0).takeIf { !it.isNaN() && it > 0 } ?: 1.0,
                shortcuts = o.optString("shortcuts"),
                frequency = enumOr(o.optString("frequency"), Frequency.Daily),
                weekdays = o.optInt("weekdays", 0b1111111),
                timesPerWeek = o.optInt("timesPerWeek", 0),
                goal = if (o.isNull("goal") || !o.has("goal")) null else o.optDouble("goal").takeIf { !it.isNaN() },
                goalWeekly = o.optBoolean("goalWeekly", false),
                dayPeriod = enumOr(o.optString("dayPeriod"), DayPeriod.Anytime),
                aggregation = enumOr(o.optString("aggregation"), Aggregation.Sum),
                betterWhen = enumOr(o.optString("betterWhen"), BetterWhen.Higher),
                bottleneck = o.optBoolean("bottleneck", true),
                essential = o.optBoolean("essential", false),
                createdDay = o.optString("createdAt").takeIf { it.isNotEmpty() }?.let(::parseDay)
                    ?: LocalDate.now().toEpochDay(),
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
            )
        }
        val entries = mutableListOf<Entry>()
        val entryArr = root.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until entryArr.length()) {
            val o = entryArr.getJSONObject(i)
            val itemId = itemIds[o.optLong("item")] ?: continue
            entries += Entry(
                itemId = itemId,
                day = parseDay(o.optString("day")),
                value = if (o.isNull("value") || !o.has("value")) null else o.optDouble("value").takeIf { !it.isNaN() },
                skipped = o.optBoolean("skipped", false),
                note = if (o.isNull("note")) null else o.optString("note").ifEmpty { null },
            )
        }
        val notes = mutableListOf<DayNote>()
        val noteArr = root.optJSONArray("dayNotes") ?: JSONArray()
        for (i in 0 until noteArr.length()) {
            val o = noteArr.getJSONObject(i)
            notes += DayNote(
                day = parseDay(o.optString("day")),
                energy = o.optString("energy"),
                drain = o.optString("drain"),
                tomorrow = o.optString("tomorrow"),
                free = o.optString("free"),
            )
        }
        return Content(areas, items, entries.distinctBy { it.itemId to it.day }, notes.distinctBy { it.day })
    }

    internal inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    internal fun parseDay(s: String): Long = try {
        LocalDate.parse(s).toEpochDay()
    } catch (e: Exception) {
        throw IllegalArgumentException("Data inválida no backup: \"$s\".")
    }

    private fun parseColor(s: String): Int {
        val hex = s.removePrefix("#")
        val v = hex.toLongOrNull(16) ?: return 0
        return colorIndexFromArgb(if (hex.length <= 6) v or 0xFF000000L else v)
    }
}
