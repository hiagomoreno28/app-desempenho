package com.hiago.desempenho.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.HabitUi
import com.hiago.desempenho.HomeState
import com.hiago.desempenho.data.Streaks
import com.hiago.desempenho.ui.components.CheckCircle
import com.hiago.desempenho.ui.components.CheckState
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.ItemRow
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.WeekStrip
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.components.longDate
import com.hiago.desempenho.ui.components.rememberHaptics
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.showUndo
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Hoje: faixa da semana, resumo do dia e a lista para marcar.
 * Tocar num dia passado da faixa mostra a lista daquele dia ("Editando").
 */
@Composable
fun TodayScreen(
    state: HomeState,
    snackbar: SnackbarHostState,
    onToggle: (habitId: Long, day: Long, done: Boolean) -> Unit,
    onOpen: (habitId: Long) -> Unit,
    onAdd: (name: String, icon: String, color: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var day by rememberSaveable { mutableLongStateOf(state.today) }
    LaunchedEffect(state.today) { if (day > state.today) day = state.today }
    var adding by remember { mutableStateOf(false) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    // itens recém-marcados ficam no lugar por 1 s antes de descer para "Feitos"
    var lingering by remember { mutableStateOf(setOf<Long>()) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    val habits = state.habits
    val doneOn = { h: HabitUi -> day in h.doneDays }
    val doneCount = habits.count(doneOn)
    val pending = habits.filter { !doneOn(it) || it.habit.id in lingering }
    val done = habits.filter { doneOn(it) && it.habit.id !in lingering }

    fun toggle(h: HabitUi) {
        val nowDone = !doneOn(h)
        onToggle(h.habit.id, day, nowDone)
        if (nowDone) {
            if (doneCount + 1 == habits.size) haptics.celebrate() else haptics.confirm()
            lingering = lingering + h.habit.id
            scope.launch {
                delay(1000)
                lingering = lingering - h.habit.id
            }
        } else {
            haptics.tick()
        }
        scope.launch {
            snackbar.showUndo(if (nowDone) "${h.habit.name}: feito" else "${h.habit.name}: desmarcado") {
                onToggle(h.habit.id, day, !nowDone)
            }
        }
    }

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "topo") {
            Column {
                Text(
                    longDate(state.today).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                WeekStrip(
                    today = state.today,
                    selected = day,
                    progressOf = { d ->
                        if (habits.isEmpty()) 0f else habits.count { d in it.doneDays }.toFloat() / habits.size
                    },
                    onSelect = { day = it },
                )
            }
        }
        if (day != state.today) {
            item(key = "editando") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Editando ${shortDate(day)}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    TextButton(onClick = { day = state.today }) { Text("Voltar para hoje") }
                }
            }
        }
        if (state.loaded && habits.isEmpty()) {
            item(key = "vazio") {
                EmptyState(
                    emoji = "🌱",
                    title = "Nenhum item ainda",
                    text = "Crie o primeiro hábito. Depois é só tocar no círculo para marcar.",
                    action = "Criar primeiro hábito",
                    onAction = { adding = true },
                )
            }
            return@LazyColumn
        }
        item(key = "resumo") { DaySummary(doneCount, habits.size) }
        if (pending.isNotEmpty()) {
            item(key = "h-pendentes") { SectionHeader("Para fazer · faltam ${habits.size - doneCount}") }
        }
        items(pending, key = { it.habit.id }) { h ->
            HabitLine(h, day, state.today, onToggle = { toggle(h) }, onOpen = { onOpen(h.habit.id) }, modifier = Modifier.animateItem())
        }
        if (done.isNotEmpty()) {
            item(key = "h-feitos") {
                SectionHeader(if (day == state.today) "Feitos hoje · ${done.size}" else "Feitos · ${done.size}") {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).clickable { showDone = !showDone },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (showDone) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showDone) "Recolher feitos" else "Mostrar feitos",
                        )
                    }
                }
            }
            if (showDone || pending.isEmpty()) {
                items(done, key = { it.habit.id }) { h ->
                    HabitLine(h, day, state.today, onToggle = { toggle(h) }, onOpen = { onOpen(h.habit.id) }, modifier = Modifier.animateItem())
                }
            }
        }
        item(key = "novo") {
            TextButton(onClick = { adding = true }, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Novo item")
            }
        }
    }

    if (adding) {
        HabitEditorDialog(
            initial = null,
            onDismiss = { adding = false },
            onSave = { name, icon, color ->
                onAdd(name, icon, color)
                adding = false
            },
        )
    }
}

@Composable
private fun DaySummary(done: Int, total: Int) {
    val complete = total > 0 && done == total
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            if (complete) "Dia completo" else "$done de $total feitos",
            style = MaterialTheme.typography.titleMedium,
            color = if (complete) DesempenhoTheme.colors.better else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else done.toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = if (complete) DesempenhoTheme.colors.better else MaterialTheme.colorScheme.primary,
            trackColor = DesempenhoTheme.colors.track,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun HabitLine(
    h: HabitUi,
    day: Long,
    today: Long,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = itemColor(h.habit.color)
    val streak = Streaks.current(h.doneDays, today)
    ItemRow(
        emoji = h.habit.icon,
        color = color,
        name = h.habit.name,
        support = when {
            streak > 0 -> "sequência de ${diasText(streak)}"
            h.bestStreak > 0 -> "nova sequência começa hoje · melhor: ${diasText(h.bestStreak)}"
            else -> "todo dia"
        },
        onOpen = onOpen,
        modifier = modifier,
    ) {
        CheckCircle(
            state = if (day in h.doneDays) CheckState.Done else CheckState.Empty,
            color = color,
            onClick = onToggle,
            label = h.habit.name,
        )
    }
}
