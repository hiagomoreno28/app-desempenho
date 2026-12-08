package com.hiago.desempenho.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** As migrações 1 → 2 → 3 → 4 → 5 → 6 → 7 → 8 → 9 → 10 → 11 → 12 → 13 → 14 → 15 → 16 deixam as tabelas exatamente como o Room espera (senão o app fecha ao abrir). */
class SchemaTest {
    @Test fun migracaoIgualAoEsquemaDoRoom() {
        val file = listOf(
            File("schemas/com.hiago.desempenho.data.AppDatabase/16.json"),
            File("app/schemas/com.hiago.desempenho.data.AppDatabase/16.json"),
        ).firstOrNull { it.exists() }
        // no GitHub Actions (CI=true) o esquema tem que existir; fora dele, o teste é pulado
        if (System.getenv("CI") == "true") assertTrue("esquema do Room não encontrado", file != null)
        assumeTrue("esquema do Room ainda não gerado", file != null)
        val db = JSONObject(file!!.readText()).getJSONObject("database")
        val expected = mutableListOf<String>()
        val entities = db.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val e = entities.getJSONObject(i)
            val table = e.getString("tableName")
            expected += e.getString("createSql").replace("\${TABLE_NAME}", table)
            val indices = e.optJSONArray("indices") ?: continue
            for (j in 0 until indices.length()) {
                expected += indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table)
            }
        }
        assertEquals(expected.sorted().joinToString("\n"), Schema16.statements.sorted().joinToString("\n"))
    }
}
