package com.hiago.desempenho.data

import android.content.Context
import android.net.Uri

/** Lê o ContentProvider do Forja. Sem o Forja instalado (ou sem permissão), devolve null, sem erro. */
object ForjaReader {
    data class Data(val workouts: List<Forja.Workout>, val weights: List<Forja.Weight>)

    fun read(context: Context, sinceMs: Long): Data? {
        return try {
            readOrNull(context, sinceMs)
        } catch (e: SecurityException) {
            null
        } catch (e: RuntimeException) {
            null
        }
    }

    private fun readOrNull(context: Context, sinceMs: Long): Data? {
        val resolver = context.contentResolver
        val base = "content://${Forja.AUTHORITY}"
        val workouts = mutableListOf<Forja.Workout>()
        resolver.query(Uri.parse("$base/treinos?desde=$sinceMs"), null, null, null, null)?.use { c ->
            val title = c.getColumnIndexOrThrow("titulo")
            val start = c.getColumnIndexOrThrow("inicio")
            val end = c.getColumnIndexOrThrow("fim")
            val sets = c.getColumnIndexOrThrow("series")
            while (c.moveToNext()) {
                workouts += Forja.Workout(c.getString(title) ?: "", c.getLong(start), c.getLong(end), c.getInt(sets))
            }
        } ?: return null
        val weights = mutableListOf<Forja.Weight>()
        resolver.query(Uri.parse("$base/peso?desde=$sinceMs"), null, null, null, null)?.use { c ->
            val date = c.getColumnIndexOrThrow("data")
            val kg = c.getColumnIndexOrThrow("peso")
            while (c.moveToNext()) weights += Forja.Weight(c.getLong(date), c.getDouble(kg))
        }
        return Data(workouts, weights)
    }
}
