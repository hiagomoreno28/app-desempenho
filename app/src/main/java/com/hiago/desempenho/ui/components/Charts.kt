package com.hiago.desempenho.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.DayOfWeek
import java.time.LocalDate

/** Estado de um dia no calendário do Detalhe. */
enum class DayMark { None, Partial, Done, Skipped }

/**
 * Calendário de 15 semanas × 7 dias (quadrados de 14 dp no plano; aqui ocupam a largura).
 * Cheio = feito, meio tom = parcial, contorno = pulado, vazio = nada.
 */
@Composable
fun Heatmap(
    today: Long,
    color: Color,
    markOf: (Long) -> DayMark,
    onDayClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    weeks: Int = 15,
) {
    val thisMonday = LocalDate.ofEpochDay(today).with(DayOfWeek.MONDAY).toEpochDay()
    val firstMonday = thisMonday - 7L * (weeks - 1)
    val track = DesempenhoTheme.colors.track
    val secondary = DesempenhoTheme.colors.textSecondary
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0..6) {
                Text(
                    weekdayLetter(thisMonday + i),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        for (w in 0 until weeks) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0..6) {
                    val d = firstMonday + 7L * w + i
                    val future = d > today
                    val mark = if (future) DayMark.None else markOf(d)
                    val shape = RoundedCornerShape(4.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(20.dp)
                            .clip(shape)
                            .background(
                                when {
                                    future -> Color.Transparent
                                    mark == DayMark.Done -> color
                                    mark == DayMark.Partial -> color.copy(alpha = 0.45f)
                                    mark == DayMark.Skipped -> Color.Transparent
                                    else -> track
                                },
                            )
                            .then(
                                if (mark == DayMark.Skipped) Modifier.border(1.5.dp, color, shape)
                                else if (d == today) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, shape)
                                else Modifier,
                            )
                            .clickable(enabled = !future) { onDayClick(d) },
                    )
                }
            }
        }
    }
}

/** Minigráfico de 14 pontos, sem eixos. */
@Composable
fun Sparkline(values: List<Double?>, color: Color, modifier: Modifier = Modifier.size(72.dp, 24.dp)) {
    Canvas(modifier) {
        val pts = values.withIndex().filter { it.value != null }
        if (pts.size < 2) return@Canvas
        val min = pts.minOf { it.value!! }
        val max = pts.maxOf { it.value!! }
        val span = (max - min).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        pts.forEachIndexed { i, p ->
            val x = p.index * stepX
            val y = size.height - ((p.value!! - min) / span * size.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

enum class ChartKind { Bars, Line }

/** Barras (soma por semana) ou linha (média/último valor), sempre com a meta tracejada. */
@Composable
fun MetricChart(
    values: List<Double?>,
    labels: List<String>,
    color: Color,
    kind: ChartKind,
    modifier: Modifier = Modifier,
    goal: Double? = null,
) {
    val track = DesempenhoTheme.colors.track
    val goalColor = DesempenhoTheme.colors.textSecondary
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val present = values.filterNotNull()
            val top = maxOf(present.maxOrNull() ?: 0.0, goal ?: 0.0).takeIf { it > 0 } ?: 1.0
            val n = values.size.coerceAtLeast(1)
            fun y(v: Double) = size.height - (v / top * size.height * 0.92).toFloat()
            drawLine(track, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            if (kind == ChartKind.Bars) {
                val slot = size.width / n
                val bw = slot * 0.6f
                values.forEachIndexed { i, v ->
                    if (v != null && v > 0) {
                        val x = i * slot + (slot - bw) / 2
                        drawRoundRect(
                            color, Offset(x, y(v)), Size(bw, size.height - y(v)),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                        )
                    }
                }
            } else {
                val stepX = if (n > 1) size.width / (n - 1) else 0f
                val path = Path()
                var started = false
                values.forEachIndexed { i, v ->
                    if (v != null) {
                        val p = Offset(i * stepX, y(v))
                        if (!started) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                        started = true
                        drawCircle(color, 3.dp.toPx(), p)
                    }
                }
                drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            if (goal != null) {
                drawLine(
                    goalColor, Offset(0f, y(goal)), Offset(size.width, y(goal)), 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                )
            }
        }
        if (labels.size > 12) {
            // muitos pontos: só os rótulos preenchidos, espalhados
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                labels.filter { it.isNotEmpty() }.forEach {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = DesempenhoTheme.colors.textSecondary)
                }
            }
        } else if (labels.isNotEmpty()) {
            Row(Modifier.fillMaxWidth()) {
                labels.forEach {
                    Text(
                        it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                        color = DesempenhoTheme.colors.textSecondary, textAlign = TextAlign.Center, maxLines = 1,
                    )
                }
            }
        }
    }
}
