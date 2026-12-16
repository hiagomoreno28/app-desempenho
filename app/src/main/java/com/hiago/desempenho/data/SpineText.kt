package com.hiago.desempenho.data

/**
 * Lombada do livro: escolhe, entre as leituras do texto da foto, a que tem cara de título e autor,
 * e monta a busca ("Deception Point Dan Brown"). Sem Android aqui, para dar para testar.
 */
object SpineText {

    /** Uma linha lida na foto e a altura das letras (texto maior = título ou autor). */
    data class Line(val text: String, val height: Int)

    /** Editoras e selos comuns: o nome aparece na lombada mas atrapalha a busca. */
    private val publishers = listOf(
        "editora", "companhia das letras", "intrinseca", "rocco", "sextante", "arqueiro", "record",
        "objetiva", "globo livros", "harpercollins", "harper collins", "penguin", "vintage", "planeta",
        "alta books", "darkside", "suma", "aleph", "todavia", "zahar", "martin claret", "l&pm", "lpm",
        "bertrand", "novo conceito", "seguinte", "galera", "verus", "paralela", "principis", "jc lattes",
        "pocket", "bantam", "random house", "simon schuster", "scribner", "little brown", "pan macmillan",
    )

    private val vowels = "aeiouyáéíóúâêôãõàü"

    /** Palavra que parece de verdade: com vogal, sem misturar letras e números; de uma letra só "a", "o", "e". */
    fun isWord(token: String): Boolean {
        val t = token.trim { !it.isLetterOrDigit() }.lowercase()
        if (t.isEmpty()) return false
        if (t.length == 1) return t in setOf("a", "o", "e", "é", "à", "y", "i")
        val letters = t.count { it.isLetter() }
        if (letters == 0) return false
        if (letters != t.length) return false
        if (t.length >= 3 && t.none { it in vowels }) return false
        return true
    }

    private fun words(text: String): List<String> =
        text.split(Regex("""[^\p{L}\p{N}]+""")).filter { isWord(it) }

    /** Nota da leitura: quantas letras caíram em palavras de verdade. A orientação certa ganha. */
    fun score(lines: List<Line>): Int = lines.sumOf { l -> words(l.text).sumOf { it.length } }

    /** Índice da melhor leitura entre as orientações tentadas (-1 se nenhuma leu nada). */
    fun best(readings: List<List<Line>>): Int {
        var bestIdx = -1
        var bestScore = 0
        readings.forEachIndexed { i, r ->
            val s = score(r)
            if (s > bestScore) { bestScore = s; bestIdx = i }
        }
        return bestIdx
    }

    private fun isPublisher(text: String): Boolean {
        val n = BookLookup.norm(text)
        return publishers.any { p -> n == BookLookup.norm(p) || n.startsWith(BookLookup.norm(p) + " ") }
    }

    /**
     * Monta a busca com as linhas de letra grande (título e autor), na ordem em que aparecem,
     * sem editora, números soltos e ruído. "" = não deu para ler nada útil.
     */
    fun query(lines: List<Line>, maxWords: Int = 10): String {
        val useful = lines.filter { words(it.text).isNotEmpty() && !isPublisher(it.text) }
        if (useful.isEmpty()) return ""
        val tallest = useful.maxOf { it.height }
        val big = useful.filter { it.height * 100 >= tallest * 40 }
        val picked = big.sortedByDescending { it.height }.take(3).toSet()
        val text = big.filter { it in picked }
            .flatMap { words(it.text) }
            .take(maxWords)
            .joinToString(" ") { w -> if (w.length > 1 && w.all { it.isUpperCase() }) w.lowercase().replaceFirstChar { it.titlecase() } else w }
        return text
    }

    /**
     * Retângulo da foto que corresponde à moldura na tela. A prévia preenche a tela cortando as
     * sobras (centralizada), então a foto é maior que o que se vê; [margin] dá folga em volta.
     * Tudo em pixels; devolve (esquerda, topo, largura, altura) dentro da foto.
     */
    fun cropRect(
        viewW: Int, viewH: Int, imageW: Int, imageH: Int,
        frameX: Int, frameY: Int, frameW: Int, frameH: Int,
        margin: Float = 0.15f,
    ): IntArray {
        val scale = maxOf(viewW.toFloat() / imageW, viewH.toFloat() / imageH)
        val offX = (imageW * scale - viewW) / 2f
        val offY = (imageH * scale - viewH) / 2f
        val mx = frameW * margin
        val my = frameH * margin / 3f
        val left = ((frameX - mx + offX) / scale).toInt().coerceIn(0, imageW - 1)
        val top = ((frameY - my + offY) / scale).toInt().coerceIn(0, imageH - 1)
        val right = ((frameX + frameW + mx + offX) / scale).toInt().coerceIn(left + 1, imageW)
        val bottom = ((frameY + frameH + my + offY) / scale).toInt().coerceIn(top + 1, imageH)
        return intArrayOf(left, top, right - left, bottom - top)
    }
}
