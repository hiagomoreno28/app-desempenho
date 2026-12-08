package com.hiago.desempenho

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.Backup
import com.hiago.desempenho.data.Defaults
import com.hiago.desempenho.data.Sample
import com.hiago.desempenho.data.DayNote
import com.hiago.desempenho.data.Entry
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.MoneyCategory
import com.hiago.desempenho.data.MoneyEntry
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.data.MoneyMetrics
import com.hiago.desempenho.data.Forja
import com.hiago.desempenho.data.ForjaReader
import com.hiago.desempenho.data.Recurring
import com.hiago.desempenho.data.WealthSnapshot
import com.hiago.desempenho.data.MoneyAccount
import com.hiago.desempenho.data.AccountBalance
import com.hiago.desempenho.data.Invest
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.data.ControlNote
import com.hiago.desempenho.data.FavoriteQuote
import com.hiago.desempenho.data.Review
import com.hiago.desempenho.data.ReviewKind
import com.hiago.desempenho.data.WeeklyReview
import com.hiago.desempenho.data.Book
import com.hiago.desempenho.data.BookNote
import com.hiago.desempenho.data.BookStatus
import com.hiago.desempenho.data.Reading
import com.hiago.desempenho.data.ReadingSession
import com.hiago.desempenho.ui.reading.Covers
import com.hiago.desempenho.ui.body.BodyPhotos
import com.hiago.desempenho.data.BodyPhoto
import com.hiago.desempenho.data.BodyReminders
import com.hiago.desempenho.data.Fast
import com.hiago.desempenho.data.SleepLog
import com.hiago.desempenho.data.WaterDay
import com.hiago.desempenho.data.BreathSession
import com.hiago.desempenho.data.Gratitude
import com.hiago.desempenho.data.MoodLog
import com.hiago.desempenho.data.Pomodoro
import com.hiago.desempenho.data.Project
import com.hiago.desempenho.data.Prod
import com.hiago.desempenho.data.Starter
import com.hiago.desempenho.data.StartPlan
import com.hiago.desempenho.data.Counting
import com.hiago.desempenho.data.DailyReminders
import com.hiago.desempenho.data.Task
import com.hiago.desempenho.data.WeekPlan
import com.hiago.desempenho.data.Card
import com.hiago.desempenho.data.Course
import com.hiago.desempenho.data.CourseStatus
import com.hiago.desempenho.data.Deck
import com.hiago.desempenho.data.LanguageEntry
import com.hiago.desempenho.data.Study
import com.hiago.desempenho.data.StudySession
import com.hiago.desempenho.data.Plan
import com.hiago.desempenho.data.Subscription
import com.hiago.desempenho.data.AreaGoal
import com.hiago.desempenho.data.Workout
import com.hiago.desempenho.data.WorkoutSet
import com.hiago.desempenho.data.BodyMeasure
import com.hiago.desempenho.data.StoicPractice
import com.hiago.desempenho.data.Wish
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Tudo o que as telas precisam, já agrupado. */
data class AppState(
    val today: Long = LocalDate.now().toEpochDay(),
    val loaded: Boolean = false,
    val areas: List<Area> = emptyList(),
    /** Itens ativos (não arquivados), na ordem. */
    val items: List<Item> = emptyList(),
    val archived: List<Item> = emptyList(),
    /** itemId → (dia → registro). */
    val entries: Map<Long, Map<Long, Entry>> = emptyMap(),
    val notes: Map<Long, DayNote> = emptyMap(),
    /** Modo exemplo: dados inventados na memória, nada é salvo. */
    val demo: Boolean = false,
    val moneyCategories: List<MoneyCategory> = emptyList(),
    /** Lançamentos, do mais novo para o mais antigo. */
    val money: List<MoneyEntry> = emptyList(),
    val recurring: List<Recurring> = emptyList(),
    val wealth: List<WealthSnapshot> = emptyList(),
    /** Caixinhas não arquivadas, na ordem. */
    val accounts: List<MoneyAccount> = emptyList(),
    val balances: List<AccountBalance> = emptyList(),
    /** Revisões estoicas, da mais nova para a mais antiga. */
    val reviews: List<Review> = emptyList(),
    val favorites: List<FavoriteQuote> = emptyList(),
    val control: List<ControlNote> = emptyList(),
    val weekly: List<WeeklyReview> = emptyList(),
    /** Estante, na ordem. */
    val books: List<Book> = emptyList(),
    /** Sessões de leitura, da mais nova para a mais antiga. */
    val sessions: List<ReadingSession> = emptyList(),
    /** Aprendizados, do mais novo para o mais antigo. */
    val bookNotes: List<BookNote> = emptyList(),
    /** Água por dia (ml). */
    val water: Map<Long, Int> = emptyMap(),
    /** Noites de sono, da mais nova para a mais antiga. */
    val sleep: List<SleepLog> = emptyList(),
    /** Jejuns, do mais novo para o mais antigo. */
    val fasts: List<Fast> = emptyList(),
    /** Fotos de progresso, da mais nova para a mais antiga. */
    val photos: List<BodyPhoto> = emptyList(),
    /** Humor por dia, do mais novo para o mais antigo. */
    val moods: List<MoodLog> = emptyList(),
    /** Gratidão, da mais nova para a mais antiga. */
    val gratitude: List<Gratitude> = emptyList(),
    /** Meditação e respiração, da mais nova para a mais antiga. */
    val breath: List<BreathSession> = emptyList(),
    /** Projetos: abertos primeiro, na ordem. */
    val projects: List<Project> = emptyList(),
    val tasks: List<Task> = emptyList(),
    /** Pomodoros, do mais novo para o mais antigo. */
    val pomodoros: List<Pomodoro> = emptyList(),
    val weekPlans: List<WeekPlan> = emptyList(),
    val decks: List<Deck> = emptyList(),
    val cards: List<Card> = emptyList(),
    val courses: List<Course> = emptyList(),
    /** Sessões de estudo, da mais nova para a mais antiga. */
    val studySessions: List<StudySession> = emptyList(),
    /** Diário de idiomas, do mais novo para o mais antigo. */
    val languages: List<LanguageEntry> = emptyList(),
    /** Desejos: os não comprados primeiro, na ordem. */
    val wishes: List<Wish> = emptyList(),
    /** Assinaturas pela próxima renovação. */
    val subscriptions: List<Subscription> = emptyList(),
    val areaGoals: List<AreaGoal> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    val workoutSets: List<WorkoutSet> = emptyList(),
    val measures: List<BodyMeasure> = emptyList(),
    val practices: List<StoicPractice> = emptyList(),
) {
    fun deck(id: Long?): Deck? = id?.let { d -> decks.firstOrNull { it.id == d } }
    fun course(id: Long?): Course? = id?.let { c -> courses.firstOrNull { it.id == c } }

    fun project(id: Long?): Project? = id?.let { p -> projects.firstOrNull { it.id == p } }
    fun task(id: Long?): Task? = id?.let { t -> tasks.firstOrNull { it.id == t } }
    fun weekPlan(weekStart: Long): WeekPlan? = weekPlans.firstOrNull { it.weekStart == weekStart }

    fun moodOn(day: Long): MoodLog? = moods.firstOrNull { it.day == day }
    fun gratitudeOn(day: Long): List<Gratitude> = gratitude.filter { it.day == day }

    val runningFast: Fast? get() = fasts.firstOrNull { it.running }
    fun waterOn(day: Long): Int = water[day] ?: 0
    fun sleepOn(day: Long): SleepLog? = sleep.firstOrNull { it.day == day }

    fun book(id: Long?): Book? = id?.let { b -> books.firstOrNull { it.id == b } }

    fun review(day: Long, kind: ReviewKind): Review? = reviews.firstOrNull { it.day == day && it.kind == kind }
    fun isFavorite(quoteId: Int): Boolean = favorites.any { it.quoteId == quoteId }

    fun account(id: Long?): MoneyAccount? = id?.let { a -> accounts.firstOrNull { it.id == a } }

    /** Situação de cada caixinha hoje. */
    val investStatus: List<Invest.Status> by lazy { accounts.map { Invest.status(it, money, balances, today) } }

    /** Patrimônio no fim de cada mês (últimos 12). */
    val wealthHistory: List<Pair<java.time.YearMonth, Double>> by lazy {
        Invest.history(accounts, money, balances, wealth, today)
    }

    fun moneyCategory(id: Long?): MoneyCategory? = id?.let { c -> moneyCategories.firstOrNull { it.id == c } }

    /** O estado com as métricas automáticas do Dinheiro (gasto do dia, dentro do orçamento), para Áreas e Insights. */
    val withMoney: AppState by lazy {
        val areaId = areas.firstOrNull { it.name.contains("finan", ignoreCase = true) }?.id
        val r = MoneyMetrics.build(money, moneyCategories, recurring, areaId, today)
        if (r.items.isEmpty()) this else copy(items = items + r.items, entries = entries + r.entries)
    }

    fun byDay(itemId: Long): Map<Long, Entry> = entries[itemId].orEmpty()
    fun entry(itemId: Long, day: Long): Entry? = entries[itemId]?.get(day)
    fun area(id: Long?): Area? = id?.let { a -> areas.firstOrNull { it.id == a } }

    /** Dias com pelo menos um registro (para a sequência de registro e a faixa da semana). */
    val daysWithEntries: Set<Long> by lazy { entries.values.flatMap { it.keys }.toSet() }
    val loggingStreak: Int by lazy { Logic.loggingStreak(daysWithEntries, today) }

    /** Fração dos itens programados no dia que já foram resolvidos (anéis da faixa da semana). */
    fun dayProgress(day: Long): Float {
        val due = items.filter { it.createdDay <= day && Logic.isScheduled(it, day) }
        if (due.isEmpty()) return if (day in daysWithEntries) 1f else 0f
        return due.count { Logic.isHandled(it, entry(it.id, day)) }.toFloat() / due.size
    }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = (app as DesempenhoApp).db
    private val dao = db.dao()

    private val prefs = (app as DesempenhoApp).prefs

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    /** Conteúdo do modo exemplo (null = dados reais). */
    private val demo = MutableStateFlow<Backup.Content?>(null)

    private val moneyFlow = combine(
        combine(dao.moneyCategories(), dao.moneyEntries(), dao.recurring(), dao.wealth()) { c, m, r, w ->
            Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), moneyCategories = c, money = m, recurring = r, wealth = w)
        },
        dao.accounts(),
        dao.balances(),
    ) { c, a, b -> c.copy(accounts = a, balances = b) }

    private val stoicFlow = combine(dao.reviews(), dao.favorites(), dao.controlNotes(), dao.weeklyReviews()) { r, f, c, w ->
        Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), reviews = r, favorites = f, control = c, weekly = w)
    }

    private val readingFlow = combine(dao.books(), dao.readingSessions(), dao.bookNotes()) { b, s, n ->
        Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), books = b, sessions = s, bookNotes = n)
    }

    private val bodyFlow = combine(dao.water(), dao.sleep(), dao.fasts(), dao.photos()) { w, s, f, p ->
        Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), water = w, sleep = s, fasts = f, photos = p)
    }

    private val mindFlow = combine(dao.moods(), dao.gratitude(), dao.breath()) { m, g, b ->
        Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), moods = m, gratitude = g, breath = b)
    }

    private val prodFlow = combine(dao.projects(), dao.tasks(), dao.pomodoros(), dao.weekPlans()) { p, t, po, w ->
        Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), projects = p, tasks = t, pomodoros = po, weekPlans = w)
    }

    private val studyFlow = combine(
        combine(dao.decks(), dao.cards(), dao.courses(), dao.studySessions(), dao.languageEntries()) { d, c, co, s, l ->
            Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), decks = d, cards = c, courses = co, studySessions = s, languages = l)
        },
        dao.wishes(),
        dao.subscriptions(),
        dao.areaGoals(),
    ) { c, w, s, g -> c.copy(wishes = w, subscriptions = s, areaGoals = g) }

    private val trainFlow = combine(dao.workouts(), dao.workoutSets(), dao.measures(), dao.practices()) { w, s, m, p ->
        Backup.Content(emptyList(), emptyList(), emptyList(), emptyList(), workouts = w, workoutSets = s, measures = m, practices = p)
    }

    /** Corpo, Mente, Produtividade, Estudo e Treinos juntos (o combine aceita no máximo 5 fluxos). */
    private val lifeFlow = combine(bodyFlow, mindFlow, prodFlow, studyFlow, trainFlow) { b, m, p, st, tr ->
        b.copy(
            workouts = tr.workouts, workoutSets = tr.workoutSets, measures = tr.measures, practices = tr.practices,
            moods = m.moods, gratitude = m.gratitude, breath = m.breath,
            projects = p.projects, tasks = p.tasks, pomodoros = p.pomodoros, weekPlans = p.weekPlans,
            decks = st.decks, cards = st.cards, courses = st.courses, studySessions = st.studySessions, languages = st.languages,
            wishes = st.wishes, subscriptions = st.subscriptions, areaGoals = st.areaGoals,
        )
    }

    private val real = combine(
        combine(dao.areas(), dao.items(), dao.entries(), dao.dayNotes(), today) { areas, items, entries, notes, t ->
            t to Backup.Content(areas, items, entries, notes)
        },
        moneyFlow,
        stoicFlow,
        readingFlow,
        lifeFlow,
    ) { (t, c), m, st, rd, bd ->
        build(t, c.copy(moneyCategories = m.moneyCategories, money = m.money, recurring = m.recurring, wealth = m.wealth,
            accounts = m.accounts, balances = m.balances,
            reviews = st.reviews, favorites = st.favorites, control = st.control, weekly = st.weekly,
            books = rd.books, sessions = rd.sessions, bookNotes = rd.bookNotes,
            water = bd.water, sleep = bd.sleep, fasts = bd.fasts, photos = bd.photos,
            moods = bd.moods, gratitude = bd.gratitude, breath = bd.breath,
            projects = bd.projects, tasks = bd.tasks, pomodoros = bd.pomodoros, weekPlans = bd.weekPlans,
            decks = bd.decks, cards = bd.cards, courses = bd.courses, studySessions = bd.studySessions, languages = bd.languages,
            wishes = bd.wishes, subscriptions = bd.subscriptions, areaGoals = bd.areaGoals,
            workouts = bd.workouts, workoutSets = bd.workoutSets, measures = bd.measures, practices = bd.practices), demo = false)
    }

    val state: StateFlow<AppState> =
        combine(real, demo) { r, d -> if (d == null) r else build(r.today, d, demo = true) }
            // desempenho: ordena, agrupa e já calcula as métricas mais usadas fora da thread da tela,
            // e pula estados intermediários quando várias tabelas mudam juntas (ex.: ao abrir o app)
            .conflate()
            .map { s -> s.also { it.withMoney; it.daysWithEntries; it.loggingStreak } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    private fun build(t: Long, c: Backup.Content, demo: Boolean) = AppState(
        today = t,
        loaded = true,
        areas = c.areas.sortedWith(compareBy({ it.position }, { it.id })),
        items = c.items.filter { !it.archived }.sortedWith(compareBy({ it.position }, { it.id })),
        archived = c.items.filter { it.archived },
        entries = c.entries.groupBy { it.itemId }.mapValues { (_, list) -> list.associateBy { it.day } },
        notes = c.dayNotes.associateBy { it.day },
        demo = demo,
        moneyCategories = c.moneyCategories.sortedWith(compareBy({ it.position }, { it.id })),
        money = c.money.sortedWith(compareByDescending<MoneyEntry> { it.day }.thenByDescending { it.id }),
        recurring = c.recurring,
        wealth = c.wealth.sortedBy { it.day },
        accounts = c.accounts.filter { !it.archived }.sortedWith(compareBy({ it.position }, { it.id })),
        balances = c.balances,
        reviews = c.reviews.sortedWith(compareByDescending<Review> { it.day }.thenBy { it.kind }),
        favorites = c.favorites.sortedByDescending { it.savedDay },
        control = c.control.sortedWith(compareByDescending<ControlNote> { it.day }.thenByDescending { it.id }),
        weekly = c.weekly.sortedByDescending { it.weekStart },
        books = c.books.sortedWith(compareBy({ it.position }, { it.id })),
        sessions = c.sessions.sortedWith(compareByDescending<ReadingSession> { it.day }.thenByDescending { it.id }),
        bookNotes = c.bookNotes.sortedWith(compareByDescending<BookNote> { it.day }.thenByDescending { it.id }),
        water = c.water.associate { it.day to it.ml },
        sleep = c.sleep.sortedByDescending { it.day },
        fasts = c.fasts.sortedByDescending { it.startAt },
        photos = c.photos.sortedWith(compareByDescending<BodyPhoto> { it.day }.thenByDescending { it.id }),
        moods = c.moods.sortedByDescending { it.day },
        gratitude = c.gratitude.sortedWith(compareByDescending<Gratitude> { it.day }.thenByDescending { it.id }),
        breath = c.breath.sortedWith(compareByDescending<BreathSession> { it.day }.thenByDescending { it.id }),
        projects = c.projects.sortedWith(compareBy({ it.done }, { it.position }, { it.id })),
        tasks = c.tasks,
        pomodoros = c.pomodoros.sortedWith(compareByDescending<Pomodoro> { it.day }.thenByDescending { it.id }),
        weekPlans = c.weekPlans,
        decks = c.decks.sortedWith(compareBy({ it.position }, { it.id })),
        cards = c.cards,
        courses = c.courses.sortedWith(compareBy({ it.status == CourseStatus.Done }, { it.position }, { it.id })),
        studySessions = c.studySessions.sortedWith(compareByDescending<StudySession> { it.day }.thenByDescending { it.id }),
        languages = c.languages.sortedWith(compareByDescending<LanguageEntry> { it.day }.thenByDescending { it.id }),
        wishes = c.wishes.sortedWith(compareBy({ it.boughtDay != null }, { it.position }, { it.id })),
        subscriptions = c.subscriptions.sortedWith(compareBy({ !it.active }, { it.nextDay }, { it.id })),
        areaGoals = c.areaGoals.sortedWith(compareBy({ it.doneDay != null }, { it.endDay }, { it.position }, { it.id })),
        workouts = c.workouts.sortedWith(compareByDescending<Workout> { it.day }.thenByDescending { it.id }),
        workoutSets = c.workoutSets.sortedWith(compareBy({ it.workoutId }, { it.position }, { it.id })),
        measures = c.measures.sortedByDescending { it.day },
        practices = c.practices.sortedWith(compareByDescending<StoicPractice> { it.day }.thenByDescending { it.id }),
    )

    /** No modo exemplo nada é gravado: avisa e devolve true. */
    private fun locked(): Boolean {
        if (demo.value == null) return false
        _message.value = "Modo exemplo: nada é salvo. Saia do exemplo para usar os seus dados."
        return true
    }

    fun startDemo() { demo.value = Sample.content(today.value) }
    fun exitDemo() { demo.value = null }

    /** Primeiro uso: cria as áreas e os itens do painel (só se o app estiver vazio). */
    fun applyDefaults() {
        viewModelScope.launch {
            if (dao.allItemsOnce().isNotEmpty() || dao.allAreasOnce().isNotEmpty()) return@launch
            val c = Defaults.content(today.value)
            db.withTransaction {
                dao.insertAreas(c.areas)
                dao.insertItems(c.items)
            }
        }
    }

    /**
     * Fim do primeiro uso: cria as áreas e os hábitos escolhidos (só com o app vazio), guarda os horários
     * do dia, liga os lembretes e ativa os primeiros passos e as dicas em Hoje.
     */
    fun applyStarter(plan: StartPlan) {
        prefs.setRoutine(plan.wake, plan.sleep)
        prefs.setDailyReminders(
            prefs.dailyReminders.value.copy(
                morning = plan.morning, morningAt = (plan.wake + 30) % 1440,
                habits = plan.pending, review = plan.evening,
            ),
        )
        prefs.setBodyReminders(prefs.bodyReminders.value.copy(water = plan.water))
        prefs.setFirstSteps(true)
        prefs.setTip(0)
        viewModelScope.launch {
            if (plan.choice.isNotEmpty() && dao.allItemsOnce().isEmpty() && dao.allAreasOnce().isEmpty()) {
                val c = Starter.content(plan.choice, today.value)
                db.withTransaction {
                    dao.insertAreas(c.areas)
                    dao.insertItems(c.items)
                }
            }
            prefs.setOnboarded()
            Reminders.rescheduleAll(getApplication())
        }
    }

    /** Mensagem curta para mostrar num Snackbar (resultado de backup etc.). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun messageShown() { _message.value = null }

    fun refreshToday() {
        today.value = LocalDate.now().toEpochDay()
        finishExpiredFocus()
        applyDueRecurring()
        renewSubscriptions()
        syncForja()
    }

    /** Lê os últimos 30 dias do Forja (se instalado) e grava Academia, minutos de treino e peso. */
    fun syncForja(announce: Boolean = false) {
        if (demo.value != null) return
        viewModelScope.launch {
            val since = System.currentTimeMillis() - Forja.DAYS * 86_400_000L
            val data = when (val r = withContext(Dispatchers.IO) { ForjaReader.read(getApplication(), since) }) {
                is ForjaReader.Result.Ok -> r.data
                ForjaReader.Result.NotInstalled -> {
                    prefs.setForja(null)
                    prefs.setForjaError(null)
                    if (announce) _message.value = "Forja não encontrado neste celular."
                    return@launch
                }
                is ForjaReader.Result.Failed -> {
                    prefs.setForja(null)
                    prefs.setForjaError(r.reason)
                    if (announce) _message.value = "Não conectou: ${r.reason}"
                    return@launch
                }
            }
            val items = dao.allItemsOnce()
            val links = Forja.autoLinks(items)
            val ids = listOfNotNull(links.gym, links.minutes, links.weight)
            val existing = dao.allEntriesOnce().filter { it.itemId in ids }
                .groupBy { it.itemId }.mapValues { (_, l) -> l.associateBy { it.day } }
            val changes = Forja.merge(data.workouts, data.weights, links, existing)
            if (changes.isNotEmpty()) dao.insertEntries(changes)
            prefs.setForja(Prefs.ForjaStatus(System.currentTimeMillis(), data.workouts.maxOfOrNull { it.end }))
            prefs.setForjaError(null)
            if (announce) {
                _message.value = "Forja conectado: ${data.workouts.size} treinos nos últimos ${Forja.DAYS} dias" +
                    if (links.gym == null) ". Crie um item Sim/não chamado Academia para marcar sozinho." else "."
            }
        }
    }

    // ---------- registro ----------

    /** Grava (ou apaga, se vazio) o registro e devolve o anterior, para o Desfazer. */
    private suspend fun put(itemId: Long, day: Long, value: Double?, skipped: Boolean, keepNote: Boolean = true): Entry? {
        if (MoneyMetrics.isVirtual(itemId)) return null // métricas do Dinheiro vêm dos lançamentos
        val prev = dao.entry(itemId, day)
        val note = if (keepNote) prev?.note else null
        if (value == null && !skipped && note.isNullOrBlank()) {
            dao.deleteEntry(itemId, day)
        } else {
            dao.upsertEntry(Entry(itemId, day, value, skipped, note))
        }
        return prev
    }

    /** Volta o registro ao que era antes (Desfazer). */
    fun restore(itemId: Long, day: Long, previous: Entry?) {
        if (MoneyMetrics.isVirtual(itemId)) return
        if (locked()) return
        viewModelScope.launch {
            if (previous == null) dao.deleteEntry(itemId, day) else dao.upsertEntry(previous)
        }
    }

    private fun guard(day: Long) = day <= today.value && !locked() // não registra o futuro

    fun setDone(item: Item, day: Long, done: Boolean, onPrev: (Entry?) -> Unit = {}) {
        if (!guard(day)) return
        viewModelScope.launch { onPrev(put(item.id, day, if (done) 1.0 else null, false)) }
    }

    fun setValue(item: Item, day: Long, value: Double?, onPrev: (Entry?) -> Unit = {}) {
        if (!guard(day)) return
        viewModelScope.launch { onPrev(put(item.id, day, value, false)) }
    }

    fun step(item: Item, day: Long, delta: Int) {
        if (!guard(day)) return
        viewModelScope.launch {
            val cur = dao.entry(item.id, day)?.takeIf { !it.skipped }?.value
            val next = Logic.stepped(cur, item.step, delta)
            put(item.id, day, if (next == 0.0) null else next, false)
        }
    }

    fun skip(item: Item, day: Long, skipped: Boolean, onPrev: (Entry?) -> Unit = {}) {
        if (!guard(day)) return
        viewModelScope.launch { onPrev(put(item.id, day, null, skipped)) }
    }

    /** Deslizar para a direita: Sim/não marca feito; contador aplica a meta do dia. */
    fun quickComplete(item: Item, day: Long, onPrev: (Entry?) -> Unit = {}) {
        when (item.type) {
            ItemType.YesNo -> setDone(item, day, true, onPrev)
            ItemType.Counter -> {
                val g = item.goal?.let { if (item.goalWeekly) it / 7.0 else it } ?: item.step
                setValue(item, day, item.shortcutValues.firstOrNull { it >= g } ?: g, onPrev)
            }
            else -> {}
        }
    }

    fun setEntryNote(item: Item, day: Long, note: String) {
        if (MoneyMetrics.isVirtual(item.id)) return
        if (locked()) return
        viewModelScope.launch {
            val prev = dao.entry(item.id, day)
            val clean = note.trim().ifEmpty { null }
            if (prev == null && clean == null) return@launch
            if (prev != null && prev.value == null && !prev.skipped && clean == null) {
                dao.deleteEntry(item.id, day)
            } else {
                dao.upsertEntry((prev ?: Entry(item.id, day)).copy(note = clean))
            }
        }
    }

    fun saveDayNote(note: DayNote) {
        if (locked()) return
        viewModelScope.launch {
            if (note.isEmpty) dao.deleteDayNote(note.day) else dao.upsertDayNote(note)
        }
    }

    // ---------- itens ----------

    fun saveItem(item: Item) {
        if (MoneyMetrics.isVirtual(item.id)) return
        if (locked()) return
        viewModelScope.launch {
            val clean = item.copy(name = item.name.trim(), icon = item.icon.trim().ifEmpty { "✅" })
            if (clean.name.isEmpty()) return@launch
            if (clean.id == 0L) {
                dao.insertItem(clean.copy(createdDay = today.value, position = dao.nextItemPosition()))
            } else {
                dao.updateItem(clean)
            }
            if (clean.slots.isNotBlank() || item.id != 0L) Reminders.scheduleSlots(getApplication())
        }
    }

    fun deleteItem(item: Item) {
        if (MoneyMetrics.isVirtual(item.id)) return
        if (locked()) return
        viewModelScope.launch { dao.deleteItem(item) }
    }

    fun setArchived(item: Item, archived: Boolean) {
        if (MoneyMetrics.isVirtual(item.id)) return
        if (locked()) return
        viewModelScope.launch { dao.updateItem(item.copy(archived = archived)) }
    }

    /** Grava a nova ordem (posição = índice na lista). */
    fun reorderItems(ordered: List<Item>) {
        if (locked()) return
        viewModelScope.launch {
            dao.updateItems(ordered.mapIndexed { i, it -> it.copy(position = i) }.filterIndexed { i, it -> ordered[i].position != i })
        }
    }

    fun reorderAreas(ordered: List<Area>) {
        if (locked()) return
        viewModelScope.launch {
            dao.updateAreas(ordered.mapIndexed { i, it -> it.copy(position = i) }.filterIndexed { i, it -> ordered[i].position != i })
        }
    }

    fun saveArea(area: Area) {
        if (locked()) return
        viewModelScope.launch {
            val clean = area.copy(name = area.name.trim())
            if (clean.name.isEmpty()) return@launch
            if (clean.id == 0L) dao.insertArea(clean.copy(position = dao.nextAreaPosition())) else dao.updateArea(clean)
        }
    }

    /** Troca a cor da área; os itens dela que usavam a cor antiga acompanham (os de cor própria ficam). */
    fun setAreaColor(area: Area, colorIndex: Int) {
        if (locked() || area.colorIndex == colorIndex) return
        viewModelScope.launch {
            db.withTransaction {
                dao.updateArea(area.copy(colorIndex = colorIndex))
                dao.updateItems(
                    dao.allItemsOnce().filter { it.areaId == area.id && it.colorIndex == area.colorIndex }.map { it.copy(colorIndex = colorIndex) },
                )
            }
        }
    }

    /** Apaga a área; os itens dela ficam sem área (nada se perde). */
    fun deleteArea(area: Area) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.detachItems(area.id)
                dao.deleteArea(area)
            }
        }
    }

    // ---------- dinheiro ----------

    /** Cria as 10 categorias padrão na primeira vez que a aba Dinheiro abre. */
    fun ensureMoneyCategories() {
        if (demo.value != null) return
        viewModelScope.launch {
            if (dao.moneyCategoryCount() == 0) dao.insertMoneyCategories(Money.defaultCategories)
            if (!prefs.accountsSeeded) {
                if (dao.accountCount() == 0) Invest.defaults.forEach { dao.insertAccountOne(it) }
                prefs.setAccountsSeeded()
            }
        }
        applyDueRecurring()
        renewSubscriptions()
    }

    /** Lança um gasto/entrada/aporte; com [installments] > 1 vira uma linha por mês. */
    fun addMoney(entry: MoneyEntry, installments: Int = 1) {
        if (locked()) return
        viewModelScope.launch {
            if (entry.id != 0L) {
                dao.upsertMoneyEntry(entry)
                return@launch
            }
            val group = if (installments > 1) dao.nextInstallmentGroup() else 0L
            val st = state.value
            val cat = st.moneyCategories.firstOrNull { it.id == entry.categoryId }
            val before = Money.byCategory(Money.inMonth(st.money, Money.month(entry.day)))[entry.categoryId] ?: 0.0
            dao.insertMoneyEntries(Money.splitInstallments(entry, entry.amount, installments, group))
            val budget = cat?.budget
            val added = if (installments > 1) entry.amount / installments else entry.amount
            if (entry.kind == MoneyKind.Expense && budget != null && budget > 0 && before <= budget && before + added > budget) {
                _message.value = "${cat.name} passou do orçamento do mês: ${String.format(java.util.Locale.forLanguageTag("pt-BR"), "R$ %.0f de %.0f", before + added, budget)}."
                return@launch
            }
            _message.value = when {
                installments > 1 -> "Lançado em $installments parcelas."
                entry.kind == MoneyKind.Income -> "Entrada lançada."
                entry.kind == MoneyKind.Withdrawal -> "Resgate lançado."
                else -> "${entry.kind.label} lançado."
            }
        }
    }

    /** Apaga o lançamento (e as outras parcelas, se for parcelado). Devolve o que apagou para o Desfazer. */
    fun deleteMoney(entry: MoneyEntry, onDeleted: (List<MoneyEntry>) -> Unit = {}) {
        if (locked()) return
        viewModelScope.launch {
            val group = entry.installmentGroup
            val removed = if (group != null) state.value.money.filter { it.installmentGroup == group } else listOf(entry)
            if (group != null) dao.deleteInstallmentGroup(group) else dao.deleteMoneyEntry(entry.id)
            onDeleted(removed)
        }
    }

    fun restoreMoney(entries: List<MoneyEntry>) {
        if (locked()) return
        viewModelScope.launch { dao.insertMoneyEntries(entries) }
    }

    /** Lança as contas fixas que já venceram este mês (ficam "a conferir"). */
    fun applyDueRecurring() {
        if (demo.value != null) return
        viewModelScope.launch {
            val (entries, updated) = Money.dueRecurring(dao.allRecurringOnce(), today.value)
            if (entries.isEmpty()) return@launch
            db.withTransaction {
                dao.insertMoneyEntries(entries)
                dao.updateRecurring(updated)
            }
        }
    }

    /** Marca uma conta fixa lançada sozinha como conferida (pode ter mudado o valor). */
    fun confirmMoney(entry: MoneyEntry) {
        if (locked()) return
        viewModelScope.launch { dao.upsertMoneyEntry(entry.copy(confirmed = true)) }
    }

    /**
     * Salva a conta fixa. Com [payNow], lança também neste mês (hoje, já conferida).
     * Sem [payNow], conta nova cujo vencimento deste mês já passou começa no mês que vem.
     */
    fun saveRecurring(r: Recurring, payNow: Boolean = false) {
        if (locked()) return
        viewModelScope.launch {
            val clean = r.copy(name = r.name.trim())
            if (clean.name.isEmpty() || clean.amount <= 0) return@launch
            val code = Money.code(Money.month(today.value))
            val passed = today.value >= Money.dayIn(Money.month(today.value), clean.dayOfMonth)
            db.withTransaction {
                val saved = if (clean.id == 0L) {
                    val fresh = if (passed && !payNow) clean.copy(lastMonth = code) else clean
                    fresh.copy(id = dao.insertRecurringOne(fresh))
                } else {
                    dao.upsertRecurring(clean)
                    clean
                }
                // Paga se ainda não há lançamento dela neste mês (mesmo que o mês já esteja
                // marcado: o lançamento pode ter sido apagado).
                if (payNow && Money.recurringEntries(saved, dao.allMoneyEntriesOnce(), today.value).isEmpty()) {
                    val (entry, updated) = Money.payNow(saved, today.value)
                    dao.insertMoneyEntries(listOf(entry))
                    dao.upsertRecurring(updated)
                }
            }
            if (payNow) _message.value = "${clean.name} lançada neste mês."
            applyDueRecurring()
        }
    }

    /** "Pagar este mês" numa conta fixa que ainda não entrou no mês. */
    fun payRecurring(r: Recurring) = saveRecurring(r, payNow = true)

    fun deleteRecurring(r: Recurring) {
        if (locked()) return
        viewModelScope.launch { dao.deleteRecurring(r.id) }
    }

    /** Salva a caixinha; com [balance], grava também o saldo de hoje. */
    fun saveAccount(account: MoneyAccount, balance: Double? = null) {
        if (locked()) return
        viewModelScope.launch {
            val clean = account.copy(name = account.name.trim(), icon = account.icon.trim().ifEmpty { "🏦" })
            if (clean.name.isEmpty()) return@launch
            db.withTransaction {
                val id = if (clean.id == 0L) dao.insertAccountOne(clean.copy(position = dao.nextAccountPosition()))
                else clean.id.also { dao.upsertAccount(clean) }
                if (balance != null) dao.upsertBalance(AccountBalance(id, today.value, balance))
            }
            if (balance != null) _message.value = "Saldo de ${clean.name} atualizado."
        }
    }

    /** Apaga a caixinha e os saldos dela; os aportes e resgates ficam, sem caixinha. */
    fun deleteAccount(account: MoneyAccount) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.detachEntries(account.id)
                dao.detachRecurring(account.id)
                dao.deleteBalancesOf(account.id)
                dao.deleteAccount(account.id)
            }
        }
    }

    fun saveMoneyCategory(category: MoneyCategory) {
        if (locked()) return
        viewModelScope.launch {
            val clean = category.copy(name = category.name.trim())
            if (clean.name.isEmpty()) return@launch
            dao.upsertMoneyCategory(if (clean.id == 0L) clean.copy(position = dao.nextMoneyCategoryPosition()) else clean)
        }
    }

    fun reorderMoneyCategories(ordered: List<MoneyCategory>) {
        if (locked()) return
        viewModelScope.launch {
            dao.updateMoneyCategories(ordered.mapIndexed { i, it -> it.copy(position = i) })
        }
    }

    // ---------- estoico ----------

    /** Cria a área Disciplina (se faltar) com os desafios escolhidos que ainda não existem. */
    fun addChallenges(names: Set<String>) {
        if (locked() || names.isEmpty()) return
        viewModelScope.launch {
            val n = db.withTransaction {
                val areas = dao.allAreasOnce()
                val areaId = areas.firstOrNull { it.name == Stoic.DISCIPLINE_AREA }?.id
                    ?: dao.insertArea(Area(name = Stoic.DISCIPLINE_AREA, icon = "🛡️", colorIndex = 6, position = (areas.maxOfOrNull { it.position } ?: -1) + 1))
                val items = dao.allItemsOnce()
                val have = items.filter { !it.archived }.map { it.name }.toSet()
                val fresh = Stoic.challengeItems(names - have, areaId, today.value, (items.maxOfOrNull { it.position } ?: -1) + 1)
                dao.insertItems(fresh)
                fresh.size
            }
            _message.value = if (n == 0) "Esses desafios já estão em Hoje." else "$n desafio(s) em Hoje, na área Disciplina."
        }
    }

    fun toggleFavorite(quoteId: Int) {
        if (locked()) return
        viewModelScope.launch {
            if (state.value.isFavorite(quoteId)) dao.deleteFavorite(quoteId)
            else dao.upsertFavorite(FavoriteQuote(quoteId, today.value))
        }
    }

    /** Salva a revisão (vazia = apaga). */
    fun saveReview(r: Review) {
        if (locked()) return
        viewModelScope.launch {
            if (r.isEmpty) dao.deleteReview(r.day, r.kind)
            else dao.upsertReview(r.copy(savedAt = System.currentTimeMillis()))
        }
    }

    fun saveControl(c: ControlNote) {
        if (locked()) return
        viewModelScope.launch {
            if (c.text.isBlank() && c.mine.isBlank() && c.notMine.isBlank()) { if (c.id != 0L) dao.deleteControl(c.id) }
            else dao.upsertControl(c.copy(text = c.text.trim(), mine = c.mine.trim(), notMine = c.notMine.trim()))
        }
    }

    fun deleteControl(c: ControlNote) {
        if (locked()) return
        viewModelScope.launch { dao.deleteControl(c.id) }
    }

    fun saveWeekly(w: WeeklyReview) {
        if (locked()) return
        viewModelScope.launch { dao.upsertWeekly(w) }
    }

    // ---------- leitura ----------

    /** Salva o livro (novo vai para o fim da estante). Devolve o id pelo [onSaved]. */
    fun saveBook(book: Book, onSaved: (Long) -> Unit = {}) {
        if (locked()) return
        viewModelScope.launch {
            val clean = book.copy(title = book.title.trim(), author = book.author.trim(), review = book.review.trim())
            if (clean.title.isEmpty()) return@launch
            val id = if (clean.id == 0L) dao.insertBook(clean.copy(position = dao.nextBookPosition(), addedDay = today.value))
            else clean.id.also { dao.upsertBook(clean) }
            onSaved(id)
            Covers.cleanup(getApplication<Application>(), dao.allBooksOnce().map { it.cover })
        }
    }

    fun setBookStatus(book: Book, status: BookStatus) {
        if (locked()) return
        viewModelScope.launch {
            dao.upsertBook(Reading.withStatus(book, status, today.value))
            if (status == BookStatus.Done) _message.value = "📗 ${book.title} lido. Que tal anotar o que ficou?"
        }
    }

    /** Apaga o livro; sessões e aprendizados ficam, sem livro (o tempo lido continua contando). */
    fun deleteBook(book: Book) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.detachSessions(book.id)
                dao.detachNotes(book.id)
                dao.deleteBook(book.id)
            }
            Covers.cleanup(getApplication<Application>(), dao.allBooksOnce().map { it.cover })
            if (prefs.readingTimer.value?.bookId == book.id) prefs.setReadingTimer(prefs.readingTimer.value?.copy(bookId = null))
        }
    }

    /** Grava a sessão e avança o livro até a página em que parou. */
    fun saveSession(session: ReadingSession) {
        if (locked()) return
        if (session.day > today.value) return
        viewModelScope.launch {
            db.withTransaction {
                dao.upsertSession(session)
                if (session.id == 0L) countIn(Counting.Kind.Reading, session.day, session.seconds / 60.0, session.pages)
                val book = session.bookId?.let { dao.book(it) }
                if (book != null && session.id == 0L) {
                    val after = Reading.afterSession(book, session.endPage, today.value)
                    if (after != book) dao.upsertBook(after)
                    if (after.status == BookStatus.Done && book.status != BookStatus.Done) {
                        _message.value = "📗 ${book.title} lido!"
                    }
                }
            }
        }
    }

    fun deleteSession(session: ReadingSession) {
        if (locked()) return
        viewModelScope.launch { dao.deleteSession(session.id) }
    }

    fun saveBookNote(note: BookNote) {
        if (locked()) return
        viewModelScope.launch {
            val clean = note.copy(text = note.text.trim())
            if (clean.text.isEmpty()) { if (clean.id != 0L) dao.deleteBookNote(clean.id) } else dao.upsertBookNote(clean)
        }
    }

    fun deleteBookNote(note: BookNote) {
        if (locked()) return
        viewModelScope.launch { dao.deleteBookNote(note.id) }
    }

    // cronômetro: fica nas preferências para sobreviver ao app fechado

    fun startReading(bookId: Long?) {
        if (locked()) return
        val now = System.currentTimeMillis()
        val page = state.value.book(bookId)?.currentPage
        prefs.setReadingTimer(Prefs.ReadingTimer(bookId = bookId, startedAt = now, startPage = page))
    }

    fun pauseReading() {
        val t = prefs.readingTimer.value ?: return
        if (!t.running) return
        val now = System.currentTimeMillis()
        prefs.setReadingTimer(t.copy(accumulatedMs = t.elapsedMs(now), runningSince = null))
    }

    fun resumeReading() {
        val t = prefs.readingTimer.value ?: return
        if (t.running) return
        prefs.setReadingTimer(t.copy(runningSince = System.currentTimeMillis()))
    }

    fun setTimerBook(bookId: Long?) {
        val t = prefs.readingTimer.value ?: return
        prefs.setReadingTimer(t.copy(bookId = bookId, startPage = state.value.book(bookId)?.currentPage))
    }

    fun cancelReading() = prefs.setReadingTimer(null)

    /** Encerra o cronômetro e grava a sessão (com a página final e, se houver, um aprendizado). */
    fun finishReading(seconds: Int, endPage: Int?, note: String) {
        val t = prefs.readingTimer.value ?: return
        prefs.setReadingTimer(null)
        if (locked()) return
        val pages = if (endPage != null && t.startPage != null) (endPage - t.startPage).coerceAtLeast(0) else 0
        saveSession(
            ReadingSession(
                bookId = t.bookId, day = today.value, seconds = seconds, pages = pages,
                endPage = endPage, timed = true, startedAt = t.startedAt,
            ),
        )
        if (note.isNotBlank()) {
            saveBookNote(BookNote(bookId = t.bookId, day = today.value, text = note, page = endPage))
        }
        _message.value = "Sessão salva: ${Reading.duration(seconds)}" + if (pages > 0) ", $pages páginas." else "."
    }

    // ---------- corpo ----------

    /** Soma (ou tira) água do dia; nunca fica negativo. */
    fun addWater(deltaMl: Int, day: Long = today.value) = setWater(day, state.value.waterOn(day) + deltaMl)

    fun setWater(day: Long, ml: Int) {
        if (!guard(day)) return
        viewModelScope.launch {
            val v = ml.coerceIn(0, 20_000)
            if (v == 0) dao.deleteWater(day) else dao.upsertWater(WaterDay(day, v))
        }
    }

    fun saveSleep(log: SleepLog) {
        if (!guard(log.day)) return
        viewModelScope.launch { dao.upsertSleep(log) }
    }

    fun deleteSleep(day: Long) {
        if (locked()) return
        viewModelScope.launch { dao.deleteSleep(day) }
    }

    /** Começa um jejum (se não houver outro em andamento). [startAt] pode ser no passado. */
    fun startFast(startAt: Long, goalHours: Int) {
        if (locked()) return
        viewModelScope.launch {
            if (dao.runningFast() != null) return@launch
            dao.upsertFast(Fast(startAt = startAt.coerceAtMost(System.currentTimeMillis()), goalHours = goalHours))
            Reminders.scheduleFast(getApplication(), dao.runningFast())
        }
    }

    fun endFast() {
        if (locked()) return
        viewModelScope.launch {
            val f = dao.runningFast() ?: return@launch
            val now = System.currentTimeMillis()
            dao.upsertFast(f.copy(endAt = now))
            Reminders.scheduleFast(getApplication(), null)
            val h = f.elapsedMs(now) / 3_600_000
            _message.value = if (f.reached(now)) "Jejum de ${h}h concluído ✓" else "Jejum encerrado com ${h}h."
        }
    }

    fun saveFast(f: Fast) {
        if (locked()) return
        viewModelScope.launch {
            dao.upsertFast(f)
            Reminders.scheduleFast(getApplication(), dao.runningFast())
        }
    }

    fun deleteFast(f: Fast) {
        if (locked()) return
        viewModelScope.launch {
            dao.deleteFast(f.id)
            Reminders.scheduleFast(getApplication(), dao.runningFast())
        }
    }

    /** Copia a foto escolhida (ou tirada) para a pasta do app, reduzida, e registra no dia. */
    fun addPhoto(uri: Uri, day: Long = today.value) {
        if (locked()) return
        viewModelScope.launch {
            val file = BodyPhotos.import(getApplication(), uri)
            if (file == null) {
                _message.value = "Não deu para abrir a foto."
                return@launch
            }
            dao.insertPhoto(BodyPhoto(day = day, file = file))
            _message.value = "Foto guardada no celular."
        }
    }

    fun savePhoto(p: BodyPhoto) {
        if (locked()) return
        viewModelScope.launch { dao.upsertPhoto(p.copy(note = p.note.trim())) }
    }

    fun deletePhoto(p: BodyPhoto) {
        if (locked()) return
        viewModelScope.launch {
            dao.deletePhoto(p.id)
            BodyPhotos.delete(getApplication(), p.file)
        }
    }

    fun setBodyReminders(r: BodyReminders) {
        prefs.setBodyReminders(r)
        Reminders.rescheduleAll(getApplication())
    }

    // ---------- mente ----------

    /** Salva o humor do dia (mood 0 = apaga). */
    fun saveMood(day: Long, mood: Int, note: String? = null) {
        if (!guard(day)) return
        viewModelScope.launch {
            if (mood !in 1..5) dao.deleteMood(day)
            else dao.upsertMood(MoodLog(day, mood, (note ?: state.value.moodOn(day)?.note).orEmpty().trim(), System.currentTimeMillis()))
        }
    }

    fun saveGratitude(g: Gratitude) {
        if (!guard(g.day)) return
        viewModelScope.launch {
            val t = g.text.trim()
            if (t.isEmpty()) { if (g.id != 0L) dao.deleteGratitude(g.id) } else dao.upsertGratitude(g.copy(text = t))
        }
    }

    fun deleteGratitude(g: Gratitude) {
        if (locked()) return
        viewModelScope.launch { dao.deleteGratitude(g.id) }
    }

    fun saveBreath(b: BreathSession) {
        if (!guard(b.day) || b.seconds <= 0) return
        viewModelScope.launch {
            dao.upsertBreath(b)
            if (b.id == 0L) {
                val item = countIn(Counting.Kind.Breath, b.day, b.seconds / 60.0, 0)
                _message.value = "${b.kind.emoji} ${b.kind.label}: ${b.seconds / 60} min registrados" + (item?.let { " em ${it.icon} ${it.name}." } ?: ".")
            }
        }
    }

    /** Item onde a respiração ou a leitura contam: o escolhido, senão o que tem o nome da atividade. */
    fun countItemFor(kind: Counting.Kind): Long? = Counting.pick(state.value.items, kind, prefs.countItemChoice(kind))

    fun setCountItem(kind: Counting.Kind, itemId: Long?) = prefs.setCountItemChoice(kind, itemId)

    /** Soma a atividade no item escolhido para ela (minutos ou páginas). Devolve o item, se contou. */
    private suspend fun countIn(kind: Counting.Kind, day: Long, minutes: Double, pages: Int): Item? {
        val items = dao.allItemsOnce()
        val id = Counting.pick(items, kind, prefs.countItemChoice(kind)) ?: return null
        val item = items.firstOrNull { it.id == id } ?: return null
        val amount = Counting.amount(item, minutes, pages) ?: return null
        put(item.id, day, Counting.add(dao.entry(item.id, day)?.takeIf { !it.skipped }?.value, amount), false)
        return item
    }

    /** Horários do dia (acordar e dormir): a rotina da manhã acompanha a hora de acordar. */
    fun setRoutine(wake: Int, sleep: Int) {
        val old = prefs.routine.value.first
        prefs.setRoutine(wake, sleep)
        val d = prefs.dailyReminders.value
        if (d.morningAt == (old + 30) % 1440) prefs.setDailyReminders(d.copy(morningAt = (wake + 30) % 1440))
        Reminders.rescheduleAll(getApplication())
    }

    /** Mostra uma mensagem curta (Snackbar). */
    fun say(text: String) { _message.value = text }

    fun setDailyReminders(r: DailyReminders) {
        prefs.setDailyReminders(r)
        Reminders.scheduleDaily(getApplication())
    }

    fun deleteBreath(b: BreathSession) {
        if (locked()) return
        viewModelScope.launch { dao.deleteBreath(b.id) }
    }

    // ---------- produtividade ----------

    fun saveTask(t: Task) {
        if (locked()) return
        viewModelScope.launch {
            val clean = t.copy(title = t.title.trim(), note = t.note.trim())
            if (clean.title.isEmpty()) return@launch
            dao.upsertTask(if (clean.id == 0L) clean.copy(createdDay = today.value) else clean)
        }
    }

    fun toggleTask(t: Task, onPrev: (Task) -> Unit = {}) {
        if (locked()) return
        onPrev(t)
        viewModelScope.launch { dao.upsertTask(t.copy(doneDay = if (t.done) null else today.value)) }
    }

    fun restoreTask(t: Task) {
        if (locked()) return
        viewModelScope.launch { dao.upsertTask(t) }
    }

    fun deleteTask(t: Task) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.detachPomodoros(t.id)
                dao.deleteTask(t.id)
            }
        }
    }

    fun saveProject(p: Project) {
        if (locked()) return
        viewModelScope.launch {
            val clean = p.copy(name = p.name.trim(), note = p.note.trim())
            if (clean.name.isEmpty()) return@launch
            dao.upsertProject(if (clean.id == 0L) clean.copy(position = dao.nextProjectPosition()) else clean)
        }
    }

    /** Apaga o projeto; as tarefas dele continuam, soltas. */
    fun deleteProject(p: Project) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.detachTasks(p.id)
                dao.deleteProject(p.id)
            }
        }
    }

    /** Salva o plano da semana e marca as tarefas escolhidas para ela (as desmarcadas saem). */
    fun saveWeekPlan(plan: WeekPlan, taskIds: Set<Long>) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                if (plan.priorities.isEmpty() && plan.note.isBlank()) dao.deleteWeekPlan(plan.weekStart)
                else dao.upsertWeekPlan(plan.copy(focus = plan.priorities.take(3).joinToString("\n"), note = plan.note.trim()))
                val changed = state.value.tasks.mapNotNull { t ->
                    val want = t.id in taskIds
                    when {
                        want && t.weekStart != plan.weekStart -> t.copy(weekStart = plan.weekStart)
                        !want && t.weekStart == plan.weekStart -> t.copy(weekStart = null)
                        else -> null
                    }
                }
                if (changed.isNotEmpty()) dao.upsertTasks(changed)
            }
            _message.value = "Semana planejada."
        }
    }

    // pomodoro: fica nas preferências para continuar com o app fechado

    /** Item onde o foco da área conta: o que a pessoa escolheu da última vez, senão o primeiro em min/h. */
    fun focusItemFor(areaId: Long?): Long? =
        Prod.focusItem(state.value.items, areaId, areaId?.let { prefs.focusItemChoice(it) })

    fun startFocus(minutes: Int, areaId: Long?, taskId: Long?, isBreak: Boolean = false, itemId: Long? = if (isBreak) null else focusItemFor(areaId)) {
        if (locked()) return
        val t = Prefs.FocusTimer(System.currentTimeMillis(), minutes, areaId, taskId, isBreak = isBreak, itemId = itemId)
        prefs.setFocusTimer(t)
        Reminders.scheduleFocus(getApplication(), t)
    }

    fun pauseFocus() {
        val t = prefs.focusTimer.value ?: return
        val now = System.currentTimeMillis()
        val n = if (t.running) t.copy(pausedLeftMs = t.leftMs(now))
        else t.copy(startedAt = now - (t.minutes * 60_000L - (t.pausedLeftMs ?: 0)), pausedLeftMs = null)
        prefs.setFocusTimer(n)
        Reminders.scheduleFocus(getApplication(), n)
    }

    fun setFocusArea(areaId: Long?, taskId: Long?) {
        val t = prefs.focusTimer.value ?: return
        prefs.setFocusTimer(t.copy(areaId = areaId, taskId = taskId))
    }

    /**
     * Encerra o pomodoro: grava os minutos feitos (o tempo todo se terminou, o parcial a partir de
     * 1 min se parou antes). Pausas não gravam nada.
     */
    fun finishFocus() {
        val t = prefs.focusTimer.value ?: return
        prefs.setFocusTimer(null)
        Reminders.scheduleFocus(getApplication(), null)
        if (t.isBreak || locked()) return
        val doneMin = ((t.minutes * 60_000L - t.leftMs(System.currentTimeMillis())) / 60_000L).toInt()
        if (doneMin < 1) return
        // conta no dia em que começou (um foco que passa da meia-noite fica no dia de início)
        val day = minOf(
            java.time.Instant.ofEpochMilli(t.startedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay(),
            LocalDate.now().toEpochDay(),
        )
        viewModelScope.launch {
            dao.upsertPomodoro(Pomodoro(day = day, minutes = doneMin, areaId = t.areaId, taskId = t.taskId, startedAt = t.startedAt))
            val item = t.itemId?.let { id -> dao.allItemsOnce().firstOrNull { it.id == id } }
            val counted = item != null && Prod.addFocus(item, dao.entry(item.id, day)?.takeIf { !it.skipped }?.value, doneMin)
                ?.let { put(item.id, day, it, false); true } == true
            _message.value = "🍅 $doneMin min de foco registrados" + if (counted) " em ${item!!.icon} ${item.name}." else "."
        }
    }

    /** Fecha um pomodoro que acabou com o app fechado, para os minutos entrarem no dia mesmo sem abrir a tela. */
    private fun finishExpiredFocus() {
        val t = prefs.focusTimer.value ?: return
        if (!t.running || t.leftMs(System.currentTimeMillis()) > 0) return
        if (t.isBreak) { prefs.setFocusTimer(null); return }
        finishFocus()
    }

    fun deletePomodoro(p: Pomodoro) {
        if (locked()) return
        viewModelScope.launch { dao.deletePomodoro(p.id) }
    }

    // ---------- estudo ----------

    fun saveDeck(d: Deck) {
        if (locked()) return
        viewModelScope.launch {
            val clean = d.copy(name = d.name.trim())
            if (clean.name.isEmpty()) return@launch
            dao.upsertDeck(if (clean.id == 0L) clean.copy(position = dao.nextDeckPosition()) else clean)
        }
    }

    /** Apaga o baralho e os cartões dele. */
    fun deleteDeck(d: Deck) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.deleteCardsOf(d.id)
                dao.deleteDeck(d.id)
            }
        }
    }

    fun saveCard(c: Card) {
        if (locked()) return
        viewModelScope.launch {
            val clean = c.copy(front = c.front.trim(), back = c.back.trim())
            if (clean.front.isEmpty()) return@launch
            dao.upsertCard(if (clean.id == 0L) clean.copy(createdDay = today.value, dueDay = today.value) else clean)
        }
    }

    fun deleteCard(c: Card) {
        if (locked()) return
        viewModelScope.launch { dao.deleteCard(c.id) }
    }

    /** Resposta na revisão: agenda a próxima vez (SM-2). */
    fun answerCard(c: Card, grade: Study.Grade) {
        if (locked()) return
        viewModelScope.launch { dao.upsertCard(Study.review(c, grade, today.value)) }
    }

    fun saveCourse(c: Course) {
        if (locked()) return
        viewModelScope.launch {
            val clean = c.copy(name = c.name.trim(), platform = c.platform.trim(), note = c.note.trim())
            if (clean.name.isEmpty()) return@launch
            val t = today.value
            val dated = clean.copy(
                startedDay = clean.startedDay ?: t.takeIf { clean.status != CourseStatus.Want },
                finishedDay = if (clean.status == CourseStatus.Done) clean.finishedDay ?: t else null,
            )
            dao.upsertCourse(if (dated.id == 0L) dated.copy(position = dao.nextCoursePosition()) else dated)
        }
    }

    /** Apaga o curso; as horas estudadas continuam, sem curso. */
    fun deleteCourse(c: Course) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.detachStudy(c.id)
                dao.deleteCourse(c.id)
            }
        }
    }

    fun saveStudySession(s: StudySession) {
        if (!guard(s.day) || s.minutes <= 0) return
        viewModelScope.launch { dao.upsertStudySession(s.copy(note = s.note.trim())) }
    }

    fun deleteStudySession(s: StudySession) {
        if (locked()) return
        viewModelScope.launch { dao.deleteStudySession(s.id) }
    }

    fun saveLanguageEntry(e: LanguageEntry) {
        if (!guard(e.day)) return
        viewModelScope.launch {
            val clean = e.copy(language = e.language.trim(), text = e.text.trim(), words = e.words.trim())
            if (clean.language.isEmpty() || (clean.text.isEmpty() && clean.words.isEmpty() && clean.minutes <= 0)) return@launch
            dao.upsertLanguageEntry(clean)
        }
    }

    fun deleteLanguageEntry(e: LanguageEntry) {
        if (locked()) return
        viewModelScope.launch { dao.deleteLanguageEntry(e.id) }
    }

    // ---------- desejos e assinaturas ----------

    fun saveWish(w: Wish) {
        if (locked()) return
        viewModelScope.launch {
            val clean = w.copy(name = w.name.trim(), note = w.note.trim())
            if (clean.name.isEmpty() || clean.price <= 0) return@launch
            dao.upsertWish(if (clean.id == 0L) clean.copy(position = dao.nextWishPosition(), addedDay = today.value) else clean)
        }
    }

    fun setWishBought(w: Wish, bought: Boolean) {
        if (locked()) return
        viewModelScope.launch { dao.upsertWish(w.copy(boughtDay = if (bought) today.value else null)) }
        if (bought) _message.value = "🎁 ${w.name}: comprado com o dinheiro já guardado."
    }

    fun deleteWish(w: Wish) {
        if (locked()) return
        viewModelScope.launch { dao.deleteWish(w.id) }
    }

    // ---------- extrato do banco ----------

    fun importStatement(entries: List<MoneyEntry>, onDone: (Int) -> Unit = {}) {
        if (locked()) return
        if (entries.isEmpty()) return
        viewModelScope.launch {
            dao.insertMoneyEntries(entries)
            _message.value = if (entries.size == 1) "1 lançamento importado." else "${entries.size} lançamentos importados."
            onDone(entries.size)
        }
    }

    // ---------- treinos e medidas ----------

    /** Treino de hoje (cria se não houver) e devolve o id em [onId]. */
    fun startWorkout(name: String, onId: (Long) -> Unit = {}) {
        if (locked()) return
        viewModelScope.launch {
            val id = dao.insertWorkout(Workout(day = today.value, name = name.trim().ifEmpty { "Treino" }))
            onId(id)
        }
    }

    fun saveWorkout(w: Workout) {
        if (locked()) return
        viewModelScope.launch { dao.upsertWorkout(w.copy(name = w.name.trim().ifEmpty { "Treino" })) }
    }

    fun deleteWorkout(w: Workout) {
        if (locked()) return
        viewModelScope.launch {
            db.withTransaction {
                dao.deleteSetsOf(w.id)
                dao.deleteWorkout(w.id)
            }
        }
    }

    fun addSet(workoutId: Long, exercise: String, reps: Int, weight: Double) {
        if (locked()) return
        val ex = exercise.trim()
        if (ex.isEmpty() || reps <= 0) return
        viewModelScope.launch {
            dao.upsertWorkoutSet(WorkoutSet(workoutId = workoutId, exercise = ex, position = dao.nextSetPosition(workoutId), reps = reps, weight = weight.coerceAtLeast(0.0)))
        }
    }

    fun deleteSet(s: WorkoutSet) {
        if (locked()) return
        viewModelScope.launch { dao.deleteWorkoutSet(s.id) }
    }

    fun saveMeasure(m: BodyMeasure) {
        if (locked()) return
        viewModelScope.launch { if (m.isEmpty) dao.deleteMeasure(m.day) else dao.upsertMeasure(m) }
    }

    // ---------- Health Connect ----------

    data class Health(val connected: Boolean = false, val steps: Long? = null, val sleepImported: SleepLog? = null)

    private val _health = MutableStateFlow(Health())
    val health: StateFlow<Health> = _health.asStateFlow()

    /**
     * Lê o Health Connect: passos ficam só na tela; a noite de sono e o peso entram no app
     * quando ainda não há registro daquele dia (o que foi lançado à mão vale mais).
     */
    fun syncHealth() {
        if (demo.value != null) return
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val ok = runCatching { HealthSync.granted(ctx).isNotEmpty() }.getOrDefault(false)
            if (!ok) { _health.value = Health(); return@launch }
            val r = runCatching { HealthSync.read(ctx, today.value) }.getOrNull() ?: return@launch
            var imported: SleepLog? = null
            r.sleep?.let { s ->
                if (dao.allSleepOnce().none { it.day == s.day }) { dao.upsertSleep(s); imported = s }
            }
            r.weight?.let { (day, kg) ->
                val cur = dao.allMeasuresOnce().firstOrNull { it.day == day }
                if (cur?.weight == null) dao.upsertMeasure((cur ?: BodyMeasure(day)).copy(weight = Math.round(kg * 10) / 10.0))
            }
            _health.value = Health(connected = true, steps = r.steps, sleepImported = imported ?: state.value.sleepOn(today.value))
        }
    }

    // ---------- práticas estoicas ----------

    fun savePractice(p: StoicPractice) {
        if (locked()) return
        viewModelScope.launch { dao.upsertPractice(p.copy(note = p.note.trim())) }
    }

    fun deletePractice(p: StoicPractice) {
        if (locked()) return
        viewModelScope.launch { dao.deletePractice(p.id) }
    }

    fun setNoteDaily(n: BookNote, daily: Boolean) {
        if (locked()) return
        viewModelScope.launch { dao.upsertBookNote(n.copy(daily = daily)) }
    }

    // ---------- metas com prazo ----------

    fun saveAreaGoal(g: AreaGoal) {
        if (locked()) return
        viewModelScope.launch {
            val clean = g.copy(title = g.title.trim(), unit = g.unit.trim())
            if (clean.title.isEmpty() || clean.target <= 0 || clean.endDay < clean.startDay) return@launch
            dao.upsertAreaGoal(clean)
        }
    }

    fun deleteAreaGoal(g: AreaGoal) {
        if (locked()) return
        viewModelScope.launch { dao.deleteAreaGoal(g.id) }
    }

    fun saveSubscription(s: Subscription) {
        if (locked()) return
        viewModelScope.launch {
            val clean = s.copy(name = s.name.trim(), note = s.note.trim())
            if (clean.name.isEmpty() || clean.amount <= 0) return@launch
            dao.upsertSubscription(clean)
            Reminders.scheduleSubscriptions(getApplication())
        }
    }

    fun deleteSubscription(s: Subscription) {
        if (locked()) return
        viewModelScope.launch {
            dao.deleteSubscription(s.id)
            Reminders.scheduleSubscriptions(getApplication())
        }
    }

    /**
     * Passa para a frente as assinaturas cuja data já passou; as com "lançar gasto" entram no
     * Dinheiro a conferir, uma por renovação.
     */
    fun renewSubscriptions() {
        if (demo.value != null) return
        viewModelScope.launch {
            val t = today.value
            val due = dao.allSubscriptionsOnce().filter { it.active && it.nextDay < t }
            if (due.isEmpty()) return@launch
            val entries = mutableListOf<MoneyEntry>()
            val updated = due.map { s ->
                val (next, n) = Plan.catchUp(s, t)
                if (s.autoLog) {
                    for (k in 0 until n.coerceAtMost(12)) {
                        entries += MoneyEntry(
                            day = Plan.advance(s.nextDay, s.cycle, k), kind = MoneyKind.Expense, amount = s.amount,
                            categoryId = s.categoryId, description = s.name, confirmed = false,
                        )
                    }
                }
                s.copy(nextDay = next)
            }
            db.withTransaction {
                dao.upsertSubscriptions(updated)
                if (entries.isNotEmpty()) dao.insertMoneyEntries(entries)
            }
        }
    }

    // ---------- backup ----------

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            try {
                val content = Backup.Content(
                    dao.allAreasOnce(), dao.allItemsOnce(), dao.allEntriesOnce(), dao.allDayNotesOnce(),
                    moneyCategories = dao.allMoneyCategoriesOnce(),
                    money = dao.allMoneyEntriesOnce(),
                    recurring = dao.allRecurringOnce(),
                    wealth = dao.allWealthOnce(),
                    accounts = dao.allAccountsOnce(),
                    balances = dao.allBalancesOnce(),
                    reviews = dao.allReviewsOnce(),
                    favorites = dao.allFavoritesOnce(),
                    control = dao.allControlOnce(),
                    weekly = dao.allWeeklyOnce(),
                    books = dao.allBooksOnce(),
                    sessions = dao.allSessionsOnce(),
                    bookNotes = dao.allBookNotesOnce(),
                    readingGoals = prefs.readingGoals.value,
                    water = dao.allWaterOnce(),
                    sleep = dao.allSleepOnce(),
                    fasts = dao.allFastsOnce(),
                    bodyGoals = prefs.bodyGoals.value,
                    moods = dao.allMoodsOnce(),
                    gratitude = dao.allGratitudeOnce(),
                    breath = dao.allBreathOnce(),
                    projects = dao.allProjectsOnce(),
                    tasks = dao.allTasksOnce(),
                    pomodoros = dao.allPomodorosOnce(),
                    weekPlans = dao.allWeekPlansOnce(),
                    decks = dao.allDecksOnce(),
                    cards = dao.allCardsOnce(),
                    courses = dao.allCoursesOnce(),
                    studySessions = dao.allStudySessionsOnce(),
                    languages = dao.allLanguageEntriesOnce(),
                    wishes = dao.allWishesOnce(),
                    subscriptions = dao.allSubscriptionsOnce(),
                    areaGoals = dao.allAreaGoalsOnce(),
                    workouts = dao.allWorkoutsOnce(),
                    workoutSets = dao.allWorkoutSetsOnce(),
                    measures = dao.allMeasuresOnce(),
                    practices = dao.allPracticesOnce(),
                )
                val json = Backup.toJson(content, LocalDate.now())
                withContext(Dispatchers.IO) {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: error("não foi possível abrir o arquivo")
                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                prefs.setLastBackup(LocalDate.now().toEpochDay())
                _message.value = "Backup salvo."
            } catch (e: Exception) {
                _message.value = "Não deu para salvar o backup: ${e.message}"
            }
        }
    }

    /** Backup lido e ainda não aplicado: a tela mostra o resumo antes de restaurar. */
    private val _pendingImport = MutableStateFlow<Backup.Content?>(null)
    val pendingImport: StateFlow<Backup.Content?> = _pendingImport.asStateFlow()

    /** Lê o arquivo e mostra o resumo; nada muda até [confirmImport]. */
    fun previewImport(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("não foi possível abrir o arquivo")
                    input.use { it.readBytes().toString(Charsets.UTF_8) }
                }
                _pendingImport.value = withContext(Dispatchers.Default) { Backup.fromJson(text) }
            } catch (e: IllegalArgumentException) {
                _message.value = e.message
            } catch (e: Exception) {
                _message.value = "Não deu para ler o backup: ${e.message}"
            }
        }
    }

    fun cancelImport() { _pendingImport.value = null }

    /** Substitui todos os dados pelos do backup lido. */
    fun confirmImport() {
        val c = _pendingImport.value ?: return
        _pendingImport.value = null
        demo.value = null
        viewModelScope.launch {
            try {
                db.withTransaction {
                    dao.deleteAllEntries()
                    dao.deleteAllItems()
                    dao.deleteAllAreas()
                    dao.deleteAllDayNotes()
                    dao.insertAreas(c.areas)
                    dao.insertItems(c.items)
                    dao.insertEntries(c.entries)
                    dao.insertDayNotes(c.dayNotes)
                    // backup sem a parte de dinheiro (painel web, versões antigas) não apaga os lançamentos
                    if (c.moneyCategories.isNotEmpty() || c.money.isNotEmpty()) {
                        dao.deleteAllMoneyEntries()
                        dao.deleteAllMoneyCategories()
                        dao.deleteAllRecurring()
                        dao.deleteAllWealth()
                        dao.deleteAllAccounts()
                        dao.deleteAllBalances()
                        dao.insertMoneyCategories(c.moneyCategories)
                        dao.insertMoneyEntries(c.money)
                        dao.insertRecurring(c.recurring)
                        dao.insertWealth(c.wealth)
                        if (c.accounts.isEmpty()) Invest.defaults.forEach { dao.insertAccountOne(it) } else dao.insertAccounts(c.accounts)
                        dao.insertBalances(c.balances)
                        prefs.setAccountsSeeded()
                    }
                    // backup sem a parte estoica (versões antigas) não apaga revisões e frases
                    if (c.hasStoic) {
                        dao.deleteAllReviews()
                        dao.deleteAllFavorites()
                        dao.deleteAllControl()
                        dao.deleteAllWeekly()
                        dao.insertReviews(c.reviews)
                        dao.insertFavorites(c.favorites)
                        dao.insertControl(c.control)
                        dao.insertWeekly(c.weekly)
                    }
                    // backup sem a parte de leitura (versões antigas) não apaga a estante
                    if (c.hasReading) {
                        dao.deleteAllSessions()
                        dao.deleteAllBookNotes()
                        dao.deleteAllBooks()
                        dao.insertBooks(c.books)
                        dao.insertSessions(c.sessions)
                        dao.insertBookNotes(c.bookNotes)
                    }
                    // backup sem a parte do Corpo (versões antigas) não apaga água, sono e jejuns
                    if (c.hasBody) {
                        dao.deleteAllWater()
                        dao.deleteAllSleep()
                        dao.deleteAllFasts()
                        dao.insertWater(c.water)
                        dao.insertSleep(c.sleep)
                        dao.insertFasts(c.fasts)
                    }
                    // backup sem a parte da Mente (versões antigas) não apaga humor, gratidão e meditação
                    if (c.hasMind) {
                        dao.deleteAllMoods()
                        dao.deleteAllGratitude()
                        dao.deleteAllBreath()
                        dao.insertMoods(c.moods)
                        dao.insertGratitude(c.gratitude)
                        dao.insertBreath(c.breath)
                    }
                    // backup sem a parte de produtividade (versões antigas) não apaga tarefas e pomodoros
                    if (c.hasProd) {
                        dao.deleteAllProjects()
                        dao.deleteAllTasks()
                        dao.deleteAllPomodoros()
                        dao.deleteAllWeekPlans()
                        dao.insertProjects(c.projects)
                        dao.insertTasks(c.tasks)
                        dao.insertPomodoros(c.pomodoros)
                        dao.insertWeekPlans(c.weekPlans)
                    }
                    // backup sem a parte de estudo (versões antigas) não apaga flashcards e cursos
                    if (c.hasStudy) {
                        dao.deleteAllCards()
                        dao.deleteAllDecks()
                        dao.deleteAllStudySessions()
                        dao.deleteAllCourses()
                        dao.deleteAllLanguageEntries()
                        dao.insertDecks(c.decks)
                        dao.insertCards(c.cards)
                        dao.insertCourses(c.courses)
                        dao.insertStudySessions(c.studySessions)
                        dao.insertLanguageEntries(c.languages)
                    }
                    // backup sem desejos e assinaturas (versões antigas) não apaga os atuais
                    if (c.hasPlan) {
                        dao.deleteAllWishes()
                        dao.deleteAllSubscriptions()
                        dao.insertWishes(c.wishes)
                        dao.insertSubscriptions(c.subscriptions)
                    }
                    // as áreas foram trocadas: as metas antigas apontariam para áreas que não existem mais
                    dao.deleteAllAreaGoals()
                    dao.insertAreaGoals(c.areaGoals)
                    // backup sem treinos e medidas (versões antigas) não apaga os atuais
                    if (c.hasTrain) {
                        dao.deleteAllWorkoutSets()
                        dao.deleteAllWorkouts()
                        dao.deleteAllMeasures()
                        dao.insertWorkouts(c.workouts)
                        dao.insertWorkoutSets(c.workoutSets)
                        dao.insertMeasures(c.measures)
                    }
                    if (c.hasPractices) {
                        dao.deleteAllPractices()
                        dao.insertPractices(c.practices)
                    }
                }
                c.bodyGoals?.let(prefs::setBodyGoals)
                if (c.hasBody) Reminders.scheduleFast(getApplication(), dao.runningFast())
                c.readingGoals?.let(prefs::setReadingGoals)
                if (c.hasReading) prefs.setReadingTimer(null)
                prefs.setOnboarded()
                _message.value = "Backup restaurado: ${c.items.size} itens, ${c.days} dias com registro."
            } catch (e: Exception) {
                _message.value = "Não deu para restaurar o backup: ${e.message}"
            }
        }
    }
}
