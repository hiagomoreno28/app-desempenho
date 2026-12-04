package com.hiago.habitos.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

val PtBr: Locale = Locale.forLanguageTag("pt-BR")

fun habitColor(argb: Long) = Color(argb.toInt())

/** Botão redondo de marcar como feito. */
@Composable
fun CheckCircle(
    done: Boolean,
    color: Color,
    size: Dp = 44.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (done) color else Color.Transparent, label = "check")
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, if (done) color else MaterialTheme.colorScheme.outline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (done) {
            Icon(
                Icons.Default.Check,
                contentDescription = "Feito",
                tint = Color.Black.copy(alpha = 0.8f),
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

fun weekdayShort(day: Long): String =
    LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.SHORT, PtBr)
        .replace(".", "").take(3).replaceFirstChar { it.uppercase() }

fun diasText(n: Int) = if (n == 1) "1 dia" else "$n dias"
