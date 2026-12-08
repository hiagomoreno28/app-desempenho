package com.hiago.desempenho.data

/** Biblioteca de exercícios estoicos e a prática sugerida para cada dia. */
object Practices {
    data class Exercise(val key: String, val name: String, val minutes: Int?, val moment: String, val how: String)

    val all: List<Exercise> = listOf(
        Exercise("controle", "Dicotomia do controle", 3, "escrita", "Escreva o que te preocupa hoje. Separe em duas colunas: o que depende de você e o que não depende. Aja só na primeira."),
        Exercise("premeditatio", "Premeditatio malorum", 5, "manhã", "Imagine o que pode dar errado hoje. Para cada coisa, decida como vai responder com calma."),
        Exercise("desconforto", "Desconforto voluntário", null, "o dia todo", "Escolha um pequeno desconforto: banho frio, sem açúcar, a pé. Repare que dá para viver bem sem o conforto."),
        Exercise("memento", "Memento mori", 2, "noite", "Lembre que a vida é curta. O que hoje mereceu o seu tempo? O que não mereceu?"),
        Exercise("cima", "Visão de cima", 5, "qualquer hora", "Imagine sua cidade, o país, o planeta. Veja o problema de hoje desse tamanho. Escreva o que muda."),
        Exercise("revisao", "Revisão de Sêneca", 5, "noite", "Repasse o dia sem se poupar e sem se condenar: o que fiz bem, onde errei, o que faltou."),
        Exercise("sabio", "O que faria o sábio?", 3, "antes de decidir", "Pense em alguém que você admira pela calma e justiça. O que ele faria no seu lugar agora?"),
        Exercise("amor-fati", "Amor fati", 3, "escrita", "Escolha algo que aconteceu e você não queria. Escreva o que dá para aprender ou aproveitar disso."),
        Exercise("perda", "Ensaio da perda", 3, "manhã", "Olhe para alguém ou algo que você ama e lembre que é emprestado. Agradeça por ter hoje."),
        Exercise("reserva", "Cláusula de reserva", 2, "manhã", "Para cada plano do dia, acrescente: \"se nada impedir\". O resultado não é seu; o esforço é."),
        Exercise("juizo", "Suspender o juízo", 3, "quando algo irritar", "Antes de reagir, descreva o fato sem adjetivos. Só depois decida o que fazer."),
        Exercise("virtude", "Virtude do dia", 2, "manhã", "Escolha uma virtude (sabedoria, coragem, justiça, temperança) e uma ação concreta para praticá-la hoje."),
        Exercise("silencio", "Hora de silêncio", 10, "qualquer hora", "Fique 10 minutos sem tela e sem falar. Observe os pensamentos que aparecem, sem segui-los."),
        Exercise("gratidao", "Três presentes", 2, "noite", "Anote três coisas do dia que você não precisou merecer e que estavam lá."),
    )

    fun byKey(key: String): Exercise? = all.firstOrNull { it.key == key }

    /** Prática do dia: gira pela biblioteca sem repetir as feitas nos últimos 7 dias, quando dá. */
    fun ofDay(day: Long, done: List<StoicPractice>): Exercise {
        val recent = done.filter { it.day in (day - 7) until day }.map { it.exercise }.toSet()
        val start = Math.floorMod(day, all.size.toLong()).toInt()
        val order = all.indices.map { all[(start + it) % all.size] }
        return order.firstOrNull { it.key !in recent } ?: order.first()
    }

    fun timesDone(key: String, done: List<StoicPractice>): Int = done.count { it.exercise == key }
}

/** Frase do dia: as estoicas do app ou os destaques dos seus livros. */
object DailyQuote {
    enum class Mix(val label: String) { Stoic("Só as estoicas"), Both("Misturar"), Mine("Só meus destaques") }

    data class Highlight(val note: BookNote, val book: Book?)

    /** Destaque do dia, ou null quando o dia é de frase estoica. */
    fun highlightOf(day: Long, notes: List<BookNote>, books: List<Book>, mix: Mix): Highlight? {
        if (mix == Mix.Stoic) return null
        val pool = notes.filter { it.daily && it.text.isNotBlank() }.sortedBy { it.id }
        if (pool.isEmpty()) return null
        if (mix == Mix.Both && Math.floorMod(day, 2L) == 0L) return null
        val n = pool[Math.floorMod(day / (if (mix == Mix.Both) 2 else 1), pool.size.toLong()).toInt()]
        return Highlight(n, books.firstOrNull { it.id == n.bookId })
    }
}

/** Busca no diário: revisões, notas do dia, humor, gratidão e controle, com filtro de humor. */
object DiarySearch {
    enum class MoodFilter(val label: String, val range: IntRange?) { All("todos", null), Low("1 a 2", 1..2), Mid("3", 3..3), High("4 a 5", 4..5) }

    data class Hit(val day: Long, val source: String, val snippet: String, val mood: Int?)

    private fun norm(s: String): String =
        java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** Trecho em volta da primeira ocorrência: "…a ansiedade antes da reunião passou…". */
    fun snippet(text: String, query: String, around: Int = 50): String {
        val clean = text.replace('\n', ' ').trim()
        if (query.isBlank()) return if (clean.length <= around * 2) clean else clean.take(around * 2).trimEnd() + "…"
        val i = norm(clean).indexOf(norm(query.trim()))
        if (i < 0) return clean.take(around * 2)
        val a = (i - around).coerceAtLeast(0)
        val b = (i + query.trim().length + around).coerceAtMost(clean.length)
        return (if (a > 0) "…" else "") + clean.substring(a, b).trim() + (if (b < clean.length) "…" else "")
    }

    fun search(
        query: String,
        filter: MoodFilter,
        reviews: List<Review>,
        notes: Collection<DayNote>,
        moods: List<MoodLog>,
        gratitude: List<Gratitude>,
        control: List<ControlNote>,
        practices: List<StoicPractice> = emptyList(),
        limit: Int = 50,
    ): List<Hit> {
        val q = norm(query.trim())
        val moodOf = moods.associate { it.day to it.mood }
        val texts = mutableListOf<Triple<Long, String, String>>()
        reviews.forEach { r ->
            val t = if (r.kind == ReviewKind.Morning) listOf(r.intention, r.obstacle, r.response) else listOf(r.good, r.bad, r.missed)
            val joined = t.filter(String::isNotBlank).joinToString(" · ")
            if (joined.isNotBlank()) texts += Triple(r.day, if (r.kind == ReviewKind.Morning) "Revisão da manhã" else "Revisão da noite", joined)
        }
        notes.forEach { n ->
            val joined = listOf(n.energy, n.drain, n.tomorrow, n.free).filter(String::isNotBlank).joinToString(" · ")
            if (joined.isNotBlank()) texts += Triple(n.day, "Nota do dia", joined)
        }
        moods.filter { it.note.isNotBlank() }.forEach { texts += Triple(it.day, "Humor", it.note) }
        gratitude.forEach { texts += Triple(it.day, "Gratidão", it.text) }
        control.forEach { c -> texts += Triple(c.day, "Controle", listOf(c.text, c.mine, c.notMine).filter(String::isNotBlank).joinToString(" · ")) }
        practices.filter { it.note.isNotBlank() }.forEach { p -> texts += Triple(p.day, Practices.byKey(p.exercise)?.name ?: "Prática", p.note) }
        return texts
            .filter { (day, _, t) -> (q.isEmpty() || norm(t).contains(q)) && (filter.range == null || moodOf[day]?.let { it in filter.range } == true) }
            .sortedByDescending { it.first }
            .take(limit)
            .map { (day, src, t) -> Hit(day, src, snippet(t, query), moodOf[day]) }
    }
}
