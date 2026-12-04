package com.hiago.desempenho.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Entry
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.DayMark
import com.hiago.desempenho.ui.components.Heatmap
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.today.ValueSheet
import kotlin.math.roundToInt

/** Detalhe do item: números, calendário e histórico. (Gráfico e período chegam na etapa do Detalhe.) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    item: Item,
    byDay: Map<Long, Entry>,
    today: Long,
    vm: MainViewModel,
    onBack: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var valueDay by remember { mutableStateOf<Long?>(null) }
    val color = itemColor(item)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${item.icon}  ${item.name}", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
                },
                actions = {
                    IconButton(onClick = { editing = true }) { Icon(Icons.Rounded.Edit, contentDescription = "Editar") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, contentDescription = "Excluir") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                listOfNotNull(item.type.label, ItemText.frequency(item), ItemText.goal(item)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            if (item.type == ItemType.YesNo) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Sequência atual", diasText(Logic.currentStreak(item, byDay, today)), Modifier.weight(1f))
                    StatTile("Melhor sequência", diasText(Logic.bestStreak(item, byDay, today)), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Últimos 30 dias", "${(Logic.rate(item, byDay, today) * 100).roundToInt()}%", Modifier.weight(1f))
                    StatTile("Total feito", diasText(byDay.values.count { Logic.isDone(item, it) }), Modifier.weight(1f))
                }
            } else {
                val values = byDay.values.filter { !it.skipped }.mapNotNull { it.value }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(
                        if (item.type == ItemType.Counter) "Nesta semana" else "Último",
                        if (item.type == ItemType.Counter) ItemText.value(item, Logic.sumThisWeek(byDay, today)) ?: "—"
                        else ItemText.value(item, Logic.lastValue(byDay, today)?.value) ?: "—",
                        Modifier.weight(1f),
                    )
                    StatTile(
                        "Média por registro",
                        if (values.isEmpty()) "—" else ItemText.value(item, values.average()) ?: "—",
                        Modifier.weight(1f),
                    )
                }
            }
            AppCard {
                Text("Calendário", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (item.type == ItemType.YesNo) "Toque num dia para marcar ou desmarcar." else "Toque num dia para lançar o valor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Heatmap(
                    today = today,
                    color = color,
                    markOf = { d ->
                        val e = byDay[d]
                        when {
                            e == null -> DayMark.None
                            e.skipped -> DayMark.Skipped
                            Logic.isDone(item, e) -> DayMark.Done
                            e.value != null -> DayMark.Partial
                            else -> DayMark.None
                        }
                    },
                    onDayClick = { d ->
                        when (item.type) {
                            ItemType.YesNo -> vm.setDone(item, d, !Logic.isDone(item, byDay[d]))
                            else -> valueDay = d
                        }
                    },
                )
            }
            val history = byDay.values.sortedByDescending { it.day }.take(40)
            if (history.isNotEmpty()) {
                AppCard {
                    Text("Histórico", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    history.forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(shortDate(e.day), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                when {
                                    e.skipped -> "pulado"
                                    item.type == ItemType.YesNo -> if (Logic.isDone(item, e)) "feito" else "—"
                                    else -> ItemText.value(item, e.value) ?: "—"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (!e.note.isNullOrBlank()) {
                            Text(e.note, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                        }
                    }
                }
            }
        }
    }

    valueDay?.let { d ->
        ValueSheet(
            item = item,
            day = d,
            current = byDay[d]?.takeIf { !it.skipped }?.value,
            last = Logic.lastValue(byDay, d - 1)?.value,
            onSave = { v -> vm.setValue(item, d, v); valueDay = null },
            onDismiss = { valueDay = null },
        )
    }
    if (editing) {
        ItemEditorDialog(
            initial = item,
            onDismiss = { editing = false },
            onSave = { vm.saveItem(it); editing = false },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir item?") },
            text = { Text("\"${item.name}\" e todos os registros dele serão apagados. Isso não pode ser desfeito.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.deleteItem(item); onBack() }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
