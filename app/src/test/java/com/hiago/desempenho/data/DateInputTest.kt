package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DateInputTest {
    private val today = LocalDate.of(2026, 12, 7)

    @Test fun barrasEntramSozinhas() {
        assertEquals("28", DateInput.mask("28"))
        assertEquals("28/0", DateInput.mask("280"))
        assertEquals("28/06", DateInput.mask("2806"))
        assertEquals("28/06/2", DateInput.mask("28062"))
        assertEquals("28/06/2003", DateInput.mask("28062003"))
    }

    @Test fun soDigitosAteOito() {
        assertEquals("28062003", DateInput.digits("28/06/2003"))
        assertEquals("28062003", DateInput.digits("280620031"))
    }

    @Test fun cursorAcompanhaAsBarras() {
        for (n in 0..8) {
            val masked = DateInput.mask("1".repeat(n))
            for (o in 0..n) {
                val t = DateInput.toMasked(o, n).coerceAtMost(masked.length)
                assertEquals(o, DateInput.toDigits(t, n))
            }
        }
    }

    @Test fun leDataValida() {
        assertEquals(LocalDate.of(2003, 6, 28), DateInput.parse("28062003", today))
        assertNull(DateInput.parse("2806200", today))
        assertNull(DateInput.parse("31022003", today))
        assertNull(DateInput.parse("01012030", today))
        assertEquals("28062003", DateInput.fromDay(LocalDate.of(2003, 6, 28).toEpochDay()))
    }
}
