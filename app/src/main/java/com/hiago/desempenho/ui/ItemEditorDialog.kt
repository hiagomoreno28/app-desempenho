@file:OptIn(ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.data.DayPeriod
import com.hiago.desempenho.data.Frequency
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.today.parseNumber

val ItemIcons = listOf(
    "✅", "💧", "📚", "🏃", "🏋️", "🧘", "😴", "🥗", "✍️", "🎯", "💰", "🎸",
    "🧹", "💊", "📵", "🙏", "⚖️", "⚡", "🎓", "📝", "🎬", "❤️", "🚭", "🧠",
)

private fun num(v: Double?) = v?.let { fmt(it, 2).replace(".", "") } ?: ""

/**
 * Criar (initial.id == 0) ou editar um item. Só nome e tipo são obrigatórios;
 * o resto vem com padrões. (O editor de tela cheia chega na próxima etapa.)
 */
@Composable
fun ItemEditorDialog(initial: Item, onDismiss: () -> Unit, onSave: (Item) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var icon by remember { mutableStateOf(initial.icon) }
    var color by remember { mutableIntStateOf(initial.colorIndex) }
    var type by remember { mutableStateOf(initial.type) }
    var unit by remember { mutableStateOf(initial.unit) }
    var step by remember { mutableStateOf(num(initial.step)) }
    var shortcuts by remember { mutableStateOf(initial.shortcuts) }
    var goal by remember { mutableStateOf(num(initial.goal)) }
    var goalWeekly by remember { mutableStateOf(initial.goalWeekly) }
    var perWeek by remember { mutableStateOf(initial.frequency == Frequency.TimesPerWeek) }
    var times by remember { mutableStateOf(if (initial.timesPerWeek > 0) initial.timesPerWeek.toString() else "4") }
    var period by remember { mutableStateOf(initial.dayPeriod) }

    fun build(): Item = initial.copy(
        name = name,
        icon = icon,
        colorIndex = color,
        type = type,
        unit = if (type == ItemType.Counter || type == ItemType.Number) unit.trim() else "",
        step = parseNumber(step)?.takeIf { it > 0 } ?: 1.0,
        shortcuts = if (type == ItemType.Counter) shortcuts.trim() else "",
        goal = if (type == ItemType.YesNo) null else parseNumber(goal),
        goalWeekly = type == ItemType.Counter && goalWeekly,
        frequency = when {
            type == ItemType.YesNo && perWeek -> Frequency.TimesPerWeek
            initial.frequency == Frequency.TimesPerWeek -> Frequency.Daily
            else -> initial.frequency
        },
        timesPerWeek = if (type == ItemType.YesNo && perWeek) (times.toIntOrNull() ?: 4).coerceIn(1, 7) else 0,
        dayPeriod = period,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Novo item" else "Editar item") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nome") },
                    placeholder = { Text("Ex.: Ler 20 páginas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Label("Como registrar")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ItemType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                when (type) {
                    ItemType.YesNo -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Vezes por semana em vez de todo dia", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = perWeek, onCheckedChange = { perWeek = it })
                        }
                        if (perWeek) {
                            OutlinedTextField(
                                times, { times = it.filter(Char::isDigit).take(1) },
                                label = { Text("Vezes por semana") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    ItemType.Counter, ItemType.Number -> {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(unit, { unit = it.take(10) }, Modifier.weight(1f), label = { Text("Unidade") }, singleLine = true)
                            if (type == ItemType.Counter) {
                                OutlinedTextField(
                                    step, { step = it }, Modifier.weight(1f), label = { Text("Passo") }, singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                )
                            }
                        }
                        if (type == ItemType.Counter) {
                            OutlinedTextField(
                                shortcuts, { shortcuts = it }, Modifier.fillMaxWidth(),
                                label = { Text("Atalhos (ex.: 30, 45, 60, 90)") }, singleLine = true,
                            )
                        }
                        OutlinedTextField(
                            goal, { goal = it }, Modifier.fillMaxWidth(), label = { Text("Meta (opcional)") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                        if (type == ItemType.Counter) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Meta por semana", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = goalWeekly, onCheckedChange = { goalWeekly = it })
                            }
                        }
                    }
                    ItemType.Rating -> {}
                }
                Label("Período do dia")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DayPeriod.entries.forEach { p ->
                        FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.label) })
                    }
                }
                Label("Ícone")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in ItemIcons) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (i == icon) DesempenhoTheme.colors.areaContainer(color)
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                                .clickable { icon = i },
                            contentAlignment = Alignment.Center,
                        ) { Text(i, fontSize = 18.sp) }
                    }
                }
                Label("Cor")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until AreaPalette.size) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { color = c },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(DesempenhoTheme.colors.area(c))
                                    .border(3.dp, if (c == color) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.area(c), CircleShape),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(build()) }, enabled = name.isNotBlank()) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun Label(text: String) {
    Spacer(Modifier.height(16.dp))
    Text(text, style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(8.dp))
}
