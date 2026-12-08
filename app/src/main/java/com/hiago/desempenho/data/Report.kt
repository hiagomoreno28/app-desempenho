package com.hiago.desempenho.data

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt

/** Relatório do mês: números de capa e a planilha CSV (um dia por linha). */
object Report {
    enum class Section(val label: String) { Habits("Hábitos"), Body("Corpo"), Mind("Mente"), Money("Dinheiro"), Diary("Diário (texto)") }

    data class Data(
        val items: List<Item>,
        val entries: Map<Long, Map<Long, Entry>>,
        val sleep: List<SleepLog>,
        val water: Map<Long, Int>,
        val moods: List<MoodLog>,
        val pomodoros: List<Pomodoro>,
        val sessions: List<ReadingSession>,
        val books: List<Book>,
        val money: List<MoneyEntry>,
        val categories: List<MoneyCategory>,
        val reviews: List<Review>,
        val notes: Map<Long, DayNote>,
        val goals: List<AreaGoal>,
        val areas: List<Area>,
    )

    data class Cover(
        val month: YearMonth,
        /** Fração dos itens programados feitos no mês. */
        val discipline: Double?,
        val focusMinutes: Int,
        val sleepAvg: Double?,
        val pages: Int,
        val booksFinished: Int,
        val income: Double,
        val expenses: Double,
        val moodAvg: Double?,
        val loggedDays: Int,
    ) {
        val balance: Double get() = income - expenses
    }

    fun range(m: YearMonth, today: Long): LongRange {
        val a = m.atDay(1).toEpochDay()
        val b = minOf(m.atEndOfMonth().toEpochDay(), today)
        return a..b
    }

    fun cover(d: Data, m: YearMonth, today: Long): Cover {
        val r = range(m, today)
        val input = WeekPanel.input(d.items, d.entries, d.sleep, d.pomodoros, d.sessions, d.moods, d.water, d.money, r.first, r.last)
        val shares = input.doneShare.values
        return Cover(
            month = m,
            discipline = if (shares.isEmpty()) null else shares.average(),
            focusMinutes = input.focusMinutes.values.sum(),
            sleepAvg = input.sleepMinutes.values.takeIf { it.isNotEmpty() }?.average(),
            pages = input.pages.values.sum(),
            booksFinished = d.books.count { it.finishedDay != null && it.finishedDay in r },
            income = d.money.filter { it.day in r && it.kind == MoneyKind.Income }.sumOf { it.amount },
            expenses = d.money.filter { it.day in r && it.kind == MoneyKind.Expense }.sumOf { it.amount },
            moodAvg = input.mood.values.takeIf { it.isNotEmpty() }?.average(),
            loggedDays = d.entries.values.flatMap { it.keys }.filter { it in r }.distinct().size,
        )
    }

    private val br = Locale.forLanguageTag("pt-BR")
    private fun num(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else String.format(Locale.US, "%.2f", v)

    /** Escapa um campo CSV (separador ;, padrão das planilhas em português). */
    fun cell(s: String): String = if (s.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    /** Planilha do mês: uma linha por dia, colunas conforme as seções escolhidas. */
    fun csv(d: Data, m: YearMonth, today: Long, sections: Set<Section>): String {
        val r = range(m, today)
        val items = d.items.filter { !it.archived && it.createdDay <= r.last }
        val input = WeekPanel.input(d.items, d.entries, d.sleep, d.pomodoros, d.sessions, d.moods, d.water, d.money, r.first, r.last)
        val head = mutableListOf("data")
        if (Section.Habits in sections) {
            head += "itens feitos (%)"
            items.forEach { head += if (it.unit.isBlank()) it.name else "${it.name} (${it.unit})" }
            head += listOf("foco (min)", "leitura (págs)")
        }
        if (Section.Body in sections) head += listOf("sono (min)", "água (ml)")
        if (Section.Mind in sections) head += "humor (1 a 5)"
        if (Section.Money in sections) head += listOf("gastos (R$)", "entradas (R$)")
        if (Section.Diary in sections) head += listOf("revisão da manhã", "revisão da noite", "nota do dia")
        val rows = mutableListOf(head.joinToString(";") { cell(it) })
        for (day in r) {
            val row = mutableListOf(LocalDate.ofEpochDay(day).toString())
            if (Section.Habits in sections) {
                row += input.doneShare[day]?.let { (it * 100).roundToInt().toString() } ?: ""
                items.forEach { i ->
                    val e = d.entries[i.id]?.get(day)
                    row += when {
                        e == null -> ""
                        e.skipped -> "pulado"
                        i.type == ItemType.YesNo -> if (Logic.isDone(i, e)) "1" else "0"
                        else -> e.value?.let(::num) ?: ""
                    }
                }
                row += input.focusMinutes[day]?.toString() ?: ""
                row += input.pages[day]?.toString() ?: ""
            }
            if (Section.Body in sections) {
                row += input.sleepMinutes[day]?.toString() ?: ""
                row += input.waterMl[day]?.toString() ?: ""
            }
            if (Section.Mind in sections) row += input.mood[day]?.toString() ?: ""
            if (Section.Money in sections) {
                row += input.spent[day]?.let(::num) ?: ""
                row += d.money.filter { it.day == day && it.kind == MoneyKind.Income }.sumOf { it.amount }.takeIf { it > 0 }?.let(::num) ?: ""
            }
            if (Section.Diary in sections) {
                val mr = d.reviews.firstOrNull { it.day == day && it.kind == ReviewKind.Morning }
                val er = d.reviews.firstOrNull { it.day == day && it.kind == ReviewKind.Evening }
                row += mr?.let { listOf(it.intention, it.obstacle, it.response).filter(String::isNotBlank).joinToString(" | ") } ?: ""
                row += er?.let { listOf(it.good, it.bad, it.missed).filter(String::isNotBlank).joinToString(" | ") } ?: ""
                row += d.notes[day]?.let { n -> listOf(n.energy, n.drain, n.tomorrow, n.free).filter(String::isNotBlank).joinToString(" | ") } ?: ""
            }
            rows += row.joinToString(";") { cell(it) }
        }
        return rows.joinToString("\r\n", postfix = "\r\n")
    }

    /** Gastos por categoria no mês, do maior para o menor. */
    fun byCategory(d: Data, m: YearMonth, today: Long): List<Pair<String, Double>> {
        val r = range(m, today)
        return d.money.filter { it.day in r && it.kind == MoneyKind.Expense }
            .groupBy { it.categoryId }
            .map { (c, l) -> (d.categories.firstOrNull { it.id == c }?.let { "${it.icon} ${it.name}" } ?: "Sem categoria") to l.sumOf { it.amount } }
            .sortedByDescending { it.second }
    }

    fun monthName(m: YearMonth): String =
        m.month.getDisplayName(java.time.format.TextStyle.FULL, br).replaceFirstChar { it.uppercase() } + " de ${m.year}"
}
