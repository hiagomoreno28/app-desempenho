package com.hiago.desempenho.ui.money

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Invest
import com.hiago.desempenho.data.MoneyAccount
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.PtBr
import com.hiago.desempenho.ui.components.Sparkline
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.abs

private fun signedMoney(v: Double) = (if (v >= 0) "+" else "−") + fmtMoney(abs(v))

/**
 * Investimentos: patrimônio total (soma das caixinhas) com a linha dos meses e, embaixo,
 * cada caixinha com saldo, quanto foi aportado, rendimento e a meta da reserva.
 */
@Composable
fun InvestCard(
    statuses: List<Invest.Status>,
    history: List<Pair<YearMonth, Double>>,
    monthlyExpenses: Double?,
    onOpen: (MoneyAccount) -> Unit,
    onNew: () -> Unit,
) {
    val colors = DesempenhoTheme.colors
    val withData = statuses.filter { it.hasData }
    val total = if (withData.isNotEmpty()) withData.sumOf { it.balance } else history.lastOrNull()?.second
    val prev = history.dropLast(1).lastOrNull()
    AppCard(padding = 0) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Patrimônio investido", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(total?.let { fmtMoney(it) } ?: "—", style = MaterialTheme.typography.headlineSmall)
                if (total != null && prev != null) {
                    val d = total - prev.second
                    Text(
                        (if (d >= 0) "↑ " else "↓ ") + fmtMoney(abs(d)) + " desde " +
                            prev.first.month.getDisplayName(TextStyle.SHORT, PtBr).replace(".", ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (d < 0) colors.worse else colors.better,
                    )
                } else if (total == null) {
                    Text("Lance um aporte ou informe o saldo de uma caixinha.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
            if (history.size >= 2) {
                Sparkline(history.map { it.second }, MaterialTheme.colorScheme.primary, Modifier.width(96.dp).height(40.dp))
            }
        }
        statuses.forEach { st ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            AccountRow(st, Invest.goal(st, monthlyExpenses)) { onOpen(st.account) }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        TextButton(onClick = onNew, modifier = Modifier.padding(horizontal = 4.dp).heightIn(min = 48.dp)) { Text("+ Caixinha") }
    }
}

@Composable
private fun AccountRow(st: Invest.Status, goal: Invest.Goal?, onClick: () -> Unit) {
    val colors = DesempenhoTheme.colors
    Column(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(st.account.icon)
            Spacer(Modifier.width(12.dp))
            Text(
                st.account.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(if (st.hasData) fmtMoney(st.balance) else "—", style = MaterialTheme.typography.bodyLarge)
        }
        val parts = mutableListOf<String>()
        if (goal != null) {
            parts += "${fmt(goal.months, 1)} de ${st.account.targetMonths} meses de gasto"
        } else if (st.hasData) {
            parts += "aportado ${fmtMoney(st.contributed)}"
            if (st.lastUpdate != null && abs(st.gain) >= 0.005) {
                val pct = if (st.contributed > 0) " (${if (st.gain >= 0) "+" else "−"}${fmt(abs(st.gain) / st.contributed * 100, 1)}%)" else ""
                parts += "rendeu ${signedMoney(st.gain)}$pct"
            }
        } else {
            parts += "toque para informar o saldo"
        }
        if (abs(st.monthNet) >= 0.005) parts += "este mês ${signedMoney(st.monthNet)}"
        Text(
            parts.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 32.dp),
        )
        if (goal != null) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { goal.share.toFloat() },
                modifier = Modifier.padding(start = 32.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = if (goal.share >= 1.0) colors.better else MaterialTheme.colorScheme.primary,
                trackColor = colors.track,
                drawStopIndicator = {},
            )
        }
    }
}

/**
 * Editar/criar caixinha: nome, ícone, meta em meses de gasto e o saldo de hoje (opcional:
 * só para corrigir com o rendimento ou o valor da carteira). Daqui também sai Aporte/Resgate.
 */
@Composable
fun AccountDialog(
    initial: MoneyAccount,
    status: Invest.Status?,
    monthlyExpenses: Double?,
    onSave: (MoneyAccount, Double?) -> Unit,
    onMove: ((MoneyKind) -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var icon by remember { mutableStateOf(initial.icon) }
    var months by remember { mutableStateOf(initial.targetMonths?.toString() ?: "") }
    var balance by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val parsedBalance = if (balance.isBlank()) null else com.hiago.desempenho.data.Money.parseAmount(balance.replace("−", "-"))
    val zeroBalance = balance.trim() == "0" || balance.trim() == "0,00"
    val balanceError = balance.isNotBlank() && parsedBalance == null && !zeroBalance
    val monthsValue = months.toIntOrNull()?.takeIf { it in 1..60 }
    val ok = name.isNotBlank() && !balanceError && (months.isBlank() || monthsValue != null)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Nova caixinha" else initial.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onMove != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onMove(MoneyKind.Investment) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+ Aporte") }
                        TextButton(onClick = { onMove(MoneyKind.Withdrawal) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("− Resgate") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(icon, { icon = it.take(4) }, Modifier.width(72.dp), label = { Text("Ícone") }, singleLine = true)
                    OutlinedTextField(name, { name = it }, Modifier.weight(1f), label = { Text("Nome") }, singleLine = true)
                }
                OutlinedTextField(
                    balance,
                    { balance = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Saldo hoje (R$, opcional)") },
                    singleLine = true,
                    isError = balanceError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        Text(
                            (status?.takeIf { it.hasData }?.let { "Pelo app: ${fmtMoney(it.balance)}" + (it.lastUpdate?.let { d -> ", informado em ${shortDate(d)}" } ?: "") + ". " } ?: "") +
                                "Preencha para corrigir com o rendimento ou o valor da carteira; aportes e resgates somam sozinhos.",
                        )
                    },
                )
                OutlinedTextField(
                    months,
                    { months = it.filter(Char::isDigit).take(2) },
                    Modifier.fillMaxWidth(),
                    label = { Text("Meta em meses de gasto (opcional)") },
                    singleLine = true,
                    isError = months.isNotBlank() && monthsValue == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        Text(
                            monthlyExpenses?.let { m -> "Seu gasto médio: ${fmtMoney(m)} por mês" + (monthsValue?.let { n -> ". Meta: ${fmtMoney(n * m)}." } ?: ".") }
                                ?: "Para reserva de emergência. A meta em reais aparece depois de um mês com gastos.",
                        )
                    },
                )
                if (onDelete != null) {
                    TextButton(onClick = { if (confirmDelete) onDelete() else confirmDelete = true }) {
                        Text(
                            if (confirmDelete) "Toque de novo para apagar (os lançamentos ficam)" else "Apagar caixinha",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        initial.copy(name = name, icon = icon, targetMonths = monthsValue),
                        if (zeroBalance) 0.0 else parsedBalance,
                    )
                },
                enabled = ok,
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
