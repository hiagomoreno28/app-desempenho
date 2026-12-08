package com.hiago.desempenho.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.Slots
import com.hiago.desempenho.ui.body.TimeStepper
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** "Horários": blocos do dia em que o item acontece, com lembrete opcional no começo de cada bloco. */
@Composable
internal fun SlotsSection(item: Item, onChange: (Item) -> Unit) {
    val slots = Slots.parse(item.slots)
    fun save(list: List<Slots.Slot>) = onChange(item.copy(slots = Slots.format(list), slotReminder = item.slotReminder && list.isNotEmpty()))
    SectionHeader("Horários")
    Text(
        "Opcional. Em Hoje, o item vira a próxima ação quando o bloco começa.",
        style = MaterialTheme.typography.bodySmall,
        color = DesempenhoTheme.colors.textSecondary,
    )
    slots.forEachIndexed { i, s ->
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bloco ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { save(slots.filterIndexed { j, _ -> j != i }) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tirar o bloco ${i + 1}")
                }
            }
            TimeStepper("Começa", s.start, { v ->
                val len = s.end - s.start
                save(slots.mapIndexed { j, x -> if (j == i) Slots.Slot(v, (v + len).coerceAtMost(24 * 60)) else x })
            })
            TimeStepper("Termina", s.end % (24 * 60), { v ->
                val end = if (v <= s.start) (s.start + 15).coerceAtMost(24 * 60) else v
                save(slots.mapIndexed { j, x -> if (j == i) Slots.Slot(x.start, end) else x })
            })
        }
    }
    TextButton(onClick = {
        val start = slots.lastOrNull()?.end?.coerceAtMost(23 * 60) ?: (8 * 60)
        save(slots + Slots.Slot(start, (start + 60).coerceAtMost(24 * 60)))
    }) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Text(" Adicionar horário")
    }
    if (slots.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Lembrar no começo de cada bloco", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = item.slotReminder, onCheckedChange = { onChange(item.copy(slotReminder = it)) })
        }
    }
}

/** "Metas parciais": quanto da meta do dia deve estar feito até cada horário. */
@Composable
internal fun MilestonesSection(item: Item, goal: Double?, onChange: (Item) -> Unit) {
    if (goal == null || goal <= 0 || item.goalWeekly) return
    val list = Slots.parseMilestones(item.milestones)
    fun save(l: List<Slots.Milestone>) = onChange(item.copy(milestones = Slots.formatMilestones(l)))
    val unit = if (item.unit.isBlank()) "" else " ${item.unit}"
    SectionHeader("Metas parciais")
    Text(
        "Opcional. Se o valor ficar abaixo do esperado no horário, o item sobe para a próxima ação.",
        style = MaterialTheme.typography.bodySmall,
        color = DesempenhoTheme.colors.textSecondary,
    )
    list.forEachIndexed { i, m ->
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${fmt(goal * m.fraction)}$unit até ${Slots.hhmm(m.minute)}",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                IconButton(onClick = { save(list.filterIndexed { j, _ -> j != i }) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tirar esta meta parcial")
                }
            }
            TimeStepper("Até", m.minute, { v -> save(list.mapIndexed { j, x -> if (j == i) x.copy(minute = v) else x }) }, step = 30)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.25, 0.5, 0.75, 1.0).forEach { f ->
                    FilterChip(
                        selected = m.fraction == f,
                        onClick = { save(list.mapIndexed { j, x -> if (j == i) x.copy(fraction = f) else x }) },
                        label = { Text("${(f * 100).toInt()}%") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
    if (list.size < 4) {
        TextButton(onClick = {
            val last = list.lastOrNull()
            val minute = ((last?.minute ?: (11 * 60)) + 3 * 60).coerceAtMost(23 * 60)
            val f = when (last?.fraction) { null -> 0.5; 0.25 -> 0.5; 0.5 -> 0.75; else -> 1.0 }
            save(list + Slots.Milestone(minute, f))
        }) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Text(" Adicionar meta parcial")
        }
    }
}
