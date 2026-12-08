package com.hiago.desempenho.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.Entry
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Stats
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.ChartKind
import com.hiago.desempenho.ui.components.DayMark
import com.hiago.desempenho.ui.components.Heatmap
import com.hiago.desempenho.ui.components.MetricChart
import com.hiago.desempenho.ui.components.Period
import com.hiago.desempenho.ui.components.PeriodSelector
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.today.ValueSheet
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/** Variação com seta e cor conforme "melhor quando". A seta sempre acompanha a cor. */
@Composable
fun changeText(item: Item, delta: Double?): Pair<String, Color> {
    if (delta == null) return "sem período anterior" to DesempenhoTheme.colors.textSecondary
    val better = Stats.isBetter(item, delta)
    val arrow = when {
        delta > 0 -> "↑"
        delta < 0 -> "↓"
        else -> "="
    }
    val unit = if (item.type == ItemType.YesNo) " dias" else if (item.unit.isBlank()) "" else " ${item.unit}"
    val color = when (better) {
        true -> DesempenhoTheme.colors.better
        false -> DesempenhoTheme.colors.worse
        null -> DesempenhoTheme.colors.textSecondary
    }
    return "$arrow ${fmt(abs(delta))}$unit" to color
}

/** Detalhe do item: números, calendário, gráfico com meta e histórico. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    item: Item,
    area: Area?,
    byDay: Map<Long, Entry>,
    today: Long,
    vm: MainViewModel,
    prefs: Prefs,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var valueDay by remember { mutableStateOf<Long?>(null) }
    var period by remember { mutableStateOf(Period.entries.firstOrNull { it.days == prefs.period("detalhe") } ?: Period.D30) }
    val color = itemColor(item)
    val days = period.days
    val from = today - days + 1

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${item.icon}  ${item.name}", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
                },
                actions = {
                    IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "Editar") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                listOfNotNull(
                    ItemText.frequency(item).replaceFirstChar { it.uppercase() },
                    ItemText.goal(item),
                    area?.let { "${it.icon} ${it.name}" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = DesempenhoTheme.colors.textSecondary,
            )
            PeriodSelector(period, { period = it; prefs.setPeriod("detalhe", it.days) })

            // blocos de números, 2 por linha
            if (item.type == ItemType.YesNo) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Sequência atual", streakText(item, byDay, today), Modifier.weight(1f))
                    StatTile("Melhor sequência", diasText(Logic.bestStreak(item, byDay, today)), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Taxa em ${period.label}", "${(Logic.rate(item, byDay, today, days) * 100).roundToInt()}%", Modifier.weight(1f))
                    StatTile("Total feito", diasText(byDay.values.count { Logic.isDone(item, it) }), Modifier.weight(1f))
                }
            } else {
                val value = Stats.periodValue(item, byDay, from, today)
                val goal = Stats.goalFor(item, days)
                val (chg, chgColor) = changeText(item, Stats.change(item, byDay, today, days))
                val best = Stats.bestWeek(item, byDay, today)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(
                        "Valor em ${period.label}",
                        ItemText.value(item, value) ?: "—",
                        Modifier.weight(1f),
                        support = goal?.let { "de ${ItemText.value(item, it)}" },
                    )
                    StatTile("Variação", chg, Modifier.weight(1f), support = "contra os ${period.label} anteriores", valueColor = chgColor)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(
                        "Meta",
                        goal?.let { ItemText.value(item, it) } ?: "sem meta",
                        Modifier.weight(1f),
                        support = ItemText.goal(item),
                    )
                    StatTile(
                        "Melhor semana",
                        best?.let { ItemText.value(item, it.second) } ?: "—",
                        Modifier.weight(1f),
                        support = best?.let { "semana de ${shortDate(it.first)}" },
                    )
                }
            }

            // gráfico com a meta tracejada
            val logged = Stats.loggedDays(item, byDay)
            AppCard {
                val weekly = Stats.weeklyBars(item)
                val n = if (weekly) (days / 7).coerceIn(4, 52) else days.coerceAtMost(90)
                val series = Stats.series(item, byDay, today, n)
                Text(
                    if (weekly) "Por semana" else "Por dia",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(12.dp))
                MetricChart(
                    values = series,
                    labels = chartLabels(weekly, n, today),
                    color = color,
                    kind = if (weekly) ChartKind.Bars else ChartKind.Line,
                    goal = if (weekly) Stats.goalFor(item, 7) else if (item.type == ItemType.YesNo) null else item.goal,
                )
                if (logged < 7) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (logged == 0) "Primeiro registro: hoje" else "Mais ${diasText(7 - logged)} de registro e o gráfico ganha forma",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                }
            }

            AppCard {
                Text("Calendário", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (item.type == ItemType.YesNo) "Toque num dia para marcar ou desmarcar." else "Toque num dia para lançar o valor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Heatmap(
                    today = today,
                    color = color,
                    markOf = { d ->
                        val e = byDay[d]
                        when {
                            e == null -> DayMark.None
                            e.skipped -> DayMark.Skipped
                            Logic.isDone(item, e) -> DayMark.Done
                            e.value != null -> DayMark.Partial
                            else -> DayMark.None
                        }
                    },
                    onDayClick = { d ->
                        when (item.type) {
                            ItemType.YesNo -> vm.setDone(item, d, !Logic.isDone(item, byDay[d]))
                            else -> valueDay = d
                        }
                    },
                )
            }

            AppCard {
                val year = remember(byDay, today) { com.hiago.desempenho.data.Heatmap.year(item, byDay, today) }
                Text("No ano", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                com.hiago.desempenho.ui.components.YearGrid(year, color)
                Spacer(Modifier.height(8.dp))
                Text(
                    "${diasText(year.loggedDays)} com registro · melhor sequência: ${diasText(year.bestStreak)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
            }

            val history = byDay.values.sortedByDescending { it.day }.take(60)
            if (history.isNotEmpty()) {
                AppCard {
                    Text("Histórico", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    history.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Row(Modifier.fillMaxWidth()) {
                                Text(shortDate(e.day), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    when {
                                        e.skipped -> "pulado"
                                        item.type == ItemType.YesNo -> if (Logic.isDone(item, e)) "feito" else "—"
                                        else -> ItemText.value(item, e.value) ?: "—"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            if (!e.note.isNullOrBlank()) {
                                Text(e.note, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    valueDay?.let { d ->
        ValueSheet(
            item = item,
            day = d,
            current = byDay[d]?.takeIf { !it.skipped }?.value,
            last = Logic.lastValue(byDay, d - 1)?.value,
            onSave = { v -> vm.setValue(item, d, v); valueDay = null },
            onDismiss = { valueDay = null },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir item?") },
            text = {
                Text("\"${item.name}\" e todos os registros dele serão apagados. Para só tirar de Hoje e guardar os registros, use Arquivar no editor.")
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteItem(item); onBack() }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

private fun streakText(item: Item, byDay: Map<Long, Entry>, today: Long): String {
    val s = Logic.currentStreak(item, byDay, today)
    return if (item.frequency == com.hiago.desempenho.data.Frequency.TimesPerWeek) {
        if (s == 1) "1 semana" else "$s semanas"
    } else diasText(s)
}

/** Poucos rótulos no eixo: início, meio e fim. */
private fun chartLabels(weekly: Boolean, n: Int, today: Long): List<String> {
    val labels = MutableList(n) { "" }
    val step = if (weekly) 7L else 1L
    val lastStart = if (weekly) com.hiago.desempenho.data.Logic.weekStart(today) else today
    listOf(0, n / 2, n - 1).distinct().forEach { i ->
        val d = LocalDate.ofEpochDay(lastStart - step * (n - 1 - i))
        labels[i] = "${d.dayOfMonth}/${d.monthValue}"
    }
    return labels
}
