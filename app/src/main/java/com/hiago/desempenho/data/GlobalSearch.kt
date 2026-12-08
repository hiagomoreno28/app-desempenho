package com.hiago.desempenho.data

/**
 * Busca global: procura o texto em itens, livros e destaques, diário, dinheiro, tarefas e
 * estudos, sem diferenciar acento nem maiúscula. O resultado vem agrupado por lugar.
 */
object GlobalSearch {
    enum class Group(val label: String) {
        Items("Itens"), Books("Livros e destaques"), Diary("Diário"), Money("Dinheiro"), Tasks("Tarefas"), Study("Estudos"),
    }

    /** Para onde o toque no resultado leva. */
    sealed interface Target {
        data class Item(val id: Long) : Target
        data class Book(val id: Long) : Target
        data class Diary(val day: Long) : Target
        data class Money(val id: Long) : Target
        data object Tasks : Target
        data class Deck(val id: Long) : Target
        data object Study : Target
    }

    data class Hit(
        val group: Group,
        val title: String,
        val subtitle: String,
        val target: Target,
        /** Dia do registro (para ordenar e mostrar), quando houver. */
        val day: Long? = null,
        /** Valor em reais (só Dinheiro; sinal negativo = gasto). */
        val amount: Double? = null,
    )

    data class Input(
        val areas: List<Area> = emptyList(),
        val items: List<Item> = emptyList(),
        val books: List<Book> = emptyList(),
        val bookNotes: List<BookNote> = emptyList(),
        val reviews: List<Review> = emptyList(),
        val notes: Collection<DayNote> = emptyList(),
        val moods: List<MoodLog> = emptyList(),
        val gratitude: List<Gratitude> = emptyList(),
        val control: List<ControlNote> = emptyList(),
        val practices: List<StoicPractice> = emptyList(),
        val money: List<MoneyEntry> = emptyList(),
        val moneyCategories: List<MoneyCategory> = emptyList(),
        val tasks: List<Task> = emptyList(),
        val projects: List<Project> = emptyList(),
        val courses: List<Course> = emptyList(),
        val decks: List<Deck> = emptyList(),
        val cards: List<Card> = emptyList(),
    )

    fun norm(s: String): String =
        java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** Até [perGroup] resultados por lugar; precisa de pelo menos 2 letras. */
    fun search(query: String, input: Input, perGroup: Int = 20): List<Hit> {
        val q = norm(query.trim())
        if (q.length < 2) return emptyList()
        fun has(vararg s: String) = s.any { norm(it).contains(q) }
        val areaName = input.areas.associate { it.id to it.name }
        val out = mutableListOf<Hit>()

        out += input.items.filter { has(it.name) }.map { i ->
            Hit(Group.Items, i.name, i.areaId?.let(areaName::get) ?: "Sem área", Target.Item(i.id))
        }.take(perGroup)

        val bookTitle = input.books.associate { it.id to it.title }
        val books = input.books.filter { has(it.title, it.author) }.map { b ->
            val count = input.bookNotes.count { it.bookId == b.id }
            Hit(Group.Books, b.title, listOfNotNull(b.author.ifBlank { null }, if (count > 0) "$count anotações" else null).joinToString(" · ").ifBlank { "Livro" }, Target.Book(b.id))
        }
        val notes = input.bookNotes.filter { has(it.text) }.sortedByDescending { it.day }.map { n ->
            Hit(
                Group.Books,
                "“" + DiarySearch.snippet(n.text, query, 40) + "”",
                listOfNotNull(n.bookId?.let(bookTitle::get), n.page?.let { "pág. $it" }).joinToString(" · ").ifBlank { "Anotação" },
                n.bookId?.let { Target.Book(it) } ?: Target.Study,
                day = n.day,
            )
        }
        out += (books + notes).take(perGroup)

        out += DiarySearch.search(
            query, DiarySearch.MoodFilter.All, input.reviews, input.notes, input.moods, input.gratitude, input.control, input.practices,
            limit = perGroup,
        ).map { h -> Hit(Group.Diary, h.source, h.snippet, Target.Diary(h.day), day = h.day) }

        val catName = input.moneyCategories.associate { it.id to it.name }
        out += input.money
            .filter { e -> has(e.description, e.categoryId?.let(catName::get).orEmpty()) }
            .sortedByDescending { it.day }
            .take(perGroup)
            .map { e ->
                Hit(
                    Group.Money,
                    e.description.ifBlank { e.categoryId?.let(catName::get) ?: "Lançamento" },
                    e.categoryId?.let(catName::get) ?: "Sem categoria",
                    Target.Money(e.id),
                    day = e.day,
                    amount = if (e.kind == MoneyKind.Income) e.amount else -e.amount,
                )
            }

        val projectName = input.projects.associate { it.id to it.name }
        val projects = input.projects.filter { has(it.name, it.note) }.map { p ->
            Hit(Group.Tasks, p.name, if (p.done) "Projeto concluído" else "Projeto", Target.Tasks)
        }
        val tasks = input.tasks.filter { has(it.title, it.note) }
            .sortedWith(compareBy<Task> { it.done }.thenByDescending { it.createdDay })
            .map { t ->
                val where = t.projectId?.let(projectName::get) ?: t.areaId?.let(areaName::get)
                Hit(Group.Tasks, t.title, listOfNotNull(where, if (t.done) "feita" else null).joinToString(" · ").ifBlank { "Tarefa" }, Target.Tasks, day = t.dueDay)
            }
        out += (projects + tasks).take(perGroup)

        val deckName = input.decks.associate { it.id to it.name }
        val study = input.courses.filter { has(it.name, it.platform, it.note) }.map { c ->
            Hit(Group.Study, c.name, c.platform.ifBlank { "Curso" }, Target.Study)
        } + input.decks.filter { has(it.name) }.map { d ->
            Hit(Group.Study, d.name, "Baralho · ${input.cards.count { it.deckId == d.id }} cartões", Target.Deck(d.id))
        } + input.cards.filter { has(it.front, it.back) }.map { c ->
            Hit(Group.Study, c.front, deckName[c.deckId] ?: "Cartão", Target.Deck(c.deckId))
        }
        out += study.take(perGroup)
        return out
    }
}
