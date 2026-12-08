@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.prod

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.Prod
import com.hiago.desempenho.data.Project
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.data.Task
import com.hiago.desempenho.data.WeekPlan
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.weekdayShort
import com.hiago.desempenho.ui.reading.ReadingSheet
import com.hiago.desempenho.ui.reading.SaveRow
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Escolha de área (ou nenhuma) em chips. */
@Composable
internal fun AreaChips(areas: List<Area>, selected: Long?, onPick: (Long?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = selected == null, onClick = { onPick(null) }, label = { Text("Nenhuma") })
        areas.filter { !it.hidden }.forEach { a ->
            FilterChip(selected = selected == a.id, onClick = { onPick(a.id) }, label = { Text("${a.icon} ${a.name}") })
        }
    }
}

/** Prazo: sem, hoje, amanhã, os próximos dias da semana, +1 semana, +1 mês. */
@Composable
internal fun DueChips(today: Long, due: Long?, onPick: (Long?) -> Unit) {
    val options = listOf<Pair<String, Long?>>("Sem prazo" to null, "Hoje" to today, "Amanhã" to today + 1) +
        (2..6).map { weekdayShort(today + it).replaceFirstChar { c -> c.uppercase() } to (today + it) } +
        listOf("+1 semana" to today + 7, "+2 semanas" to today + 14, "+1 mês" to today + 30)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, d) -> FilterChip(selected = due == d, onClick = { onPick(d) }, label = { Text(label) }) }
        if (due != null && options.none { it.second == due }) {
            FilterChip(selected = true, onClick = {}, label = { Text(shortDate(due)) })
        }
    }
}

@Composable
fun TaskSheet(
    initial: Task,
    today: Long,
    areas: List<Area>,
    projects: List<Project>,
    onSave: (Task) -> Unit,
    onDelete: ((Task) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var due by rememberSaveable { mutableStateOf(initial.dueDay) }
    var area by rememberSaveable { mutableStateOf(initial.areaId) }
    var project by rememberSaveable { mutableStateOf(initial.projectId) }
    var important by rememberSaveable { mutableStateOf(initial.important) }
    var thisWeek by rememberSaveable { mutableStateOf(initial.weekStart == Stoic.weekStart(today)) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    ReadingSheet(if (initial.id == 0L) "Nova tarefa" else "Tarefa", onDismiss) {
        OutlinedTextField(
            title, { title = it.take(200) }, Modifier.fillMaxWidth(), label = { Text("O que fazer") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Text("Prazo", style = MaterialTheme.typography.labelLarge)
        DueChips(today, due) { due = it }
        Row(Modifier.fillMaxWidth().clickable { important = !important }, verticalAlignment = Alignment.CenterVertically) {
            Text("Importante", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(important, { important = it })
        }
        Row(Modifier.fillMaxWidth().clickable { thisWeek = !thisWeek }, verticalAlignment = Alignment.CenterVertically) {
            Text("Planejada para esta semana", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(thisWeek, { thisWeek = it })
        }
        val open = projects.filter { !it.done || it.id == project }
        if (open.isNotEmpty()) {
            Text("Projeto", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = project == null, onClick = { project = null }, label = { Text("Nenhum") })
                open.forEach { p ->
                    FilterChip(
                        selected = project == p.id,
                        onClick = { project = p.id; if (area == null) area = p.areaId },
                        label = { Text(p.name) },
                    )
                }
            }
        }
        if (areas.isNotEmpty()) {
            Text("Área", style = MaterialTheme.typography.labelLarge)
            AreaChips(areas, area) { area = it }
        }
        OutlinedTextField(note, { note = it.take(1000) }, Modifier.fillMaxWidth(), label = { Text("Notas (opcional)") }, minLines = 2, maxLines = 5)
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = title.isNotBlank()) {
            val week = Stoic.weekStart(today)
            onSave(
                initial.copy(
                    title = title, dueDay = due, areaId = area, projectId = project, important = important, note = note,
                    weekStart = if (thisWeek) week else initial.weekStart.takeIf { it != week },
                ),
            )
            onDismiss()
        }
    }
}

@Composable
fun ProjectSheet(initial: Project, today: Long, areas: List<Area>, onSave: (Project) -> Unit, onDelete: ((Project) -> Unit)?, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var due by rememberSaveable { mutableStateOf(initial.dueDay) }
    var area by rememberSaveable { mutableStateOf(initial.areaId) }
    var done by rememberSaveable { mutableStateOf(initial.done) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    ReadingSheet(if (initial.id == 0L) "Novo projeto" else "Projeto", onDismiss) {
        OutlinedTextField(
            name, { name = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Text("Prazo", style = MaterialTheme.typography.labelLarge)
        DueChips(today, due) { due = it }
        if (areas.isNotEmpty()) {
            Text("Área", style = MaterialTheme.typography.labelLarge)
            AreaChips(areas, area) { area = it }
        }
        OutlinedTextField(note, { note = it.take(1000) }, Modifier.fillMaxWidth(), label = { Text("Objetivo / notas") }, minLines = 2, maxLines = 5)
        if (initial.id != 0L) {
            Row(Modifier.fillMaxWidth().clickable { done = !done }, verticalAlignment = Alignment.CenterVertically) {
                Text("Projeto concluído", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(done, { done = it })
            }
        }
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = name.isNotBlank()) {
            onSave(initial.copy(name = name, dueDay = due, areaId = area, done = done, note = note))
            onDismiss()
        }
    }
}

/**
 * Planejamento da semana (no domingo, junto da revisão): até 3 prioridades, uma nota e as
 * tarefas abertas que entram na semana.
 */
@Composable
fun PlanSheet(
    weekStart: Long,
    today: Long,
    initial: WeekPlan?,
    rule: String?,
    tasks: List<Task>,
    onSave: (WeekPlan, Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = initial?.priorities.orEmpty()
    var f1 by rememberSaveable { mutableStateOf(p.getOrElse(0) { "" }) }
    var f2 by rememberSaveable { mutableStateOf(p.getOrElse(1) { "" }) }
    var f3 by rememberSaveable { mutableStateOf(p.getOrElse(2) { "" }) }
    var note by rememberSaveable { mutableStateOf(initial?.note.orEmpty()) }
    val open = tasks.filter { !it.done }.sortedWith(Prod.order)
    var picked by androidx.compose.runtime.remember { mutableStateOf(open.filter { it.weekStart == weekStart }.map { it.id }.toSet()) }
    val colors = DesempenhoTheme.colors
    ReadingSheet("Semana de ${shortDate(weekStart)} a ${shortDate(weekStart + 6)}", onDismiss) {
        if (!rule.isNullOrBlank()) {
            Text("Regra da revisão: $rule", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        }
        Text("Até 3 prioridades", style = MaterialTheme.typography.labelLarge)
        listOf(f1 to { v: String -> f1 = v }, f2 to { v: String -> f2 = v }, f3 to { v: String -> f3 = v }).forEachIndexed { i, (v, set) ->
            OutlinedTextField(
                v, { set(it.take(120)) }, Modifier.fillMaxWidth(), label = { Text("Prioridade ${i + 1}") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        OutlinedTextField(note, { note = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Compromissos, agenda, cuidado com…") }, minLines = 2, maxLines = 4)
        if (open.isNotEmpty()) {
            Text("Tarefas para a semana", style = MaterialTheme.typography.labelLarge)
            open.forEach { t ->
                val on = t.id in picked
                Row(
                    Modifier.fillMaxWidth().clickable { picked = if (on) picked - t.id else picked + t.id }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(on, { picked = if (on) picked - t.id else picked + t.id })
                    Text((if (t.important) "★ " else "") + t.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    t.dueDay?.let { Text(Prod.dueLabel(it, today), style = MaterialTheme.typography.bodySmall, color = if (it < today) colors.worse else colors.textSecondary) }
                }
            }
        }
        SaveRow(onDelete = null, enabled = true, saveText = "Salvar plano") {
            onSave(WeekPlan(weekStart, listOf(f1, f2, f3).joinToString("\n"), note), picked)
            onDismiss()
        }
    }
}
