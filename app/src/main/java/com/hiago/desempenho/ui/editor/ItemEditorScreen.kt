@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.editor

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.data.Aggregation
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.BetterWhen
import com.hiago.desempenho.data.DayPeriod
import com.hiago.desempenho.data.Frequency
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.components.CheckCircle
import com.hiago.desempenho.ui.components.CheckState
import com.hiago.desempenho.ui.components.ItemRow
import com.hiago.desempenho.ui.components.RatingDots
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.Stepper
import com.hiago.desempenho.ui.components.ValueChip
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.today.parseNumber

val ItemIcons = listOf(
    "✅", "💧", "📚", "🏃", "🏋️", "🧘", "😴", "🥗", "✍️", "🎯", "💰", "🎸",
    "🧹", "💊", "📵", "🙏", "⚖️", "⚡", "🎓", "📝", "🎬", "❤️", "🚭", "🧠",
    "☕", "🍎", "🚶", "🛏️", "📖", "💼", "🗣️", "🎮", "📱", "🧾", "🌙", "☀️",
)

private fun num(v: Double?) = v?.let { fmt(it, 2).replace(".", "") } ?: ""

/** Rascunho do editor: o item com os campos de texto ainda não convertidos. */
private data class Draft(
    val item: Item,
    val step: String,
    val goal: String,
    val times: String,
) {
    fun build(): Item {
        val t = item.type
        return item.copy(
            unit = if (t == ItemType.Counter || t == ItemType.Number) item.unit.trim() else "",
            step = if (t == ItemType.Counter) parseNumber(step)?.takeIf { it > 0 } ?: 1.0 else 1.0,
            shortcuts = if (t == ItemType.Counter) item.shortcuts.trim() else "",
            goal = if (t == ItemType.YesNo) null else parseNumber(goal),
            goalWeekly = t == ItemType.Counter && item.goalWeekly,
            frequency = item.frequency,
            timesPerWeek = if (item.frequency == Frequency.TimesPerWeek) (times.toIntOrNull() ?: 3).coerceIn(1, 7) else 0,
            weekdays = if (item.frequency == Frequency.Weekdays && item.weekdays == 0) 0b1111111 else item.weekdays,
            milestones = if (t == ItemType.YesNo || t == ItemType.Rating || parseNumber(goal) == null || (t == ItemType.Counter && item.goalWeekly)) "" else item.milestones,
            aggregation = when (t) {
                ItemType.Counter -> if (item.aggregation == Aggregation.Last) Aggregation.Sum else item.aggregation
                ItemType.Rating -> Aggregation.Average
                else -> item.aggregation
            },
        )
    }
}

/**
 * Editor de item em tela cheia, com prévia ao vivo da linha de Hoje.
 * Só nome e tipo são obrigatórios; o resto já vem preenchido.
 */
@Composable
fun ItemEditorScreen(
    initial: Item,
    areas: List<Area>,
    onSave: (Item) -> Unit,
    onArchive: ((Item) -> Unit)?,
    onClose: () -> Unit,
) {
    val start = remember { Draft(initial, num(initial.step), num(initial.goal), initial.timesPerWeek.takeIf { it > 0 }?.toString() ?: "3") }
    var d by remember { mutableStateOf(start) }
    var colorTouched by remember { mutableStateOf(initial.id != 0L) }
    var advanced by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (initial.id == 0L) focus.requestFocus() }

    fun set(f: (Item) -> Item) { d = d.copy(item = f(d.item)) }
    val item = d.item
    val changed = d != start
    val close: () -> Unit = { if (changed) confirmDiscard = true else onClose() }
    val canSave = item.name.isNotBlank()
    BackHandler(onBack = close)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial.id == 0L) "Novo item" else "Editar item") },
                navigationIcon = { IconButton(onClick = close) { Icon(Icons.Rounded.Close, contentDescription = "Fechar") } },
                actions = {
                    TextButton(onClick = { onSave(d.build()) }, enabled = canSave) { Text("Salvar") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Preview(d.build().copy(name = item.name.ifBlank { "Nome do item" }))

            OutlinedTextField(
                value = item.name,
                onValueChange = { v -> set { it.copy(name = v.take(60)) } },
                label = { Text("Nome") },
                placeholder = { Text("Ex.: Ler 20 páginas") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )

            SectionHeader("Ícone e cor")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ItemIcons.forEach { i ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (i == item.icon) DesempenhoTheme.colors.raised else Color.Transparent,
                            )
                            .clickable(role = Role.RadioButton) { set { it.copy(icon = i) } }
                            .semantics { selected = i == item.icon },
                        contentAlignment = Alignment.Center,
                    ) {
                        val line = com.hiago.desempenho.ui.components.LineIcons.of(i)
                        if (line != null) {
                            androidx.compose.material3.Icon(
                                line,
                                contentDescription = null,
                                tint = if (i == item.icon) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        } else Text(i, fontSize = 22.sp)
                    }
                }
            }
            ColorPicker(item.colorIndex) { c -> colorTouched = true; set { it.copy(colorIndex = c) } }

            if (areas.isNotEmpty()) {
                SectionHeader("Área")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = item.areaId == null, onClick = { set { it.copy(areaId = null) } }, label = { Text("Nenhuma") })
                    areas.forEach { a ->
                        FilterChip(
                            selected = item.areaId == a.id,
                            onClick = {
                                set { it.copy(areaId = a.id, colorIndex = if (colorTouched) it.colorIndex else a.colorIndex) }
                            },
                            label = { Text(a.name) },
                        )
                    }
                }
            }

            SectionHeader("Como registrar")
            TypeCards(item.type, DesempenhoTheme.colors.area(item.colorIndex)) { t -> set { it.copy(type = t) } }
            when (item.type) {
                ItemType.Counter, ItemType.Number -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            item.unit, { v -> set { it.copy(unit = v.take(10)) } }, Modifier.weight(1f),
                            label = { Text("Unidade") }, placeholder = { Text(if (item.type == ItemType.Counter) "min" else "kg") },
                            singleLine = true,
                        )
                        if (item.type == ItemType.Counter) {
                            OutlinedTextField(
                                d.step, { d = d.copy(step = it) }, Modifier.weight(1f), label = { Text("Passo do + e −") },
                                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            )
                        }
                    }
                    if (item.type == ItemType.Counter) {
                        OutlinedTextField(
                            item.shortcuts, { v -> set { it.copy(shortcuts = v) } }, Modifier.fillMaxWidth(),
                            label = { Text("Atalhos") }, placeholder = { Text("30, 45, 60, 90") }, singleLine = true,
                        )
                    }
                }
                else -> {}
            }

            SectionHeader("Frequência")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Frequency.Daily to "Todo dia",
                    Frequency.Weekdays to "Dias da semana",
                    Frequency.TimesPerWeek to "Vezes por semana",
                ).forEach { (f, label) ->
                    FilterChip(selected = item.frequency == f, onClick = { set { it.copy(frequency = f) } }, label = { Text(label) })
                }
            }
            when (item.frequency) {
                Frequency.Weekdays -> WeekdayPicker(item.weekdays) { w -> set { it.copy(weekdays = w) } }
                Frequency.TimesPerWeek -> OutlinedTextField(
                    d.times, { d = d.copy(times = it.filter(Char::isDigit).take(1)) }, Modifier.fillMaxWidth(),
                    label = { Text("Quantas vezes por semana") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Frequency.Daily -> {}
            }

            if (item.type != ItemType.YesNo) {
                SectionHeader("Meta")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        d.goal, { d = d.copy(goal = it) }, Modifier.weight(1f), label = { Text("Meta (opcional)") },
                        suffix = { if (item.unit.isNotBlank()) Text(item.unit) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    if (item.type == ItemType.Counter) {
                        FilterChip(selected = !item.goalWeekly, onClick = { set { it.copy(goalWeekly = false) } }, label = { Text("por dia") })
                        FilterChip(selected = item.goalWeekly, onClick = { set { it.copy(goalWeekly = true) } }, label = { Text("por semana") })
                    }
                }
                ItemText.goal(d.build())?.let {
                    Text("Lida como: $it", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                }
            }

            SectionHeader("Período do dia")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayPeriod.entries.forEach { p ->
                    FilterChip(selected = item.dayPeriod == p, onClick = { set { it.copy(dayPeriod = p) } }, label = { Text(p.label) })
                }
            }

            SlotsSection(item) { n -> set { n } }
            if (item.type == ItemType.Counter || item.type == ItemType.Number) {
                MilestonesSection(item, parseNumber(d.goal)) { n -> set { n } }
            }

            SectionHeader("Avançado") {
                IconButton(onClick = { advanced = !advanced }) {
                    Icon(if (advanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, if (advanced) "Recolher" else "Mostrar")
                }
            }
            if (advanced) {
                if (item.type == ItemType.Counter || item.type == ItemType.Number) {
                    Text("Valor do período", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Aggregation.entries.forEach { a ->
                            FilterChip(selected = item.aggregation == a, onClick = { set { it.copy(aggregation = a) } }, label = { Text(a.label) })
                        }
                    }
                }
                Text("Melhor quando o valor é", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BetterWhen.entries.forEach { b ->
                        FilterChip(selected = item.betterWhen == b, onClick = { set { it.copy(betterWhen = b) } }, label = { Text(b.label) })
                    }
                }
                SwitchRow("Pode ser apontado como gargalo", item.bottleneck) { v -> set { it.copy(bottleneck = v) } }
                SwitchRow("Essencial (aparece no fim de semana leve)", item.essential) { v -> set { it.copy(essential = v) } }
            }

            if (onArchive != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onArchive(initial) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (initial.archived) "Desarquivar" else "Arquivar (some de Hoje, registros ficam)")
                }
            }
            Button(onClick = { onSave(d.build()) }, enabled = canSave, modifier = Modifier.fillMaxWidth()) { Text("Salvar") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Descartar alterações?") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; onClose() }) { Text("Descartar") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Continuar editando") } },
        )
    }
}

/** Prévia ao vivo: a linha como vai aparecer em Hoje. */
@Composable
private fun Preview(item: Item) {
    val color = DesempenhoTheme.colors.area(item.colorIndex)
    Column(Modifier.padding(vertical = 8.dp)) {
        Text("Prévia", style = MaterialTheme.typography.labelSmall, color = DesempenhoTheme.colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        ItemRow(
            emoji = item.icon,
            color = color,
            name = item.name,
            support = listOfNotNull(ItemText.frequency(item), ItemText.goal(item)).joinToString(" · "),
            onOpen = {},
        ) { TypeControl(item.type, color, item.unit) }
    }
}

@Composable
private fun TypeControl(type: ItemType, color: Color, unit: String = "") {
    when (type) {
        ItemType.YesNo -> CheckCircle(CheckState.Done, color, onClick = {}, enabled = false)
        ItemType.Counter -> Stepper("45", {}, {}, {}, color = color)
        ItemType.Rating -> RatingDots(4, color, onChange = {})
        ItemType.Number -> ValueChip(if (unit.isBlank()) "78,4" else "78,4 $unit", onClick = {}, color = color)
    }
}

/** 4 cartões grandes com o desenho do controle de cada tipo. */
@Composable
private fun TypeCards(current: ItemType, color: Color, onSelect: (ItemType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ItemType.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { t ->
                    val sel = t == current
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(
                                2.dp,
                                if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(16.dp),
                            )
                            .clickable(role = Role.RadioButton) { onSelect(t) }
                            .semantics { selected = sel; contentDescription = t.label }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) { TypeControl(t, color) }
                        Spacer(Modifier.height(4.dp))
                        Text(t.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ColorPicker(current: Int, onSelect: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (c in 0 until AreaPalette.size) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton) { onSelect(c) }
                    .semantics { selected = c == current; contentDescription = AreaPalette.names[c] },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DesempenhoTheme.colors.area(c))
                        .border(3.dp, if (c == current) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun WeekdayPicker(mask: Int, onChange: (Int) -> Unit) {
    val names = listOf("S", "T", "Q", "Q", "S", "S", "D")
    val full = listOf("segunda", "terça", "quarta", "quinta", "sexta", "sábado", "domingo")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        names.forEachIndexed { i, n ->
            val on = mask and (1 shl i) != 0
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(role = Role.Checkbox) { onChange(mask xor (1 shl i)) }
                    .semantics { selected = on; contentDescription = full[i] },
                contentAlignment = Alignment.Center,
            ) {
                Text(n, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
