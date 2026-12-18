package com.hiago.desempenho.ui.stoic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.data.Stoic

/** Citação do dia com a virtude da semana. O coração salva nas frases favoritas (Diário › Frases). */
@Composable
fun QuoteCard(quote: Stoic.Quote, virtue: Stoic.Virtue?, favorite: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.inverseOnSurface
    val accent = MaterialTheme.colorScheme.inversePrimary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
    ) {
        Column(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    virtue?.let { "Virtude da semana · ${it.label}" } ?: quote.virtue.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    modifier = Modifier.weight(1f).padding(top = 6.dp),
                )
                IconButton(onClick = onToggle) {
                    Icon(
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (favorite) "Tirar das frases favoritas" else "Salvar nas frases favoritas",
                        tint = accent,
                    )
                }
            }
            Text(
                quote.text,
                fontFamily = com.hiago.desempenho.ui.theme.SerifFamily,
                fontSize = 19.sp,
                lineHeight = 26.sp,
                color = ink,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text("${quote.author}, ${quote.source}", style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.75f))
        }
    }
}

/** Frase do dia vinda de um destaque dos seus livros. */
@Composable
fun HighlightCard(h: com.hiago.desempenho.data.DailyQuote.Highlight, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.inverseOnSurface
    val accent = MaterialTheme.colorScheme.inversePrimary
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.inverseSurface) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Frase do dia · dos seus livros", style = MaterialTheme.typography.labelLarge, color = accent)
            Text("“${h.note.text.trim()}”", fontFamily = com.hiago.desempenho.ui.theme.SerifFamily, fontSize = 19.sp, lineHeight = 26.sp, color = ink)
            Text(
                "Seu destaque" + (h.book?.let { " · ${it.title}" } ?: "") + (h.note.page?.let { ", pág. $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.75f),
            )
        }
    }
}
