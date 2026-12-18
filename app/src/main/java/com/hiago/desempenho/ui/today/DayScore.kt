package com.hiago.desempenho.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.NextAction
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.AppEasing
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.theme.MetaStyle

/**
 * O cartão do dia: o placar grande ("6 de 10"), uma régua de segmentos e a próxima ação
 * com um botão só. Junta o antigo resumo do dia e o cartão "Próxima ação".
 */
@Composable
internal fun DayScoreCard(
    done: Int,
    total: Int,
    complete: Boolean,
    streak: Int,
    next: List<NextAction.Action>,
    onAct: (NextAction.Action) -> Unit,
) {
    val colors = DesempenhoTheme.colors
    val accent = MaterialTheme.colorScheme.primary
    AppCard(padding = 20) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (complete) "Dia completo" else "Feito hoje",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (complete) accent else colors.textSecondary,
                )
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                    // o número sobe quando um item é marcado e desce quando é desmarcado
                    AnimatedContent(
                        targetState = done,
                        transitionSpec = {
                            val up = targetState > initialState
                            (slideInVertically(tween(300, easing = AppEasing)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(300)))
                                .togetherWith(slideOutVertically(tween(300, easing = AppEasing)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(200)))
                        },
                        label = "placar",
                    ) { n ->
                        Text("$n", style = MaterialTheme.typography.displayLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "de $total",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            Text(
                if (streak > 0) "sequência de ${diasText(streak)}" else "comece a sequência hoje",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        ScoreSegments(done, total)
        val first = next.firstOrNull()
        if (first != null) {
            HorizontalDivider(Modifier.padding(top = 20.dp, bottom = 16.dp), color = colors.hairline)
            Text(first.detail, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(first.title, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * 1.06f))
                    next.getOrNull(1)?.let {
                        Text("Depois: ${it.title}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = { onAct(first) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) { Text(first.button) }
            }
        }
    }
}

/** Um segmento por item programado (até 20); acima disso, uma barra contínua. */
@Composable
private fun ScoreSegments(done: Int, total: Int) {
    val colors = DesempenhoTheme.colors
    val accent = MaterialTheme.colorScheme.primary
    if (total in 1..20) {
        Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) { i ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                        .background(if (i < done) accent else colors.track),
                )
            }
        }
    } else {
        val p by animateFloatAsState(if (total == 0) 0f else done.toFloat() / total, tween(300, easing = AppEasing), label = "barra")
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(colors.track)) {
            Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(accent))
        }
    }
}

/** "Tudo · 10" e "Só o que falta · 4", num controle segmentado. */
@Composable
internal fun MissingFilter(onlyMissing: Boolean, total: Int, missing: Int, onChange: (Boolean) -> Unit) {
    val colors = DesempenhoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (colors.dark) MaterialTheme.colorScheme.background else colors.raised)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        listOf(false to "Tudo · $total", true to "Só o que falta · $missing").forEach { (value, label) ->
            val on = value == onlyMissing
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (!on) androidx.compose.ui.graphics.Color.Transparent else if (colors.dark) colors.raised else MaterialTheme.colorScheme.surface)
                    .selectable(selected = on, role = Role.Tab) { onChange(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = if (on) MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize) else MaterialTheme.typography.bodyMedium,
                    color = if (on) MaterialTheme.colorScheme.onSurface else colors.textSecondary,
                )
            }
        }
    }
}

/** Período do dia já completo, recolhido numa linha ("Manhã completa · 3 de 3"). */
@Composable
internal fun CompletedGroupRow(label: String, count: Int, onClick: () -> Unit) {
    val colors = DesempenhoTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
    ) {
        Row(
            Modifier
                .clickable(onClickLabel = "Mostrar feitos", onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$label completa", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary, modifier = Modifier.weight(1f))
            Text("$count de $count", style = MetaStyle, color = colors.textMuted)
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

/** Dica mostrada uma vez: arrastar para a direita marca, para a esquerda pula. */
@Composable
internal fun SwipeHintCard(onDismiss: () -> Unit) {
    val colors = DesempenhoTheme.colors
    AppCard(padding = 16) {
        Row {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(colors.raised),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.SwipeRight, contentDescription = null, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Arraste para marcar", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Para a direita marca como feito. Para a esquerda pula o dia sem quebrar a sequência.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onDismiss, shape = RoundedCornerShape(10.dp), modifier = Modifier.heightIn(min = 40.dp)) { Text("Entendi") }
            }
        }
    }
}
