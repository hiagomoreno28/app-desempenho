@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.BookNote
import com.hiago.desempenho.data.BookStatus
import com.hiago.desempenho.data.Reading
import com.hiago.desempenho.data.ReadingSession
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.RatingDots
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Detalhe do livro: progresso, previsão, status, sessões e aprendizados dele. */
@Composable
fun BookScreen(bookId: Long, state: AppState, prefs: Prefs, vm: MainViewModel, onFocus: () -> Unit, onBack: () -> Unit) {
    val book = state.book(bookId)
    if (book == null) {
        LaunchedEffect(state.loaded) { if (state.loaded) onBack() }
        return
    }
    val colors = DesempenhoTheme.colors
    val color = colors.area(book.colorIndex)
    var edit by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf<ReadingSession?>(null) }
    var note by remember { mutableStateOf<BookNote?>(null) }
    val sessions = state.sessions.filter { it.bookId == book.id }
    val notes = state.bookNotes.filter { it.bookId == book.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Livro") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
                actions = { IconButton(onClick = { edit = true }) { Icon(Icons.Rounded.Edit, contentDescription = "Editar livro") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BookCover(book, height = 110)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(book.title, style = MaterialTheme.typography.titleLarge, fontFamily = com.hiago.desempenho.ui.theme.SerifFamily)
                        if (book.author.isNotBlank()) Text(book.author, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        if (book.status == BookStatus.Done || book.status == BookStatus.Dropped) {
                            RatingDots(book.rating, color, { vm.saveBook(book.copy(rating = it)) }, label = "Nota do livro")
                            if (book.rating == null) Text("Toque para dar uma nota", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        } else {
                            book.rating?.let { Text("★".repeat(it) + "☆".repeat(5 - it), color = colors.warn) }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                val p = book.progress
                if (p != null) {
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = color,
                        trackColor = colors.track,
                        drawStopIndicator = {},
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Página ${book.currentPage} de ${book.pages} · ${(p * 100).toInt()}% · faltam ${book.pagesLeft}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else if (book.status == BookStatus.Reading) {
                    Text("Informe o total de páginas para ver o progresso.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Reading.finishForecast(book, state.sessions, state.today)?.let { d ->
                    Text("No seu ritmo, termina por volta de ${shortDate(d)}.", style = MaterialTheme.typography.bodyMedium)
                }
                if (book.status == BookStatus.Reading && book.pages > 0) {
                    Reading.pagesPerDayTo(book, state.today, state.today + 13)?.let { n ->
                        Text("Para terminar em 2 semanas: $n páginas por dia.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BookStatus.entries.forEach { s ->
                        FilterChip(selected = book.status == s, onClick = { if (s != book.status) vm.setBookStatus(book, s) }, label = { Text(s.label) })
                    }
                }
                if (book.review.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(book.review, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        vm.readNow(book.id)
                        onFocus()
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ler agora")
                }
                OutlinedButton(
                    onClick = { session = ReadingSession(bookId = book.id, day = state.today, seconds = 0) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Lançar") }
                OutlinedButton(
                    onClick = { note = BookNote(bookId = book.id, day = state.today, text = "", page = book.currentPage.takeIf { it > 0 }) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Anotar") }
            }

            if (sessions.isNotEmpty()) {
                val secs = sessions.sumOf { it.seconds }
                val pace = Reading.pagesPerHour(sessions)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Tempo no livro", Reading.duration(secs), Modifier.weight(1f), support = "${sessions.size} sessões")
                    StatTile("Ritmo", pace?.let { "${fmt(it, 0)} pág/h" } ?: "—", Modifier.weight(1f), support = "${sessions.sumOf { it.pages }} páginas")
                }
            }

            SectionHeader("Aprendizados · ${notes.size}")
            if (notes.isEmpty()) {
                Text(
                    "Nada anotado deste livro ainda. Uma frase por sessão já faz diferença.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            notes.forEach { n -> NoteCard(n, book, onClick = { note = n }, showBook = false) }

            if (sessions.isNotEmpty()) {
                SectionHeader("Sessões")
                sessions.take(20).forEach { s ->
                    AppCard(Modifier.clip(RoundedCornerShape(16.dp)), padding = 12) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(shortDate(s.day), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            if (s.pages > 0) Text("${s.pages} pág. · ", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text(Reading.duration(s.seconds), style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { session = s }) { Icon(Icons.Rounded.Edit, contentDescription = "Editar sessão", tint = colors.textSecondary) }
                        }
                    }
                }
            }
        }
    }

    if (edit) {
        BookSheet(book, onSave = { vm.saveBook(it) }, onDelete = { vm.deleteBook(it); onBack() }, onDismiss = { edit = false }, today = state.today)
    }
    session?.let { s ->
        SessionSheet(s, state.books, state.today, state.sessions, onSave = vm::saveSession, onDelete = if (s.id != 0L) vm::deleteSession else null, onDismiss = { session = null })
    }
    note?.let { n ->
        NoteSheet(n, state.books, onSave = vm::saveBookNote, onDelete = if (n.id != 0L) vm::deleteBookNote else null, onDismiss = { note = null })
    }
}
