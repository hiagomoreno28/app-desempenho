package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfTest {
    @Test fun larguraPelasPaginas() {
        assertEquals(30, Shelf.spineWidth(0))
        assertEquals(22, Shelf.spineWidth(10))
        assertEquals(36, Shelf.spineWidth(320))
        assertEquals(48, Shelf.spineWidth(1500))
    }

    @Test fun alturaFixaPorLivroEDentroDoLimite() {
        (0L..50L).forEach { id ->
            val h = Shelf.spineHeight(id)
            assertTrue(h in 112..142)
            assertEquals(h, Shelf.spineHeight(id))
        }
        assertTrue((0L..10L).map { Shelf.spineHeight(it) }.toSet().size > 1)
    }

    @Test fun divideEmPrateleiras() {
        assertEquals(listOf(listOf(0, 1, 2), listOf(3)), Shelf.rows(listOf(30, 30, 30, 30), rowWidth = 100, gap = 2))
        assertEquals(listOf(listOf(0), listOf(1, 2)), Shelf.rows(listOf(150, 20, 20), rowWidth = 100))
        assertEquals(emptyList<List<Int>>(), Shelf.rows(emptyList(), 100))
    }
}
