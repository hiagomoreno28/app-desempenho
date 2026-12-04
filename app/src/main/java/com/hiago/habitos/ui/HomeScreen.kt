package com.hiago.habitos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.habitos.HabitUi
import com.hiago.habitos.HomeState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeState,
    onToggle: (habitId: Long, day: Long, done: Boolean) -> Unit,
    onOpen: (habitId: Long) -> Unit,
    onAdd: (name: String, icon: String, color: Long) -> Unit,
    onBackup: () -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    val dateText = LocalDate.ofEpochDay(state.today)
        .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr))
        .replaceFirstChar { it.uppercase() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hoje", fontWeight = FontWeight.Bold)
                        Text(dateText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = onBackup) { Icon(Icons.Default.SaveAlt, contentDescription = "Backup") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Novo hábito") },
            )
        },
    ) { pad ->
        if (state.loaded && state.habits.isEmpty()) {
            EmptyState(Modifier.padding(pad))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { ProgressHeader(state.doneCount, state.habits.size) }
                items(state.habits, key = { it.habit.id }) { item ->
                    HabitCard(
                        item = item,
                        today = state.today,
                        onToggle = { day, done -> onToggle(item.habit.id, day, done) },
                        onOpen = { onOpen(item.habit.id) },
                    )
                }
            }
        }
    }

    if (adding) {
        HabitEditorDialog(
            initial = null,
            onDismiss = { adding = false },
            onSave = { name, icon, color ->
                onAdd(name, icon, color)
                adding = false
            },
        )
    }
}

@Composable
private fun ProgressHeader(done: Int, total: Int) {
    val frac = if (total == 0) 0f else done.toFloat() / total
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$done de $total", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text(
                if (total > 0 && done == total) "tudo feito hoje 🎉" else "feitos hoje",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { frac },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun HabitCard(
    item: HabitUi,
    today: Long,
    onToggle: (day: Long, done: Boolean) -> Unit,
    onOpen: () -> Unit,
) {
    val color = habitColor(item.habit.color)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) { Text(item.habit.icon, fontSize = 20.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    StreakLabel(item.currentStreak)
                }
                CheckCircle(done = item.doneToday, color = color) { onToggle(today, !item.doneToday) }
            }
            Spacer(Modifier.height(12.dp))
            WeekStrip(item.doneDays, today, color, onToggle)
        }
    }
}

@Composable
fun StreakLabel(streak: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.LocalFireDepartment,
            contentDescription = null,
            tint = if (streak > 0) Color(0xFFFF9F43) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (streak > 0) "Sequência de ${diasText(streak)}" else "Sem sequência",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Últimos 7 dias; toque num dia para marcar ou desmarcar (útil quando esqueceu de marcar ontem). */
@Composable
private fun WeekStrip(days: Set<Long>, today: Long, color: Color, onToggle: (Long, Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (d in (today - 6)..today) {
            val done = d in days
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    weekdayShort(d),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (d == today) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (d == today) FontWeight.Bold else FontWeight.Normal,
                )
                Spacer(Modifier.height(4.dp))
                CheckCircle(done = done, color = color, size = 26.dp) { onToggle(d, !done) }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🌱", fontSize = 48.sp)
        Spacer(Modifier.height(12.dp))
        Text("Nenhum hábito ainda", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Toque em \"Novo hábito\" para criar o primeiro. Depois é só marcar como feito todo dia.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
