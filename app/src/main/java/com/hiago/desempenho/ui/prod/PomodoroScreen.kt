@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.prod

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Prod
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay

/** Milissegundos que faltam no pomodoro, atualizados a cada segundo enquanto conta. */
@Composable
internal fun rememberLeft(t: Prefs.FocusTimer): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(t) {
        while (true) {
            now = System.currentTimeMillis()
            if (!t.running || t.leftMs(now) <= 0) break
            delay(1000L - now % 1000L)
        }
    }
    return t.leftMs(now)
}

internal fun clock(ms: Long): String {
    val s = (ms + 999) / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

/** Pomodoro ligado a uma área (e, se quiser, a uma tarefa), com pausa curta no fim. */
@Composable
fun PomodoroScreen(state: AppState, prefs: Prefs, vm: MainViewModel, snackbar: SnackbarHostState, onBack: () -> Unit) {
    val timer by prefs.focusTimer.collectAsStateWithLifecycle()
    var minutes by rememberSaveable { mutableIntStateOf(prefs.focusMinutes) }
    var pause by rememberSaveable { mutableIntStateOf(prefs.breakMinutes) }
    var area by rememberSaveable { mutableStateOf<Long?>(null) }
    var task by rememberSaveable { mutableStateOf<Long?>(null) }
    var item by rememberSaveable { mutableStateOf<Long?>(null) }
    var finished by rememberSaveable { mutableStateOf<Boolean?>(null) } // true = foco acabou, false = pausa acabou
    val colors = DesempenhoTheme.colors
    val view = LocalView.current
    DisposableEffect(timer != null) {
        view.keepScreenOn = timer?.running == true
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pomodoro") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val t = timer
            if (t != null) {
                val left = rememberLeft(t)
                LaunchedEffect(left <= 0 && t.running) {
                    if (left <= 0 && t.running) {
                        finished = !t.isBreak
                        if (!t.isBreak) { area = t.areaId; task = t.taskId; item = t.itemId }
                        vm.finishFocus()
                    }
                }
                Text(
                    if (t.isBreak) "Pausa ☕" else listOfNotNull(state.area(t.areaId)?.let { "${it.icon} ${it.name}" }, state.task(t.taskId)?.title).joinToString(" · ").ifEmpty { "Foco" },
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!t.isBreak) state.items.firstOrNull { it.id == t.itemId }?.let {
                    Text("Conta no dia em ${it.icon} ${it.name}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                ProgressRing(progress = 1f - left.toFloat() / (t.minutes * 60_000L), size = 240.dp, color = if (t.isBreak) colors.better else MaterialTheme.colorScheme.primary) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(clock(left), fontSize = 48.sp, style = MaterialTheme.typography.displayMedium)
                        Text(if (t.running) "de ${t.minutes} min" else "pausado", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = vm::pauseFocus, modifier = Modifier.weight(1f)) { Text(if (t.running) "Pausar" else "Continuar") }
                    Button(onClick = { vm.finishFocus() }, modifier = Modifier.weight(1f)) { Text(if (t.isBreak) "Pular pausa" else "Encerrar") }
                }
                if (!t.isBreak) {
                    Text("Encerrar antes grava os minutos feitos.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            } else {
                when (finished) {
                    true -> AppCard {
                        Text("Pomodoro concluído 🍅", style = MaterialTheme.typography.titleMedium)
                        Text("Levanta, bebe água, olha para longe.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { finished = null; vm.startFocus(pause, null, null, isBreak = true) }, modifier = Modifier.weight(1f)) { Text("Pausa de $pause min") }
                            OutlinedButton(onClick = { finished = null; vm.startFocus(minutes, area, task, itemId = item) }, modifier = Modifier.weight(1f)) { Text("Outro foco") }
                        }
                    }
                    false -> AppCard {
                        Text("Pausa acabou ☕", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { finished = null; vm.startFocus(minutes, area, task, itemId = item) }, modifier = Modifier.fillMaxWidth()) { Text("Próximo foco de $minutes min") }
                    }
                    null -> {}
                }
                Setup(
                    state = state, minutes = minutes, onMinutes = { minutes = it; prefs.setFocusDefaults(it, pause) },
                    pause = pause, onPause = { pause = it; prefs.setFocusDefaults(minutes, it) },
                    area = area, onArea = { area = it; item = vm.focusItemFor(it) }, task = task,
                    onTask = { id -> task = id; state.task(id)?.areaId?.let { area = it; item = vm.focusItemFor(it) } },
                    item = item,
                    onItem = { id ->
                        item = id
                        if (area == null) area = state.items.firstOrNull { it.id == id }?.areaId
                        area?.let { prefs.setFocusItemChoice(it, id) }
                    },
                    onStart = { finished = null; vm.startFocus(minutes, area, task, itemId = item) },
                )
            }
            FocusSummary(state)
        }
    }
}

@Composable
private fun Setup(
    state: AppState,
    minutes: Int,
    onMinutes: (Int) -> Unit,
    pause: Int,
    onPause: (Int) -> Unit,
    area: Long?,
    onArea: (Long?) -> Unit,
    task: Long?,
    onTask: (Long?) -> Unit,
    item: Long?,
    onItem: (Long?) -> Unit,
    onStart: () -> Unit,
) {
    AppCard {
        Text("Foco", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 25, 45, 50, 90).forEach { m -> FilterChip(selected = minutes == m, onClick = { onMinutes(m) }, label = { Text("$m min") }) }
        }
        Text("Pausa", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15).forEach { m -> FilterChip(selected = pause == m, onClick = { onPause(m) }, label = { Text("$m min") }) }
        }
        if (state.areas.any { !it.hidden }) {
            Text("Área da vida", style = MaterialTheme.typography.labelLarge)
            AreaChips(state.areas, area, onArea)
        }
        val countable = Prod.focusItems(state.items, area)
        Text("Contar no dia em", style = MaterialTheme.typography.labelLarge)
        if (countable.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                countable.forEach { i ->
                    FilterChip(selected = item == i.id, onClick = { onItem(i.id) }, label = { Text("${i.icon} ${i.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                }
                FilterChip(selected = item == null, onClick = { onItem(null) }, label = { Text("Não contar") })
            }
        }
        Text(
            if (countable.isEmpty()) "Nenhum hábito desta área recebe o foco. Para aparecer aqui, o hábito precisa ser de Sim/Não ou medir tempo (unidade min ou h)."
            else "Hábitos de tempo (min ou h) somam os minutos; os de Sim/Não ficam marcados como feitos.",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        val open = state.tasks.filter { !it.done }.sortedWith(Prod.order).take(12)
        if (open.isNotEmpty()) {
            Text("Tarefa (opcional)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = task == null, onClick = { onTask(null) }, label = { Text("Nenhuma") })
                open.forEach { t ->
                    FilterChip(selected = task == t.id, onClick = { onTask(t.id) }, label = { Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Começar $minutes min")
        }
    }
}

/** Minutos de foco hoje e por área na semana. */
@Composable
internal fun FocusSummary(state: AppState) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val week = Stoic.weekStart(today)
    val todayMin = state.pomodoros.filter { it.day == today }.sumOf { it.minutes }
    val byArea = Prod.focusByArea(state.pomodoros, week, today)
    if (state.pomodoros.isEmpty()) return
    AppCard {
        SectionHeader("Foco")
        Text("Hoje: ${hm(todayMin)} · semana: ${hm(byArea.values.sum())}", style = MaterialTheme.typography.bodyLarge)
        byArea.entries.sortedByDescending { it.value }.forEach { (areaId, min) ->
            val a = state.area(areaId)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(a?.let { "${it.icon} ${it.name}" } ?: "Sem área", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(hm(min), style = MaterialTheme.typography.titleSmall, color = a?.let { colors.area(it.colorIndex) } ?: colors.textSecondary)
            }
        }
    }
}

internal fun hm(min: Int): String = if (min < 60) "$min min" else "${min / 60}h" + if (min % 60 > 0) "%02d".format(min % 60) else ""

/** Cartão em Hoje: tarefas do dia (atrasadas primeiro) e prioridades da semana. */
@Composable
fun TasksTodayCard(state: AppState, onToggle: (com.hiago.desempenho.data.Task) -> Unit, onOpen: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val due = Prod.dueToday(state.tasks, state.today)
    val plan = state.weekPlan(Stoic.weekStart(state.today))
    AppCard(Modifier.clickable(onClick = onOpen), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        due.isEmpty() -> "Tarefas: nada para hoje"
                        due.size == 1 -> "1 tarefa para hoje"
                        else -> "${due.size} tarefas para hoje"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                plan?.priorities?.firstOrNull()?.let {
                    Text("Prioridade: $it", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            TextButton(onClick = onOpen) { Text("Ver") }
        }
        due.take(3).forEach { task -> TaskRow(task, state, state.today, onToggle, { onOpen() }, null) }
        if (due.size > 3) Text("+ ${due.size - 3} na lista", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

/** Cartão em Hoje: foco (pomodoro), separado das tarefas. Mostra o tempo que falta quando está rodando. */
@Composable
fun FocusTodayCard(prefs: Prefs, onFocus: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val timer by prefs.focusTimer.collectAsStateWithLifecycle()
    AppCard(Modifier.clickable(onClick = onFocus), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🍅", fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val t = timer
                Text(
                    when {
                        t == null -> "Foco"
                        t.isBreak -> "Pausa em andamento"
                        else -> "Foco em andamento"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    if (t == null) "Pomodoro de ${prefs.focusMinutes} min" else "Faltam ${clock(rememberLeft(t))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            TextButton(onClick = onFocus) { Text(if (timer == null) "Começar" else "Abrir") }
        }
    }
}
