@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.today

import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.MoneyEntry
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.data.MoneyMetrics
import com.hiago.desempenho.data.Forja
import com.hiago.desempenho.ui.money.MoneySheet
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.ItemIcon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.DayNote
import com.hiago.desempenho.data.DayPeriod
import com.hiago.desempenho.data.Entry
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.NextAction
import com.hiago.desempenho.data.DayDigest
import com.hiago.desempenho.data.Slots
import com.hiago.desempenho.data.Task
import androidx.compose.material3.FilterChip
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.components.CheckCircle
import com.hiago.desempenho.ui.components.CheckState
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.ItemRow
import com.hiago.desempenho.ui.components.RatingDots
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.Stepper
import com.hiago.desempenho.ui.components.ValueChip
import com.hiago.desempenho.ui.components.WeekStrip
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.components.longDate
import com.hiago.desempenho.ui.components.SettingsButton
import com.hiago.desempenho.ui.stoic.QuoteCard
import com.hiago.desempenho.ui.stoic.ReviewSheet
import com.hiago.desempenho.data.ReviewKind
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.ui.components.rememberHaptics
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.showUndo
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

/** Folha aberta em Hoje. */
private sealed interface Sheet {
    data class Value(val item: Item) : Sheet
    data class Note(val item: Item) : Sheet
    data object Diary : Sheet
    data class StoicReview(val kind: ReviewKind) : Sheet
}

/**
 * Hoje: onde todo o registro acontece. Cada tipo se registra na própria linha, salva na hora
 * e mostra "Desfazer". Tocar num dia passado da faixa mostra a lista daquele dia.
 */
@Composable
fun TodayScreen(
    state: AppState,
    vm: MainViewModel,
    snackbar: SnackbarHostState,
    groupByArea: Boolean,
    onOpen: (itemId: Long) -> Unit,
    onEdit: (Item) -> Unit,
    onNew: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: () -> Unit = {},
    onControl: (() -> Unit)? = null,
    /** Cartão da leitura (meta do dia e cronômetro); null = não mostra. */
    readingCard: (@Composable () -> Unit)? = null,
    /** Cartão do Corpo (água, sono e jejum); null = não mostra. */
    bodyCard: (@Composable () -> Unit)? = null,
    /** Humor do dia e gratidão rápida; null = não mostra. */
    mindCard: (@Composable () -> Unit)? = null,
    /** Tarefas do dia; null = não mostra. */
    tasksCard: (@Composable () -> Unit)? = null,
    /** Foco (pomodoro); null = não mostra. */
    focusCard: (@Composable () -> Unit)? = null,
    /** Flashcards para revisar; null = não mostra. */
    studyCard: (@Composable () -> Unit)? = null,
    /** Primeiros passos e dicas de quem acabou de começar; null = não mostra. */
    intro: (@Composable () -> Unit)? = null,
    /** Horário de acordar e de dormir, em minutos do dia (Ajustes › Horários do dia). */
    routine: Pair<Int, Int> = (6 * 60 + 30) to (23 * 60),
    /** "Só o que falta": esconde frase, feitos, o que não é para hoje e os gastos. */
    onlyMissing: Boolean = false,
    onOnlyMissing: (Boolean) -> Unit = {},
    /** Abre a rotina da manhã guiada. */
    onMorning: () -> Unit = {},
    /** De onde vem a frase do dia. */
    quoteMix: com.hiago.desempenho.data.DailyQuote.Mix = com.hiago.desempenho.data.DailyQuote.Mix.Both,
    /** Mostra uma vez a dica de arrastar para marcar ou pular. */
    swipeHint: Boolean = false,
    onSwipeHintSeen: () -> Unit = {},
) {
    var day by rememberSaveable { mutableLongStateOf(state.today) }
    LaunchedEffect(state.today) { if (day > state.today) day = state.today }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var moneySheet by remember { mutableStateOf(false) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    var showOff by rememberSaveable { mutableStateOf(false) }
    // itens recém-resolvidos ficam no lugar por 1 s antes de descer para "Feitos"
    var lingering by remember { mutableStateOf(setOf<Long>()) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    val visible = state.items.filter { it.createdDay <= day || state.entry(it.id, day) != null }
    val scheduled = visible.filter { Logic.isScheduled(it, day) || state.entry(it.id, day) != null }
    val off = visible - scheduled.toSet()
    fun handled(i: Item) = Logic.isHandled(i, state.entry(i.id, day))
    val doneCount = scheduled.count(::handled)
    val complete = scheduled.isNotEmpty() && doneCount == scheduled.size

    // "Dia completo": confirmação dupla quando o dia fecha (não ao abrir a tela já completo)
    var wasComplete by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(complete, day) {
        if (wasComplete == false && complete) haptics.celebrate()
        wasComplete = complete
    }

    fun linger(id: Long) {
        lingering = lingering + id
        scope.launch {
            delay(1000)
            lingering = lingering - id
        }
    }

    fun undo(item: Item, d: Long, message: String): (Entry?) -> Unit = { prev ->
        scope.launch { snackbar.showUndo(message) { vm.restore(item.id, d, prev) } }
    }

    val actions = object : RowActions {
        override fun toggle(item: Item) {
            val done = Logic.isDone(item, state.entry(item.id, day))
            if (!done) { haptics.confirm(); linger(item.id) } else haptics.tick()
            vm.setDone(item, day, !done, undo(item, day, if (done) "${item.name}: desmarcado" else "${item.name}: feito"))
        }

        override fun step(item: Item, delta: Int) {
            val before = handled(item)
            vm.step(item, day, delta)
            val after = Logic.isHandled(
                item,
                Entry(item.id, day, Logic.stepped(state.entry(item.id, day)?.takeIf { !it.skipped }?.value, item.step, delta)),
            )
            if (!before && after) { haptics.confirm(); linger(item.id) }
        }

        override fun rate(item: Item, value: Int?) {
            if (value != null && !handled(item)) linger(item.id)
            vm.setValue(item, day, value?.toDouble(), undo(item, day, "${item.name}: nota ${value ?: "apagada"}"))
        }

        override fun openValue(item: Item) { sheet = Sheet.Value(item) }

        override fun swipeRight(item: Item) {
            haptics.confirm()
            linger(item.id)
            vm.quickComplete(item, day, undo(item, day, "${item.name}: feito"))
        }

        override fun skip(item: Item) {
            val skipped = state.entry(item.id, day)?.skipped == true
            haptics.tick()
            if (!skipped) linger(item.id)
            vm.skip(item, day, !skipped, undo(item, day, if (skipped) "${item.name}: pulo desfeito" else "${item.name}: pulado hoje"))
        }

        override fun note(item: Item) { sheet = Sheet.Note(item) }
        override fun edit(item: Item) = onEdit(item)
        override fun open(item: Item) = onOpen(item.id)
    }

    val minute = rememberMinute()
    val nextActions = if (day != state.today) emptyList() else NextAction.pick(
        minute = minute,
        wake = routine.first,
        sleep = routine.second,
        // revisões fora de Hoje: a próxima ação não sugere mais a manhã nem a noite
        morningDone = true,
        eveningDone = true,
        pending = scheduled.filter { !handled(it) }.map { NextAction.Pending(it, state.entry(it.id, day)?.takeIf { e -> !e.skipped }?.value) },
        tasks = state.tasks,
        today = state.today,
    )
    fun act(a: NextAction.Action) {
        when (a.kind) {
            NextAction.Kind.Morning -> onMorning()
            NextAction.Kind.Evening -> sheet = Sheet.StoicReview(ReviewKind.Evening)
            NextAction.Kind.Task -> state.task(a.taskId)?.let { vm.toggleTask(it) }
            else -> state.items.firstOrNull { it.id == a.itemId }?.let { i ->
                when (i.type) {
                    ItemType.YesNo -> actions.toggle(i)
                    ItemType.Counter, ItemType.Number -> actions.openValue(i)
                    ItemType.Rating -> actions.open(i)
                }
            }
        }
    }
    val hideExtras = onlyMissing && day == state.today

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "topo") {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        longDate(state.today).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    )
                    val hasNote = state.notes[day]?.isEmpty == false
                    IconButton(onClick = { sheet = Sheet.Diary }) {
                        Icon(
                            Icons.Rounded.EditNote,
                            contentDescription = if (hasNote) "Nota do dia (preenchida)" else "Nota do dia",
                            tint = if (hasNote) MaterialTheme.colorScheme.primary else DesempenhoTheme.colors.textSecondary,
                        )
                    }
                    SettingsButton(onSettings)
                }
                WeekStrip(
                    today = state.today,
                    selected = day,
                    progressOf = state::dayProgress,
                    onSelect = { day = it },
                )
            }
        }
        if (day == state.today && intro != null) item(key = "intro") { intro() }
        if (day != state.today) {
            item(key = "editando") { EditingBanner(day) { day = state.today } }
        } else if (showYesterdayCard(state)) {
            item(key = "ontem") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(start = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Ontem ficou em branco.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { day = state.today - 1 }) { Text("Preencher agora") }
                }
            }
        }
        if (state.loaded && state.items.isEmpty()) {
            item(key = "vazio") {
                EmptyState(
                    emoji = "🌱",
                    title = "Nenhum item ainda",
                    text = "Crie o primeiro hábito ou métrica. Depois é só registrar aqui mesmo, sem abrir outra tela.",
                    action = "Criar primeiro hábito",
                    onAction = onNew,
                )
            }
            return@LazyColumn
        }
        item(key = "resumo") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DayScoreCard(
                    done = doneCount,
                    total = scheduled.size,
                    complete = complete,
                    streak = state.loggingStreak,
                    next = nextActions,
                    onAct = ::act,
                )
                if (day == state.today) {
                    MissingFilter(
                        onlyMissing = onlyMissing,
                        total = scheduled.size,
                        missing = scheduled.size - doneCount,
                        onChange = onOnlyMissing,
                    )
                }
                if (swipeHint && day == state.today && scheduled.isNotEmpty()) SwipeHintCard(onSwipeHintSeen)
            }
        }

        val pendingAll = scheduled.filter { !handled(it) || it.id in lingering }
        if (scheduled.isEmpty()) {
            item(key = "nada") {
                Text(
                    "Nada programado para este dia.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DesempenhoTheme.colors.textSecondary,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
        // grupos: por período do dia (padrão) ou por área (Ajustes › Aparência)
        val groups: List<Pair<String, (Item) -> Boolean>> = if (groupByArea) {
            state.areas.map { a -> "${a.icon} ${a.name}" to { i: Item -> i.areaId == a.id } } +
                listOf("Sem área" to { i: Item -> state.areas.none { it.id == i.areaId } })
        } else {
            DayPeriod.entries.map { p -> p.label to { i: Item -> i.dayPeriod == p } }
        }
        groups.forEachIndexed { gi, (label, belongs) ->
            val all = scheduled.filter(belongs)
            val pending = pendingAll.filter(belongs)
            if (pending.isNotEmpty()) {
                item(key = "h-$gi") {
                    SectionHeader("$label · ${all.count(::handled)} de ${all.size}")
                }
                rows(pending, state, day, actions)
            } else if (all.isNotEmpty() && !hideExtras) {
                item(key = "c-$gi") { CompletedGroupRow(label, all.size) { showDone = !showDone } }
            }
        }
        val done = scheduled.filter { handled(it) && it.id !in lingering }
        if (hideExtras) {
            val hidden = listOfNotNull(
                "frase e revisões",
                done.size.takeIf { it > 0 }?.let { if (it == 1) "1 feito" else "$it feitos" },
                off.size.takeIf { it > 0 }?.let { "$it fora de hoje" },
                "gastos do dia",
            )
            item(key = "escondidos") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Escondidos: " + hidden.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onOnlyMissing(false) }) { Text("Mostrar tudo") }
                }
            }
        }
        if (done.isNotEmpty() && !hideExtras) {
            item(key = "h-feitos") {
                CollapsibleHeader(
                    if (day == state.today) "Feitos hoje · ${done.size}" else "Feitos · ${done.size}",
                    open = showDone || pendingAll.isEmpty(),
                ) { showDone = !showDone }
            }
            if (showDone || pendingAll.isEmpty()) rows(done, state, day, actions)
        }
        if (off.isNotEmpty() && !hideExtras) {
            item(key = "h-fora") {
                CollapsibleHeader("Não é para hoje · ${off.size}", open = showOff || scheduled.isEmpty()) { showOff = !showOff }
            }
            if (showOff || scheduled.isEmpty()) rows(off, state, day, actions)
        }
        if (day == state.today && !hideExtras) {
            item(key = "h-mais") { SectionHeader("Mais de hoje", Modifier.padding(top = 12.dp)) }
            item(key = "frase") {
                val h = com.hiago.desempenho.data.DailyQuote.highlightOf(state.today, state.bookNotes, state.books, quoteMix)
                if (h != null) {
                    com.hiago.desempenho.ui.stoic.HighlightCard(h)
                } else {
                    val q = Stoic.quoteOf(state.today)
                    QuoteCard(q, Stoic.virtueOf(state.today), state.isFavorite(q.id), onToggle = { vm.toggleFavorite(q.id) })
                }
            }
            // As revisões da manhã e da noite saíram de Hoje; continuam no Diário.
            if (tasksCard != null) item(key = "tarefas") { tasksCard() }
            if (focusCard != null) item(key = "foco") { focusCard() }
            if (mindCard != null) item(key = "mente") { mindCard() }
            if (bodyCard != null) item(key = "corpo") { bodyCard() }
            if (readingCard != null) item(key = "leitura") { readingCard() }
            if (studyCard != null) item(key = "estudo") { studyCard() }
        }
        if (!hideExtras) item(key = "gastos") {
            DayMoney(
                spent = state.money.filter { it.day == day && (it.kind == MoneyKind.Expense || it.kind == MoneyKind.Investment) }.sumOf { it.amount },
                count = state.money.count { it.day == day && (it.kind == MoneyKind.Expense || it.kind == MoneyKind.Investment) },
                limit = MoneyMetrics.dailyLimit(state.moneyCategories, state.recurring, day),
                onAdd = { moneySheet = true },
            )
        }
        item(key = "novo") {
            TextButton(
                onClick = onNew,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Novo item")
            }
        }
    }

    if (moneySheet) {
        LaunchedEffect(Unit) { vm.ensureMoneyCategories() }
        MoneySheet(
            initial = MoneyEntry(day = day, amount = 0.0),
            categories = state.moneyCategories,
            suggestedCategory = Money.mostUsed(state.money, state.today),
            last = Money.lastManual(state.money),
            today = state.today,
            accounts = state.accounts,
            onSave = { entry, n -> vm.addMoney(entry, n) },
            onDelete = null,
            onDismiss = { moneySheet = false },
        )
    }

    when (val s = sheet) {
        is Sheet.Value -> {
            val e = state.entry(s.item.id, day)
            ValueSheet(
                item = s.item,
                day = day,
                current = e?.takeIf { !it.skipped }?.value,
                last = Logic.lastValue(state.byDay(s.item.id), day - 1)?.value,
                onSave = { v ->
                    sheet = null
                    if (v != null && !handled(s.item)) { haptics.confirm(); linger(s.item.id) }
                    vm.setValue(
                        s.item, day, v,
                        undo(s.item, day, if (v == null) "${s.item.name}: apagado" else "${s.item.name}: ${ItemText.value(s.item, v)}"),
                    )
                },
                onDismiss = { sheet = null },
            )
        }
        is Sheet.Note -> EntryNoteSheet(
            item = s.item,
            day = day,
            note = state.entry(s.item.id, day)?.note.orEmpty(),
            onSave = { vm.setEntryNote(s.item, day, it) },
            onDismiss = { sheet = null },
        )
        is Sheet.StoicReview -> ReviewSheet(
            day = state.today,
            kind = s.kind,
            initial = state.review(state.today, s.kind),
            morning = state.review(state.today, ReviewKind.Morning),
            onSave = vm::saveReview,
            onControl = onControl,
            onDismiss = { sheet = null },
            digest = if (s.kind != ReviewKind.Evening) null else DayDigest.of(
                day = state.today,
                scheduled = state.items.filter {
                    it.createdDay <= state.today && (Logic.isScheduled(it, state.today) || state.entry(it.id, state.today) != null)
                },
                entries = state.entries,
                tasks = state.tasks,
                pomodoros = state.pomodoros,
                spent = state.money.filter { it.day == state.today && it.kind == MoneyKind.Expense }.sumOf { it.amount },
            ),
            onTomorrow = { title -> vm.saveTask(Task(title = title, dueDay = state.today + 1, createdDay = state.today)) },
        )
        Sheet.Diary -> DayNoteSheet(
            note = state.notes[day] ?: DayNote(day),
            onSave = vm::saveDayNote,
            onDismiss = { sheet = null },
        )
        null -> {}
    }
}

private fun showYesterdayCard(state: AppState): Boolean {
    val y = state.today - 1
    return LocalTime.now().hour >= 10 &&
        y !in state.daysWithEntries &&
        state.items.any { it.createdDay <= y }
}

/** O que cada linha pode fazer. */
private interface RowActions {
    fun toggle(item: Item)
    fun step(item: Item, delta: Int)
    fun rate(item: Item, value: Int?)
    fun openValue(item: Item)
    fun swipeRight(item: Item)
    fun skip(item: Item)
    fun note(item: Item)
    fun edit(item: Item)
    fun open(item: Item)
}

private fun LazyListScope.rows(list: List<Item>, state: AppState, day: Long, actions: RowActions) {
    items(list, key = { it.id }) { item ->
        TodayRow(
            item, state.byDay(item.id), day, state.today, actions, Modifier.animateItem(),
            challenge = state.area(item.areaId)?.name == Stoic.DISCIPLINE_AREA,
        )
    }
}

@Composable
private fun TodayRow(
    item: Item,
    byDay: Map<Long, Entry>,
    day: Long,
    today: Long,
    actions: RowActions,
    modifier: Modifier = Modifier,
    challenge: Boolean = false,
) {
    val color = itemColor(item)
    val entry = byDay[day]
    val skipped = entry?.skipped == true
    val value = entry?.takeIf { !it.skipped }?.value
    var menu by remember { mutableStateOf(false) }
    val canComplete = item.type == ItemType.YesNo || item.type == ItemType.Counter

    val swipe = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            when (v) {
                SwipeToDismissBoxValue.StartToEnd -> if (canComplete) actions.swipeRight(item)
                SwipeToDismissBoxValue.EndToStart -> actions.skip(item)
                SwipeToDismissBoxValue.Settled -> {}
            }
            false // a linha sempre volta; a ação já foi feita
        },
    )

    Box(modifier) {
        SwipeToDismissBox(
            state = swipe,
            enableDismissFromStartToEnd = canComplete,
            backgroundContent = { SwipeBackground(swipe.dismissDirection, color, skipped) },
            modifier = Modifier.semantics {
                customActions = listOfNotNull(
                    if (canComplete) CustomAccessibilityAction("Marcar") { actions.swipeRight(item); true } else null,
                    CustomAccessibilityAction(if (skipped) "Desfazer pulo" else "Pular") { actions.skip(item); true },
                    CustomAccessibilityAction("Abrir detalhe") { actions.open(item); true },
                )
            },
        ) {
            ItemRow(
                emoji = item.icon,
                color = color,
                name = item.name,
                support = Forja.label(entry) ?: (ItemText.support(item, byDay, day, today) + ItemText.schedule(item, value, day == today)),
                badge = when {
                    Forja.isFromForja(entry) -> "Forja"
                    challenge -> "Desafio"
                    else -> null
                },
                onOpen = { actions.open(item) },
                onLongPress = { menu = true },
            ) {
                when (item.type) {
                    ItemType.YesNo -> CheckCircle(
                        state = when {
                            skipped -> CheckState.Skipped
                            Logic.isDone(item, entry) -> CheckState.Done
                            else -> CheckState.Empty
                        },
                        color = color,
                        onClick = { actions.toggle(item) },
                        label = item.name,
                    )
                    ItemType.Counter -> Stepper(
                        valueText = fmt(value ?: 0.0),
                        onMinus = { actions.step(item, -1) },
                        onPlus = { actions.step(item, 1) },
                        onValueClick = { actions.openValue(item) },
                        color = if (Logic.isHandled(item, entry)) color else MaterialTheme.colorScheme.onSurface,
                        label = item.name,
                        stepText = ItemText.value(item, item.step) ?: "",
                    )
                    ItemType.Rating -> RatingDots(
                        value = value?.toInt(),
                        color = color,
                        onChange = { actions.rate(item, it) },
                        label = item.name,
                    )
                    ItemType.Number -> ValueChip(
                        text = ItemText.value(item, value),
                        onClick = { actions.openValue(item) },
                        color = color,
                        label = item.name,
                    )
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (skipped) "Desfazer pulo" else if (day == today) "Pular hoje" else "Pular este dia") },
                onClick = { menu = false; actions.skip(item) },
            )
            DropdownMenuItem(text = { Text("Nota") }, onClick = { menu = false; actions.note(item) })
            DropdownMenuItem(text = { Text("Editar") }, onClick = { menu = false; actions.edit(item) })
            DropdownMenuItem(text = { Text("Abrir detalhe") }, onClick = { menu = false; actions.open(item) })
        }
    }
}

@Composable
private fun SwipeBackground(direction: SwipeToDismissBoxValue, color: Color, skipped: Boolean) {
    val right = direction == SwipeToDismissBoxValue.StartToEnd
    val left = direction == SwipeToDismissBoxValue.EndToStart
    Row(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    right -> color
                    left -> DesempenhoTheme.colors.track
                    else -> Color.Transparent
                },
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (right) Arrangement.Start else Arrangement.End,
    ) {
        if (right) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
        if (left) {
            Icon(Icons.Rounded.Remove, contentDescription = null, tint = DesempenhoTheme.colors.textSecondary)
            Spacer(Modifier.width(8.dp))
            Text(if (skipped) "Desfazer pulo" else "Pular", color = DesempenhoTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun EditingBanner(day: Long, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Editando ${shortDate(day)}",
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        TextButton(onClick = onBack) { Text("Voltar para hoje") }
    }
}

@Composable
private fun CollapsibleHeader(text: String, open: Boolean, onToggle: () -> Unit) {
    SectionHeader(text) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (open) "Recolher" else "Mostrar",
            )
        }
    }
}

/** Sequência de registro (acima de tudo) e o resumo do dia. */
/** "Gastos do dia" no fim da lista: total do dia contra o limite diário e o atalho para lançar. */
@Composable
private fun DayMoney(spent: Double, count: Int, limit: Double?, onAdd: () -> Unit) {
    val colors = DesempenhoTheme.colors
    AppCard(modifier = Modifier.padding(top = 12.dp).clickable(onClick = onAdd), padding = 0) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemIcon("💸", colors.area(1))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Gastos do dia", style = MaterialTheme.typography.bodyLarge)
                Text(
                    when {
                        count == 0 -> "Nada lançado"
                        limit != null -> fmtMoney(spent) + " de " + fmtMoney(limit)
                        else -> fmtMoney(spent) + if (count == 1) " · 1 lançamento" else " · $count lançamentos"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (limit != null && spent > limit) colors.worse else colors.textSecondary,
                )
            }
            FilledTonalButton(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp)) { Text("+ Gasto") }
        }
    }
}

@Composable
private fun DaySummary(loggingStreak: Int, done: Int, total: Int, complete: Boolean) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (loggingStreak > 0) DesempenhoTheme.colors.warn else DesempenhoTheme.colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (loggingStreak > 0) "Sequência de registro: ${diasText(loggingStreak)}"
                else "Registre qualquer item para começar a sequência",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
        }
        Spacer(Modifier.height(10.dp))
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
