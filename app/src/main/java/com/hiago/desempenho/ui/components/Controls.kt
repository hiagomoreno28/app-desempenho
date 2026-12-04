package com.hiago.desempenho.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.theme.ValueStyle

enum class CheckState { Empty, Done, Skipped }

/**
 * Círculo de Sim/não (40 dp desenhado, 48 dp de toque).
 * Vazio = contorno; Feito = cheio na cor da área com check; Pulado = traço.
 */
@Composable
fun CheckCircle(
    state: CheckState,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    touch: Dp = 48.dp,
    enabled: Boolean = true,
    label: String = "",
) {
    val done = state == CheckState.Done
    val fill by animateColorAsState(
        if (done) color else Color.Transparent,
        animationSpec = tween(if (done) 150 else 120),
        label = "fill",
    )
    val draw by animateFloatAsState(if (done) 1f else 0f, tween(200, delayMillis = if (done) 100 else 0), label = "check")
    val outline = MaterialTheme.colorScheme.outline
    val secondary = DesempenhoTheme.colors.textSecondary
    val onColor = Color.White
    Box(
        modifier
            .size(touch)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Checkbox, onClick = onClick)
            .semantics {
                contentDescription = label
                stateDescription = when (state) {
                    CheckState.Done -> "feito"
                    CheckState.Skipped -> "pulado"
                    CheckState.Empty -> "não feito"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2
            val stroke = 2.dp.toPx()
            drawCircle(fill, r)
            if (!done) drawCircle(outline, r - stroke / 2, style = Stroke(stroke))
            when {
                state == CheckState.Skipped -> drawLine(
                    secondary,
                    Offset(center.x - r * 0.4f, center.y),
                    Offset(center.x + r * 0.4f, center.y),
                    strokeWidth = stroke * 1.2f,
                    cap = StrokeCap.Round,
                )
                draw > 0f -> {
                    // check desenhado aos poucos
                    val a = Offset(center.x - r * 0.42f, center.y + r * 0.02f)
                    val b = Offset(center.x - r * 0.1f, center.y + r * 0.32f)
                    val c = Offset(center.x + r * 0.45f, center.y - r * 0.3f)
                    val l1 = (b - a).getDistance()
                    val l2 = (c - b).getDistance()
                    val len = (l1 + l2) * draw
                    val path = Path().apply {
                        moveTo(a.x, a.y)
                        if (len <= l1) {
                            val t = len / l1
                            lineTo(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                        } else {
                            lineTo(b.x, b.y)
                            val t = (len - l1) / l2
                            lineTo(b.x + (c.x - b.x) * t, b.y + (c.y - b.y) * t)
                        }
                    }
                    drawPath(path, onColor, style = Stroke(stroke * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

/** Contador: − valor +. Toque no valor abre atalhos (o chamador decide). */
@Composable
fun Stepper(
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onValueClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    label: String = "",
    stepText: String = "",
) {
    val haptics = rememberHaptics()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(
            onClick = { haptics.tick(); onMinus() },
            description = "Diminuir $stepText em $label",
        ) { Icon(Icons.Rounded.Remove, null, tint = DesempenhoTheme.colors.textSecondary) }
        AnimatedContent(
            targetState = valueText,
            transitionSpec = { slideInVertically { it } togetherWith slideOutVertically { -it } },
            label = "valor",
        ) { v ->
            Box(
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Escolher valor", onClick = onValueClick)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(v, style = ValueStyle, color = color) }
        }
        RoundIconButton(
            onClick = { haptics.tick(); onPlus() },
            description = "Aumentar $stepText em $label",
        ) { Icon(Icons.Rounded.Add, null, tint = DesempenhoTheme.colors.textSecondary) }
    }
}

@Composable
private fun RoundIconButton(onClick: () -> Unit, description: String, icon: @Composable () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(32.dp).border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) { icon() }
    }
}

/** Nota 1 a 5: 5 pontos de 24 dp em áreas de toque de 48 dp (aqui 40 de largura para caber na linha). */
@Composable
fun RatingDots(
    value: Int?,
    color: Color,
    onChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
) {
    val haptics = rememberHaptics()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
        for (n in 1..5) {
            val filled = value != null && n <= value
            val bg by animateColorAsState(if (filled) color else Color.Transparent, label = "dot")
            Box(
                Modifier
                    .size(width = 36.dp, height = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton) {
                        haptics.tick()
                        onChange(if (value == n) null else n)
                    }
                    .semantics {
                        contentDescription = "$label, nota $n"
                        stateDescription = if (value == n) "selecionada" else ""
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .border(2.dp, if (filled) color else MaterialTheme.colorScheme.outline, CircleShape),
                )
            }
        }
    }
}

/** Número: chip com o valor e a unidade, ou "—". */
@Composable
fun ValueChip(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    label: String = "",
) {
    val has = text != null
    Box(
        modifier
            .height(48.dp)
            .widthIn(min = 64.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (has) "$label: $text. Alterar" else "$label: sem valor. Lançar" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(if (has) color.copy(alpha = 0.14f) else Color.Transparent)
                .border(1.5.dp, if (has) Color.Transparent else MaterialTheme.colorScheme.outline, CircleShape)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text ?: "—", style = ValueStyle, color = if (has) color else DesempenhoTheme.colors.textSecondary)
        }
    }
}
