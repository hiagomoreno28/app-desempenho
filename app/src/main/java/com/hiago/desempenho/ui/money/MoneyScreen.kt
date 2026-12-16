package com.hiago.desempenho.ui.money

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Recurring
import com.hiago.desempenho.data.Subscription
import com.hiago.desempenho.data.Wish
import androidx.compose.material3.Surface
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.Invest
import com.hiago.desempenho.data.MoneyAccount
import com.hiago.desempenho.data.MoneyCategory
import com.hiago.desempenho.data.MoneyEntry
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.ItemIcon
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.showUndo
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import com.hiago.desempenho.ui.components.PtBr

/** A partir de quanto do orçamento a barra fica laranja. */
const val BUDGET_WARN = 0.9

/** "dezembro de 2026" */
fun monthTitle(m: YearMonth): String =
    m.month.getDisplayName(TextStyle.FULL_STANDALONE, PtBr).replaceFirstChar { it.uppercase() } + " de " + m.year

/**
 * Aba Dinheiro: gasto do mês contra o orçamento (com o traço de onde o mês deveria estar),
 * quanto dá para gastar por dia, orçamento por categoria e os últimos lançamentos.
 */
@Composable
fun MoneyScreen(
    state: AppState,
    vm: MainViewModel,
    prefs: Prefs,
    snackbar: SnackbarHostState,
    onOpenList: () -> Unit,
    modifier: Modifier = Modifier,
    onSettings: () -> Unit = {},
    onImport: () -> Unit = {},
) {
    LaunchedEffect(Unit) { vm.ensureMoneyCategories() }
    val todayMonth = Money.month(state.today)
    var monthCode by rememberSaveable { mutableIntStateOf(Money.code(todayMonth)) }
    val month = YearMonth.of(monthCode / 100, monthCode % 100)
    val summary = Money.summary(state.money, state.moneyCategories, month, state.today)
    val inMonth = Money.inMonth(state.money, month)
    val byCat = Money.byCategory(inMonth)
    var sheet by remember { mutableStateOf<MoneyEntry?>(null) }
    var editCategory by remember { mutableStateOf<MoneyCategory?>(null) }
    var editGoals by remember { mutableStateOf(false) }
    var editIncome by remember { mutableStateOf(false) }
    var editRecurring by remember { mutableStateOf<Recurring?>(null) }
    var editAccount by remember { mutableStateOf<MoneyAccount?>(null) }
    var editSub by remember { mutableStateOf<Subscription?>(null) }
    var editWish by remember { mutableStateOf<Wish?>(null) }
    var simulate by remember { mutableStateOf(false) }
    val monthlyExpenses = remember(state.money, state.today) { Invest.monthlyExpenses(state.money, state.today) }
    val goals by prefs.moneyGoals.collectAsStateWithLifecycle()
    val pending = state.money.filter { !it.confirmed }
    val scope = rememberCoroutineScope()

    Box(modifier) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Título e ícones numa linha, mês na de baixo: tudo junto não cabia e o título quebrava letra a letra.
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Dinheiro",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    com.hiago.desempenho.ui.components.SettingsButton(onSettings)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    IconButton(onClick = { monthCode = Money.code(month.minusMonths(1)) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mês anterior")
                    }
                    Text(monthTitle(month), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    IconButton(onClick = { monthCode = Money.code(month.plusMonths(1)) }, enabled = month < todayMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Próximo mês")
                    }
                }
            }

            if (pending.isNotEmpty()) {
                PendingCard(pending.size) { sheet = pending.first() }
            }

            BudgetCard(summary, isCurrent = month == todayMonth, onSetBudget = { editCategory = state.moneyCategories.firstOrNull() })
            BillsCard(state, onPay = { vm.payRecurring(it) })
            PatrimonyCard(state)

            IncomeCard(
                summary,
                goals.income,
                onEdit = { editIncome = true },
                onAdd = { sheet = MoneyEntry(day = state.today, amount = 0.0, kind = MoneyKind.Income) },
            )

            SectionHeader("Metas do mês")
            GoalsRow(summary, goals) { editGoals = true }

            SectionHeader("Orçamento por categoria")
            BudgetAlert(state)
            AppCard(padding = 0) {
                val cats = state.moneyCategories.filter { !it.archived }
                cats.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    CategoryRow(c, byCat[c.id] ?: 0.0, pace = summary.pace) { editCategory = c }
                }
                val none = byCat[null] ?: 0.0
                if (none > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    CategoryRow(MoneyCategory(id = -1, name = "Sem categoria", icon = "❔"), none, summary.pace) {}
                }
            }

            SectionHeader("Contas fixas") {
                TextButton(onClick = { editRecurring = Recurring(name = "", amount = 0.0, dayOfMonth = 5, categoryId = 1) }) {
                    Text("+ Nova")
                }
            }
            RecurringCard(
                state.recurring,
                state::moneyCategory,
                stateOf = { Money.recurringState(it, state.money, state.today) },
                onEdit = { editRecurring = it },
                onPay = { vm.payRecurring(it) },
            )

            SectionHeader("Assinaturas") {
                TextButton(onClick = { editSub = Subscription(name = "", amount = 0.0, nextDay = state.today + 30, categoryId = null) }) { Text("+ Nova") }
            }
            SubscriptionsCard(state, onEdit = { editSub = it })

            SectionHeader("Investimentos") {
                TextButton(onClick = { simulate = true }) { Text("Simular juros") }
            }
            InvestCard(
                statuses = state.investStatus,
                history = state.wealthHistory,
                monthlyExpenses = monthlyExpenses,
                onOpen = { editAccount = it },
                onNew = { editAccount = MoneyAccount(name = "", icon = "🏦") },
            )

            SectionHeader("Lista de desejos") {
                TextButton(onClick = { editWish = Wish(name = "", price = 0.0, addedDay = state.today) }) { Text("+ Desejo") }
            }
            WishesCard(state, onEdit = { editWish = it }, onBought = { vm.setWishBought(it, true) })

            SectionHeader("Últimos lançamentos") {
                if (state.money.isNotEmpty()) TextButton(onClick = onOpenList) { Text("Ver todos") }
            }
            if (inMonth.isEmpty()) {
                EmptyState(
                    emoji = "🧾",
                    title = "Nada lançado em ${monthTitle(month).substringBefore(" de")}",
                    text = "Toque em + Gasto. É só o valor e a categoria.",
                )
            } else {
                AppCard(padding = 0) {
                    inMonth.take(3).forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        MoneyRow(e, state.moneyCategory(e.categoryId), account = state.account(e.accountId)) { sheet = e }
                    }
                }
            }
            ImportRow(onImport)
        }
        ExtendedFloatingActionButton(
            onClick = { sheet = MoneyEntry(day = state.today, amount = 0.0) },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Gasto") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (editIncome) {
        IncomeDialog(goals, onSave = { prefs.setMoneyGoals(it); editIncome = false }, onDismiss = { editIncome = false })
    }
    if (editGoals) {
        GoalsDialog(goals, onSave = { prefs.setMoneyGoals(it); editGoals = false }, onDismiss = { editGoals = false })
    }
    editRecurring?.let { r ->
        RecurringDialog(
            initial = r,
            categories = state.moneyCategories,
            state = r.takeIf { it.id != 0L }?.let { Money.recurringState(it, state.money, state.today) },
            today = state.today,
            accounts = state.accounts,
            onSave = { rec, pay -> vm.saveRecurring(rec, pay); editRecurring = null },
            onDelete = { vm.deleteRecurring(it); editRecurring = null },
            onDismiss = { editRecurring = null },
        )
    }
    editSub?.let { s ->
        SubscriptionSheet(s, state, onSave = vm::saveSubscription, onDelete = if (s.id == 0L) null else vm::deleteSubscription, onDismiss = { editSub = null })
    }
    editWish?.let { w ->
        WishSheet(
            w, state, onSave = vm::saveWish,
            onBought = if (w.id == 0L || w.boughtDay != null) null else { x -> vm.setWishBought(x, true) },
            onDelete = if (w.id == 0L) null else vm::deleteWish,
            onDismiss = { editWish = null },
        )
    }
    if (simulate) {
        val avg = remember(state.money, state.today) {
            state.money.filter { it.kind == MoneyKind.Investment && it.day > state.today - 90 && it.day <= state.today }.sumOf { it.amount } / 3
        }
        SimulatorSheet(state, monthlyAvg = avg.takeIf { it > 0 }, onDismiss = { simulate = false })
    }
    editAccount?.let { a ->
        val existing = a.id != 0L
        AccountDialog(
            initial = a,
            status = state.investStatus.firstOrNull { it.account.id == a.id },
            monthlyExpenses = monthlyExpenses,
            onSave = { acc, balance -> vm.saveAccount(acc, balance); editAccount = null },
            onMove = if (existing) { kind ->
                editAccount = null
                sheet = MoneyEntry(day = state.today, amount = 0.0, kind = kind, accountId = a.id)
            } else null,
            onDelete = if (existing) { { vm.deleteAccount(a); editAccount = null } } else null,
            onDismiss = { editAccount = null },
        )
    }
    sheet?.let { e ->
        MoneySheet(
            initial = e.takeIf { it.id != 0L || it.kind != MoneyKind.Expense },
            categories = state.moneyCategories,
            suggestedCategory = Money.mostUsed(state.money, state.today),
            last = Money.lastManual(state.money),
            today = state.today,
            accounts = state.accounts,
            onSave = { entry, n -> if (!e.confirmed) vm.confirmMoney(entry) else vm.addMoney(entry, n) },
            onDelete = { del ->
                vm.deleteMoney(del) { removed ->
                    scope.launch { snackbar.showUndo("Lançamento apagado") { vm.restoreMoney(removed) } }
                }
            },
            onDismiss = { sheet = null },
        )
    }
    editCategory?.let { c ->
        CategoryDialog(c, onSave = { vm.saveMoneyCategory(it); editCategory = null }, onDismiss = { editCategory = null })
    }
}

/** Contas fixas que entraram sozinhas e esperam conferência. */
@Composable
private fun PendingCard(count: Int, onClick: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🔁", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(12.dp))
            Text(
                if (count == 1) "1 conta fixa entrou e espera conferência" else "$count contas fixas entraram e esperam conferência",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f),
            )
            Text("Conferir", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
    }
}

@Composable
private fun BudgetCard(s: Money.MonthSummary, isCurrent: Boolean, onSetBudget: () -> Unit) {
    val colors = DesempenhoTheme.colors
    AppCard {
        Text("Gasto no mês", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(fmtMoney(s.spent), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            if (s.budget != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "de ${fmtMoney(s.budget)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        if (s.budget == null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Defina um orçamento nas categorias para ver quanto ainda dá para gastar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            TextButton(onClick = onSetBudget) { Text("Definir orçamento") }
            return@AppCard
        }
        Spacer(Modifier.height(12.dp))
        BudgetBar(s.usedShare ?: 0.0, pace = if (isCurrent) s.pace else null, height = 12)
        Spacer(Modifier.height(8.dp))
        val left = s.left ?: 0.0
        Row {
            Text(
                if (left >= 0) "Sobram ${fmtMoney(left)}" else "Passou ${fmtMoney(-left)}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (left >= 0) colors.textSecondary else colors.worse,
                modifier = Modifier.weight(1f),
            )
            if (isCurrent) {
                Text(
                    "dia ${(s.pace * s.month.lengthOfMonth()).toInt()} de ${s.month.lengthOfMonth()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        if (isCurrent && s.perDay != null) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(12.dp))
            Text("Dá para gastar por dia", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Text(
                fmtMoney(s.perDay!!),
                style = MaterialTheme.typography.headlineSmall,
                color = if (s.perDay!! > 0) MaterialTheme.colorScheme.primary else colors.worse,
            )
            Text(
                "nos ${s.daysLeft} dias que faltam, contando hoje",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

/** Barra de uso do orçamento; laranja a partir de 90%, vermelha acima de 100%. Traço = onde o mês deveria estar. */
@Composable
fun BudgetBar(share: Double, pace: Double?, height: Int = 8, modifier: Modifier = Modifier) {
    val colors = DesempenhoTheme.colors
    val fill = when {
        share > 1.0 -> colors.worse
        share >= BUDGET_WARN -> colors.warn
        else -> MaterialTheme.colorScheme.primary
    }
    val track = colors.track
    val mark = MaterialTheme.colorScheme.onSurface
    val label = "${fmt(share * 100, 0)}% do orçamento" + (pace?.let { ", mês em ${fmt(it * 100, 0)}%" } ?: "")
    Canvas(modifier.fillMaxWidth().height(height.dp).semantics { contentDescription = label }) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val w = (size.width * share.coerceIn(0.0, 1.0)).toFloat()
        if (w > 0) drawRoundRect(fill, size = Size(maxOf(w, size.height), size.height), cornerRadius = r)
        if (pace != null) {
            val x = (size.width * pace.coerceIn(0.0, 1.0)).toFloat()
            drawLine(mark, Offset(x, -2f), Offset(x, size.height + 2f), strokeWidth = 2.dp.toPx())
        }
    }
}

@Composable
private fun CategoryRow(c: MoneyCategory, spent: Double, pace: Double, onClick: () -> Unit) {
    val colors = DesempenhoTheme.colors
    Column(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(c.icon, colors.area(c.colorIndex), size = 32)
            Spacer(Modifier.width(12.dp))
            Text(c.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                fmtMoney(spent) + (c.budget?.let { " / " + fmtMoney(it) } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = if (c.budget != null && spent > c.budget) colors.worse else colors.textSecondary,
            )
        }
        if (c.budget != null && c.budget > 0) {
            Spacer(Modifier.height(8.dp))
            BudgetBar(spent / c.budget, pace = null, height = 6, modifier = Modifier.padding(start = 44.dp))
        }
    }
}

@Composable
fun MoneyRow(
    e: MoneyEntry,
    category: MoneyCategory?,
    showDate: Boolean = true,
    account: MoneyAccount? = null,
    onClick: () -> Unit,
) {
    val colors = DesempenhoTheme.colors
    val title = e.description.ifBlank { category?.name ?: e.kind.label }
    val sub = buildList {
        if (showDate) add(shortDate(e.day))
        if (e.kind.movesAccount) {
            add(e.kind.label + (account?.let { " · ${it.name}" } ?: ""))
        } else if (e.description.isNotBlank() && category != null) {
            add(category.name)
        }
        if (e.isInstallment) add("parcela ${e.installment}/${e.installments}")
        if (e.payment.isNotBlank()) add(e.payment)
        if (!e.confirmed) add("conferir")
    }.joinToString(" · ")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemIcon(
            (if (e.kind.movesAccount) account?.icon else null) ?: category?.icon ?: if (e.kind == MoneyKind.Income) "💰" else "💸",
            category?.let { colors.area(it.colorIndex) } ?: colors.better,
            size = 36,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = if (!e.confirmed) colors.warn else colors.textSecondary)
            }
        }
        Text(
            (if (e.kind == MoneyKind.Income || e.kind == MoneyKind.Withdrawal) "+ " else "") + fmtMoney(e.amount),
            style = MaterialTheme.typography.bodyLarge,
            color = when (e.kind) {
                MoneyKind.Income -> colors.better
                MoneyKind.Investment, MoneyKind.Withdrawal -> MaterialTheme.colorScheme.primary
                MoneyKind.Expense -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

/** Nome, ícone e orçamento mensal de uma categoria. */
@Composable
fun CategoryDialog(category: MoneyCategory, onSave: (MoneyCategory) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(category.name) }
    var icon by remember { mutableStateOf(category.icon) }
    var budget by remember { mutableStateOf(category.budget?.let { fmt(it, 2) } ?: "") }
    val parsed = Money.parseAmount(budget)
    val valid = name.isNotBlank() && (budget.isBlank() || parsed != null)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category.id == 0L) "Nova categoria" else "Categoria") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(icon, { icon = it.take(4) }, Modifier.width(72.dp), label = { Text("Ícone") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, Modifier.weight(1f), label = { Text("Nome") }, singleLine = true)
                }
                OutlinedTextField(
                    budget,
                    { budget = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Orçamento por mês (R$)") },
                    placeholder = { Text("sem orçamento") },
                    singleLine = true,
                    isError = budget.isNotBlank() && parsed == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(category.copy(name = name.trim(), icon = icon.trim().ifEmpty { "💸" }, budget = parsed)) },
                enabled = valid,
            ) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (category.id != 0L) {
                    TextButton(onClick = { onSave(category.copy(archived = true)) }) {
                        Text("Arquivar", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}
