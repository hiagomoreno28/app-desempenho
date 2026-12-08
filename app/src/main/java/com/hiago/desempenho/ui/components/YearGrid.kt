package com.hiago.desempenho.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Heatmap
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Mapa do ano: uma coluna por semana, um quadrado por dia, cor mais forte = mais perto da meta. */
@Composable
fun YearGrid(year: Heatmap.Year, color: Color) {
    val colors = DesempenhoTheme.colors
    val cell = 11.dp
    val gap = 3.dp
    val scroll = rememberScrollState()
    LaunchedEffect(year.levels.size) { scroll.scrollTo(scroll.maxValue) }
    fun tone(level: Int?): Color = when (level) {
        null -> Color.Transparent
        0 -> colors.track
        else -> color.copy(alpha = 0.25f + 0.1875f * level)
    }
    Column {
        Row(Modifier.horizontalScroll(scroll)) {
            Canvas(
                Modifier
                    .width((cell + gap) * year.weeks)
                    .height((cell + gap) * 7)
                    .semantics { contentDescription = "Mapa do ano: ${year.loggedDays} dias com registro" },
            ) {
                val c = cell.toPx()
                val g = gap.toPx()
                year.levels.forEachIndexed { i, lv ->
                    val week = i / 7
                    val dow = i % 7
                    drawRoundRect(
                        tone(lv),
                        topLeft = Offset(week * (c + g), dow * (c + g)),
                        size = Size(c, c),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val first = LocalDate.ofEpochDay(year.start)
        val months = (0..11 step 2).map { first.plusMonths(it.toLong() + 1).month.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("pt-BR")).trimEnd('.') }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(months.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
            Text("menos", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            (0..4).forEach { lv ->
                Canvas(Modifier.size(10.dp)) { drawRoundRect(tone(lv), cornerRadius = CornerRadius(2.dp.toPx())) }
            }
            Text("mais", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }
}
