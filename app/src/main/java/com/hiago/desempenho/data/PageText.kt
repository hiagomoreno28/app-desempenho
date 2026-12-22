package com.hiago.desempenho.data

/** Página do livro fotografada: junta as linhas lidas num texto corrido. Sem Android, para testar. */
object PageText {

    /** Emenda as linhas, desfaz a palavra cortada com hífen no fim da linha e tira o número da página. */
    fun join(lines: List<String>): String {
        val out = StringBuilder()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.all { it.isDigit() }) continue
            val cut = out.length >= 2 && out.last() in "-\u00AD" && out[out.length - 2].isLetter() && line.first().isLowerCase()
            if (cut) out.setLength(out.length - 1) else if (out.isNotEmpty()) out.append(' ')
            out.append(line)
        }
        return out.toString()
    }
}
