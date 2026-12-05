package com.hiago.desempenho.ui.money

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.MoneyCategory
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.data.Recurring
import com.hiago.desempenho.data.WealthSnapshot
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.Sparkline
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Os três blocos das metas do mês: poupado, aporte e parcelados. Tocar abre a edição das metas. */
@Composable
fun GoalsRow(s: Money.MonthSummary, goals: Prefs.MoneyGoals, onEdit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GoalTile(
            label = "Poupado",
            value = s.savedShare?.let { "${fmt(it * 100, 0)}%" } ?: "—",
            support = goals.save?.let { "meta ${fmt(it * 100, 0)}%" } ?: "sem meta",
            ok = s.savedShare?.let { v -> goals.save?.let { v >= it } },
            hint = if (s.income <= 0) "lance a renda" else null,
            onClick = onEdit,
            modifier = Modifier.weight(1f),
        )
        GoalTile(
            label = "Aporte",
            value = fmtShort(s.invested),
            support = goals.invest?.let { "meta ${fmtShort(it)}" } ?: "sem meta",
            ok = goals.invest?.let { s.invested >= it },
            hint = null,
            onClick = onEdit,
            modifier = Modifier.weight(1f),
        )
        GoalTile(
            label = "Parcelados",
            value = s.installmentShare?.let { "${fmt(it * 100, 0)}%" } ?: fmtShort(s.installments),
            support = goals.installments?.let { "limite ${fmt(it * 100, 0)}%" } ?: "sem limite",
            ok = s.installmentShare?.let { v -> goals.installments?.let { v <= it } },
            hint = null,
            onClick = onEdit,
            modifier = Modifier.weight(1f),
        )
    }
}

/** "R$ 1,2 mil" para caber nos blocos. */
fun fmtShort(v: Double): String = if (v >= 10_000) "R$ ${fmt(v / 1000, 1)} mil" else "R$ ${fmt(v, 0)}"

@Composable
private fun GoalTile(label: String, value: String, support: String, ok: Boolean?, hint: String?, onClick: () -> Unit, modifier: Modifier) {
    val colors = DesempenhoTheme.colors
    Surface(
        modifier.heightIn(min = 96.dp).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = when (ok) {
                    true -> colors.better
                    false -> colors.worse
                    null -> MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(hint ?: support, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
        }
    }
}

@Composable
fun GoalsDialog(goals: Prefs.MoneyGoals, onSave: (Prefs.MoneyGoals) -> Unit, onDismiss: () -> Unit) {
    var save by remember { mutableStateOf(goals.save?.let { fmt(it * 100, 1) } ?: "") }
    var invest by remember { mutableStateOf(goals.invest?.let { fmt(it, 2) } ?: "") }
    var inst by remember { mutableStateOf(goals.installments?.let { fmt(it * 100, 1) } ?: "") }
    fun pct(t: String) = Money.parseAmount(t)?.takeIf { it <= 100 }?.div(100)
    val ok = listOf(save, inst).all { it.isBlank() || pct(it) != null } && (invest.isBlank() || Money.parseAmount(invest) != null)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Metas do mês") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Deixe em branco para não usar.", style = MaterialTheme.typography.bodySmall)
                NumberField(save, { save = it }, "Poupar (% da renda)", save.isNotBlank() && pct(save) == null)
                NumberField(invest, { invest = it }, "Aporte do mês (R$)", invest.isNotBlank() && Money.parseAmount(invest) == null)
                NumberField(inst, { inst = it }, "Parcelados até (% da renda)", inst.isNotBlank() && pct(inst) == null)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(Prefs.MoneyGoals(pct(save), Money.parseAmount(invest), pct(inst))) },
                enabled = ok,
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, error: Boolean) {
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

/** Contas fixas: lista com valor e dia; tocar edita. */
@Composable
fun RecurringCard(
    list: List<Recurring>,
    categoryOf: (Long?) -> MoneyCategory?,
    stateOf: (Recurring) -> Money.RecurringState,
    onEdit: (Recurring) -> Unit,
    onPay: (Recurring) -> Unit,
) {
    val colors = DesempenhoTheme.colors
    AppCard(padding = 0) {
        if (list.isEmpty()) {
            Text(
                "Aluguel, internet, assinaturas: cadastre uma vez e o lançamento entra sozinho no vencimento, para você conferir.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(16.dp),
            )
        }
        list.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onEdit(r) }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(categoryOf(r.categoryId)?.icon ?: if (r.kind == MoneyKind.Income) "💰" else "🔁")
                Spacer(Modifier.width(12.dp))
                val st = stateOf(r)
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${fmtMoney(r.amount)} · dia ${r.dayOfMonth} · " + when (st) {
                            Money.RecurringState.Paid -> "lançada este mês ✓"
                            Money.RecurringState.ToCheck -> "lançada, falta conferir"
                            Money.RecurringState.Upcoming -> "entra sozinha no dia ${r.dayOfMonth}"
                            Money.RecurringState.Late -> "não lançada este mês"
                            Money.RecurringState.Paused -> "pausada"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (st) {
                            Money.RecurringState.Paid -> colors.better
                            Money.RecurringState.ToCheck, Money.RecurringState.Late -> colors.warn
                            else -> colors.textSecondary
                        },
                    )
                }
                if (st == Money.RecurringState.Upcoming || st == Money.RecurringState.Late) {
                    TextButton(onClick = { onPay(r) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Pagar") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringDialog(
    initial: Recurring,
    categories: List<MoneyCategory>,
    /** Situação no mês (null = conta nova). */
    state: Money.RecurringState?,
    today: Long,
    onSave: (Recurring, payNow: Boolean) -> Unit,
    onDelete: ((Recurring) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var amount by remember { mutableStateOf(if (initial.amount > 0) fmt(initial.amount, 2) else "") }
    var day by remember { mutableStateOf(initial.dayOfMonth.toString()) }
    var kind by remember { mutableStateOf(initial.kind) }
    var category by remember { mutableStateOf(initial.categoryId) }
    var active by remember { mutableStateOf(initial.active) }
    val parsed = Money.parseAmount(amount)
    val dom = day.toIntOrNull()?.takeIf { it in 1..31 }
    val canPay = state == null || state == Money.RecurringState.Upcoming || state == Money.RecurringState.Late
    val passed = dom != null && today >= Money.dayIn(Money.month(today), dom)
    var payChoice by remember { mutableStateOf<Boolean?>(null) }
    // conta nova cujo vencimento já passou: sugere lançar este mês
    val payNow = payChoice ?: (state == null && passed)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nova conta fixa" else "Conta fixa") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(MoneyKind.Expense, MoneyKind.Income, MoneyKind.Investment).forEachIndexed { i, k ->
                        SegmentedButton(
                            selected = kind == k,
                            onClick = { kind = k },
                            shape = SegmentedButtonDefaults.itemShape(i, 3),
                            icon = {},
                        ) { Text(k.label) }
                    }
                }
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        amount, { amount = it }, Modifier.weight(1f), label = { Text("Valor (R$)") }, singleLine = true,
                        isError = amount.isNotBlank() && parsed == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(
                        day, { day = it.filter(Char::isDigit).take(2) }, Modifier.width(96.dp), label = { Text("Dia") }, singleLine = true,
                        isError = dom == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                if (kind != MoneyKind.Income) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categories.filter { !it.archived }.forEach { c ->
                            FilterChip(category == c.id, { category = c.id }, { Text("${c.icon} ${c.name}") }, Modifier.heightIn(min = 48.dp))
                        }
                    }
                }
                if (canPay && active) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lançar neste mês")
                            Text(
                                if (passed) "O vencimento deste mês já passou." else "Lança hoje em vez de esperar o dia $day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DesempenhoTheme.colors.textSecondary,
                            )
                        }
                        Switch(payNow, { payChoice = it }, Modifier.semantics { contentDescription = "Lançar neste mês" })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ativa", modifier = Modifier.weight(1f))
                    Switch(active, { active = it }, Modifier.semantics { contentDescription = "Conta ativa" })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(), amount = parsed ?: 0.0, dayOfMonth = dom ?: 1, kind = kind,
                            categoryId = if (kind == MoneyKind.Income) null else category, active = active,
                        ),
                        payNow && canPay && active,
                    )
                },
                enabled = name.isNotBlank() && parsed != null && dom != null,
            ) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (onDelete != null && initial.id != 0L) {
                    TextButton(onClick = { onDelete(initial) }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}

/** Patrimônio investido: último valor, variação e a linha dos últimos meses. */
@Composable
fun WealthCard(wealth: List<WealthSnapshot>, today: Long, onUpdate: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val last = wealth.lastOrNull()
    val prev = wealth.dropLast(1).lastOrNull()
    AppCard(modifier = Modifier.clickable(onClick = onUpdate)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Patrimônio investido", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(last?.let { fmtMoney(it.value) } ?: "—", style = MaterialTheme.typography.headlineSmall)
                val sub = when {
                    last == null -> "Toque para informar o valor de hoje."
                    prev != null -> {
                        val d = last.value - prev.value
                        (if (d >= 0) "↑ " else "↓ ") + fmtMoney(kotlin.math.abs(d)) + " desde " + shortDate(prev.day)
                    }
                    else -> "em ${shortDate(last.day)}"
                }
                val stale = last != null && today - last.day > 31
                Text(
                    if (stale) "Atualizado em ${shortDate(last!!.day)} · toque para atualizar" else sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        stale -> colors.warn
                        prev != null && last != null && last.value < prev.value -> colors.worse
                        prev != null -> colors.better
                        else -> colors.textSecondary
                    },
                )
            }
            if (wealth.size >= 2) {
                Sparkline(wealth.takeLast(12).map { it.value }, MaterialTheme.colorScheme.primary, Modifier.width(96.dp).height(40.dp))
            }
        }
    }
}

@Composable
fun WealthDialog(current: Double?, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current?.let { fmt(it, 2) } ?: "") }
    val parsed = Money.parseAmount(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Patrimônio de hoje") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Some o saldo de todos os investimentos. Uma vez por mês basta.", style = MaterialTheme.typography.bodySmall)
                NumberField(text, { text = it }, "Valor total (R$)", text.isNotBlank() && parsed == null)
            }
        },
        confirmButton = { TextButton(onClick = { parsed?.let(onSave) }, enabled = parsed != null) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
