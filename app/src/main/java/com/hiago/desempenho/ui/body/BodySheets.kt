@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.data.BodyGoals
import com.hiago.desempenho.data.Fast
import com.hiago.desempenho.data.SleepLog
import com.hiago.desempenho.ui.components.RatingDots
import com.hiago.desempenho.ui.components.Stepper
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.reading.ReadingSheet
import com.hiago.desempenho.ui.reading.SaveRow
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun dayLabel(today: Long, day: Long) = when (day) { today -> "Hoje"; today - 1 -> "Ontem"; else -> shortDate(day) }

@Composable
private fun DayChips(today: Long, daysAgo: Int, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0..6) FilterChip(selected = daysAgo == i, onClick = { onPick(i) }, label = { Text(dayLabel(today, today - i)) })
    }
}

/** Ajustar a água de um dia. */
@Composable
fun WaterSheet(today: Long, water: Map<Long, Int>, cup: Int, onSave: (Long, Int) -> Unit, onDismiss: () -> Unit) {
    var daysAgo by rememberSaveable { mutableIntStateOf(0) }
    var ml by rememberSaveable { mutableIntStateOf(water[today] ?: 0) }
    ReadingSheet("Água", onDismiss) {
        DayChips(today, daysAgo) { daysAgo = it; ml = water[today - it] ?: 0 }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Total do dia", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Stepper(
                valueText = Body.water(ml),
                onMinus = { ml = (ml - cup).coerceAtLeast(0) },
                onPlus = { ml += cup },
                onValueClick = {},
                label = "água",
                stepText = "$cup ml",
            )
        }
        SaveRow(onDelete = null, enabled = true) { onSave(today - daysAgo, ml); onDismiss() }
    }
}

/** Registrar ou editar uma noite. */
@Composable
fun SleepSheet(initial: SleepLog, today: Long, isNew: Boolean, onSave: (SleepLog) -> Unit, onDelete: ((SleepLog) -> Unit)?, onDismiss: () -> Unit) {
    var daysAgo by rememberSaveable { mutableIntStateOf((today - initial.day).toInt().coerceIn(0, 6)) }
    var bed by rememberSaveable { mutableIntStateOf(initial.bedMinute) }
    var wake by rememberSaveable { mutableIntStateOf(initial.wakeMinute) }
    var quality by rememberSaveable { mutableStateOf(initial.quality) }
    ReadingSheet(if (isNew) "Como foi a noite?" else "Noite de sono", onDismiss) {
        Text("Acordei em", style = MaterialTheme.typography.labelLarge)
        DayChips(today, daysAgo) { daysAgo = it }
        TimeStepper("Fui dormir", bed, { bed = it })
        TimeStepper("Acordei", wake, { wake = it })
        Text(
            "Dormiu ${Body.duration(Body.sleepMinutes(bed, wake))}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Como acordei", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            RatingDots(value = quality, color = MaterialTheme.colorScheme.primary, onChange = { quality = it }, label = "como acordei")
        }
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = Body.sleepMinutes(bed, wake) > 0) {
            onSave(SleepLog(today - daysAgo, bed, wake, quality))
            onDismiss()
        }
    }
}

private val zone: ZoneId get() = ZoneId.systemDefault()

/** "hoje 20:15", "ontem 22:00" ou "05/12 08:00". */
internal fun whenText(ms: Long, today: Long): String {
    val t = Instant.ofEpochMilli(ms).atZone(zone)
    val day = t.toLocalDate().toEpochDay()
    val d = when (day) { today -> "hoje"; today - 1 -> "ontem"; today + 1 -> "amanhã"; else -> shortDate(day) }
    return "$d " + Body.clock(t.hour * 60 + t.minute)
}

/** Começar com outro horário, ou corrigir um jejum (início, fim e meta). */
@Composable
fun FastSheet(initial: Fast, today: Long, isNew: Boolean, onSave: (Fast) -> Unit, onDelete: ((Fast) -> Unit)?, onDismiss: () -> Unit) {
    var start by rememberSaveable { mutableLongStateOf(initial.startAt) }
    var end by rememberSaveable { mutableStateOf(initial.endAt) }
    var goal by rememberSaveable { mutableIntStateOf(initial.goalHours) }
    val step = 15 * 60_000L
    val now = System.currentTimeMillis()
    ReadingSheet(if (isNew) "Começar jejum" else "Jejum", onDismiss) {
        Text("Meta", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(12, 13, 14, 16, 18, 20, 24, 36).forEach { h ->
                FilterChip(selected = goal == h, onClick = { goal = h }, label = { Text("${h}h") })
            }
        }
        MsStepper("Comecei", start, today, onChange = { start = it.coerceAtMost(end ?: now) }, step = step)
        val e = end
        if (e != null) MsStepper("Terminei", e, today, onChange = { end = it.coerceIn(start, now) }, step = step)
        Text(
            "Duração: ${Body.timer((end ?: now) - start).substringBeforeLast(':')}h",
            style = MaterialTheme.typography.bodyMedium,
            color = DesempenhoTheme.colors.textSecondary,
        )
        SaveRow(
            onDelete = onDelete?.let { d -> { d(initial); onDismiss() } },
            enabled = start <= now,
            saveText = if (isNew) "Começar" else "Salvar",
        ) {
            onSave(initial.copy(startAt = start, endAt = end, goalHours = goal))
            onDismiss()
        }
    }
}

@Composable
private fun MsStepper(label: String, ms: Long, today: Long, onChange: (Long) -> Unit, step: Long) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Stepper(
            valueText = whenText(ms, today),
            onMinus = { onChange(ms - step) },
            onPlus = { onChange(ms + step) },
            onValueClick = {},
            label = label,
            stepText = "15 min",
        )
    }
}

/** Metas do Corpo. */
@Composable
fun BodyGoalsSheet(initial: BodyGoals, onSave: (BodyGoals) -> Unit, onDismiss: () -> Unit) {
    var water by rememberSaveable { mutableIntStateOf(initial.waterMl) }
    var cup by rememberSaveable { mutableIntStateOf(initial.cupMl) }
    var sleep by rememberSaveable { mutableIntStateOf(initial.sleepMinutes) }
    var fast by rememberSaveable { mutableIntStateOf(initial.fastHours) }
    ReadingSheet("Metas do Corpo", onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Água por dia", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Stepper(Body.water(water), { water = (water - 250).coerceAtLeast(0) }, { water += 250 }, {}, label = "meta de água", stepText = "250 ml")
        }
        Text("Tamanho do copo", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(150, 200, 250, 300, 350, 500).forEach { c ->
                FilterChip(selected = cup == c, onClick = { cup = c }, label = { Text("$c ml") })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Sono por noite", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Stepper(Body.duration(sleep), { sleep = (sleep - 15).coerceAtLeast(0) }, { sleep = (sleep + 15).coerceAtMost(720) }, {}, label = "meta de sono", stepText = "15 min")
        }
        Text("Jejum padrão", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(12, 14, 16, 18, 20, 24).forEach { h ->
                FilterChip(selected = fast == h, onClick = { fast = h }, label = { Text("${h}h") })
            }
        }
        SaveRow(onDelete = null, enabled = true) { onSave(BodyGoals(water, cup, sleep, fast)); onDismiss() }
    }
}

/** Epoch ms de [day] às [minuteOfDay] no fuso do celular. */
internal fun msOf(day: Long, minuteOfDay: Int): Long =
    LocalDate.ofEpochDay(day).atStartOfDay(zone).plusMinutes(minuteOfDay.toLong()).toInstant().toEpochMilli()
