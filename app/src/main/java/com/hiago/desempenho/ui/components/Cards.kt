@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.hiago.desempenho.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

/** Cartão plano (sem sombra), cantos de 16 dp, na cor de superfície, com um fio de 1 dp. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, DesempenhoTheme.colors.hairline),
    ) { Column(Modifier.padding(padding.dp), content = content) }
}

/** Título de seção: 13 sp / 500, em frase normal ("Manhã · 2 de 3"), cor secundária. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        trailing()
    }
}

/** Rótulo pequeno e número grande. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    support: String? = null,
    supportColor: Color? = null,
    valueColor: Color? = null,
) {
    Surface(
        modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, DesempenhoTheme.colors.hairline),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                color = valueColor ?: MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (support != null) {
                Text(support, style = MaterialTheme.typography.bodySmall, color = supportColor ?: DesempenhoTheme.colors.textSecondary)
            }
        }
    }
}

enum class Period(val label: String, val days: Int) {
    D7("7d", 7), D30("30d", 30), D90("90d", 90), Y1("1a", 365)
}

/** Botões segmentados 7d, 30d, 90d, 1a. */
@Composable
fun PeriodSelector(selected: Period, onSelect: (Period) -> Unit, modifier: Modifier = Modifier) {
    val all = Period.entries
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        all.forEachIndexed { i, p ->
            SegmentedButton(
                selected = p == selected,
                onClick = { onSelect(p) },
                shape = SegmentedButtonDefaults.itemShape(i, all.size),
                icon = {},
            ) { Text(p.label) }
        }
    }
}

enum class Strength(val label: String) { Weak("fraca"), Medium("média"), Strong("forte") }

/** Frase do padrão, força e base de dias. */
@Composable
fun InsightCard(
    sentence: String,
    strength: Strength,
    baseText: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                sentence,
                style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StrengthBars(strength, if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    "Força ${strength.label} · $baseText",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else DesempenhoTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun StrengthBars(strength: Strength, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        for (i in 0..2) {
            Box(
                Modifier
                    .size(4.dp, (6 + i * 4).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= strength.ordinal) color else color.copy(alpha = 0.25f)),
            )
        }
    }
}

/** Estado vazio: símbolo simples, frase e um botão. */
@Composable
fun EmptyState(
    emoji: String,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    secondaryAction: String? = null,
    onSecondary: () -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(DesempenhoTheme.colors.raised),
            contentAlignment = Alignment.Center,
        ) {
            val line = LineIcons.of(emoji)
            if (line != null) {
                androidx.compose.material3.Icon(line, contentDescription = null, tint = DesempenhoTheme.colors.textSecondary, modifier = Modifier.size(28.dp))
            } else {
                Text(emoji, fontSize = 28.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = DesempenhoTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction) { Text(action) }
        }
        if (secondaryAction != null) {
            TextButton(onClick = onSecondary) { Text(secondaryAction) }
        }
    }
}

/** Ícone (emoji) num círculo com o fundo claro da cor da área. */
@Composable
fun ItemIcon(emoji: String, color: Color, modifier: Modifier = Modifier, size: Int = 40) {
    val line = LineIcons.of(emoji)
    if (line == null) {
        // emoji escolhido pela pessoa sem ícone equivalente: continua como era
        Box(
            modifier.size(size.dp).clip(CircleShape).background(color.copy(alpha = if (DesempenhoTheme.colors.dark) 0.22f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = (size * 0.48f).sp) }
        return
    }
    // ícone de linha na cor do texto secundário; a cor da área vira um ponto no canto
    Box(modifier.size(size.dp)) {
        Box(
            Modifier.matchParentSize().clip(CircleShape).background(DesempenhoTheme.colors.raised),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                line,
                contentDescription = null,
                tint = DesempenhoTheme.colors.textSecondary,
                modifier = Modifier.size((size * 0.45f).dp),
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size((size * 0.28f).dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding((size * 0.05f).dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/**
 * Linha de item (72 dp): ícone, nome, linha de apoio e o controle do tipo à direita.
 * Tocar no nome abre o detalhe; toque longo abre o menu.
 */
@Composable
fun ItemRow(
    emoji: String,
    color: Color,
    name: String,
    support: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    supportColor: Color? = null,
    badge: String? = null,
    control: @Composable () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 72.dp)
                .combinedClickable(onClick = onOpen, onLongClick = onLongPress, onClickLabel = "Abrir detalhe"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ItemIcon(emoji, color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    support,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportColor ?: DesempenhoTheme.colors.textSecondary,
                )
            }
        }
        control()
    }
}

/** "Feito · Desfazer" por 4 s. Chama [onUndo] se a pessoa tocar em Desfazer. */
suspend fun SnackbarHostState.showUndo(message: String, onUndo: () -> Unit) {
    currentSnackbarData?.dismiss()
    val r = showSnackbar(message, actionLabel = "Desfazer", withDismissAction = false, duration = SnackbarDuration.Short)
    if (r == SnackbarResult.ActionPerformed) onUndo()
}

/** Engrenagem que abre os Ajustes (fica no canto de cima das abas). */
@Composable
fun SettingsButton(onClick: () -> Unit) {
    // a lupa da busca global fica ao lado da engrenagem em todas as abas
    LocalSearchAction.current?.let { search ->
        IconButton(onClick = search) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = "Buscar em todo o app",
                tint = DesempenhoTheme.colors.textSecondary,
            )
        }
    }
    IconButton(onClick = onClick) {
        Icon(
            Icons.Rounded.Settings,
            contentDescription = "Ajustes",
            tint = DesempenhoTheme.colors.textSecondary,
        )
    }
}

/** Abre a busca global (null = sem lupa, por exemplo nas telas empilhadas). */
val LocalSearchAction = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }
