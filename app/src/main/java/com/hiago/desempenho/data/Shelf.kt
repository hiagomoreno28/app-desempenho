package com.hiago.desempenho.data

/**
 * Estante de lombadas: largura de cada livro pelo número de páginas, altura variando um pouco
 * (como numa estante de verdade) e a divisão dos livros em prateleiras pela largura da tela.
 */
object Shelf {

    /** Largura da lombada em dp: mais páginas, livro mais grosso (sem páginas = meio-termo). */
    fun spineWidth(pages: Int): Int = if (pages <= 0) 30 else (22 + pages / 22).coerceIn(22, 48)

    /** Altura da lombada em dp: varia de 112 a 142, sempre igual para o mesmo livro. */
    fun spineHeight(id: Long): Int = 112 + (((id * 37) % 6 + 6) % 6).toInt() * 6

    /**
     * Divide as larguras em prateleiras que cabem em [rowWidth] (com [gap] entre livros).
     * Devolve os índices de cada prateleira, na ordem; um livro mais largo que a prateleira fica sozinho.
     */
    fun rows(widths: List<Int>, rowWidth: Int, gap: Int = 2): List<List<Int>> {
        val out = mutableListOf<MutableList<Int>>()
        var used = 0
        widths.forEachIndexed { i, w ->
            val row = out.lastOrNull()
            if (row == null || used + gap + w > rowWidth) {
                out += mutableListOf(i)
                used = w
            } else {
                row += i
                used += gap + w
            }
        }
        return out
    }
}
