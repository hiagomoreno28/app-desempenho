package com.hiago.desempenho.ui.stoic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.ObstacleOutcome
import com.hiago.desempenho.data.DayDigest
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.hiago.desempenho.data.Review
import com.hiago.desempenho.data.ReviewKind
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.weekdayShort
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.Instant
import java.time.ZoneId

private fun timeOf(ms: Long): String =
    if (ms <= 0) "" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime().let { "%d:%02d".format(it.hour, it.minute) }

/** Card de Hoje com as duas revisões do dia: manhã (intenção e obstáculo) e noite (perguntas de Sêneca). */
@Composable
fun ReviewsCard(morning: Review?, evening: Review?, hour: Int, onOpen: (ReviewKind) -> Unit) {
    AppCard(padding = 0) {
        ReviewRow(
            Icons.Rounded.WbSunny, DesempenhoTheme.colors.warn, "Revisão da manhã",
            when {
                morning != null && morning.intention.isNotBlank() -> morning.intention
                morning != null -> "Feita às ${timeOf(morning.savedAt)}"
                hour < 12 -> "Intenção do dia e o obstáculo que pode aparecer"
                else -> "Ainda dá tempo: qual a intenção para o resto do dia?"
            },
            done = morning != null,
        ) { onOpen(ReviewKind.Morning) }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        ReviewRow(
            Icons.Rounded.Bedtime, MaterialTheme.colorScheme.primary, "Revisão da noite",
            when {
                evening != null -> listOfNotNull(evening.outcome?.let { "Obstáculo: ${it.label.lowercase()}" }, "feita às ${timeOf(evening.savedAt)}")
                    .joinToString(" · ").replaceFirstChar { it.uppercase() }
                hour >= 18 -> "O que fiz bem, onde errei, o que faltou"
                else -> "À noite: as três perguntas de Sêneca"
            },
            done = evening != null,
        ) { onOpen(ReviewKind.Evening) }
    }
}

@Composable
private fun ReviewRow(icon: ImageVector, tint: androidx.compose.ui.graphics.Color, title: String, sub: String, done: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).background(tint.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (done) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Feita", tint = DesempenhoTheme.colors.better)
        } else {
            Text("Fazer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * Folha da revisão. Manhã: intenção, obstáculo e resposta (premeditatio malorum).
 * Noite: como foi o obstáculo da manhã e as três perguntas de Sêneca.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSheet(
    day: Long,
    kind: ReviewKind,
    initial: Review?,
    morning: Review?,
    onSave: (Review) -> Unit,
    onControl: (() -> Unit)?,
    onDismiss: () -> Unit,
    /** O dia em números: preenche a revisão da noite quando ela ainda está vazia. */
    digest: DayDigest? = null,
    /** Cria uma tarefa para amanhã com o texto escolhido. */
    onTomorrow: ((String) -> Unit)? = null,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val base = initial ?: Review(day, kind).let {
        if (kind == ReviewKind.Evening && digest != null) it.copy(good = digest.goodText, missed = digest.missedText) else it
    }
    var carried by rememberSaveable { mutableStateOf(listOf<String>()) }
    var intention by rememberSaveable { mutableStateOf(base.intention) }
    var obstacle by rememberSaveable { mutableStateOf(base.obstacle) }
    var response by rememberSaveable { mutableStateOf(base.response) }
    var good by rememberSaveable { mutableStateOf(base.good) }
    var bad by rememberSaveable { mutableStateOf(base.bad) }
    var missed by rememberSaveable { mutableStateOf(base.missed) }
    var outcome by rememberSaveable { mutableStateOf(base.outcome) }
    fun result() = base.copy(
        intention = intention.trim(), obstacle = obstacle.trim(), response = response.trim(),
        good = good.trim(), bad = bad.trim(), missed = missed.trim(), outcome = outcome,
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (kind == ReviewKind.Morning) "Revisão da manhã" else "Revisão da noite",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(shortDate(day), style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
            if (kind == ReviewKind.Morning) {
                Text(
                    "Prever o que pode dar errado tira a força do imprevisto (premeditatio malorum).",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
                Field(intention, { intention = it }, "Intenção do dia")
                Field(obstacle, { obstacle = it }, "Obstáculo que pode aparecer")
                Field(response, { response = it }, "Como vou responder")
            } else {
                Text(
                    "“Que mal evitei hoje? Que vício combati? Em que me tornei melhor?” Sêneca, Sobre a ira III, 36",
                    fontFamily = com.hiago.desempenho.ui.theme.SerifFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DesempenhoTheme.colors.textSecondary,
                )
                if (digest != null) DigestBox(digest)
                if (morning != null && morning.obstacle.isNotBlank()) {
                    AppCard {
                        Text("Obstáculo previsto de manhã", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                        Text(morning.obstacle, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.size(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ObstacleOutcome.entries.forEach { o ->
                                FilterChip(
                                    selected = outcome == o,
                                    onClick = { outcome = if (outcome == o) null else o },
                                    label = { Text(o.label) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
                Field(good, { good = it }, "1. O que fiz bem hoje?", lines = 2)
                Field(bad, { bad = it }, "2. Onde errei?", lines = 2)
                Field(missed, { missed = it }, "3. O que deixei de fazer?", lines = 2)
                if (digest != null && onTomorrow != null && digest.carry.isNotEmpty()) {
                    Text("Para amanhã", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Toque para virar tarefa de amanhã.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                    TomorrowChips(digest.carry.take(8), carried) { t ->
                        if (t !in carried) { carried = carried + t; onTomorrow(t) }
                    }
                }
                if (onControl != null) {
                    TextButton(onClick = { onSave(result()); onControl() }) { Text("Algo te incomodou? Separar o que depende de você") }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial != null) {
                    TextButton(onClick = { onSave(Review(day, kind)); onDismiss() }) {
                        Text("Apagar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onSave(result()); onDismiss() },
                    enabled = !result().isEmpty,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (kind == ReviewKind.Morning) "Começar o dia" else "Salvar revisão") }
            }
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, lines: Int = 1) {
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth(),
        label = { Text(label) },
        minLines = lines,
        maxLines = 5,
    )
}

/** Diário › Revisões: faixa dos últimos 7 dias (manhã e noite) e as revisões, da mais nova para a mais antiga. */
@Composable
fun ReviewsList(reviews: List<Review>, today: Long, onOpen: (Review) -> Unit) {
    val colors = DesempenhoTheme.colors
    val week = (6 downTo 0).map { today - it }
    val mornings = week.count { d -> reviews.any { it.day == d && it.kind == ReviewKind.Morning } }
    val evenings = week.count { d -> reviews.any { it.day == d && it.kind == ReviewKind.Evening } }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Últimos 7 dias", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("$mornings manhãs · $evenings noites", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.size(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            week.forEach { d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(weekdayShort(d).take(1), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Dot(reviews.any { it.day == d && it.kind == ReviewKind.Morning }, colors.warn)
                        Dot(reviews.any { it.day == d && it.kind == ReviewKind.Evening }, MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    reviews.take(60).forEach { r ->
        AppCard(modifier = Modifier.clickable { onOpen(r) }) {
            Row {
                Text(shortDate(r.day), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                Text(
                    if (r.kind == ReviewKind.Morning) "Manhã" else "Noite",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (r.kind == ReviewKind.Morning) colors.warn else MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.size(4.dp))
            Text(summary(r), style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun summary(r: Review): String = if (r.kind == ReviewKind.Morning) {
    listOfNotNull(
        r.intention.takeIf { it.isNotBlank() }?.let { "Intenção: $it" },
        r.obstacle.takeIf { it.isNotBlank() }?.let { "Obstáculo: $it" + (r.response.takeIf { x -> x.isNotBlank() }?.let { x -> " → $x" } ?: "") },
    ).joinToString(". ")
} else {
    listOfNotNull(
        r.good.takeIf { it.isNotBlank() }?.let { "Bem: $it" },
        r.bad.takeIf { it.isNotBlank() }?.let { "Errei: $it" },
        r.missed.takeIf { it.isNotBlank() }?.let { "Faltou: $it" },
        r.outcome?.let { "Obstáculo: ${it.label.lowercase()}" },
    ).joinToString(" · ")
}

@Composable
private fun Dot(on: Boolean, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.size(10.dp).background(if (on) color else DesempenhoTheme.colors.track, CircleShape))
}

/** "Seu dia em números" no topo da revisão da noite. */
@Composable
private fun DigestBox(d: DayDigest) {
    val colors = DesempenhoTheme.colors
    AppCard(padding = 12) {
        Text("Seu dia em números", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Spacer(Modifier.size(6.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf(
                "${d.done}/${d.total}" to "itens",
                "${d.tasksDone}" to "tarefas",
                "${d.focusMinutes}" to "min de foco",
                String.format(java.util.Locale.forLanguageTag("pt-BR"), "R$ %.0f", d.spent) to "gastos",
            ).forEach { (v, l) ->
                Column(Modifier.weight(1f)) {
                    Text(v, style = MaterialTheme.typography.titleMedium)
                    Text(l, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TomorrowChips(options: List<String>, chosen: List<String>, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { t ->
            FilterChip(
                selected = t in chosen,
                onClick = { onPick(t) },
                label = { Text(if (t in chosen) "✓ $t" else "+ $t", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}
