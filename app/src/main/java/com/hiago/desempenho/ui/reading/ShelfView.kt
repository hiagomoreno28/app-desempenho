package com.hiago.desempenho.ui.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.data.Book
import com.hiago.desempenho.data.Shelf
import com.hiago.desempenho.ui.theme.DesempenhoTheme

private val Wood = Color(0xFF3B2A1E)
private val WoodBack = Color(0xFF1E1813)

/**
 * Estante de lombadas: cada livro de pé, com título e autor escritos na lombada, na cor do livro.
 * A largura vem das páginas; tocar abre o livro.
 */
@Composable
internal fun SpineShelf(books: List<Book>, onOpen: (Long) -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(WoodBack).padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        val gap = 2
        val rowWidth = maxWidth.value.toInt()
        val widths = books.map { Shelf.spineWidth(it.pages) }
        val rows = Shelf.rows(widths, rowWidth, gap)
        Column {
            rows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    row.forEach { i -> BookSpineTall(books[i], widths[i]) { onOpen(books[i].id) } }
                }
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(2.dp))
                        .background(Brush.verticalGradient(listOf(Wood, Wood.copy(alpha = 0.7f)))),
                )
            }
        }
    }
}

/** Uma lombada de pé: título em destaque e autor, escritos de cima para baixo. */
@Composable
private fun BookSpineTall(b: Book, width: Int, onClick: () -> Unit) {
    val color = DesempenhoTheme.colors.area(b.colorIndex)
    val ink = if (color.luminance() > 0.45f) Color(0xFF1A1A1A) else Color.White
    val height = Shelf.spineHeight(b.id)
    Box(
        Modifier.size(width = width.dp, height = height.dp)
            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 1.dp, bottomEnd = 1.dp))
            .background(color)
            .background(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.18f),
                    0.18f to Color.Transparent,
                    0.85f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.25f),
                ),
            )
            .semantics { contentDescription = listOf(b.title, b.author).filter { it.isNotBlank() }.joinToString(", ") }
            .clickable(onClick = onClick),
    ) {
        // faixas finas no alto e embaixo, como em muitas lombadas
        Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp).fillMaxWidth().height(2.dp).background(ink.copy(alpha = 0.35f)))
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).fillMaxWidth().height(2.dp).background(ink.copy(alpha = 0.35f)))
        Column(
            Modifier.align(Alignment.Center).sideways().padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                b.title.uppercase(),
                color = ink,
                fontSize = if (width >= 30) 11.sp else 9.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                // livro grosso: o título pode quebrar em duas linhas em vez de cortar
                maxLines = if (width >= 40) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (b.author.isNotBlank() && width >= 30) {
                Text(
                    b.author,
                    color = ink.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Deita o conteúdo de lado (90°, lido de cima para baixo) trocando largura e altura no layout,
 * para o texto ocupar o comprimento da lombada.
 */
private fun Modifier.sideways(): Modifier = this
    .layout { measurable, constraints ->
        val p = measurable.measure(
            Constraints(minWidth = 0, maxWidth = constraints.maxHeight, minHeight = 0, maxHeight = constraints.maxWidth),
        )
        layout(p.height, p.width) {
            p.place(x = (p.height - p.width) / 2, y = (p.width - p.height) / 2)
        }
    }
    .rotate(90f)
