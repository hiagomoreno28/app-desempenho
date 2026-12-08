@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.areas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.AreaGoal
import com.hiago.desempenho.data.Goals
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.today.parseNumber
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private val br = Locale.forLanguageTag("pt-BR")
private fun num(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else String.format(br, "%.1f", v)

/** "Metas com prazo" da área: progresso, ritmo necessário e onde chega no ritmo atual. */
@Composable
fun AreaGoalsCard(area: Area, state: AppState, vm: MainViewModel) {
    var editing by remember { mutableStateOf<AreaGoal?>(null) }
    val goals = state.areaGoals.filter { it.areaId == area.id }
    val colors = DesempenhoTheme.colors
    val color = colors.area(area.colorIndex)
    val today = state.today
    goals.forEachIndexed { i, g ->
        val item = state.items.firstOrNull { it.id == g.itemId }
        val p = Goals.progress(g, Goals.done(g, item, state.byDay(g.itemId ?: -1), today), today)
        val unit = if (g.unit.isBlank()) "" else " ${g.unit}"
        AppCard(Modifier.clip(RoundedCornerShape(16.dp)).clickable { editing = g }, padding = 14) {
            if (i == 0) {
                Text("META COM PRAZO", style = MaterialTheme.typography.labelSmall, color = color)
                Spacer(Modifier.size(4.dp))
            }
            Text(g.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "${num(p.done)}$unit de ${num(g.target)}$unit · ${(p.fraction * 100).roundToInt()}% · até ${shortDate(g.endDay)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { p.fraction.toFloat() },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = colors.track,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(8.dp))
            val (line1, line2) = when {
                p.reached -> "Meta batida" to "Parabéns pelo trabalho. Dá para criar a próxima."
                p.expired -> "Prazo encerrado" to "Chegou a ${(p.fraction * 100).roundToInt()}% da meta."
                else -> "Ritmo necessário: ${num(p.neededPerDay ?: 0.0)}$unit por dia" to
                    "No ritmo atual (${num(p.pacePerDay)}$unit/dia) você chega a ${num(p.projected)}$unit. " +
                    if (p.daysLeft == 1) "Falta 1 dia." else "Faltam ${p.daysLeft} dias."
            }
            Text(line1, style = MaterialTheme.typography.bodyMedium, color = if (p.onTrack) colors.better else colors.warn)
            Text(line2, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            if (item == null && !p.expired) {
                TextButton(onClick = { vm.saveAreaGoal(g.copy(manual = g.manual + 1)) }) { Text("+1 no progresso") }
            }
        }
    }
    TextButton(onClick = {
        val (a, b) = Goals.monthRange(today)
        editing = AreaGoal(areaId = area.id, title = "", target = 0.0, startDay = a, endDay = b)
    }) { Text(if (goals.isEmpty()) "+ Meta com prazo" else "+ Outra meta") }

    editing?.let { g ->
        AreaGoalSheet(
            initial = g,
            state = state,
            onSave = { vm.saveAreaGoal(it); editing = null },
            onDelete = if (g.id == 0L) null else { { vm.deleteAreaGoal(g); editing = null } },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun AreaGoalSheet(
    initial: AreaGoal,
    state: AppState,
    onSave: (AreaGoal) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = LocalDate.ofEpochDay(state.today)
    val items = state.items.filter { it.areaId == initial.areaId && it.type != ItemType.Rating }
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var target by rememberSaveable { mutableStateOf(if (initial.target > 0) num(initial.target) else "") }
    var itemId by rememberSaveable { mutableStateOf(initial.itemId) }
    var unit by rememberSaveable { mutableStateOf(initial.unit) }
    var start by rememberSaveable { mutableStateOf(initial.startDay) }
    var end by rememberSaveable { mutableStateOf(initial.endDay) }
    val deadlines = listOf(
        "Este mês" to (today.withDayOfMonth(1).toEpochDay() to today.withDayOfMonth(1).plusMonths(1).minusDays(1).toEpochDay()),
        "Próximo mês" to (today.withDayOfMonth(1).plusMonths(1).toEpochDay() to today.withDayOfMonth(1).plusMonths(2).minusDays(1).toEpochDay()),
        "Até o fim do trimestre" to (state.today to today.withMonth(((today.monthValue - 1) / 3) * 3 + 3).withDayOfMonth(1).plusMonths(1).minusDays(1).toEpochDay()),
        "Até o fim do ano" to (state.today to today.withDayOfYear(1).plusYears(1).minusDays(1).toEpochDay()),
    )
    val value = parseNumber(target)
    val ok = title.isNotBlank() && value != null && value > 0

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initial.id == 0L) "Nova meta com prazo" else "Editar meta", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(title, { title = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Meta") }, placeholder = { Text("Ex.: Estudar 20 h em dezembro") }, singleLine = true)
            Text("Conta a partir de", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = itemId == null, onClick = { itemId = null }, label = { Text("Lançar à mão") }, modifier = Modifier.heightIn(min = 48.dp))
                items.forEach { i ->
                    FilterChip(
                        selected = itemId == i.id,
                        onClick = { itemId = i.id; unit = if (i.type == ItemType.YesNo) "dias" else i.unit },
                        label = { Text("${i.icon} ${i.name}") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    target, { target = it }, Modifier.weight(1f), label = { Text("Quanto") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(unit, { unit = it.take(10) }, Modifier.weight(1f), label = { Text("Unidade") }, singleLine = true)
            }
            Text("Prazo", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                deadlines.forEach { (label, range) ->
                    FilterChip(
                        selected = start == range.first && end == range.second,
                        onClick = { start = range.first; end = range.second },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Text(
                "De ${shortDate(start)} até ${shortDate(end)}",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        onSave(initial.copy(title = title, target = value ?: 0.0, itemId = itemId, unit = unit, startDay = start, endDay = end))
                    },
                    enabled = ok,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Salvar") }
            }
        }
    }
}
