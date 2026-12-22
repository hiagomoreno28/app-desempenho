package com.hiago.desempenho.data

/**
 * Lombada do livro: escolhe, entre as leituras do texto da foto, a que tem cara de título e autor,
 * e monta a busca ("Deception Point Dan Brown"). Sem Android aqui, para dar para testar.
 */
object SpineText {

    /** O que a lombada disse: as buscas a tentar, da mais completa para a mais curta, e todas as palavras lidas. */
    data class Reading(val queries: List<String>, val words: List<String>)

    /** Uma linha lida na foto e a altura das letras (texto maior = título ou autor). */
    data class Line(val text: String, val height: Int)

    /** Editoras e selos comuns: o nome aparece na lombada mas atrapalha a busca. */
    private val publishers = listOf(
        "editora", "companhia das letras", "intrinseca", "rocco", "sextante", "arqueiro", "record",
        "objetiva", "globo livros", "harpercollins", "harper collins", "penguin", "vintage", "planeta",
        "alta books", "darkside", "suma", "aleph", "todavia", "zahar", "martin claret", "l&pm", "lpm",
        "leya", "casa da palavra", "ediouro", "nova fronteira", "gente", "buzz", "citadel", "l pm", "jbc", "panini", "novatec",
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

    /** "LIVRO UM", "Volume 2": diz a posição na série, não ajuda a achar o livro. */
    private val volume = Regex("""(livro|volume|vol|tomo|parte|book)\s*(\d+|[ivx]+|um|dois|tr[eê]s|quatro|cinco|seis|sete|oito|nove|dez|one|two|three)""")

    private fun nice(w: String) = if (w.length > 1 && w.all { it.isUpperCase() }) w.lowercase().replaceFirstChar { it.titlecase() } else w

    private fun textOf(lines: List<Line>, maxWords: Int = 10) =
        lines.flatMap { words(it.text) }.take(maxWords).joinToString(" ") { nice(it) }

    private fun useful(lines: List<Line>) = lines.filter { l ->
        words(l.text).isNotEmpty() && !isPublisher(l.text) && !volume.matches(l.text.trim().trim('.').lowercase())
    }

    /**
     * As buscas a tentar. As bases exigem todas as palavras, então uma letra mal lida zera a busca
     * inteira: por isso vão também versões só com um bloco (título ou autor). Linhas vizinhas de
     * tamanho parecido formam um bloco ("A GUERRA" + "DOS TRONOS"). O autor pode ser bem maior que
     * o título, então só fica de fora a letra com menos de 1/4 da maior.
     */
    fun queries(lines: List<Line>, max: Int = 4): List<String> {
        val all = useful(lines)
        if (all.isEmpty()) return emptyList()
        val tallest = all.maxOf { it.height }
        val big = all.filter { it.height * 4 > tallest }
        var blocks = mutableListOf<MutableList<Line>>()
        for (l in big) {
            val last = blocks.lastOrNull()?.last()
            val close = last != null && maxOf(last.height, l.height) * 100 <= minOf(last.height, l.height) * 120
            if (close) blocks.last().add(l) else blocks.add(mutableListOf(l))
        }
        if (blocks.size == 1) blocks = blocks[0].map { mutableListOf(it) }.toMutableList()
        fun weight(b: List<Line>) = b.maxOf { it.height } * kotlin.math.sqrt(b.sumOf { l -> words(l.text).sumOf { it.length } }.toDouble())
        val byWeight = blocks.sortedByDescending { weight(it) }
        fun join(vararg b: List<Line>) = textOf(blocks.filter { x -> b.any { it === x } }.flatten())
        val out = mutableListOf<String>()
        if (byWeight.size == 1) out += join(byWeight[0])
        else {
            out += join(byWeight[0], byWeight[1])
            // sozinho, um bloco de várias palavras (título) acha mais que uma palavra solta (sobrenome)
            val alone = byWeight.take(3).sortedByDescending { b -> b.sumOf { words(it.text).size } >= 2 }
            out += join(alone[0])
            if (byWeight.size > 2) out += join(byWeight[0], byWeight[2])
            out += alone.drop(1).map { join(it) }
        }
        return out.filter { it.isNotBlank() }.distinct().take(max)
    }

    /** A busca principal ("" = não deu para ler nada útil). */
    fun query(lines: List<Line>): String = queries(lines).firstOrNull().orEmpty()

    fun read(lines: List<Line>): Reading = Reading(queries(lines), useful(lines).flatMap { words(it.text) }.distinct())

    /** ISBN escrito na foto (com ou sem traços, em qualquer linha); null se não há um válido. */
    fun isbnIn(lines: List<String>): String? {
        for (l in lines) {
            for (m in Regex("""\d[\d\s.\-–]{8,20}[\dXx]""").findAll(l)) {
                val d = BookLookup.digitsOf(m.value)
                val at = maxOf(d.indexOf("978"), d.indexOf("979"))
                val c13 = if (at >= 0) d.drop(at).take(13) else ""
                BookLookup.isbnOf(c13)?.let { return it }
                if (l.contains("ISBN", ignoreCase = true)) BookLookup.isbnOf(d)?.let { return it }
            }
        }
        return null
    }

    /**
     * Posição da linha na largura da lombada (0 a 1), com a foto girada [deg] graus e o centro da linha
     * em ([cx], [cy]). [cropW] é a largura do recorte antes de girar.
     */
    fun across(deg: Int, cx: Float, cy: Float, cropW: Int): Float = when (deg) {
        90 -> cy / cropW
        270 -> 1f - cy / cropW
        else -> cx / cropW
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
