package com.hiago.desempenho.ui.insights

import com.hiago.desempenho.data.Prod
import com.hiago.desempenho.ui.prod.hm
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Insights
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.InsightCard
import com.hiago.desempenho.ui.components.Period
import com.hiago.desempenho.ui.components.PeriodSelector
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.Strength
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.data.Discipline
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.data.WeeklyReview
import com.hiago.desempenho.ui.stoic.DisciplineCard
import com.hiago.desempenho.ui.stoic.WeeklyCard
import com.hiago.desempenho.ui.stoic.WeeklyDialog
import kotlin.math.abs
import kotlin.math.roundToInt

private fun lower(item: Item) = item.name.replaceFirstChar { it.lowercase() }

private fun v(item: Item, value: Double): String = when (item.type) {
    ItemType.YesNo -> "${(value * 100).roundToInt()}% dos dias"
    ItemType.Rating -> "${fmt(value)} de 5"
    else -> ItemText.value(item, value) ?: fmt(value)
}

/** Condição de x em português comum: "dorme menos de 6,5 h" vira "sono abaixo de 6,5 h". */
private fun condLow(f: Insights.Finding): String =
    if (f.x.type == ItemType.YesNo) "não faz ${lower(f.x)}" else "${lower(f.x)} fica abaixo de ${ItemText.value(f.x, f.threshold) ?: fmt(f.threshold)}"

private fun condHigh(f: Insights.Finding): String =
    if (f.x.type == ItemType.YesNo) "faz ${lower(f.x)}" else "${lower(f.x)} chega a ${ItemText.value(f.x, f.threshold) ?: fmt(f.threshold)} ou mais"

/** Frase do padrão: "Nos dias em que sono chega a 7 h ou mais, produtividade fica em 4 de 5 contra 2,5 de 5 nos demais." */
fun phrase(f: Insights.Finding): String {
    val y = lower(f.y)
    val head = if (f.lag) "No dia seguinte aos dias em que ${condHigh(f)}" else "Nos dias em que ${condHigh(f)}"
    return "$head, $y fica em ${v(f.y, f.meanHigh)} contra ${v(f.y, f.meanLow)} nos demais."
}

/** Frase do gargalo: o que cai, quanto, e quando. */
fun bottleneckPhrase(f: Insights.Finding): String {
    val drop = f.meanHigh - f.meanLow
    val amount = when (f.y.type) {
        ItemType.Rating -> "${fmt(drop)} ponto${if (drop >= 2) "s" else ""}"
        ItemType.YesNo -> "${(drop * 100).roundToInt()} pontos percentuais"
        else -> ItemText.value(f.y, drop) ?: fmt(drop)
    }
    val pct = if (f.meanHigh != 0.0) " (${(abs(drop / f.meanHigh) * 100).roundToInt()}%)" else ""
    return if (f.lag) {
        "Nos dias em que ${condLow(f)}, ${lower(f.y)} no dia seguinte cai em média $amount$pct."
    } else {
        "Nos dias em que ${condLow(f)}, ${lower(f.y)} cai em média $amount$pct."
    }
}

private fun strengthOf(r: Double) = when (Insights.strength(r)) {
    Insights.Strength.Weak -> Strength.Weak
    Insights.Strength.Medium -> Strength.Medium
    Insights.Strength.Strong -> Strength.Strong
}

/** Insights: gargalo em destaque, padrões e o comparador. */
@Composable
fun InsightsScreen(
    state: AppState,
    prefs: Prefs,
    modifier: Modifier = Modifier,
    onSettings: () -> Unit = {},
    onSaveWeekly: (WeeklyReview) -> Unit = {},
    /** Planejamento da semana, logo abaixo da revisão de domingo. */
    weekPlan: @Composable () -> Unit = {},
    /** Avisado quando a aba aparece (primeiros passos). */
    onShown: () -> Unit = {},
    /** Abre o relatório do mês. */
    onReport: () -> Unit = {},
) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onShown() }
    val thisWeek = Stoic.weekStart(state.today)
    val budget = remember(state.money, state.moneyCategories, state.today) {
        Discipline.budgetShare(Money.summary(state.money, state.moneyCategories, Money.month(state.today), state.today))
    }
    val weeks = remember(state, budget) {
        (7 downTo 0).map { k ->
            val start = thisWeek - 7L * k
            Discipline.week(state.items, state.entries, state.reviews, if (k == 0) budget else null, start, state.today)
        }
    }
    var weekly by remember { mutableStateOf<WeeklyReview?>(null) }
    weekly?.let { w ->
        // minutos de pomodoro por área na semana da revisão, comparados com a anterior
        val focus = remember(state.pomodoros, w.weekStart) {
            val now = Prod.focusByArea(state.pomodoros, w.weekStart, w.weekStart + 6)
            val before = Prod.focusByArea(state.pomodoros, w.weekStart - 7, w.weekStart - 1)
            val rows = now.entries.sortedByDescending { it.value }.map { (areaId, min) ->
                val a = state.area(areaId)
                val prev = before[areaId] ?: 0
                (a?.let { "${it.icon} ${it.name}" } ?: "Sem área") to (hm(min) + if (prev > 0) " (antes ${hm(prev)})" else "")
            }
            if (rows.size > 1) rows + ("Total" to hm(now.values.sum())) else rows
        }
        WeeklyDialog(w, onSaveWeekly, { weekly = null }, focus)
    }
    var period by rememberSaveable { mutableStateOf(Period.entries.firstOrNull { it.days == prefs.period("insights") } ?: Period.D30) }
    val days = maxOf(period.days, 30)
    val from = state.today - days + 1
    val logged = state.daysWithEntries.size
    val data = remember(state) { Insights.Data(state.entries, state.daysWithEntries) }
    val findings = remember(state, days) { Insights.findings(state.items, data, from, state.today) }
    val bottleneck = remember(findings) { Insights.bottleneck(findings) }

    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Progresso", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(top = 8.dp))
            com.hiago.desempenho.ui.components.SettingsButton(onSettings)
        }
        WeekPanelCard(state)
        DisciplineCard(weeks.last(), weeks.dropWhile { it.score == null })
        val review = state.weekly.firstOrNull { it.weekStart == thisWeek }
        WeeklyCard(review, isSunday = state.today == thisWeek + 6) {
            weekly = review ?: WeeklyReview(thisWeek, score = weeks.last().score)
        }
        weekPlan()
        CrossAreaCard(state)
        ReportRow(onReport)
        Text("Insights", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
        Text(
            if (days == 365) "Analisando o último ano" else "Analisando os últimos $days dias",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        PeriodSelector(period, { period = it; prefs.setPeriod("insights", it.days) })

        if (logged < Insights.MIN_DAYS) {
            AppCard {
                Text("$logged de ${Insights.MIN_DAYS} dias", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { logged / Insights.MIN_DAYS.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    trackColor = DesempenhoTheme.colors.track,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Mais ${Insights.MIN_DAYS - logged} dias e os padrões aparecem. O app cruza seus itens dia a dia " +
                        "e mostra só o que se repete o bastante para ser confiável.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DesempenhoTheme.colors.textSecondary,
                )
            }
            return@Column
        }

        if (bottleneck != null) {
            SectionHeader("Gargalo")
            InsightCard(
                sentence = bottleneckPhrase(bottleneck),
                strength = strengthOf(bottleneck.r),
                baseText = "base: ${bottleneck.n} dias, ${bottleneck.lowDays} com ${lower(bottleneck.x)} baixo",
                highlight = true,
            )
        }

        SectionHeader("Padrões")
        val shown = findings.filter { it != bottleneck }.take(8)
        if (shown.isEmpty()) {
            AppCard {
                Text(
                    "Nenhum padrão claro nos últimos $days dias. Isso também é informação.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DesempenhoTheme.colors.textSecondary,
                )
            }
        }
        shown.forEach { f ->
            InsightCard(
                sentence = phrase(f),
                strength = strengthOf(f.r),
                baseText = "${f.n} dias" + if (f.lag) " · efeito no dia seguinte" else "",
            )
        }

        SectionHeader("Comparador")
        Comparator(state, data, from)
    }
}

@Composable
private fun Comparator(state: AppState, data: Insights.Data, from: Long) {
    val options = Insights.candidates(state.items)
    if (options.size < 2) {
        Text("São precisos pelo menos dois itens para comparar.", color = DesempenhoTheme.colors.textSecondary)
        return
    }
    var xId by rememberSaveable { mutableStateOf(options[0].id) }
    var yId by rememberSaveable { mutableStateOf(options[1].id) }
    var lag by rememberSaveable { mutableStateOf(false) }
    val x = options.firstOrNull { it.id == xId } ?: options[0]
    val y = options.firstOrNull { it.id == yId } ?: options[1]
    val result = if (x.id == y.id) null else Insights.split(x, y, lag, data, from, state.today)

    AppCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker("Isto", x, options, Modifier.weight(1f)) { xId = it.id }
            Picker("afeta isto?", y, options, Modifier.weight(1f)) { yId = it.id }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("No dia seguinte", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = lag, onCheckedChange = { lag = it })
        }
        if (result == null) {
            Text(
                "São precisos pelo menos 10 dias com os dois registrados.",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
        } else {
            Text(phrase(result), style = MaterialTheme.typography.bodyMedium)
            Text(
                "${result.n} dias · correlação ${fmt(result.r, 2)}",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            Scatter(result)
        }
    }
}

@Composable
private fun Picker(label: String, current: Item, options: List<Item>, modifier: Modifier, onPick: (Item) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = DesempenhoTheme.colors.textSecondary)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text("${current.icon} ${current.name}", maxLines = 1)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { o ->
                    DropdownMenuItem(text = { Text("${o.icon} ${o.name}") }, onClick = { open = false; onPick(o) })
                }
            }
        }
    }
}

/** Dispersão com a linha do limite. */
@Composable
private fun Scatter(f: Insights.Finding) {
    val color = MaterialTheme.colorScheme.primary
    val line = DesempenhoTheme.colors.track
    val accent = DesempenhoTheme.colors.warn
    Canvas(Modifier.fillMaxWidth().height(200.dp)) {
        val xs = f.points.map { it.first }
        val ys = f.points.map { it.second }
        var x0 = xs.min()
        var x1 = xs.max()
        var y0 = ys.min()
        var y1 = ys.max()
        if (x1 == x0) { x0 -= 1; x1 += 1 }
        if (y1 == y0) { y0 -= 1; y1 += 1 }
        val pad = 8.dp.toPx()
        fun px(v: Double) = pad + ((v - x0) / (x1 - x0)).toFloat() * (size.width - 2 * pad)
        fun py(v: Double) = size.height - pad - ((v - y0) / (y1 - y0)).toFloat() * (size.height - 2 * pad)
        drawLine(line, Offset(0f, size.height - pad), Offset(size.width, size.height - pad), 1.dp.toPx())
        drawLine(
            accent, Offset(px(f.threshold), 0f), Offset(px(f.threshold), size.height), 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
        )
        f.points.forEach { (x, y) -> drawCircle(color.copy(alpha = 0.5f), 5.dp.toPx(), Offset(px(x), py(y))) }
    }
    Row(Modifier.fillMaxWidth()) {
        Text(
            f.x.name + if (f.lag) " (véspera)" else "",
            Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        Text("↑ ${f.y.name}", style = MaterialTheme.typography.labelSmall, color = DesempenhoTheme.colors.textSecondary)
    }
}
