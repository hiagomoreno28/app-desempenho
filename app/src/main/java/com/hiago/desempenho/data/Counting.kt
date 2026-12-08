package com.hiago.desempenho.data

/**
 * Atividades que contam sozinhas num item do dia: a respiração/meditação soma minutos num item em
 * tempo, e a leitura soma minutos ou páginas no item de leitura. Sem Android, para testar.
 */
object Counting {
    /** Atividade, a chave salva nas preferências e as palavras para achar o item sem a pessoa escolher. */
    enum class Kind(val key: String, val keywords: List<String>, val pages: Boolean) {
        Breath("respiracao", listOf("medita", "respira", "mindful", "mente"), pages = false),
        Reading("leitura", listOf("leitura", "ler", "livro", "págin", "pagin"), pages = true),
    }

    fun isPages(unit: String): Boolean = unit.trim().lowercase().removeSuffix(".") in
        setOf("p", "pg", "pgs", "pág", "págs", "pag", "pags", "página", "páginas", "pagina", "paginas")

    /** Itens que podem receber a atividade: contador ou número com soma, em tempo (e páginas, na leitura). */
    fun options(items: List<Item>, kind: Kind): List<Item> = items.filter {
        !it.archived && (it.type == ItemType.Counter || it.type == ItemType.Number) && it.aggregation == Aggregation.Sum &&
            (Prod.minutesFactor(it.unit) != null || (kind.pages && isPages(it.unit)))
    }.sortedWith(compareBy<Item>({ it.areaId ?: Long.MAX_VALUE }, { it.position }))

    /** O escolhido ([saved] 0 = não contar), senão o primeiro cujo nome bate com a atividade; senão nenhum. */
    fun pick(items: List<Item>, kind: Kind, saved: Long?): Long? {
        val options = options(items, kind)
        return when {
            saved == 0L -> null
            saved != null && options.any { it.id == saved } -> saved
            else -> options.firstOrNull { o -> kind.keywords.any { o.name.lowercase().contains(it) } }?.id
        }
    }

    /** Quanto somar no item: minutos na unidade de tempo dele, ou páginas. null = nada a somar. */
    fun amount(item: Item, minutes: Double, pages: Int): Double? {
        val f = Prod.minutesFactor(item.unit)
        val v = when {
            f != null -> minutes * f
            isPages(item.unit) -> pages.toDouble()
            else -> return null
        }
        return v.takeIf { it > 0 }
    }

    /** Valor do dia depois de somar, com 2 casas. */
    fun add(current: Double?, amount: Double): Double = Math.round(((current ?: 0.0) + amount) * 100) / 100.0
}
