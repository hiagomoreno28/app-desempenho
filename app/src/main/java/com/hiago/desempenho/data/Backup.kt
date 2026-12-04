package com.hiago.desempenho.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Backup em JSON, legível por humanos. Formato:
 * {
 *   "app": "desempenho" (ou "habitos", do app antigo), "version": 1, "exportedAt": "2026-12-04",
 *   "habits": [
 *     { "name": "Ler", "icon": "📚", "color": "#FF3DDC97", "createdAt": "2026-11-01",
 *       "position": 0, "archived": false, "done": ["2026-11-01", "2026-11-02"] }
 *   ]
 * }
 */
object Backup {
    const val VERSION = 1

    data class Content(val habits: List<Habit>, val checks: List<Check>)

    fun toJson(habits: List<Habit>, checks: List<Check>, today: LocalDate): String {
        val byHabit = checks.groupBy { it.habitId }
        val arr = JSONArray()
        for (h in habits) {
            val done = JSONArray()
            byHabit[h.id].orEmpty().map { it.day }.sorted().forEach {
                done.put(LocalDate.ofEpochDay(it).toString())
            }
            arr.put(
                JSONObject()
                    .put("name", h.name)
                    .put("icon", h.icon)
                    .put("color", "#%08X".format(h.color and 0xFFFFFFFFL))
                    .put("createdAt", LocalDate.ofEpochDay(h.createdDay).toString())
                    .put("position", h.position)
                    .put("archived", h.archived)
                    .put("done", done),
            )
        }
        return JSONObject()
            .put("app", "desempenho")
            .put("version", VERSION)
            .put("exportedAt", today.toString())
            .put("habits", arr)
            .toString(2)
    }

    /** Lê um backup. Os ids são renumerados a partir de 1. Lança IllegalArgumentException se o arquivo for inválido. */
    fun fromJson(text: String): Content {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("O arquivo não é um JSON válido.")
        }
        if (root.optString("app") !in setOf("desempenho", "habitos")) {
            throw IllegalArgumentException("Não deu para ler este arquivo. Ele é um backup deste app?")
        }
        val version = root.optInt("version", 0)
        if (version > VERSION) {
            throw IllegalArgumentException("Backup de uma versão mais nova do app. Atualize o app primeiro.")
        }
        val arr = root.optJSONArray("habits") ?: JSONArray()
        val habits = mutableListOf<Habit>()
        val checks = mutableListOf<Check>()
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
            habits += Habit(
                id = id,
                name = name,
                icon = o.optString("icon").ifEmpty { "✅" },
                color = parseColor(o.optString("color")),
                createdDay = created,
                position = o.optInt("position", i),
                archived = o.optBoolean("archived", false),
            )
            doneDays.forEach { checks += Check(id, it) }
        }
        return Content(habits, checks)
    }

    private fun parseDay(s: String): Long = try {
        LocalDate.parse(s).toEpochDay()
    } catch (e: Exception) {
        throw IllegalArgumentException("Data inválida no backup: \"$s\".")
    }

    private fun parseColor(s: String): Long {
        val hex = s.removePrefix("#")
        val v = hex.toLongOrNull(16) ?: return HabitColors.first()
        return if (hex.length <= 6) v or 0xFF000000L else v
    }
}
