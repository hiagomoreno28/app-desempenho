package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickLogTest {
    private val academia = Item(id = 1, name = "Academia", createdDay = 0)
    private val leitura = Item(id = 2, name = "Leitura", type = ItemType.Counter, unit = "min", goal = 20.0, createdDay = 0)
    private val estudo = Item(id = 3, name = "Estudo", type = ItemType.Counter, unit = "h", goal = 1.5, createdDay = 0)
    private val peso = Item(id = 4, name = "Peso", type = ItemType.Number, unit = "kg", createdDay = 0)

    @Test fun valorDeUmToque() {
        assertEquals(1.0, QuickLog.value(academia)!!, 0.0)
        assertEquals(20.0, QuickLog.value(leitura)!!, 0.0)
        // meta da semana: a parte do dia, no primeiro atalho que alcança
        assertEquals(45.0, QuickLog.value(leitura.copy(goal = 240.0, goalWeekly = true, shortcuts = "30,45,60"))!!, 0.0)
        assertEquals(5.0, QuickLog.value(leitura.copy(goal = null, step = 5.0))!!, 0.0)
        assertNull(QuickLog.value(peso))
    }

    @Test fun botoesDizemOQueRegistram() {
        assertEquals(listOf("Feito"), QuickLog.buttons(listOf(academia)).map { it.second })
        assertEquals(listOf("Feito 20 min"), QuickLog.buttons(listOf(leitura)).map { it.second })
        assertEquals(emptyList<String>(), QuickLog.buttons(listOf(peso)).map { it.second })
        // no máximo 3, e o que precisa de número digitado não ganha botão
        val todos = listOf(peso, academia, leitura, estudo, academia.copy(id = 5, name = "Outro"))
        assertEquals(listOf("Academia", "Leitura 20 min", "Estudo 1,5 h"), QuickLog.buttons(todos).map { it.second })
    }
}
