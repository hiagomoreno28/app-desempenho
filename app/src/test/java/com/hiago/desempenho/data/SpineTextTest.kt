package com.hiago.desempenho.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpineTextTest {
    private fun l(text: String, h: Int) = SpineText.Line(text, h)

    @Test fun montaBuscaComTituloEAutorSemEditora() {
        val lines = listOf(l("DAN BROWN", 60), l("DECEPTION POINT", 120), l("JC Lattès", 30))
        assertEquals("Dan Brown Deception Point", SpineText.query(lines))
    }

    @Test fun ignoraEditoraMesmoGrandeERuido() {
        val lines = listOf(l("Intrínseca", 80), l("A Biblioteca da Meia-Noite", 90), l("Matt Haig", 70), l("|||", 100), l("1234", 100))
        assertEquals("A Biblioteca da Meia Noite Matt Haig", SpineText.query(lines))
    }

    @Test fun letraPequenaFicaDeFora() {
        val lines = listOf(l("Hábitos Atômicos", 100), l("o best-seller com mais de 1 milhão", 20))
        assertEquals("Hábitos Atômicos", SpineText.query(lines))
    }

    @Test fun nadaLegivelDaVazio() {
        assertEquals("", SpineText.query(emptyList()))
        assertEquals("", SpineText.query(listOf(l("x7 #", 50), l("Rocco", 40))))
    }

    @Test fun palavras() {
        assertTrue(SpineText.isWord("Point"))
        assertTrue(SpineText.isWord("Ação,"))
        assertFalse(SpineText.isWord("x"))
        assertFalse(SpineText.isWord("B4N"))
        assertFalse(SpineText.isWord("rrtk"))
    }

    @Test fun escolheAOrientacaoQueLeuPalavras() {
        val deLado = listOf(l("lI1 :", 40), l("ww", 30))
        val certa = listOf(l("DECEPTION POINT", 120), l("DAN BROWN", 60))
        assertEquals(1, SpineText.best(listOf(deLado, certa, emptyList())))
        assertEquals(-1, SpineText.best(listOf(emptyList(), listOf(l("|||", 10)))))
    }

    @Test fun recorteSegueAMolduraComPreviaCortada() {
        // Tela 1000x2000, foto 1500x2000 (mais larga): escala 1, sobram 250 px de cada lado.
        val r = SpineText.cropRect(1000, 2000, 1500, 2000, 350, 300, 300, 1400, margin = 0f)
        assertArrayEquals(intArrayOf(600, 300, 300, 1400), r)
        // Foto com o dobro da resolução: tudo dobra.
        val r2 = SpineText.cropRect(1000, 2000, 3000, 4000, 350, 300, 300, 1400, margin = 0f)
        assertArrayEquals(intArrayOf(1200, 600, 600, 2800), r2)
        // Folga não passa da borda da foto.
        val r3 = SpineText.cropRect(1000, 2000, 1000, 2000, 0, 0, 1000, 2000)
        assertArrayEquals(intArrayOf(0, 0, 1000, 2000), r3)
    }

    /** Lombada real: o sobrenome do autor tem quase o triplo da altura do título. */
    private val tronos = listOf(
        l("A GUERRA", 59), l("DOS TRONOS", 60), l("AS CRÔNICAS DE GELO E FOGO", 35),
        l("LIVRO UM", 30), l("GEORGE R.R.", 46), l("MARTIN", 161), l("LeYa", 80),
    )

    @Test fun tituloMenorQueOAutorNaoSePerde() {
        val q = SpineText.queries(tronos)
        assertEquals("A Guerra Dos Tronos Martin", q[0])
        assertEquals("A Guerra Dos Tronos", q[1])
        val seen = SpineText.read(tronos).words
        assertTrue(seen.containsAll(listOf("GUERRA", "TRONOS", "GEORGE", "MARTIN", "GELO")))
        assertFalse("LIVRO" in seen || "LeYa" in seen)
    }

    @Test fun achaIsbnNaFoto() {
        assertEquals("9788543105758", SpineText.isbnIn(listOf("Capa", "ISBN 978-85-431-0575-8")))
        assertEquals("9788543105758", SpineText.isbnIn(listOf("9 788543 105758")))
        assertEquals(null, SpineText.isbnIn(listOf("9 788543 105759", "4870000180042")))
    }

    @Test fun posicaoNaLarguraDaLombada() {
        assertEquals(0.25f, SpineText.across(90, 900f, 100f, 400), 0.001f)
        assertEquals(0.75f, SpineText.across(270, 900f, 100f, 400), 0.001f)
        assertEquals(0.5f, SpineText.across(0, 200f, 900f, 400), 0.001f)
    }

    private fun at(text: String, h: Int, x0: Int, y0: Int, x1: Int, y1: Int, x3: Int, y3: Int) = SpineText.Line(
        text, h, SpineText.Point(x0 * 1f, y0 * 1f), SpineText.Point(x1 * 1f, y1 * 1f), SpineText.Point(x3 * 1f, y3 * 1f),
    )

    /** Posições medidas na foto do livro; a leitura do celular veio fora de ordem e com MARTIN errado. */
    private val foto = listOf(
        at("LARTII", 143, 690, 1010, 720, 1725, 547, 1010),
        at("DOS TRONOS", 50, 590, 275, 612, 755, 545, 278),
        at("A GUERRA", 52, 665, 315, 690, 695, 615, 320),
        at("GEORGE R.R.", 38, 697, 1190, 710, 1535, 660, 1192),
        at("LeYa", 50, 615, 1935, 695, 1935, 615, 1980),
    )

    @Test fun ordemDeLeituraVemDaPosicao() {
        val r = SpineText.read(foto)
        assertEquals("A Guerra dos Tronos", r.title)
        assertEquals("George R.R. Lartii", r.author)
        assertEquals("A Guerra Dos Tronos Lartii", r.queries[0])
        assertEquals("A Guerra Dos Tronos", r.queries[1])
        assertTrue("LeYa" in r.raw)
    }

    @Test fun ordemNaoDependeDoGiroDaFoto() {
        fun turn(p: SpineText.Point?) = p?.let { SpineText.Point(3000f - it.x, 4000f - it.y) }
        val virada = foto.map { it.copy(start = turn(it.start), end = turn(it.end), below = turn(it.below)) }
        assertEquals("A Guerra dos Tronos", SpineText.read(virada).title)
    }
}
