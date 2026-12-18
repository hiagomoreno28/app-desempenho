package com.hiago.desempenho.ui.components

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.background

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

/** Anel de progresso com traço arredondado. Tamanhos do plano: 28, 56 e 140 dp. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    stroke: Dp = (size.value / 9f).coerceIn(3f, 14f).dp,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = DesempenhoTheme.colors.track,
    content: @Composable () -> Unit = {},
) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(250), label = "anel")
    Box(
        modifier.size(size).semantics { contentDescription = "${(progress * 100).roundToInt()}%" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val w = stroke.toPx()
            val st = Stroke(w, cap = StrokeCap.Round)
            val inset = w / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - w, this.size.height - w)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            if (p > 0f) drawArc(color, -90f, 360f * p, false, topLeft, arcSize, style = st)
        }
        content()
    }
}

/**
 * Faixa da semana (seg a dom): cada dia com a letra e um anel que enche com a parte registrada.
 * Hoje destacado; dias futuros apagados e sem toque.
 */
@Composable
fun WeekStrip(
    today: Long,
    selected: Long,
    progressOf: (Long) -> Float,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    firstDay: DayOfWeek = DayOfWeek.MONDAY,
) {
    val todayDate = LocalDate.ofEpochDay(today)
    var start = todayDate
    while (start.dayOfWeek != firstDay) start = start.minusDays(1)
    val startDay = start.toEpochDay()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0..6) {
            val d = startDay + i
            val future = d > today
            val isSel = d == selected
            val isToday = d == today
            val p = if (future) 0f else progressOf(d).coerceIn(0f, 1f)
            Column(
                Modifier
                    .width(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) DesempenhoTheme.colors.raised else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(enabled = !future) { onSelect(d) }
                    .alpha(if (future) 0.4f else 1f)
                    .semantics { contentDescription = shortDate(d) + (if (isToday) ", hoje" else "") + ", ${(p * 100).toInt()}% feito" }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    weekdayLetter(d),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSel) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.textMuted,
                )
                Spacer(Modifier.height(6.dp))
                // régua: uma barra fina que enche conforme o dia foi cumprido
                Box(
                    Modifier.width(6.dp).height(36.dp).clip(RoundedCornerShape(3.dp)).background(DesempenhoTheme.colors.track),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(p).clip(RoundedCornerShape(3.dp))
                            .background(if (isToday) MaterialTheme.colorScheme.primary else DesempenhoTheme.colors.textMuted),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${LocalDate.ofEpochDay(d).dayOfMonth}",
                    style = com.hiago.desempenho.ui.theme.MetaStyle,
                    color = if (isSel) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.textMuted,
                )
            }
        }
    }
}
