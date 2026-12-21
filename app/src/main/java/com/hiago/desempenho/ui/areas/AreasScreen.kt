package com.hiago.desempenho.ui.areas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Stats
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.changeText
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.ItemIcon
import com.hiago.desempenho.ui.components.Period
import com.hiago.desempenho.ui.components.PeriodSelector
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.components.Sparkline
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Pontuação e variação de uma área (ou de todas) no período. */
private data class AreaScore(val score: Int?, val previous: Int?) {
    val delta: Int? get() = if (score != null && previous != null) score - previous else null
}

private fun scoreOf(items: List<Item>, state: AppState, days: Int): AreaScore {
    val t = state.today
    return AreaScore(
        Stats.score(items, state.entries, state.daysWithEntries, t - days + 1, t),
        Stats.score(items, state.entries, state.daysWithEntries, t - 2 * days + 1, t - days),
    )
}

/** Fração dos itens programados resolvidos em cada um dos últimos 14 dias (minigráfico da área). */
private fun areaSpark(items: List<Item>, state: AppState): List<Double?> =
    (13 downTo 0).map { k ->
        val d = state.today - k
        val due = items.filter { it.createdDay <= d && Logic.isDue(it, state.byDay(it.id), d) }
        if (due.isEmpty()) null else due.count { Logic.isHandled(it, state.entry(it.id, d)) }.toDouble() / due.size
    }

/**
 * Áreas: "Todas" com o anel geral e um cartão por área, ou uma área com cada item,
 * o valor do período contra a meta, a variação e o minigráfico.
 */
@Composable
fun AreasScreen(
    state: AppState,
    prefs: Prefs,
    onOpenItem: (Long) -> Unit,
    onNewItem: () -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: () -> Unit = {},
    /** Minutos de pomodoro por área (embaixo de tudo). */
    focus: @Composable () -> Unit = {},
    /** Metas com prazo da área escolhida (logo abaixo da pontuação). */
    areaExtras: @Composable (Area) -> Unit = {},
) {
    val areas = state.areas.filter { !it.hidden }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) } // null = Todas
    var period by rememberSaveable { mutableStateOf(Period.entries.firstOrNull { it.days == prefs.period("areas") } ?: Period.D30) }
    val area = areas.firstOrNull { it.id == selected }

    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Áreas", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(top = 8.dp))
            com.hiago.desempenho.ui.components.SettingsButton(onSettings)
        }
        if (areas.isEmpty()) {
            EmptyState(
                emoji = "🍩",
                title = "Nenhuma área ainda",
                text = "Áreas juntam itens de uma parte da vida (Saúde, Estudos...) e mostram como ela vai.",
                action = "Criar áreas",
                onAction = onManage,
            )
            return@Column
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Todas", null, selected == null) { selected = null }
            areas.forEach { a -> Pill(a.name, DesempenhoTheme.colors.area(a.colorIndex), selected == a.id) { selected = a.id } }
        }
        PeriodSelector(period, { period = it; prefs.setPeriod("areas", it.days) })

        if (area == null) {
            AllAreas(areas, state, period, onSelect = { selected = it.id })
        } else {
            OneArea(area, state, period, onOpenItem, onNewItem, areaExtras)
        }
        focus()
    }
}

@Composable
private fun Pill(text: String, color: Color?, on: Boolean, onClick: () -> Unit) {
    val bg = if (on) color ?: MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (color != null && !on) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = if (on) Color.White else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DeltaText(delta: Int?) {
    val (txt, color) = when {
        delta == null -> "" to DesempenhoTheme.colors.textSecondary
        delta > 0 -> "↑ $delta" to DesempenhoTheme.colors.better
        delta < 0 -> "↓ ${-delta}" to DesempenhoTheme.colors.worse
        else -> "=" to DesempenhoTheme.colors.textSecondary
    }
    if (txt.isNotEmpty()) Text(txt, color = color, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun AllAreas(areas: List<Area>, state: AppState, period: Period, onSelect: (Area) -> Unit) {
    val scores = areas.associate { a -> a.id to scoreOf(state.items.filter { it.areaId == a.id }, state, period.days) }
    val cur = scores.values.mapNotNull { it.score }
    val prev = scores.values.mapNotNull { it.previous }
    val total = if (cur.isEmpty()) null else Math.round(cur.average()).toInt()
    val totalPrev = if (prev.isEmpty()) null else Math.round(prev.average()).toInt()
    val colors = DesempenhoTheme.colors
    AppCard(padding = 20) {
        Text(
            if (total == null) "Pontuação geral" else "Pontuação geral · ${period.label}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(total?.toString() ?: "—", style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.width(8.dp))
            Text("de 100", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary, modifier = Modifier.padding(bottom = 8.dp).weight(1f))
            if (total != null && totalPrev != null) {
                val d = total - totalPrev
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        when { d > 0 -> "+$d pontos"; d < 0 -> "$d pontos"; else -> "igual" },
                        style = com.hiago.desempenho.ui.theme.MetaStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        color = if (d > 0) MaterialTheme.colorScheme.primary else if (d < 0) colors.worse else colors.textSecondary,
                    )
                    Text("vs período anterior", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
        if (total == null) {
            Text("Registre itens com meta para ver a pontuação", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        } else {
            // a parte de cada área na pontuação, na cor da área
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                areas.forEach { a ->
                    val sc = scores.getValue(a.id).score ?: 0
                    if (sc > 0) Box(Modifier.weight(sc.toFloat()).height(10.dp).clip(RoundedCornerShape(3.dp)).background(colors.area(a.colorIndex)))
                }
            }
        }
    }
    AppCard(padding = 0) {
        areas.forEachIndexed { i, a ->
            val s = scores.getValue(a.id)
            val items = state.items.filter { it.areaId == a.id }
            if (i > 0) androidx.compose.material3.HorizontalDivider(color = colors.hairline)
            Row(
                Modifier.fillMaxWidth().clickable { onSelect(a) }.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(androidx.compose.foundation.shape.CircleShape).background(colors.area(a.colorIndex)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(s.score?.toString() ?: "—", style = com.hiago.desempenho.ui.theme.ValueStyle)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.track)) {
                        Box(Modifier.fillMaxWidth((s.score ?: 0) / 100f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(colors.textMuted))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Text(
                            if (items.isEmpty()) "sem itens" else if (items.size == 1) "1 item" else "${items.size} itens",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        DeltaText(s.delta)
                    }
                }
            }
        }
    }
}

@Composable
private fun OneArea(
    area: Area,
    state: AppState,
    period: Period,
    onOpenItem: (Long) -> Unit,
    onNewItem: () -> Unit,
    extras: @Composable (Area) -> Unit,
) {
    val items = state.items.filter { it.areaId == area.id }
    val color = DesempenhoTheme.colors.area(area.colorIndex)
    val s = scoreOf(items, state, period.days)
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing((s.score ?: 0) / 100f, size = 96.dp, color = color) {
                Text(s.score?.toString() ?: "—", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(area.name, style = MaterialTheme.typography.titleMedium)
                Text("Metas cumpridas em ${period.label}", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                DeltaText(s.delta)
            }
        }
    }
    extras(area)
    if (items.isEmpty()) {
        EmptyState("🌱", "Esta área ainda não tem itens", "Adicione o primeiro item para acompanhar.", action = "Adicionar item", onAction = onNewItem)
        return
    }
    val t = state.today
    val from = t - period.days + 1
    items.forEach { item ->
        val byDay = state.byDay(item.id)
        val value = Stats.periodValue(item, byDay, from, t)
        val goal = Stats.goalFor(item, period.days)
        val ratio = Stats.goalRatio(item, byDay, from, t)
        val (chg, chgColor) = changeText(item, Stats.change(item, byDay, t, period.days))
        val ic = itemColor(item)
        AppCard(Modifier.clip(RoundedCornerShape(16.dp)).clickable { onOpenItem(item.id) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemIcon(item.icon, ic, size = 36)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        valueText(item, value, goal),
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Sparkline(Stats.series(item, byDay, t, 14).let { if (Stats.weeklyBars(item)) (13 downTo 0).map { k -> Stats.dayValue(item, byDay[t - k]) ?: 0.0 } else it }, ic)
                    Text(chg, color = chgColor, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (ratio != null) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { ratio.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = ic,
                    trackColor = DesempenhoTheme.colors.track,
                    drawStopIndicator = {},
                )
            }
        }
    }
}

private fun valueText(item: Item, value: Double?, goal: Double?): String {
    val v = if (item.type == com.hiago.desempenho.data.ItemType.YesNo) {
        value?.let { "${it.toInt()} dias" } ?: "—"
    } else ItemText.value(item, value) ?: "sem registro"
    return if (goal != null) {
        val g = if (item.type == com.hiago.desempenho.data.ItemType.YesNo) "${Math.round(goal)}" else ItemText.value(item, goal)
        "$v de $g"
    } else v
}
