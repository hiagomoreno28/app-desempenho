package com.hiago.desempenho.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Curva única de movimento do app (guia unslop). */
val AppEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

class PillNavItem(val label: String, val icon: ImageVector, val selected: Boolean, val onClick: () -> Unit)

/**
 * Barra de abas flutuante: um trilho arredondado com a aba ativa numa pílula
 * (ícone + nome); as outras mostram só o ícone. Sem vidro nem brilho.
 */
@Composable
fun PillNavBar(items: List<PillNavItem>, modifier: Modifier = Modifier) {
    val colors = DesempenhoTheme.colors
    val dark = colors.dark
    // No claro o trilho é escuro (tinta) e a pílula clara; no escuro, grafite com pílula elevada.
    val rail = if (dark) androidx.compose.ui.graphics.Color(0xFF1C1C1E) else MaterialTheme.colorScheme.onSurface
    val pill = if (dark) androidx.compose.ui.graphics.Color(0xFF2C2C2F) else MaterialTheme.colorScheme.surface
    val activeText = if (dark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
    val idle = if (dark) colors.textMuted else androidx.compose.ui.graphics.Color(0xFFA1A1A6)
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = rail,
            border = BorderStroke(1.dp, colors.hairline),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().height(60.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 8.dp).selectableGroup(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val bg by animateColorAsState(
                        if (item.selected) pill else rail,
                        tween(220, easing = AppEasing),
                        label = "pilula",
                    )
                    Row(
                        Modifier
                            .heightIn(min = 44.dp)
                            .widthIn(min = 44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(bg)
                            .selectable(selected = item.selected, role = Role.Tab, onClick = item.onClick)
                            .semantics { contentDescription = item.label }
                            .padding(horizontal = if (item.selected) 16.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = null,
                            tint = if (item.selected) MaterialTheme.colorScheme.primary else idle,
                            modifier = Modifier.size(20.dp),
                        )
                        AnimatedVisibility(
                            visible = item.selected,
                            enter = fadeIn(tween(220, easing = AppEasing)) + expandHorizontally(tween(300, easing = AppEasing)),
                            exit = fadeOut(tween(120)) + shrinkHorizontally(tween(220, easing = AppEasing)),
                        ) {
                            Row {
                                Spacer(Modifier.width(8.dp))
                                Text(item.label, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = activeText, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
