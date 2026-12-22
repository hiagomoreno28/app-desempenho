package com.hiago.desempenho.ui

import com.hiago.desempenho.ui.today.FirstStep
import com.hiago.desempenho.ui.today.FirstStepsCard
import com.hiago.desempenho.ui.today.TipCard
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.Reminders
import com.hiago.desempenho.data.BookStatus
import com.hiago.desempenho.data.Reading
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.MoneyMetrics
import com.hiago.desempenho.ui.areas.AreasScreen
import com.hiago.desempenho.ui.editor.AreasItemsScreen
import com.hiago.desempenho.ui.insights.InsightsScreen
import com.hiago.desempenho.ui.editor.ItemEditorScreen
import com.hiago.desempenho.ui.money.MoneyListScreen
import com.hiago.desempenho.ui.money.MoneyScreen
import com.hiago.desempenho.ui.onboarding.OnboardingScreen
import com.hiago.desempenho.ui.onboarding.Start
import com.hiago.desempenho.ui.today.TodayScreen
import com.hiago.desempenho.ui.diary.DiaryScreen
import com.hiago.desempenho.ui.diary.DiaryTab
import com.hiago.desempenho.ui.diary.MindSection
import com.hiago.desempenho.ui.reading.BookScreen
import com.hiago.desempenho.data.GlobalSearch
import com.hiago.desempenho.ui.components.LocalSearchAction
import androidx.compose.runtime.CompositionLocalProvider
import com.hiago.desempenho.ui.reading.FocusScreen
import com.hiago.desempenho.ui.reading.ReadingContent
import com.hiago.desempenho.ui.reading.ReadingTab
import com.hiago.desempenho.ui.reading.ReadingTodayCard
import com.hiago.desempenho.ui.body.BodyScreen
import com.hiago.desempenho.ui.body.BodyTodayCard
import com.hiago.desempenho.data.BreathKind
import com.hiago.desempenho.data.Gratitude
import com.hiago.desempenho.ui.mind.BreathScreen
import com.hiago.desempenho.ui.mind.BreathTab
import com.hiago.desempenho.ui.mind.GratitudeTab
import com.hiago.desempenho.ui.mind.MindTodayCard
import com.hiago.desempenho.ui.mind.MoodTab
import com.hiago.desempenho.ui.prod.FocusSummary
import com.hiago.desempenho.ui.prod.PomodoroScreen
import com.hiago.desempenho.ui.prod.TasksScreen
import com.hiago.desempenho.ui.prod.TasksTodayCard
import com.hiago.desempenho.ui.prod.FocusTodayCard
import com.hiago.desempenho.ui.prod.WeekPlanCard
import com.hiago.desempenho.ui.study.DeckScreen
import com.hiago.desempenho.ui.study.ReviewScreen
import com.hiago.desempenho.ui.study.StudyContent
import com.hiago.desempenho.ui.study.StudyTab
import com.hiago.desempenho.ui.study.StudyTodayCard
import com.hiago.desempenho.data.Study

enum class Tab(val label: String, val icon: ImageVector) {
    Hoje("Hoje", Icons.Rounded.Today),
    Areas("Áreas", Icons.Rounded.DonutLarge),
    Dinheiro("Dinheiro", Icons.Rounded.AccountBalanceWallet),
    Diario("Mente", Icons.AutoMirrored.Rounded.MenuBook),
    Progresso("Progresso", Icons.Rounded.Insights),
}

/** Telas empilhadas por cima das abas ("" = nenhuma). */
private object Route {
    const val NONE = ""
    const val BACKUP = "backup"
    const val CATALOG = "catalogo"
    const val AREAS_ITEMS = "areas-itens"
    const val NEW_ITEM = "novo"
    const val MONEY_LIST = "lancamentos"
    const val SETTINGS = "ajustes"
    const val REMINDERS = "ajustes-lembretes"
    const val FOCUS = "leitura-foco"
    const val BODY = "corpo"
    const val TASKS = "tarefas"
    const val REPORT = "relatorio"
    const val STATEMENT = "extrato"
    const val SEARCH = "busca"
    /** Revisão de flashcards: id do baralho, 0 = todos. */
    fun review(deckId: Long?) = "revisar:${deckId ?: 0}"
    fun deck(id: Long) = "baralho:$id"
    const val POMODORO = "pomodoro"
    fun breath(kind: BreathKind, minutes: Int) = "respirar:${kind.name}:$minutes"
    fun book(id: Long) = "livro:$id"
    fun detail(id: Long) = "detalhe:$id"
    fun edit(id: Long) = "editar:$id"
    fun idOf(route: String, prefix: String): Long? =
        if (route.startsWith("$prefix:")) route.substringAfter(':').toLongOrNull() else null
}

/**
 * Barra inferior com 5 abas (Hoje, Áreas, Dinheiro, Mente, Progresso); Ajustes abre pela
 * engrenagem no topo de cada aba. O voltar do Android fecha a tela empilhada primeiro,
 * depois volta para Hoje, e só então sai do app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav(vm: MainViewModel, prefs: Prefs, reminder: String? = null, onOpened: () -> Unit = {}) {
    val state by vm.state.collectAsStateWithLifecycle()
    val firstSteps by prefs.firstSteps.collectAsStateWithLifecycle()
    val tip by prefs.tip.collectAsStateWithLifecycle()
    val sawProgress by prefs.sawProgress.collectAsStateWithLifecycle()
    val onlyMissing by prefs.onlyMissing.collectAsStateWithLifecycle()
    val quoteMix by prefs.quoteMix.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Hoje) }
    var diaryTab by rememberSaveable { mutableStateOf(DiaryTab.Humor) }
    var mindSection by rememberSaveable { mutableStateOf(MindSection.Diario) }
    var readingTab by rememberSaveable { mutableStateOf(ReadingTab.Resumo) }
    var studyTab by rememberSaveable { mutableStateOf(StudyTab.Flashcards) }
    // pilha simples: a tela de baixo volta quando a de cima fecha (ex.: Áreas e itens › Editor)
    var stack by rememberSaveable { mutableStateOf(listOf<String>()) }
    val route = stack.lastOrNull() ?: Route.NONE
    val snackbar = remember { SnackbarHostState() }
    fun push(r: String) { stack = stack + r }
    fun pop() { stack = stack.dropLast(1) }

    // veio de um lembrete: abre a tela do assunto dele
    LaunchedEffect(reminder) {
        if (reminder == null) return@LaunchedEffect
        val screen = when (reminder) {
            Reminders.WATER, Reminders.SLEEP, Reminders.FAST -> Route.BODY
            Reminders.FOCUS -> Route.POMODORO
            Reminders.BACKUP -> Route.BACKUP
            else -> null
        }
        stack = listOfNotNull(screen)
        when (reminder) {
            Reminders.HABITS, Reminders.MORNING, Reminders.SLOTS -> tab = Tab.Hoje
            Reminders.SUBS, Reminders.BILLS, Reminders.BUDGET -> tab = Tab.Dinheiro
            Reminders.READING -> { mindSection = MindSection.Leitura; readingTab = ReadingTab.Resumo; tab = Tab.Diario }
        }
        onOpened()
    }

    BackHandler(enabled = route != Route.NONE) { pop() }
    BackHandler(enabled = route == Route.NONE && tab != Tab.Hoje) { tab = Tab.Hoje }

    val findItem = { id: Long ->
        state.withMoney.items.firstOrNull { it.id == id } ?: state.archived.firstOrNull { it.id == id }
    }

    when {
        route == Route.BACKUP -> {
            BackupScreen(vm, prefs, onBack = ::pop, state = state, onDemo = if (state.demo) null else { { vm.startDemo(); stack = emptyList() } })
            return
        }
        route == Route.REPORT -> { com.hiago.desempenho.ui.insights.ReportScreen(state, onBack = ::pop); return }
        route == Route.REMINDERS -> { RemindersScreen(prefs, vm, onBack = ::pop); return }
        route == Route.CATALOG -> { CatalogScreen(onBack = ::pop); return }
        route == Route.SEARCH -> {
            SearchScreen(state, onClose = ::pop, onOpen = { t ->
                stack = stack.dropLast(1)
                when (t) {
                    is GlobalSearch.Target.Item -> push(Route.detail(t.id))
                    is GlobalSearch.Target.Book -> push(Route.book(t.id))
                    is GlobalSearch.Target.Deck -> push(Route.deck(t.id))
                    is GlobalSearch.Target.Money -> push(Route.MONEY_LIST)
                    GlobalSearch.Target.Tasks -> push(Route.TASKS)
                    is GlobalSearch.Target.Diary -> { tab = Tab.Diario; mindSection = MindSection.Diario; diaryTab = DiaryTab.Busca }
                    GlobalSearch.Target.Study -> { tab = Tab.Diario; mindSection = MindSection.Estudo }
                }
            })
            return
        }
        route == Route.STATEMENT -> { com.hiago.desempenho.ui.money.StatementScreen(state, vm, onBack = ::pop); return }
        route == Route.MONEY_LIST -> { MoneyListScreen(state, vm, onBack = ::pop); return }
        route == Route.FOCUS -> {
            val msg by vm.message.collectAsStateWithLifecycle()
            LaunchedEffect(msg) { msg?.let { vm.messageShown(); snackbar.showSnackbar(it) } }
            FocusScreen(state, prefs, vm, onBack = ::pop)
            return
        }
        route.startsWith("respirar:") -> {
            val parts = route.split(':')
            val kind = BreathKind.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: BreathKind.Meditation
            val minutes = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 120) ?: 5
            BreathScreen(kind, minutes, state.today, onSave = vm::saveBreath, onClose = ::pop)
            return
        }
        Route.idOf(route, "revisar") != null -> {
            ReviewScreen(state, vm, Route.idOf(route, "revisar")!!.takeIf { it > 0 }, onBack = ::pop)
            return
        }
        Route.idOf(route, "baralho") != null -> {
            DeckScreen(state, vm, Route.idOf(route, "baralho")!!, onReview = { push(Route.review(it)) }, onBack = ::pop)
            return
        }
        route == Route.TASKS || route == Route.POMODORO -> {
            val msg by vm.message.collectAsStateWithLifecycle()
            LaunchedEffect(msg) { msg?.let { vm.messageShown(); snackbar.showSnackbar(it) } }
            if (route == Route.TASKS) {
                TasksScreen(
                    state, vm, snackbar,
                    onFocus = { t ->
                        if (t != null && prefs.focusTimer.value == null) vm.startFocus(prefs.focusMinutes, t.areaId, t.id)
                        push(Route.POMODORO)
                    },
                    onBack = ::pop,
                )
            } else {
                PomodoroScreen(state, prefs, vm, snackbar, onBack = ::pop)
            }
            return
        }
        route == Route.BODY -> {
            val msg by vm.message.collectAsStateWithLifecycle()
            LaunchedEffect(msg) { msg?.let { vm.messageShown(); snackbar.showSnackbar(it) } }
            BodyScreen(state, prefs, vm, snackbar, onBack = ::pop)
            return
        }
        Route.idOf(route, "livro") != null -> {
            BookScreen(
                bookId = Route.idOf(route, "livro")!!,
                state = state,
                prefs = prefs,
                vm = vm,
                onFocus = { push(Route.FOCUS) },
                onBack = ::pop,
            )
            return
        }
        route == Route.SETTINGS -> {
            val msg by vm.message.collectAsStateWithLifecycle()
            LaunchedEffect(msg) { msg?.let { vm.messageShown(); snackbar.showSnackbar(it) } }
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Ajustes") },
                        navigationIcon = {
                            IconButton(onClick = ::pop) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                        },
                    )
                },
                snackbarHost = { SnackbarHost(snackbar) },
            ) { pad ->
                SettingsScreen(
                    prefs = prefs,
                    hasData = state.daysWithEntries.isNotEmpty() && !state.demo,
                    onDemo = { vm.startDemo(); pop() }, // o exemplo agora fica em Backup e dados
                    onForjaSync = { vm.syncForja(announce = true) },
                    onBackup = { push(Route.BACKUP) },
                    onCatalog = { push(Route.CATALOG) },
                    onAreasItems = { push(Route.AREAS_ITEMS) },
                    modifier = Modifier.fillMaxSize().padding(pad),
                    existingItems = state.items.map { it.name }.toSet(),
                    onAddChallenges = vm::addChallenges,
                    onReminders = { push(Route.REMINDERS) },
                    onRoutine = vm::setRoutine,
                    onRestartTips = { prefs.setTip(0); vm.say("As dicas voltaram para a tela Hoje.") },
                    areas = state.areas,
                    onAreaColor = vm::setAreaColor,
                )
            }
            return
        }
        route == Route.AREAS_ITEMS -> {
            AreasItemsScreen(
                state = state,
                vm = vm,
                onEditItem = { push(Route.edit(it.id)) },
                onNewItem = { push(Route.NEW_ITEM) },
                onBack = ::pop,
            )
            return
        }
        route == Route.NEW_ITEM -> {
            ItemEditorScreen(
                initial = Item(name = "", createdDay = state.today),
                areas = state.areas,
                onSave = { vm.saveItem(it); pop() },
                onArchive = null,
                onClose = ::pop,
            )
            return
        }
        Route.idOf(route, "editar") != null -> {
            val item = findItem(Route.idOf(route, "editar")!!)
            if (item == null) {
                LaunchedEffect(state.loaded) { if (state.loaded) pop() }
            } else {
                ItemEditorScreen(
                    initial = item,
                    areas = state.areas,
                    onSave = { vm.saveItem(it); pop() },
                    onArchive = { vm.setArchived(it, !it.archived); pop() },
                    onClose = ::pop,
                )
            }
            return
        }
        Route.idOf(route, "detalhe") != null -> {
            val item = findItem(Route.idOf(route, "detalhe")!!)
            if (item == null) {
                // item apagado (ou backup restaurado): volta
                LaunchedEffect(state.loaded) { if (state.loaded) pop() }
            } else {
                ItemDetailScreen(
                    item = item,
                    area = state.area(item.areaId),
                    byDay = state.withMoney.byDay(item.id),
                    today = state.today,
                    vm = vm,
                    prefs = prefs,
                    // métricas do Dinheiro não se editam: vêm dos lançamentos
                    onEdit = { if (MoneyMetrics.isVirtual(item.id)) tab = Tab.Dinheiro.also { pop() } else push(Route.edit(item.id)) },
                    onBack = ::pop,
                )
            }
            return
        }
    }

    // primeiro uso: só com o app vazio; quem já tem dados pula direto
    val onboarded by prefs.onboarded.collectAsStateWithLifecycle()
    if (!onboarded && !state.demo) {
        if (!state.loaded) return
        if (state.items.isNotEmpty() || state.archived.isNotEmpty() || state.areas.isNotEmpty()) {
            LaunchedEffect(Unit) { prefs.setOnboarded() }
        } else {
            OnboardingScreen { start, plan ->
                when (start) {
                    Start.Sugestoes, Start.Zero -> vm.applyStarter(plan ?: return@OnboardingScreen)
                    Start.Backup -> push(Route.BACKUP)
                    Start.Exemplo -> vm.startDemo()
                }
                tab = Tab.Hoje
            }
            return
        }
    }

    val message by vm.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let {
            vm.messageShown()
            snackbar.showSnackbar(it)
        }
    }

    val groupByArea by prefs.groupByArea.collectAsStateWithLifecycle()
    val birth by prefs.birth.collectAsStateWithLifecycle()
    val readingTimer by prefs.readingTimer.collectAsStateWithLifecycle()
    val bodyOnToday by prefs.bodyOnToday.collectAsStateWithLifecycle()
    val bodyGoals by prefs.bodyGoals.collectAsStateWithLifecycle()
    val swipeHintSeen by prefs.swipeHintSeen.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { if (state.demo) DemoBanner(onExit = vm::exitDemo) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            com.hiago.desempenho.ui.components.PillNavBar(
                Tab.entries.map { t -> com.hiago.desempenho.ui.components.PillNavItem(t.label, t.icon, t == tab) { tab = t } },
            )
        },
    ) { pad -> CompositionLocalProvider(LocalSearchAction provides { push(Route.SEARCH) }) {
        val m = Modifier.fillMaxSize().padding(pad)
        val showReading = state.books.any { it.status == BookStatus.Reading } || state.sessions.isNotEmpty() || readingTimer != null
        val readingCard: (@Composable () -> Unit)? = if (!showReading) null else {
            {
                ReadingTodayCard(
                    state = state,
                    prefs = prefs,
                    onStart = {
                        if (prefs.readingTimer.value == null) vm.startReading(Reading.currentBook(state.books, state.sessions)?.id)
                        push(Route.FOCUS)
                    },
                    onOpen = { mindSection = MindSection.Leitura; readingTab = ReadingTab.Resumo; tab = Tab.Diario },
                )
            }
        }
        val bodyCard: (@Composable () -> Unit)? = if (!bodyOnToday) null else {
            {
                BodyTodayCard(
                    state = state,
                    goals = bodyGoals,
                    onAddCup = { vm.addWater(bodyGoals.cupMl) },
                    onOpen = { push(Route.BODY) },
                )
            }
        }
        when (tab) {
            Tab.Hoje -> TodayScreen(
                state = state,
                vm = vm,
                snackbar = snackbar,
                groupByArea = groupByArea,
                onOpen = { push(Route.detail(it)) },
                onEdit = { push(Route.edit(it.id)) },
                onNew = { push(Route.NEW_ITEM) },
                modifier = m,
                onSettings = { push(Route.SETTINGS) },
                readingCard = readingCard,
                bodyCard = bodyCard,
                onlyMissing = onlyMissing,
                onOnlyMissing = prefs::setOnlyMissing,
                quoteMix = quoteMix,
                swipeHint = !swipeHintSeen,
                onSwipeHintSeen = prefs::setSwipeHintSeen,
                tasksCard = {
                    TasksTodayCard(
                        state = state,
                        onToggle = { vm.toggleTask(it) },
                        onOpen = { push(Route.TASKS) },
                    )
                },
                focusCard = { FocusTodayCard(prefs = prefs, onFocus = { push(Route.POMODORO) }) },
                studyCard = if (Study.due(state.cards, state.today).isEmpty()) null else {
                    {
                        StudyTodayCard(
                            state = state,
                            onReview = { push(Route.review(null)) },
                            onOpen = { mindSection = MindSection.Estudo; studyTab = StudyTab.Flashcards; tab = Tab.Diario },
                        )
                    }
                },
                intro = if (tip < 0 && !firstSteps) null else { {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tip >= 0) TipCard(tip, prefs::setTip)
                        if (firstSteps) {
                            FirstStepsCard(
                                listOf(
                                    FirstStep("Criar suas áreas e hábitos", state.items.isNotEmpty()),
                                    FirstStep("Marcar o primeiro hábito", state.daysWithEntries.isNotEmpty()),
                                    FirstStep("Ver seu painel em Progresso", sawProgress),
                                ),
                                onClose = { prefs.setFirstSteps(false) },
                            )
                        }
                    }
                } },
                mindCard = {
                    MindTodayCard(
                        state = state,
                        onMood = { vm.saveMood(state.today, it) },
                        onGratitude = { vm.saveGratitude(Gratitude(day = state.today, text = it)) },
                        onOpen = { diaryTab = DiaryTab.Humor; mindSection = MindSection.Diario; tab = Tab.Diario },
                    )
                },
            )
            Tab.Areas -> AreasScreen(
                state = state.withMoney,
                prefs = prefs,
                onOpenItem = { push(Route.detail(it)) },
                onNewItem = { push(Route.NEW_ITEM) },
                onManage = { push(Route.AREAS_ITEMS) },
                modifier = m,
                onSettings = { push(Route.SETTINGS) },
                focus = { FocusSummary(state) },
                areaExtras = { a -> com.hiago.desempenho.ui.areas.AreaGoalsCard(a, state, vm) },
            )
            Tab.Dinheiro -> MoneyScreen(
                state = state,
                vm = vm,
                prefs = prefs,
                snackbar = snackbar,
                onOpenList = { push(Route.MONEY_LIST) },
                modifier = m,
                onSettings = { push(Route.SETTINGS) },
                onImport = { push(Route.STATEMENT) },
            )
            Tab.Diario -> DiaryScreen(
                state = state,
                onSettings = { push(Route.SETTINGS) },
                onToggleFavorite = vm::toggleFavorite,
                onSaveControl = vm::saveControl,
                onDeleteControl = vm::deleteControl,
                birth = birth,
                onBirth = prefs::setBirth,
                modifier = m,
                tab = diaryTab,
                onTab = { diaryTab = it },
                section = mindSection,
                onSection = { mindSection = it },
                extra = { t ->
                    when (t) {
                        DiaryTab.Humor -> MoodTab(state, vm)
                        DiaryTab.Gratidao -> GratitudeTab(state, vm)
                        DiaryTab.Respirar -> BreathTab(state, vm, onStart = { k, m -> push(Route.breath(k, m)) })
                        DiaryTab.Praticas -> com.hiago.desempenho.ui.mind.PracticesTab(state, vm)
                        DiaryTab.Busca -> com.hiago.desempenho.ui.mind.DiarySearchTab(state)
                        else -> {}
                    }
                },
                study = {
                    StudyContent(
                        state = state,
                        vm = vm,
                        tab = studyTab,
                        onTab = { studyTab = it },
                        onReview = { push(Route.review(it)) },
                        onOpenDeck = { push(Route.deck(it)) },
                    )
                },
                reading = {
                    ReadingContent(
                        state = state,
                        prefs = prefs,
                        vm = vm,
                        tab = readingTab,
                        onTab = { readingTab = it },
                        onOpenBook = { push(Route.book(it)) },
                        onFocus = { push(Route.FOCUS) },
                    )
                },
            )
            Tab.Progresso -> InsightsScreen(
                onShown = prefs::setSawProgress,state = state.withMoney, prefs = prefs, modifier = m, onSettings = { push(Route.SETTINGS) }, onSaveWeekly = vm::saveWeekly, weekPlan = { WeekPlanCard(state, vm) }, onReport = { push(Route.REPORT) })
        }
    } }
}

/** Faixa do modo exemplo: sempre visível, com saída a um toque. */
@Composable
private fun DemoBanner(onExit: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Modo exemplo · nada é salvo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onExit) { Text("Sair") }
        }
    }
}
