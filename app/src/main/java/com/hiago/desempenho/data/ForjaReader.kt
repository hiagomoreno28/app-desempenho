package com.hiago.desempenho.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri

/** Lê o ContentProvider do Forja. Nunca lança: devolve o motivo quando não consegue. */
object ForjaReader {
    data class Data(val workouts: List<Forja.Workout>, val weights: List<Forja.Weight>)

    const val PERMISSION = "com.hiago.forja.permission.LER_DADOS"

    sealed interface Result {
        data class Ok(val data: Data) : Result
        /** Forja não instalado (ou invisível para este app). */
        data object NotInstalled : Result
        /** Mensagem curta para Ajustes, em português, com o detalhe técnico no fim. */
        data class Failed(val reason: String) : Result
    }

    fun read(context: Context, sinceMs: Long): Result {
        val pm = context.packageManager
        val installed = try {
            pm.getPackageInfo(Forja.PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
        if (!installed) return Result.NotInstalled
        if (context.checkSelfPermission(PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            return Result.Failed("o Desempenho não recebeu a permissão de leitura do Forja (assinaturas diferentes?)")
        }
        if (pm.resolveContentProvider(Forja.AUTHORITY, 0) == null) {
            return Result.Failed("este Forja não tem a ligação com o Desempenho. Atualize o Forja.")
        }
        return try {
            readOrNull(context, sinceMs)?.let { Result.Ok(it) } ?: Result.Failed("o Forja não respondeu")
        } catch (e: SecurityException) {
            Result.Failed("o Forja recusou a leitura (${e.message?.take(120)})")
        } catch (e: RuntimeException) {
            Result.Failed("erro ao ler o Forja (${e.javaClass.simpleName}: ${e.message?.take(120)})")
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
