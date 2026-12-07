@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.data.BodyGoals
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.components.Stepper
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay

/** Hora atual (epoch ms), atualizada a cada segundo enquanto [ticking]. */
@Composable
internal fun rememberNow(ticking: Boolean): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(ticking) {
        while (true) {
            now = System.currentTimeMillis()
            if (!ticking) break
            delay(1000L - now % 1000L)
        }
    }
    return now
}

/** Barrinhas verticais (0–1 = fração da meta; cheia = meta batida) com rótulo embaixo. */
@Composable
internal fun MiniBars(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier) {
    val colors = DesempenhoTheme.colors
    Row(modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                val f = v.coerceIn(0f, 1f)
                Box(
                    Modifier.fillMaxWidth().height((40f * f).coerceAtLeast(3f).dp).clip(RoundedCornerShape(4.dp))
                        .background(if (v <= 0f) colors.track else if (v >= 1f) color else color.copy(alpha = 0.45f)),
                )
                Spacer(Modifier.height(4.dp))
                Text(labels.getOrElse(i) { "" }, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
    }
}

/** Linha "rótulo ........ − 23:30 +"; tocar no horário abre o campo de digitar. */
@Composable
internal fun TimeStepper(label: String, minute: Int, onChange: (Int) -> Unit, step: Int = 15) {
    var typing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Stepper(
            valueText = Body.clock(minute),
            onMinus = { onChange(((minute - step) % 1440 + 1440) % 1440) },
            onPlus = { onChange((minute + step) % 1440) },
            onValueClick = { typing = true },
            label = label,
            stepText = "$step min",
        )
    }
    if (typing) TimeDialog(minute, onDismiss = { typing = false }) { onChange(it); typing = false }
}

/** Digitar um horário (24 h). */
@Composable
internal fun TimeDialog(minute: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val st = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(st.hour * 60 + st.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        text = { TimeInput(st) },
    )
}

/** Cartão compacto em Hoje: água do dia (com +copo), sono da noite e jejum em andamento. */
@Composable
fun BodyTodayCard(state: AppState, goals: BodyGoals, onAddCup: () -> Unit, onOpen: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val water = state.waterOn(state.today)
    val fast = state.runningFast
    val now = rememberNow(fast != null)
    val sleep = state.sleepOn(state.today)
    AppCard(Modifier.clickable(onClick = onOpen), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = if (goals.waterMl > 0) water.toFloat() / goals.waterMl else 0f,
                size = 44.dp,
            ) { Text("💧", fontSize = 16.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        goals.waterMl in 1..water -> "Água de hoje feita ✓"
                        goals.waterMl > 0 -> "Água: ${Body.water(water)} de ${Body.water(goals.waterMl)}"
                        else -> "Água: ${Body.water(water)} hoje"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    listOfNotNull(
                        sleep?.let { "😴 ${Body.duration(it.minutes)}" },
                        fast?.let { "⏳ ${Body.timer(it.elapsedMs(now))}" + if (it.reached(now)) " ✓" else "" },
                    ).joinToString(" · ").ifEmpty { "Sono, jejum e fotos em Corpo" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onAddCup) {
                Icon(Icons.Rounded.Add, contentDescription = "Mais um copo (${goals.cupMl} ml)", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
