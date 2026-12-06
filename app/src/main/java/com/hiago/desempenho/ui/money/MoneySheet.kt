package com.hiago.desempenho.ui.money

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.MoneyAccount
import com.hiago.desempenho.data.MoneyCategory
import com.hiago.desempenho.data.MoneyEntry
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.rememberHaptics
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlin.math.roundToLong

val PaymentMethods = listOf("Pix", "Débito", "Crédito", "Dinheiro")

/**
 * Folha Novo gasto (e edição de um lançamento). Meta: 3 toques mais os dígitos.
 * O valor é digitado em centavos no teclado próprio; a categoria mais usada já vem marcada.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoneySheet(
    initial: MoneyEntry?,
    categories: List<MoneyCategory>,
    suggestedCategory: Long?,
    last: MoneyEntry?,
    today: Long,
    accounts: List<MoneyAccount> = emptyList(),
    onSave: (entry: MoneyEntry, installments: Int) -> Unit,
    onDelete: ((MoneyEntry) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberHaptics()
    val editing = initial != null && initial.id != 0L
    var kind by rememberSaveable { mutableStateOf(initial?.kind ?: MoneyKind.Expense) }
    var digits by rememberSaveable { mutableStateOf(initial?.takeIf { it.amount > 0 }?.let { (it.amount * 100).roundToLong().toString() } ?: "") }
    var category by rememberSaveable {
        mutableStateOf(initial?.categoryId ?: suggestedCategory ?: categories.firstOrNull()?.id)
    }
    var account by rememberSaveable { mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id) }
    var day by rememberSaveable { mutableLongStateOf(initial?.day ?: today) }
    var description by rememberSaveable { mutableStateOf(initial?.description ?: "") }
    var payment by rememberSaveable { mutableStateOf(initial?.payment ?: "") }
    var installments by rememberSaveable { mutableIntStateOf(1) }
    var more by rememberSaveable { mutableStateOf(editing && (initial?.description?.isNotEmpty() == true || initial?.payment?.isNotEmpty() == true)) }
    val amount = Money.fromCents(digits)
    val active = categories.filter { !it.archived }
    /** Aporte e resgate vão para a categoria de investimentos do orçamento. */
    val investCategory = active.firstOrNull { it.name.contains("invest", ignoreCase = true) }?.id

    fun save() {
        if (amount <= 0) return
        haptics.confirm()
        val base = (initial ?: MoneyEntry(day = day, amount = amount)).copy(
            day = day,
            kind = kind,
            amount = amount,
            categoryId = when {
                kind == MoneyKind.Income -> null
                kind.movesAccount -> investCategory ?: category
                else -> category
            },
            accountId = if (kind.movesAccount) account else null,
            description = description.trim(),
            payment = payment,
            confirmed = true,
        )
        onSave(base, if (editing || kind != MoneyKind.Expense) 1 else installments)
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (editing) "Editar lançamento" else "Novo lançamento",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (!editing && last != null) {
                    TextButton(onClick = {
                        kind = last.kind
                        digits = (last.amount * 100).roundToLong().toString()
                        category = last.categoryId
                        if (last.accountId != null) account = last.accountId
                        description = last.description
                        payment = last.payment
                    }) { Text("Repetir último") }
                }
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                MoneyKind.entries.forEachIndexed { i, k ->
                    SegmentedButton(
                        selected = kind == k,
                        onClick = { kind = k },
                        shape = SegmentedButtonDefaults.itemShape(i, MoneyKind.entries.size),
                        icon = {},
                    ) { Text(k.label) }
                }
            }
            Text(
                fmtMoney(amount),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = if (amount > 0) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.textSecondary,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (kind.movesAccount) {
                if (accounts.isEmpty()) {
                    Text(
                        "Crie uma caixinha no card Investimentos para separar reserva e ações.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                } else {
                    Text(
                        if (kind == MoneyKind.Investment) "Para qual caixinha?" else "De qual caixinha?",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        accounts.forEach { a ->
                            FilterChip(
                                selected = account == a.id,
                                onClick = { account = a.id },
                                label = { Text("${a.icon} ${a.name}") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            } else if (kind != MoneyKind.Income) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    active.forEach { c ->
                        FilterChip(
                            selected = category == c.id,
                            onClick = { category = c.id },
                            label = { Text("${c.icon} ${c.name}") },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            Keypad(
                onDigit = { d -> if (digits.length < 9) digits = (digits + d).trimStart('0') },
                onBack = { digits = digits.dropLast(1) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(today to "Hoje", today - 1 to "Ontem", today - 2 to "Anteontem").forEach { (d, label) ->
                    FilterChip(selected = day == d, onClick = { day = d }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
                }
                if (day < today - 2) Text(shortDate(day), style = MaterialTheme.typography.bodySmall)
            }
            if (!more) {
                TextButton(onClick = { more = true }) { Text("Descrição, pagamento e parcelas") }
            } else {
                OutlinedTextField(
                    description,
                    { description = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Descrição (opcional)") },
                    singleLine = true,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethods.forEach { p ->
                        FilterChip(
                            selected = payment == p,
                            onClick = { payment = if (payment == p) "" else p },
                            label = { Text(p) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (!editing && kind == MoneyKind.Expense) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Parcelas", modifier = Modifier.weight(1f))
                        IconButton(onClick = { if (installments > 1) installments-- }) { Text("−", style = MaterialTheme.typography.titleLarge) }
                        Text(
                            if (installments == 1) "à vista" else "${installments}x de ${fmtMoney(amount / installments)}",
                            modifier = Modifier.semantics { contentDescription = "$installments parcelas" },
                        )
                        IconButton(onClick = { if (installments < 24) installments++ }) { Text("+", style = MaterialTheme.typography.titleLarge) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (editing && onDelete != null) {
                    TextButton(onClick = { onDelete(initial!!); onDismiss() }) {
                        Text(if (initial!!.isInstallment) "Apagar parcelas" else "Apagar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = ::save, enabled = amount > 0, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (initial?.confirmed == false) "Confirmar" else "Salvar")
                }
            }
        }
    }
}

@Composable
private fun Keypad(onDigit: (String) -> Unit, onBack: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("00", "0", "⌫"))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    FilledTonalButton(
                        onClick = { if (k == "⌫") onBack() else onDigit(k) },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        if (k == "⌫") {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Apagar dígito")
                        } else {
                            Text(k, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}
