package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StreaksTest {
    private val today = 20_000L

    @Test fun vazio() {
        assertEquals(0, Streaks.current(emptySet(), today))
        assertEquals(0, Streaks.best(emptySet()))
    }

    @Test fun sequenciaAteHoje() {
        assertEquals(3, Streaks.current(setOf(today, today - 1, today - 2, today - 4), today))
    }

    @Test fun hojeAindaNaoFeitoNaoQuebra() {
        assertEquals(2, Streaks.current(setOf(today - 1, today - 2), today))
    }

    @Test fun ontemNaoFeitoQuebra() {
        assertEquals(0, Streaks.current(setOf(today - 2, today - 3), today))
    }

    @Test fun melhorSequencia() {
        assertEquals(4, Streaks.best(setOf(1, 2, 3, 4, 10, 11, 20)))
    }

    @Test fun taxaContaSoDesdeCriacao() {
        // criado há 4 dias (5 dias contando hoje), feito em 2
        assertEquals(0.4f, Streaks.rate(setOf(today, today - 3), today, createdDay = today - 4), 0.0001f)
        // janela de 30 dias
        assertEquals(1f / 30, Streaks.rate(setOf(today), today, createdDay = today - 100), 0.0001f)
    }
}
