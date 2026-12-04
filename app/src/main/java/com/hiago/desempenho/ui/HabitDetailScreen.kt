package com.hiago.desempenho.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.hiago.desempenho.HabitUi
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.DayMark
import com.hiago.desempenho.ui.components.Heatmap
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    item: HabitUi,
    today: Long,
    onBack: () -> Unit,
    onToggle: (day: Long, done: Boolean) -> Unit,
    onSave: (name: String, icon: String, color: Long) -> Unit,
    onDelete: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val color = itemColor(item.habit.color)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${item.habit.icon}  ${item.habit.name}", maxLines = 1) },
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
                "Todo dia",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Sequência atual", diasText(item.currentStreak), Modifier.weight(1f))
                StatTile("Melhor sequência", diasText(item.bestStreak), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Últimos 30 dias", "${(item.rate30 * 100).roundToInt()}%", Modifier.weight(1f))
                StatTile("Total feito", diasText(item.doneDays.size), Modifier.weight(1f))
            }
            AppCard {
                Text("Calendário", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Toque num dia para marcar ou desmarcar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Heatmap(
                    today = today,
                    color = color,
                    markOf = { d -> if (d in item.doneDays) DayMark.Done else DayMark.None },
                    onDayClick = { d -> onToggle(d, d !in item.doneDays) },
                )
            }
        }
    }

    if (editing) {
        HabitEditorDialog(
            initial = item.habit,
            onDismiss = { editing = false },
            onSave = { name, icon, c ->
                onSave(name, icon, c)
                editing = false
            },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir hábito?") },
            text = { Text("\"${item.habit.name}\" e todo o histórico dele serão apagados. Isso não pode ser desfeito.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}
