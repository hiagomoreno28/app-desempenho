package com.hiago.desempenho.data

import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Extrato do banco (OFX ou CSV) virando lançamentos: lê, sugere a categoria pelo que você já
 * lançou antes com a mesma descrição e marca o que já está no app.
 */
object Statement {
    data class Line(
        val day: Long,
        /** Positivo = entrada; negativo = saída. */
        val amount: Double,
        val description: String,
        /** Identificador do banco (FITID), quando houver. */
        val id: String = "",
    )

    data class Row(
        val line: Line,
        val kind: MoneyKind,
        val categoryId: Long?,
        /** Categoria veio do histórico (aprendida). */
        val learned: Boolean,
        /** Já existe um lançamento igual no app. */
        val duplicate: Boolean,
    ) {
        fun toEntry(): MoneyEntry = MoneyEntry(
            day = line.day, kind = kind, amount = Math.abs(line.amount), categoryId = if (kind == MoneyKind.Expense) categoryId else null,
            description = line.description, payment = "extrato",
        )
    }

    // ---------- leitura ----------

    fun parse(text: String): List<Line> {
        val t = text.removePrefix("﻿")
        return if (t.contains("<STMTTRN>", ignoreCase = true) || t.trimStart().startsWith("OFXHEADER") || t.contains("<OFX>", ignoreCase = true)) parseOfx(t) else parseCsv(t)
    }

    private fun tag(block: String, name: String): String? =
        Regex("<$name>([^<\\r\\n]*)", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    fun parseOfx(text: String): List<Line> =
        Regex("<STMTTRN>(.*?)(</STMTTRN>|(?=<STMTTRN>)|$)", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(text).mapNotNull { m ->
                val b = m.groupValues[1]
                val date = tag(b, "DTPOSTED")?.take(8) ?: return@mapNotNull null
                val day = runCatching { LocalDate.parse(date, DateTimeFormatter.BASIC_ISO_DATE).toEpochDay() }.getOrNull() ?: return@mapNotNull null
                val amount = tag(b, "TRNAMT")?.let(::number) ?: return@mapNotNull null
                val desc = listOfNotNull(tag(b, "MEMO"), tag(b, "NAME")).distinct().joinToString(" ").ifBlank { "Lançamento" }
                Line(day, amount, clean(desc), tag(b, "FITID") ?: "")
            }.toList()

    /** Número de extrato: "1.234,56", "-54.90", "R$ 12,00", "(10,00)". */
    fun number(s: String): Double? {
        var t = s.trim().replace("R$", "").replace(" ", "").replace(" ", "")
        var neg = false
        if (t.startsWith("(") && t.endsWith(")")) { neg = true; t = t.trim('(', ')') }
        if (t.startsWith("-")) { neg = !neg; t = t.drop(1) } else if (t.startsWith("+")) t = t.drop(1)
        if (t.isEmpty() || t.any { !it.isDigit() && it != '.' && it != ',' }) return null
        val lastComma = t.lastIndexOf(','); val lastDot = t.lastIndexOf('.')
        t = when {
            lastComma > lastDot -> t.replace(".", "").replace(',', '.')
            lastDot > lastComma && lastComma >= 0 -> t.replace(",", "")
            else -> t
        }
        val v = t.toDoubleOrNull() ?: return null
        return if (neg) -v else v
    }

    private fun date(s: String): Long? {
        val t = s.trim().trim('"')
        val fmts = listOf("dd/MM/yyyy", "yyyy-MM-dd", "dd/MM/yy", "dd-MM-yyyy", "yyyy/MM/dd")
        for (f in fmts) {
            runCatching { return LocalDate.parse(t.take(f.length.coerceAtMost(t.length)), DateTimeFormatter.ofPattern(f)).toEpochDay() }
        }
        return null
    }

    private fun split(line: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quoted = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && quoted && i + 1 < line.length && line[i + 1] == '"' -> { cur.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == sep && !quoted -> { out += cur.toString().trim(); cur.clear() }
                else -> cur.append(c)
            }
            i++
        }
        out += cur.toString().trim()
        return out
    }

    /**
     * CSV de banco: acha sozinho as colunas de data, valor e descrição. Se nenhum valor vier
     * negativo (fatura de cartão), tudo conta como saída.
     */
    fun parseCsv(text: String): List<Line> {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val sep = listOf(';', ',', '\t').maxBy { c -> lines.take(5).sumOf { l -> split(l, c).size } }
        val rows = lines.map { split(it, sep) }
        val width = rows.maxOf { it.size }
        val data = rows.filter { r -> r.any { date(it) != null } }
        if (data.isEmpty()) return emptyList()
        fun score(col: Int, ok: (String) -> Boolean) = data.count { it.getOrNull(col)?.let(ok) == true }
        val dateCol = (0 until width).maxBy { c -> score(c) { date(it) != null } }
        val amountCol = (0 until width).filter { it != dateCol }.maxBy { c -> score(c) { number(it) != null } * 10 - c }
        val descCol = (0 until width).filter { it != dateCol && it != amountCol }
            .maxByOrNull { c -> data.sumOf { it.getOrNull(c)?.count(Char::isLetter) ?: 0 } }
        val parsed = data.mapNotNull { r ->
            val d = r.getOrNull(dateCol)?.let(::date) ?: return@mapNotNull null
            val v = r.getOrNull(amountCol)?.let(::number) ?: return@mapNotNull null
            Line(d, v, clean(descCol?.let { r.getOrNull(it) }.orEmpty().ifBlank { "Lançamento" }))
        }
        return if (parsed.none { it.amount < 0 }) parsed.map { it.copy(amount = -it.amount) } else parsed
    }

    private fun clean(s: String): String = s.replace(Regex("\\s+"), " ").trim().trim('"')

    // ---------- categorias e repetidos ----------

    /** Chave da descrição: sem acento, sem números e pontuação, as 3 primeiras palavras. "PAG*LOJA 123" -> "PAG LOJA". */
    fun key(description: String): String =
        Normalizer.normalize(description.uppercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^A-Z ]"), " ").split(' ').filter { it.length > 1 }.take(3).joinToString(" ")

    /** Categoria mais usada antes para a mesma chave de descrição. */
    fun learn(entries: List<MoneyEntry>): Map<String, Long> =
        entries.filter { it.kind == MoneyKind.Expense && it.categoryId != null && it.description.isNotBlank() }
            .groupBy { key(it.description) }
            .filterKeys { it.isNotBlank() }
            .mapValues { (_, l) -> l.groupingBy { it.categoryId!! }.eachCount().maxBy { it.value }.key }

    fun rows(lines: List<Line>, existing: List<MoneyEntry>, fallback: Long? = null): List<Row> {
        val memory = learn(existing)
        val used = mutableSetOf<Long>()
        return lines.sortedBy { it.day }.map { l ->
            val kind = if (l.amount < 0) MoneyKind.Expense else MoneyKind.Income
            val cat = memory[key(l.description)]
            // repetido: mesmo tipo e valor, até 2 dias de diferença; cada lançamento do app casa uma vez só
            val dup = existing.firstOrNull { e ->
                e.id !in used && e.kind == kind && Math.abs(e.amount - Math.abs(l.amount)) < 0.005 && Math.abs(e.day - l.day) <= 2
            }
            if (dup != null) used += dup.id
            Row(l, kind, cat ?: if (kind == MoneyKind.Expense) fallback else null, learned = cat != null, duplicate = dup != null)
        }
    }
}

/** Avisos do Dinheiro: categorias que passaram do orçamento e contas fixas que vencem. */
object MoneyAlerts {
    /** Categorias com orçamento que passaram do limite no mês de [today] (id e quanto passou). */
    fun overBudget(categories: List<MoneyCategory>, entries: List<MoneyEntry>, today: Long): List<Pair<MoneyCategory, Double>> {
        val spent = Money.byCategory(Money.inMonth(entries, Money.month(today)))
        return categories.filter { !it.archived && (it.budget ?: 0.0) > 0 }.mapNotNull { c ->
            val s = spent[c.id] ?: 0.0
            if (s > c.budget!!) c to (s - c.budget) else null
        }
    }

    /** Conta fixa a pagar e em quantos dias vence (negativo = atrasada). */
    data class Bill(val recurring: Recurring, val due: Long, val inDays: Int) {
        val whenText: String get() = when {
            inDays < 0 -> if (inDays == -1) "venceu ontem" else "venceu há ${-inDays} dias"
            inDays == 0 -> "vence hoje"
            inDays == 1 -> "vence amanhã"
            else -> "em $inDays dias"
        }
    }

    /** Contas fixas (saídas) ainda não pagas no mês, por vencimento. */
    fun bills(recurring: List<Recurring>, entries: List<MoneyEntry>, today: Long): List<Bill> =
        recurring.filter { it.kind == MoneyKind.Expense }.mapNotNull { r ->
            val s = Money.recurringState(r, entries, today)
            if (s != Money.RecurringState.Upcoming && s != Money.RecurringState.Late) return@mapNotNull null
            val due = Money.dayIn(Money.month(today), r.dayOfMonth)
            Bill(r, due, (due - today).toInt())
        }.sortedBy { it.due }

    /** Lembrar 2 dias antes e no dia. */
    fun toRemind(bills: List<Bill>): List<Bill> = bills.filter { it.inDays == 2 || it.inDays == 0 }
}
