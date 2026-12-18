@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.insights

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hiago.desempenho.AppState
import com.hiago.desempenho.data.Goals
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Report
import com.hiago.desempenho.data.ReviewKind
import com.hiago.desempenho.data.WeekPanel
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt

internal fun reportData(state: AppState) = Report.Data(
    items = state.items, entries = state.entries, sleep = state.sleep, water = state.water, moods = state.moods,
    pomodoros = state.pomodoros, sessions = state.sessions, books = state.books, money = state.money,
    categories = state.moneyCategories, reviews = state.reviews, notes = state.notes, goals = state.areaGoals, areas = state.areas,
)

private val br = Locale.forLanguageTag("pt-BR")
private fun money(v: Double) = "R$ " + String.format(br, "%,.0f", v)

/** Relatório do mês: escolhe o mês e o que entra, vê a prévia e gera PDF ou CSV para compartilhar. */
@Composable
fun ReportScreen(state: AppState, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val now = YearMonth.from(LocalDate.ofEpochDay(state.today))
    val months = listOf(now.minusMonths(2), now.minusMonths(1), now)
    var month by rememberSaveable { mutableStateOf(now.toString()) }
    val m = YearMonth.parse(month)
    var sections by rememberSaveable { mutableStateOf(Report.Section.entries.filter { it != Report.Section.Diary }.map { it.name }) }
    val chosen = sections.mapNotNull { n -> Report.Section.entries.firstOrNull { it.name == n } }.toSet()
    val data = remember(state) { reportData(state) }
    val cover = remember(data, m) { Report.cover(data, m, state.today) }
    var busy by remember { mutableStateOf(false) }

    fun share(kind: String) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    if (kind == "csv") ReportFiles.csv(context, data, m, state.today, chosen)
                    else ReportFiles.pdf(context, state, data, m, state.today, chosen)
                }
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fotos", file)
                val send = Intent(Intent.ACTION_SEND)
                    .setType(if (kind == "csv") "text/csv" else "application/pdf")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, "Relatório · ${Report.monthName(m)}")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, "Salvar ou compartilhar"))
            } catch (e: Exception) {
                snackbar.showSnackbar("Não deu para gerar o arquivo: ${e.message}")
            } finally {
                busy = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Relatório do mês") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                months.forEach { x ->
                    FilterChip(
                        selected = x == m,
                        onClick = { month = x.toString() },
                        label = { Text(x.month.getDisplayName(java.time.format.TextStyle.FULL, br).replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            AppCard(padding = 14) {
                Text("Prévia", style = MaterialTheme.typography.labelSmall, color = DesempenhoTheme.colors.textSecondary)
                Text(Report.monthName(m), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.size(8.dp))
                coverRows(cover).chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        pair.forEach { (label, value) ->
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = DesempenhoTheme.colors.textSecondary)
                                Text(value, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    "Inclui: áreas e itens, metas com prazo, painel por semana, revisões e gastos por categoria, conforme o que você marcar abaixo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
            }
            Text("O que entra", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Report.Section.entries.forEach { s ->
                    FilterChip(
                        selected = s in chosen,
                        onClick = { sections = if (s in chosen) sections - s.name else sections + s.name },
                        label = { Text(s.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { share("csv") }, enabled = !busy && chosen.isNotEmpty(), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Planilha CSV")
                }
                Button(onClick = { share("pdf") }, enabled = !busy && chosen.isNotEmpty(), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Gerar PDF")
                }
            }
            Text(
                "O arquivo é criado no celular e você escolhe onde salvar ou com quem compartilhar.",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            Spacer(Modifier.size(16.dp))
        }
    }
}

private fun coverRows(c: Report.Cover): List<Pair<String, String>> = listOfNotNull(
    c.discipline?.let { "Itens feitos" to "${(it * 100).roundToInt()}%" },
    "Foco" to WeekPanel.hm(c.focusMinutes.toDouble()),
    c.sleepAvg?.let { "Sono médio" to WeekPanel.hm(it) },
    "Leitura" to if (c.booksFinished > 0) "${c.booksFinished} ${if (c.booksFinished == 1) "livro" else "livros"}" else "${c.pages} págs",
    "Saldo" to (if (c.balance >= 0) "+" else "−") + money(kotlin.math.abs(c.balance)),
    c.moodAvg?.let { "Humor" to String.format(br, "%.1f", it) },
)

/** Arquivos do relatório, na pasta de cache compartilhável. */
private object ReportFiles {
    private fun dir(context: Context) = File(context.cacheDir, "relatorios").apply { mkdirs() }

    fun csv(context: Context, data: Report.Data, m: YearMonth, today: Long, sections: Set<Report.Section>): File {
        val f = File(dir(context), "relatorio-$m.csv")
        // BOM para o Excel abrir os acentos certos
        f.writeText("﻿" + Report.csv(data, m, today, sections), Charsets.UTF_8)
        return f
    }

    fun pdf(context: Context, state: AppState, data: Report.Data, m: YearMonth, today: Long, sections: Set<Report.Section>): File {
        val doc = PdfDocument()
        val w = 595; val h = 842; val margin = 48f
        val title = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val head = Paint().apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val body = Paint().apply { textSize = 10.5f; isAntiAlias = true }
        val muted = Paint().apply { textSize = 9f; color = 0xFF666666.toInt(); isAntiAlias = true }
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun newPage() {
            page?.let(doc::finishPage)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
            y = margin
            page!!.canvas.drawText("Relatório · ${Report.monthName(m)} · página $pageNo", margin, h - 24f, muted)
        }
        fun need(space: Float) { if (page == null || y + space > h - margin) newPage() }
        fun line(text: String, p: Paint = body, gap: Float = 4f) {
            // quebra simples por largura
            val words = text.split(' ')
            var cur = ""
            val lines = mutableListOf<String>()
            words.forEach { wd ->
                val next = if (cur.isEmpty()) wd else "$cur $wd"
                if (p.measureText(next) > w - 2 * margin && cur.isNotEmpty()) { lines += cur; cur = wd } else cur = next
            }
            if (cur.isNotEmpty()) lines += cur
            lines.forEach { l ->
                need(p.textSize + gap)
                y += p.textSize
                page!!.canvas.drawText(l, margin, y, p)
                y += gap
            }
        }
        fun section(name: String) { need(40f); y += 12f; line(name, head, 6f) }

        val r = Report.range(m, today)
        val cover = Report.cover(data, m, today)
        newPage()
        line(Report.monthName(m), title, 10f)
        line("${cover.loggedDays} dias com registro", muted, 10f)
        coverRows(cover).forEach { (k, v) -> line("$k: $v") }

        if (Report.Section.Habits in sections) {
            section("Áreas e itens")
            state.areas.forEach { a ->
                val list = state.items.filter { it.areaId == a.id && it.createdDay <= r.last }
                if (list.isEmpty()) return@forEach
                line("${a.icon} ${a.name}", head, 4f)
                list.forEach { i -> line("   " + itemLine(i, state, r)) }
            }
            state.items.filter { i -> state.areas.none { it.id == i.areaId } && i.createdDay <= r.last }.takeIf { it.isNotEmpty() }?.let { rest ->
                line("Sem área", head, 4f)
                rest.forEach { i -> line("   " + itemLine(i, state, r)) }
            }
            val goals = state.areaGoals.filter { it.startDay <= r.last && it.endDay >= r.first }
            if (goals.isNotEmpty()) {
                section("Metas com prazo")
                goals.forEach { g ->
                    val item = state.items.firstOrNull { it.id == g.itemId }
                    val p = Goals.progress(g, Goals.done(g, item, state.byDay(g.itemId ?: -1), today), today)
                    val unit = if (g.unit.isBlank()) "" else " ${g.unit}"
                    line("${g.title}: ${num(p.done)} de ${num(g.target)}$unit (${(p.fraction * 100).roundToInt()}%) · até ${LocalDate.ofEpochDay(g.endDay)}")
                }
            }
            section("Painel por semana")
            var ws = Logic.weekStart(r.first)
            val input = panelInput(state, ws, r.last)
            while (ws <= r.last) {
                val parts = WeekPanel.Series.entries.filter { input.has(it) }.mapNotNull { s ->
                    WeekPanel.weekValue(input, s, ws, today)?.let { "${s.label} ${WeekPanel.format(s, it)}" }
                }
                line("Semana de ${LocalDate.ofEpochDay(ws).dayOfMonth}/${LocalDate.ofEpochDay(ws).monthValue}: " + parts.joinToString(" · ").ifEmpty { "sem registros" })
                ws += 7
            }
        }
        if (Report.Section.Body in sections || Report.Section.Mind in sections) {
            val input = panelInput(state, r.first, r.last)
            section(listOfNotNull("Corpo".takeIf { Report.Section.Body in sections }, "Mente".takeIf { Report.Section.Mind in sections }).joinToString(" e "))
            if (Report.Section.Body in sections) {
                line("Sono: " + (input.sleepMinutes.values.takeIf { it.isNotEmpty() }?.let { "média de ${WeekPanel.hm(it.average())} em ${it.size} noites" } ?: "sem registro"))
                line("Água: " + (input.waterMl.values.takeIf { it.isNotEmpty() }?.let { String.format(br, "média de %.1f L por dia", it.average() / 1000) } ?: "sem registro"))
            }
            if (Report.Section.Mind in sections) {
                line("Humor: " + (input.mood.values.takeIf { it.isNotEmpty() }?.let { String.format(br, "média %.1f em %d dias", it.average(), it.size) } ?: "sem registro"))
                val links = WeekPanel.links(panelInput(state, today - 59, today), today - 59, today).take(3)
                links.forEach { line("• " + WeekPanel.phrase(it)) }
            }
        }
        if (Report.Section.Money in sections) {
            section("Dinheiro")
            line("Entradas ${money(cover.income)} · gastos ${money(cover.expenses)} · saldo ${money(cover.balance)}")
            Report.byCategory(data, m, today).forEach { (c, v) -> line("   $c: ${money(v)}") }
        }
        if (Report.Section.Diary in sections) {
            section("Revisões e notas")
            for (d in r) {
                val mr = state.review(d, ReviewKind.Morning)
                val er = state.review(d, ReviewKind.Evening)
                val note = state.notes[d]
                if (mr == null && er == null && (note == null || note.isEmpty)) continue
                line(LocalDate.ofEpochDay(d).toString(), head, 2f)
                mr?.let { listOf(it.intention, it.obstacle, it.response).filter(String::isNotBlank).forEach { t -> line("   Manhã: $t") } }
                er?.let { listOf(it.good, it.bad, it.missed).filter(String::isNotBlank).forEach { t -> line("   Noite: $t") } }
                note?.let { listOf(it.energy, it.drain, it.tomorrow, it.free).filter(String::isNotBlank).forEach { t -> line("   Nota: $t") } }
            }
        }
        page?.let(doc::finishPage)
        val f = File(dir(context), "relatorio-$m.pdf")
        f.outputStream().use(doc::writeTo)
        doc.close()
        return f
    }

    private fun num(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else String.format(br, "%.1f", v)

    private fun itemLine(i: com.hiago.desempenho.data.Item, state: AppState, r: LongRange): String {
        val byDay = state.byDay(i.id)
        val sched = r.filter { d -> i.createdDay <= d && Logic.isScheduled(i, d) }
        val unit = if (i.unit.isBlank()) "" else " ${i.unit}"
        return when (i.type) {
            ItemType.YesNo -> "${i.name}: ${r.count { Logic.isDone(i, byDay[it]) }} de ${sched.size} dias"
            ItemType.Counter -> "${i.name}: ${num(r.sumOf { byDay[it]?.takeIf { e -> !e.skipped }?.value ?: 0.0 })}$unit no mês"
            else -> {
                val vals = r.mapNotNull { byDay[it]?.takeIf { e -> !e.skipped }?.value }
                if (vals.isEmpty()) "${i.name}: sem registro" else "${i.name}: média ${num(vals.average())}$unit (${vals.size} registros)"
            }
        }
    }
}
