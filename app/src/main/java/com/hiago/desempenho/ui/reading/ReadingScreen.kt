@file:OptIn(ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.reading

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Book
import com.hiago.desempenho.data.BookNote
import com.hiago.desempenho.data.BookStatus
import com.hiago.desempenho.data.Reading
import com.hiago.desempenho.data.ReadingGoals
import com.hiago.desempenho.data.ReadingSession
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.DayMark
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.Heatmap
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import java.time.LocalDate

/** Partes da Leitura. */
enum class ReadingTab(val label: String) { Resumo("Resumo"), Estante("Estante"), Notas("Aprendizados"), Conquistas("Conquistas") }

/**
 * Leitura: resumo do dia com metas e sequência, estante, aprendizados e conquistas.
 * Vai dentro de uma coluna que já rola (não rola sozinha).
 */
@Composable
fun ReadingContent(
    state: AppState,
    prefs: Prefs,
    vm: MainViewModel,
    tab: ReadingTab,
    onTab: (ReadingTab) -> Unit,
    onOpenBook: (Long) -> Unit,
    onFocus: () -> Unit,
) {
    val goals by prefs.readingGoals.collectAsStateWithLifecycle()
    val timer by prefs.readingTimer.collectAsStateWithLifecycle()
    var editBook by remember { mutableStateOf<Book?>(null) }
    var editSession by remember { mutableStateOf<ReadingSession?>(null) }
    var editNote by remember { mutableStateOf<BookNote?>(null) }
    var editGoals by remember { mutableStateOf(false) }
    val current = Reading.currentBook(state.books, state.sessions)
    val newBook = { status: BookStatus ->
        editBook = Book(title = "", addedDay = state.today, status = status, colorIndex = state.books.size % AreaPalette.size)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadingTab.entries.forEach { t ->
                FilterChip(selected = tab == t, onClick = { onTab(t) }, label = { Text(t.label) })
            }
        }
        if (timer != null) TimerBanner(timer!!, state.book(timer!!.bookId), onFocus)
        when (tab) {
            ReadingTab.Resumo -> Overview(
                state = state,
                goals = goals,
                onStart = {
                    if (timer == null) vm.startReading(current?.id)
                    onFocus()
                },
                onManual = { editSession = ReadingSession(bookId = current?.id, day = state.today, seconds = 0) },
                onGoals = { editGoals = true },
                onOpenBook = onOpenBook,
                onNewBook = { newBook(BookStatus.Reading) },
                onPlay = { b -> vm.readNow(b.id); onFocus() },
                onBegin = { b -> vm.setBookStatus(b, BookStatus.Reading) },
                onSession = { editSession = it },
            )
            ReadingTab.Estante -> Shelf(state, prefs, onOpenBook, newBook)
            ReadingTab.Notas -> NotesList(
                state = state,
                onNew = { editNote = BookNote(bookId = current?.id, day = state.today, text = "") },
                onOpen = { editNote = it },
            )
            ReadingTab.Conquistas -> Achievements(Reading.achievements(state.books, state.sessions, state.bookNotes, goals, state.today))
        }
    }

    editBook?.let { b ->
        BookSheet(b, onSave = { vm.saveBook(it) }, onDelete = null, onDismiss = { editBook = null })
    }
    editSession?.let { s ->
        SessionSheet(
            s, state.books, state.today, state.sessions,
            onSave = vm::saveSession,
            onDelete = if (s.id != 0L) vm::deleteSession else null,
            onDismiss = { editSession = null },
        )
    }
    editNote?.let { n ->
        NoteSheet(n, state.books, onSave = vm::saveBookNote, onDelete = if (n.id != 0L) vm::deleteBookNote else null, onDismiss = { editNote = null })
    }
    if (editGoals) GoalsSheet(goals, onSave = prefs::setReadingGoals, onDismiss = { editGoals = false })
}

/** Faixa do cronômetro em andamento (volta para o modo foco). */
@Composable
private fun TimerBanner(t: Prefs.ReadingTimer, book: Book?, onOpen: () -> Unit) {
    val secs = rememberElapsed(t)
    Surface(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (t.running) "📖" else "⏸️", fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (t.running) "Lendo agora" else "Leitura pausada",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    book?.title ?: "Sem livro",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(Reading.clock(secs), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun Overview(
    state: AppState,
    goals: ReadingGoals,
    onStart: () -> Unit,
    onManual: () -> Unit,
    onGoals: () -> Unit,
    onOpenBook: (Long) -> Unit,
    onNewBook: () -> Unit,
    onPlay: (Book) -> Unit,
    onBegin: (Book) -> Unit,
    onSession: (ReadingSession) -> Unit,
) {
    val colors = DesempenhoTheme.colors
    val todayMin = Reading.minutesOn(state.sessions, state.today)
    val todayPages = state.sessions.filter { it.day == state.today }.sumOf { it.pages }
    val weekMin = Reading.weekMinutes(state.sessions, state.today)
    val streak = Reading.streak(state.sessions, state.today)
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = if (goals.dailyMinutes > 0) todayMin.toFloat() / goals.dailyMinutes else if (todayMin > 0) 1f else 0f,
                size = 88.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$todayMin", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (goals.dailyMinutes > 0) "de ${goals.dailyMinutes} min" else "min",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when {
                        goals.dailyMinutes in 1..todayMin -> "Meta de hoje batida ✓"
                        todayMin > 0 && goals.dailyMinutes > 0 -> "Faltam ${goals.dailyMinutes - todayMin} min hoje"
                        todayMin > 0 -> "$todayMin min lidos hoje"
                        todayPages > 0 -> "$todayPages páginas lidas hoje"
                        else -> "Ainda sem leitura hoje"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    if (streak > 0) "🔥 ${diasText(streak)} seguidos" else "Leia hoje para começar uma sequência",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (streak > 0) colors.warn else colors.textSecondary,
                )
                if (goals.weeklyMinutes > 0) {
                    LinearProgressIndicator(
                        progress = { (weekMin.toFloat() / goals.weeklyMinutes).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        trackColor = colors.track,
                        drawStopIndicator = {},
                    )
                    Text("Semana: $weekMin de ${goals.weeklyMinutes} min", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
            IconButton(onClick = onGoals) { Icon(Icons.Rounded.Flag, contentDescription = "Metas", tint = colors.textSecondary) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onStart, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text("Começar a ler")
            }
            OutlinedButton(onClick = onManual, modifier = Modifier.heightIn(min = 48.dp)) { Text("Lançar") }
        }
    }

    val current = Reading.currentBook(state.books, state.sessions)
    val reading = state.books.filter { it.status == BookStatus.Reading }.sortedByDescending { it.id == current?.id }
    val queue = state.books.filter { it.status == BookStatus.Want }
    SectionHeader("Lendo agora") {
        IconButton(onClick = onNewBook) { Icon(Icons.Rounded.Add, contentDescription = "Adicionar livro") }
    }
    if (reading.isEmpty() && queue.isNotEmpty()) {
        Text("Nenhum livro em leitura. Comece um da sua fila:", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        queue.take(3).forEach { b ->
            BookRow(b, state, onClick = { onOpenBook(b.id) }) {
                TextButton(onClick = { onBegin(b) }) { Text("Começar") }
            }
        }
    } else if (reading.isEmpty()) {
        EmptyState(
            emoji = "📚",
            title = if (state.books.isEmpty()) "Sua estante está vazia" else "Nenhum livro em leitura",
            text = "Adicione o livro que está lendo para acompanhar páginas, ritmo e a previsão de término.",
            action = "Adicionar livro",
            onAction = onNewBook,
        )
    } else {
        reading.forEach { b ->
            BookRow(b, state, onClick = { onOpenBook(b.id) }) {
                IconButton(onClick = { onPlay(b) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Ler ${b.title}", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (state.sessions.isNotEmpty()) {
        SectionHeader("Últimas 12 semanas")
        val byDay = remember(state.sessions) { Reading.secondsByDay(state.sessions) }
        AppCard {
            Heatmap(
                today = state.today,
                color = MaterialTheme.colorScheme.primary,
                markOf = { d ->
                    val m = (byDay[d] ?: 0) / 60
                    when {
                        m <= 0 && (byDay[d] ?: 0) == 0 -> DayMark.None
                        goals.dailyMinutes <= 0 || m >= goals.dailyMinutes -> DayMark.Done
                        else -> DayMark.Partial
                    }
                },
                onDayClick = {},
                weeks = 12,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Cheio = meta do dia batida · meio tom = leu um pouco",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        val year = LocalDate.ofEpochDay(state.today).year
        val yearDone = Reading.finishedIn(state.books, year).size
        val totalSecs = state.sessions.sumOf { it.seconds }
        val pace = Reading.pagesPerHour(state.sessions)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Total lido", Reading.duration(totalSecs), Modifier.weight(1f), support = "${state.sessions.sumOf { it.pages }} páginas")
            StatTile(
                "Livros em $year",
                if (goals.yearBooks > 0) "$yearDone de ${goals.yearBooks}" else "$yearDone",
                Modifier.weight(1f),
                support = pace?.let { "${fmt(it, 0)} pág/hora" } ?: "ritmo: lance páginas",
            )
        }

        SectionHeader("Sessões recentes")
        state.sessions.take(6).forEach { s -> SessionRow(s, state.book(s.bookId), onClick = { onSession(s) }) }
    }
}

/** Lombada colorida (marca do livro na lista). */
@Composable
internal fun BookSpine(colorIndex: Int, modifier: Modifier = Modifier, height: Int = 18) {
    Box(
        modifier
            .size(width = (height * 0.55f).dp, height = height.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(DesempenhoTheme.colors.area(colorIndex)),
    )
}

/** Linha de livro: lombada, título, autor, barra de progresso e previsão; [action] é o botão à direita. */
@Composable
internal fun BookRow(b: Book, state: AppState, onClick: () -> Unit, action: (@Composable () -> Unit)? = null) {
    val colors = DesempenhoTheme.colors
    val color = colors.area(b.colorIndex)
    AppCard(Modifier.clickable(onClick = onClick), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BookCover(b, height = 56)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(b.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = listOfNotNull(
                    b.author.takeIf { it.isNotBlank() },
                    when (b.status) {
                        BookStatus.Done -> b.finishedDay?.let { "lido em ${shortDate(it)}" } ?: "lido"
                        BookStatus.Dropped -> "abandonado"
                        BookStatus.Want -> "na fila"
                        BookStatus.Reading -> if (b.pages > 0) "p. ${b.currentPage} de ${b.pages}" else "p. ${b.currentPage}"
                    },
                    b.rating?.let { "★".repeat(it) },
                ).joinToString(" · ")
                Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                val p = b.progress
                if (b.status == BookStatus.Reading && p != null) {
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = color,
                        trackColor = colors.track,
                        drawStopIndicator = {},
                    )
                    Reading.finishForecast(b, state.sessions, state.today)?.let { d ->
                        Text("${(p * 100).toInt()}% · termina por volta de ${shortDate(d)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
            action?.invoke()
        }
    }
}

@Composable
private fun SessionRow(s: ReadingSession, book: Book?, onClick: () -> Unit) {
    val colors = DesempenhoTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookSpine(book?.colorIndex ?: 1, height = 28)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(book?.title ?: "Sem livro", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                shortDate(s.day) + (if (s.timed) " · cronômetro" else "") + (if (s.pages > 0) " · ${s.pages} pág." else ""),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Text(Reading.duration(s.seconds), style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun Shelf(state: AppState, prefs: Prefs, onOpenBook: (Long) -> Unit, onNew: (BookStatus) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(BookStatus.Reading) }
    val spines by prefs.shelfSpines.collectAsStateWithLifecycle()
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BookStatus.entries.forEach { s ->
            val n = state.books.count { it.status == s }
            FilterChip(selected = filter == s, onClick = { filter = s }, label = { Text(if (n > 0) "${s.label} · $n" else s.label) })
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = spines, onClick = { prefs.setShelfSpines(true) }, label = { Text("Estante") },
            leadingIcon = { Icon(Icons.Rounded.ViewWeek, null, Modifier.size(18.dp)) },
        )
        FilterChip(
            selected = !spines, onClick = { prefs.setShelfSpines(false) }, label = { Text("Lista") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ViewList, null, Modifier.size(18.dp)) },
        )
    }
    Button(onClick = { onNew(filter) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Icon(Icons.Rounded.Add, null)
        Spacer(Modifier.width(6.dp))
        Text("Adicionar livro")
    }
    val list = state.books.filter { it.status == filter }.let { l ->
        if (filter == BookStatus.Done) l.sortedByDescending { it.finishedDay ?: 0 } else l
    }
    if (list.isEmpty()) {
        EmptyState(
            emoji = when (filter) { BookStatus.Reading -> "📖"; BookStatus.Want -> "🔖"; BookStatus.Done -> "📗"; BookStatus.Dropped -> "📕" },
            title = "Nada em \"${filter.label}\"",
            text = when (filter) {
                BookStatus.Want -> "Guarde aqui os livros que quer ler depois."
                BookStatus.Done -> "Os livros terminados aparecem aqui, com a sua nota."
                BookStatus.Dropped -> "Largar um livro ruim também é uma boa decisão."
                BookStatus.Reading -> "Adicione o livro que está lendo agora."
            },
        )
    } else {
        if (spines) SpineShelf(list, onOpen = onOpenBook)
        else list.forEach { b -> BookRow(b, state, onClick = { onOpenBook(b.id) }) }
    }
}

@Composable
private fun NotesList(state: AppState, onNew: () -> Unit, onOpen: (BookNote) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var favOnly by rememberSaveable { mutableStateOf(false) }
    Button(onClick = onNew, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Anotar um aprendizado") }
    if (state.bookNotes.isEmpty()) {
        EmptyState(
            emoji = "💡",
            title = "Nenhum aprendizado ainda",
            text = "Ao terminar uma sessão, escreva em uma ou duas frases o que ficou. É a sua biblioteca pessoal do que leu.",
        )
        return
    }
    OutlinedTextField(
        query, { query = it }, Modifier.fillMaxWidth(),
        placeholder = { Text("Buscar nas anotações") },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        singleLine = true,
    )
    FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Só favoritas") }, leadingIcon = { Icon(Icons.Rounded.Star, null, Modifier.size(18.dp)) })
    val q = query.trim()
    val list = state.bookNotes.filter { n ->
        (!favOnly || n.favorite) && (q.isEmpty() || n.text.contains(q, ignoreCase = true) ||
            state.book(n.bookId)?.title?.contains(q, ignoreCase = true) == true)
    }
    if (list.isEmpty()) {
        Text("Nada encontrado.", style = MaterialTheme.typography.bodyMedium, color = DesempenhoTheme.colors.textSecondary)
    }
    list.forEach { n -> NoteCard(n, state.book(n.bookId), onClick = { onOpen(n) }) }
}

@Composable
internal fun NoteCard(n: BookNote, book: Book?, onClick: () -> Unit, showBook: Boolean = true) {
    val colors = DesempenhoTheme.colors
    AppCard(Modifier.clickable(onClick = onClick), padding = 14) {
        Row(verticalAlignment = Alignment.Top) {
            Text(n.kind.emoji, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    n.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = if (n.kind == com.hiago.desempenho.data.NoteKind.Quote) com.hiago.desempenho.ui.theme.SerifFamily else null,
                )
                val meta = listOfNotNull(
                    if (showBook) book?.title else null,
                    n.page?.let { "p. $it" },
                    shortDate(n.day),
                ).joinToString(" · ")
                Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (n.favorite) Icon(Icons.Rounded.Star, contentDescription = "Favorita", tint = colors.warn, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Achievements(list: List<Reading.Achievement>) {
    val colors = DesempenhoTheme.colors
    val done = list.count { it.unlocked }
    Text("$done de ${list.size} conquistas", style = MaterialTheme.typography.titleSmall)
    list.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { a ->
                Surface(
                    Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = if (a.unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(a.emoji, fontSize = 30.sp, modifier = Modifier.then(if (a.unlocked) Modifier else Modifier.padding(0.dp)), color = if (a.unlocked) MaterialTheme.colorScheme.onSurface else colors.textSecondary.copy(alpha = 0.5f))
                        Text(a.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                        Text(a.text, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, textAlign = TextAlign.Center, minLines = 2)
                        if (!a.unlocked) {
                            LinearProgressIndicator(
                                progress = { a.progress },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                trackColor = colors.track,
                                drawStopIndicator = {},
                            )
                            Text("${a.current.coerceAtMost(a.target)} / ${a.target}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        } else {
                            Text("Conquistada", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Cartão em Hoje: minutos de leitura do dia contra a meta, sequência e o botão do cronômetro. */
@Composable
fun ReadingTodayCard(state: AppState, prefs: Prefs, onStart: () -> Unit, onOpen: () -> Unit) {
    val goals by prefs.readingGoals.collectAsStateWithLifecycle()
    val timer by prefs.readingTimer.collectAsStateWithLifecycle()
    val colors = DesempenhoTheme.colors
    val todayMin = Reading.minutesOn(state.sessions, state.today)
    val streak = Reading.streak(state.sessions, state.today)
    val book = state.book(timer?.bookId) ?: Reading.currentBook(state.books, state.sessions)
    AppCard(Modifier.clickable(onClick = onOpen), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = if (goals.dailyMinutes > 0) todayMin.toFloat() / goals.dailyMinutes else if (todayMin > 0) 1f else 0f,
                size = 44.dp,
            ) { Text("📖", fontSize = 16.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        timer != null -> "Leitura em andamento"
                        goals.dailyMinutes in 1..todayMin -> "Leitura de hoje feita ✓"
                        goals.dailyMinutes > 0 -> "Leitura: $todayMin de ${goals.dailyMinutes} min"
                        else -> "Leitura: $todayMin min hoje"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    listOfNotNull(book?.title, if (streak > 0) "🔥 ${diasText(streak)}" else null).joinToString(" · ").ifEmpty { "Adicione um livro em Mente › Leitura" },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val t = timer
            if (t != null) {
                Text(Reading.clock(rememberElapsed(t)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onStart) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = if (timer != null) "Abrir modo foco" else "Começar a ler", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
