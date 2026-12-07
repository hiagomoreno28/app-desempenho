@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.money

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.data.Cycle
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.Plan
import com.hiago.desempenho.data.Subscription
import com.hiago.desempenho.data.Wish
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.Sparkline
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.reading.ReadingSheet
import com.hiago.desempenho.ui.reading.SaveRow
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.LocalDate
import java.time.format.TextStyle

/** "1.234,56" para pôr num campo de valor (vazio se zero). */
private fun amountText(v: Double): String = if (v <= 0) "" else fmtMoney(v).removePrefix("R$ ")

@Composable
private fun AmountField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value, { onChange(it.take(14)) }, modifier, label = { Text(label) }, singleLine = true, prefix = { Text("R$ ") },
        isError = value.isNotBlank() && Money.parseAmount(value) == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

private fun monthYear(day: Long): String {
    val d = LocalDate.ofEpochDay(day)
    return d.month.getDisplayName(TextStyle.SHORT, com.hiago.desempenho.ui.components.PtBr).replace(".", "") + "/" + (d.year % 100).toString().padStart(2, '0')
}

// ---------- assinaturas ----------

/** Assinaturas: custo por mês e por ano, próximas renovações (com aviso). */
@Composable
fun SubscriptionsCard(state: AppState, onEdit: (Subscription) -> Unit) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val active = state.subscriptions.filter { it.active }
    if (state.subscriptions.isEmpty()) {
        AppCard {
            Text(
                "Cadastre streaming, apps e serviços com a data de renovação. O app avisa alguns dias antes, para dar tempo de cancelar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        return
    }
    AppCard(padding = 0) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Por mês", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(fmtMoney(Plan.monthlyTotal(active)), style = MaterialTheme.typography.titleLarge)
            }
            Column(Modifier.weight(1f)) {
                Text("Por ano", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(fmtMoney(Plan.monthlyTotal(active) * 12), style = MaterialTheme.typography.titleLarge)
            }
        }
        state.subscriptions.forEach { s ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            val soon = s.active && s.nextDay - today in 0..s.remindDays.toLong()
            Row(
                Modifier.fillMaxWidth().clickable { onEdit(s) }.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = MaterialTheme.typography.bodyLarge, color = if (s.active) MaterialTheme.colorScheme.onSurface else colors.textSecondary)
                    Text(
                        if (!s.active) "Cancelada" else "${s.cycle.label} · renova ${shortDate(s.nextDay)} (${Plan.inDays(s.nextDay, today)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (soon) colors.warn else colors.textSecondary,
                    )
                }
                Text(fmtMoney(s.amount), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
fun SubscriptionSheet(initial: Subscription, state: AppState, onSave: (Subscription) -> Unit, onDelete: ((Subscription) -> Unit)?, onDismiss: () -> Unit) {
    val today = state.today
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var amount by rememberSaveable { mutableStateOf(amountText(initial.amount)) }
    var cycle by rememberSaveable { mutableStateOf(initial.cycle) }
    var next by rememberSaveable { mutableStateOf(initial.nextDay) }
    var category by rememberSaveable { mutableStateOf(initial.categoryId) }
    var remind by rememberSaveable { mutableIntStateOf(initial.remindDays) }
    var active by rememberSaveable { mutableStateOf(initial.active) }
    var autoLog by rememberSaveable { mutableStateOf(initial.autoLog) }
    val value = Money.parseAmount(amount)
    ReadingSheet(if (initial.id == 0L) "Nova assinatura" else "Assinatura", onDismiss) {
        OutlinedTextField(
            name, { name = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Nome (ex.: Netflix)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        AmountField(amount, { amount = it }, "Valor por cobrança")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Cycle.entries.forEach { c -> FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.label) }) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Próxima renovação", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            com.hiago.desempenho.ui.components.Stepper(
                valueText = shortDate(next),
                onMinus = { next = (next - 1).coerceAtLeast(today) },
                onPlus = { next += 1 },
                onValueClick = {},
                label = "renovação",
                stepText = "1 dia",
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 15, 30).forEach { d -> FilterChip(selected = next == today + d, onClick = { next = today + d }, label = { Text("em $d dias") }) }
        }
        Text("Avisar antes", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 1, 3, 7).forEach { d -> FilterChip(selected = remind == d, onClick = { remind = d }, label = { Text(if (d == 0) "No dia" else "$d dias") }) }
        }
        val cats = state.moneyCategories.filter { !it.archived }
        if (cats.isNotEmpty()) {
            Text("Categoria", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cats.forEach { c -> FilterChip(selected = category == c.id, onClick = { category = if (category == c.id) null else c.id }, label = { Text("${c.icon} ${c.name}") }) }
            }
        }
        Row(Modifier.fillMaxWidth().clickable { autoLog = !autoLog }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Lançar o gasto ao renovar", style = MaterialTheme.typography.bodyLarge)
                Text("Entra no Dinheiro para você conferir. Deixe desligado se já for uma conta fixa.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
            Switch(autoLog, { autoLog = it })
        }
        if (initial.id != 0L) {
            Row(Modifier.fillMaxWidth().clickable { active = !active }, verticalAlignment = Alignment.CenterVertically) {
                Text("Ativa", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(active, { active = it })
            }
        }
        if (value != null && cycle != Cycle.Monthly) {
            Text("Equivale a ${fmtMoney(value / cycle.months)} por mês.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
        }
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = name.isNotBlank() && value != null && value > 0) {
            onSave(initial.copy(name = name, amount = value ?: 0.0, cycle = cycle, nextDay = next, categoryId = category, remindDays = remind, active = active, autoLog = autoLog))
            onDismiss()
        }
    }
}

// ---------- desejos ----------

/** Lista de desejos com a contagem até poder comprar. */
@Composable
fun WishesCard(state: AppState, onEdit: (Wish) -> Unit, onBought: (Wish) -> Unit) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val open = state.wishes.filter { it.boughtDay == null }
    if (open.isEmpty()) {
        AppCard {
            Text(
                "Anote o que quer comprar, quanto já tem e quanto separa por mês. O app conta quanto falta e segura 30 dias contra a compra por impulso.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            val bought = state.wishes.count { it.boughtDay != null }
            if (bought > 0) Text("$bought comprados com planejamento ✓", style = MaterialTheme.typography.bodySmall, color = colors.better)
        }
        return
    }
    AppCard(padding = 0) {
        open.forEachIndexed { i, w ->
            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            val balance = w.accountId?.let { id -> state.investStatus.firstOrNull { it.account.id == id }?.balance }
            val st = Plan.wishStatus(w, balance, today)
            Column(Modifier.fillMaxWidth().clickable { onEdit(w) }.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(w.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmtMoney(w.price), style = MaterialTheme.typography.titleSmall)
                }
                LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            st.ready -> "Pode comprar ✓"
                            st.missing <= 0 -> "Dinheiro pronto · espera de mais ${st.waitLeft} dias"
                            st.readyDay != null -> "Faltam ${fmtMoney(st.missing)} · pronto em ${monthYear(st.readyDay)}" +
                                if (st.monthsToMoney != null && st.monthsToMoney > 0) " (${st.monthsToMoney} ${if (st.monthsToMoney == 1) "mês" else "meses"})" else ""
                            else -> "Faltam ${fmtMoney(st.missing)} · defina quanto separa por mês"
                        },
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (st.ready) colors.better else colors.textSecondary,
                    )
                    if (st.ready) TextButton(onClick = { onBought(w) }) { Text("Comprei") }
                }
            }
        }
    }
}

@Composable
fun WishSheet(initial: Wish, state: AppState, onSave: (Wish) -> Unit, onBought: ((Wish) -> Unit)?, onDelete: ((Wish) -> Unit)?, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var price by rememberSaveable { mutableStateOf(amountText(initial.price)) }
    var saved by rememberSaveable { mutableStateOf(amountText(initial.saved)) }
    var monthly by rememberSaveable { mutableStateOf(amountText(initial.monthly)) }
    var account by rememberSaveable { mutableStateOf(initial.accountId) }
    var wait by rememberSaveable { mutableIntStateOf(initial.waitDays) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    val priceV = Money.parseAmount(price)
    ReadingSheet(if (initial.id == 0L) "Novo desejo" else "Desejo", onDismiss) {
        OutlinedTextField(
            name, { name = it.take(80) }, Modifier.fillMaxWidth(), label = { Text("O que quero comprar") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        AmountField(price, { price = it }, "Preço")
        if (state.accounts.isNotEmpty()) {
            Text("Dinheiro guardado", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = account == null, onClick = { account = null }, label = { Text("Valor à mão") })
                state.accounts.forEach { a -> FilterChip(selected = account == a.id, onClick = { account = a.id }, label = { Text("${a.icon} ${a.name}") }) }
            }
        }
        if (account == null) AmountField(saved, { saved = it }, "Já tenho guardado")
        else Text(
            "Conta o saldo da caixinha: ${fmtMoney(state.investStatus.firstOrNull { it.account.id == account }?.balance ?: 0.0)}.",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        AmountField(monthly, { monthly = it }, "Separo por mês")
        Text("Esperar antes de comprar", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 7, 30, 60, 90).forEach { d -> FilterChip(selected = wait == d, onClick = { wait = d }, label = { Text(if (d == 0) "Sem espera" else "$d dias") }) }
        }
        OutlinedTextField(note, { note = it.take(300) }, Modifier.fillMaxWidth(), label = { Text("Link, modelo, por que quero…") }, maxLines = 3)
        if (priceV != null && priceV > 0) {
            val preview = Plan.wishStatus(
                initial.copy(price = priceV, saved = Money.parseAmount(saved) ?: 0.0, monthly = Money.parseAmount(monthly) ?: 0.0, accountId = account, waitDays = wait),
                account?.let { id -> state.investStatus.firstOrNull { it.account.id == id }?.balance },
                state.today,
            )
            Text(
                preview.readyDay?.let { "Previsão: pode comprar em ${shortDate(it)}." } ?: "Sem previsão: informe quanto separa por mês.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (onBought != null) TextButton(onClick = { onBought(initial); onDismiss() }) { Text("Marcar como comprado") }
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = name.isNotBlank() && priceV != null && priceV > 0) {
            onSave(
                initial.copy(
                    name = name, price = priceV ?: 0.0, saved = Money.parseAmount(saved) ?: 0.0, monthly = Money.parseAmount(monthly) ?: 0.0,
                    accountId = account, waitDays = wait, note = note,
                ),
            )
            onDismiss()
        }
    }
}

// ---------- juros compostos ----------

/** Simulador de juros compostos, partindo do saldo de uma caixinha (ou do total investido). */
@Composable
fun SimulatorSheet(state: AppState, monthlyAvg: Double?, onDismiss: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val withData = state.investStatus.filter { it.hasData }
    var account by rememberSaveable { mutableStateOf<Long?>(null) } // null = todas
    fun balanceOf(id: Long?) = if (id == null) withData.sumOf { it.balance } else withData.firstOrNull { it.account.id == id }?.balance ?: 0.0
    var initial by rememberSaveable { mutableStateOf(amountText(balanceOf(null))) }
    var monthly by rememberSaveable { mutableStateOf(amountText(monthlyAvg ?: 0.0)) }
    var rate by rememberSaveable { mutableStateOf("10") }
    var years by rememberSaveable { mutableIntStateOf(10) }
    var target by rememberSaveable { mutableStateOf("") }
    val i0 = Money.parseAmount(initial) ?: 0.0
    val m = Money.parseAmount(monthly) ?: 0.0
    val r = rate.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
    ReadingSheet("Simulador de juros compostos", onDismiss) {
        if (withData.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = account == null, onClick = { account = null; initial = amountText(balanceOf(null)) }, label = { Text("Todas") })
                withData.forEach { st ->
                    FilterChip(
                        selected = account == st.account.id,
                        onClick = { account = st.account.id; initial = amountText(balanceOf(st.account.id)) },
                        label = { Text("${st.account.icon} ${st.account.name}") },
                    )
                }
            }
        }
        AmountField(initial, { initial = it }, "Valor inicial")
        AmountField(monthly, { monthly = it }, "Aporte por mês")
        OutlinedTextField(
            rate, { rate = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(5) }, Modifier.fillMaxWidth(),
            label = { Text("Rendimento ao ano") }, suffix = { Text("% a.a.") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            supportingText = { Text("Use a taxa líquida (depois de IR e inflação, se quiser valores de hoje).") },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 3, 5, 10, 20, 30).forEach { y -> FilterChip(selected = years == y, onClick = { years = y }, label = { Text("$y ${if (y == 1) "ano" else "anos"}") }) }
        }
        val sim = Plan.simulate(i0, m, r, years)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Em $years ${if (years == 1) "ano" else "anos"}", fmtMoney(sim.final), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Você põe", fmtMoney(sim.contributed), Modifier.weight(1f))
            StatTile("Juros", fmtMoney(sim.interest), Modifier.weight(1f), valueColor = colors.better)
        }
        if (sim.yearly.size >= 2) {
            Sparkline(listOf<Double?>(i0) + sim.yearly, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth().height(56.dp))
        }
        Text(
            "Rendimento do mês no fim: ${fmtMoney(sim.final * Plan.monthlyRate(r))} (${fmtMoney(sim.final * Plan.monthlyRate(r) * 12)} por ano sem novos aportes).",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        AmountField(target, { target = it }, "Quero chegar a (opcional)")
        Money.parseAmount(target)?.takeIf { it > 0 }?.let { t ->
            val months = Plan.monthsTo(t, i0, m, r)
            Text(
                when {
                    months == null -> "Com esses valores não chega em 100 anos."
                    months == 0 -> "Já chegou ✓"
                    else -> "Chega em ${months / 12} anos e ${months % 12} meses (${monthYear(LocalDate.ofEpochDay(state.today).plusMonths(months.toLong()).toEpochDay())})."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(1.dp))
    }
}
