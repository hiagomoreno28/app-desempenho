package com.hiago.habitos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.habitos.HabitUi
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

private const val WEEKS = 15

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
    val color = habitColor(item.habit.color)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${item.habit.icon}  ${item.habit.name}", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                },
                actions = {
                    IconButton(onClick = { editing = true }) { Icon(Icons.Default.Edit, contentDescription = "Editar") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Excluir") }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Sequência atual", diasText(item.currentStreak), Modifier.weight(1f))
                StatTile("Melhor sequência", diasText(item.bestStreak), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Últimos 30 dias", "${(item.rate30 * 100).roundToInt()}%", Modifier.weight(1f))
                StatTile("Total feito", diasText(item.doneDays.size), Modifier.weight(1f))
            }
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(14.dp)) {
                    Text("Histórico", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Toque num dia para marcar ou desmarcar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    HistoryGrid(item.doneDays, today, color, onToggle)
                }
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
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Grade estilo calendário: colunas = dias da semana (seg..dom), linhas = semanas, mais recente embaixo. */
@Composable
private fun HistoryGrid(days: Set<Long>, today: Long, color: Color, onToggle: (Long, Boolean) -> Unit) {
    val todayDate = LocalDate.ofEpochDay(today)
    val thisMonday = todayDate.with(DayOfWeek.MONDAY).toEpochDay()
    val firstMonday = thisMonday - 7L * (WEEKS - 1)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0..6) {
                Text(
                    weekdayShort(thisMonday + i).take(1),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        for (w in 0 until WEEKS) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0..6) {
                    val d = firstMonday + 7L * w + i
                    val done = d in days
                    val future = d > today
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    future -> Color.Transparent
                                    done -> color
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                            )
                            .clickable(enabled = !future) { onToggle(d, !done) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val dayOfMonth = LocalDate.ofEpochDay(d).dayOfMonth
                        if (!future && (dayOfMonth == 1 || d == today)) {
                            Text(
                                "$dayOfMonth",
                                fontSize = 10.sp,
                                fontWeight = if (d == today) FontWeight.Bold else FontWeight.Normal,
                                color = if (done) Color.Black.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.width(0.dp))
}
