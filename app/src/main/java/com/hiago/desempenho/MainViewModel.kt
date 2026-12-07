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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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
) {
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

    private val real = combine(
        combine(dao.areas(), dao.items(), dao.entries(), dao.dayNotes(), today) { areas, items, entries, notes, t ->
            t to Backup.Content(areas, items, entries, notes)
        },
        moneyFlow,
        stoicFlow,
    ) { (t, c), m, st ->
        build(t, c.copy(moneyCategories = m.moneyCategories, money = m.money, recurring = m.recurring, wealth = m.wealth,
            accounts = m.accounts, balances = m.balances,
            reviews = st.reviews, favorites = st.favorites, control = st.control, weekly = st.weekly), demo = false)
    }

    val state: StateFlow<AppState> =
        combine(real, demo) { r, d -> if (d == null) r else build(r.today, d, demo = true) }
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

    /** Mensagem curta para mostrar num Snackbar (resultado de backup etc.). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun messageShown() { _message.value = null }

    fun refreshToday() {
        today.value = LocalDate.now().toEpochDay()
        applyDueRecurring()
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
            dao.insertMoneyEntries(Money.splitInstallments(entry, entry.amount, installments, group))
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
                }
                prefs.setOnboarded()
                _message.value = "Backup restaurado: ${c.items.size} itens, ${c.days} dias com registro."
            } catch (e: Exception) {
                _message.value = "Não deu para restaurar o backup: ${e.message}"
            }
        }
    }
}
