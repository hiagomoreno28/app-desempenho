package com.hiago.desempenho.ui.stoic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Discipline
import com.hiago.desempenho.data.WeeklyReview
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Placar de disciplina da semana: anel com o número, as partes com o peso e a comparação com a média. */
@Composable
fun DisciplineCard(week: Discipline.Week, history: List<Discipline.Week>) {
    val colors = DesempenhoTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val score = week.score
    val past = history.dropLast(1).mapNotNull { it.score }
    val avg = past.takeIf { it.isNotEmpty() }?.average()
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                val track = colors.track
                Canvas(Modifier.size(112.dp).semantics { contentDescription = "Placar de disciplina ${score ?: 0} de 100" }) {
                    val w = 11.dp.toPx()
                    drawArc(track, -90f, 360f, false, style = Stroke(w))
                    drawArc(primary, -90f, 360f * (score ?: 0) / 100f, false, style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(score?.toString() ?: "—", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Text("de 100", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Placar de disciplina", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(
                    when {
                        score == null -> "Registre hoje para começar"
                        past.isNotEmpty() && score > past.max() -> "Melhor semana das últimas ${past.size + 1}"
                        else -> "Semana de ${shortDate(week.start)}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (score != null && avg != null) {
                    val diff = score - avg
                    Text(
                        (if (diff >= 0) "+" else "−") + "${kotlin.math.abs(diff).toInt()} sobre a média",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (diff >= 0) colors.better else colors.worse,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        week.parts.forEach { p ->
            Row(Modifier.padding(top = 8.dp)) {
                Text(p.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(p.detail, style = MaterialTheme.typography.labelLarge)
                Text(" · peso ${p.weight}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(6.dp).background(colors.track, RoundedCornerShape(3.dp))) {
                Box(Modifier.fillMaxWidth(p.value.toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(primary, RoundedCornerShape(3.dp)))
            }
        }
    }
    if (history.count { it.score != null } >= 2) {
        AppCard {
            Row {
                Text("Últimas ${history.size} semanas", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("placar semanal", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                history.forEachIndexed { i, w ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text(w.score?.toString() ?: "", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Box(
                            Modifier.fillMaxWidth(0.7f).fillMaxHeight(((w.score ?: 0) / 100f).coerceAtLeast(0.02f) * 0.8f)
                                .background(if (i == history.lastIndex) primary else primary.copy(alpha = 0.4f), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                        )
                    }
                }
            }
        }
    }
}

/** Revisão de domingo: vitória da semana, onde a disciplina falhou e uma regra para a próxima. */
@Composable
fun WeeklyCard(review: WeeklyReview?, isSunday: Boolean, onOpen: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.inverseSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val ink = MaterialTheme.colorScheme.inverseOnSurface
            Text(if (isSunday) "Domingo · revisão da semana" else "Revisão da semana", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.inversePrimary)
            if (review == null) {
                Text("O que levar da semana e o que mudar na próxima", style = MaterialTheme.typography.titleMedium, color = ink)
                Text("1. Qual foi a vitória da semana?\n2. Onde a disciplina falhou, e por quê?\n3. Uma regra para a próxima semana.", style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.85f))
            } else {
                if (review.win.isNotBlank()) Text("Vitória: ${review.win}", style = MaterialTheme.typography.bodyMedium, color = ink)
                if (review.fail.isNotBlank()) Text("Falhou: ${review.fail}", style = MaterialTheme.typography.bodyMedium, color = ink)
                if (review.rule.isNotBlank()) Text("Regra: ${review.rule}", style = MaterialTheme.typography.bodyMedium, color = ink)
            }
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (review == null) "Fazer a revisão" else "Editar a revisão")
            }
        }
    }
}

@Composable
fun WeeklyDialog(initial: WeeklyReview, onSave: (WeeklyReview) -> Unit, onDismiss: () -> Unit, focus: List<Pair<String, String>> = emptyList()) {
    var win by remember { mutableStateOf(initial.win) }
    var fail by remember { mutableStateOf(initial.fail) }
    var rule by remember { mutableStateOf(initial.rule) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Revisão da semana") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (focus.isNotEmpty()) {
                    Text("Foco da semana (pomodoro)", style = MaterialTheme.typography.labelLarge)
                    focus.forEach { (label, time) ->
                        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth()) {
                            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(time, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                OutlinedTextField(win, { win = it }, Modifier.fillMaxWidth(), label = { Text("Vitória da semana") }, maxLines = 4)
                OutlinedTextField(fail, { fail = it }, Modifier.fillMaxWidth(), label = { Text("Onde a disciplina falhou, e por quê") }, maxLines = 4)
                OutlinedTextField(rule, { rule = it }, Modifier.fillMaxWidth(), label = { Text("Uma regra para a próxima semana") }, maxLines = 3)
                Text(
                    "“Primeiro diga a si mesmo o que você quer ser; depois faça o que tem de fazer.” Epicteto",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                    textAlign = TextAlign.Start,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(initial.copy(win = win.trim(), fail = fail.trim(), rule = rule.trim())); onDismiss() },
                enabled = listOf(win, fail, rule).any { it.isNotBlank() },
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
