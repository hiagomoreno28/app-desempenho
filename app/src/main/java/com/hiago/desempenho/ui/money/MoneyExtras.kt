package com.hiago.desempenho.ui.money

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.data.MoneyAlerts
import com.hiago.desempenho.data.Recurring
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.Sparkline
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Patrimônio: total de hoje (caixinhas, investimentos e saldos) e quanto mudou em 12 meses. */
@Composable
internal fun PatrimonyCard(state: AppState) {
    val history = state.wealthHistory
    val last = history.lastOrNull() ?: return
    val first = history.first()
    val colors = DesempenhoTheme.colors
    AppCard(padding = 14) {
        Text("Patrimônio", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(fmtMoney(last.second), style = MaterialTheme.typography.headlineSmall)
                if (history.size > 1) {
                    val d = last.second - first.second
                    Text(
                        (if (d >= 0) "+" else "−") + fmtMoney(kotlin.math.abs(d)) + " em ${history.size - 1} " + if (history.size == 2) "mês" else "meses",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (d >= 0) colors.better else colors.worse,
                    )
                }
            }
            Sparkline(history.map { it.second }, MaterialTheme.colorScheme.primary)
        }
        Text(
            "Caixinhas, investimentos e saldo das contas, no fim de cada mês.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Contas a pagar nos próximos dias (e as atrasadas), com o Pagar que já lança a despesa. */
@Composable
internal fun BillsCard(state: AppState, onPay: (Recurring) -> Unit) {
    val bills = MoneyAlerts.bills(state.recurring, state.money, state.today).filter { it.inDays <= 10 }.take(4)
    if (bills.isEmpty()) return
    val colors = DesempenhoTheme.colors
    AppCard(padding = 14) {
        Text("Contas a pagar", style = MaterialTheme.typography.titleSmall)
        bills.forEach { b ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(b.recurring.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        b.whenText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (b.inDays < 0) colors.worse else if (b.inDays <= 1) colors.warn else colors.textSecondary,
                    )
                }
                Text(fmtMoney(b.recurring.amount), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.size(8.dp))
                FilledTonalButton(onClick = { onPay(b.recurring) }, modifier = Modifier.heightIn(min = 40.dp)) { Text("Pagar") }
            }
        }
        Text(
            "Lembrete 2 dias antes e no dia. Pagar lança a despesa sozinho.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Linha de aviso abaixo do orçamento: categorias que passaram do limite no mês. */
@Composable
internal fun BudgetAlert(state: AppState) {
    val over = MoneyAlerts.overBudget(state.moneyCategories, state.money, state.today)
    if (over.isEmpty()) return
    Text(
        (if (over.size == 1) "${over[0].first.name} passou do limite em " + fmtMoney(over[0].second)
        else over.joinToString(", ") { it.first.name } + " passaram do limite") + ".",
        style = MaterialTheme.typography.bodySmall,
        color = DesempenhoTheme.colors.worse,
    )
}

/** Atalho para importar o extrato do banco. */
@Composable
internal fun ImportRow(onOpen: () -> Unit) {
    AppCard(modifier = Modifier.clickable(onClick = onOpen), padding = 0) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Importar extrato do banco", style = MaterialTheme.typography.bodyLarge)
                Text("OFX ou CSV; a categoria vem do que você já lançou", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}
