@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.hiago.desempenho.data.BookLookup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.hiago.desempenho.data.Book
import com.hiago.desempenho.data.BookNote
import com.hiago.desempenho.data.BookStatus
import com.hiago.desempenho.data.NoteKind
import com.hiago.desempenho.data.Reading
import com.hiago.desempenho.data.ReadingGoals
import com.hiago.desempenho.data.ReadingSession
import com.hiago.desempenho.data.SpineText
import com.hiago.desempenho.ui.components.RatingDots
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Folha padrão das telas de leitura: rolável, com título e respeitando o teclado. */
@Composable
internal fun ReadingSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
                .navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

/** Campo só de números inteiros ("" = vazio). */
@Composable
internal fun NumberField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, suffix: String? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(6)) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        suffix = suffix?.let { s -> @Composable { Text(s) } },
    )
}

@Composable
internal fun SaveRow(onDelete: (() -> Unit)?, enabled: Boolean, saveText: String = "Salvar", onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onDelete != null) {
            TextButton(onClick = onDelete) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
        }
        Spacer(Modifier.weight(1f))
        Button(onClick = onSave, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) { Text(saveText) }
    }
}

/** Adicionar ou editar livro: título, autor, páginas, onde parou, status, cor, nota e o que achei. */
@Composable
fun BookSheet(initial: Book, onSave: (Book) -> Unit, onDelete: ((Book) -> Unit)?, onDismiss: () -> Unit, today: Long = initial.addedDay) {
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var author by rememberSaveable { mutableStateOf(initial.author) }
    var pages by rememberSaveable { mutableStateOf(initial.pages.takeIf { it > 0 }?.toString() ?: "") }
    var page by rememberSaveable { mutableStateOf(initial.currentPage.takeIf { it > 0 }?.toString() ?: "") }
    var status by rememberSaveable { mutableStateOf(initial.status) }
    var color by rememberSaveable { mutableIntStateOf(initial.colorIndex) }
    var rating by rememberSaveable { mutableStateOf(initial.rating) }
    var review by rememberSaveable { mutableStateOf(initial.review) }
    var isbn by rememberSaveable { mutableStateOf(initial.isbn) }
    var cover by rememberSaveable { mutableStateOf(initial.cover) }
    val isNew = initial.id == 0L
    // livro novo começa só com a busca; os campos aparecem se a pessoa pedir ou se a busca falhar
    var manual by rememberSaveable { mutableStateOf(!isNew) }
    var picked by rememberSaveable { mutableStateOf(false) }
    ReadingSheet(if (isNew) "Novo livro" else "Editar livro", onDismiss) {
        LookupBox(
            initialQuery = initial.title,
            onFail = { q, guess ->
                manual = true
                if (guess != null) { title = guess.title; author = guess.author }
                else if (title.isBlank() && BookLookup.codeOf(q) == BookLookup.Code.Text) title = q.trim()
            },
        ) { f ->
            title = f.title
            author = f.author
            pages = f.pages.takeIf { it > 0 }?.toString() ?: if (isNew) "" else pages
            isbn = f.isbn
            cover = f.cover
            picked = true
        }
        if (cover.isNotBlank() || (picked && !manual)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverImage(cover, 96) { BookSpine(color, Modifier, 96) }
                Column(Modifier.weight(1f)) {
                    if (!manual) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(author.takeIf { it.isNotBlank() }, pages.takeIf { it.isNotBlank() }?.let { "$it páginas" }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = DesempenhoTheme.colors.textSecondary,
                        )
                        TextButton(onClick = { manual = true }) { Text("Corrigir dados") }
                    } else {
                        if (isbn.isNotBlank()) Text("ISBN $isbn", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                        TextButton(onClick = { cover = "" }) { Text("Tirar a capa") }
                    }
                }
            }
        }
        if (!manual && !picked) {
            TextButton(onClick = { manual = true }) { Text("Preencher à mão") }
        }
        if (manual) {
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título") }, singleLine = true)
            OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), label = { Text("Autor (opcional)") }, singleLine = true)
        }
        if (manual || picked) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(pages, { pages = it }, "Total de páginas", Modifier.weight(1f))
                if (manual || status == BookStatus.Reading) NumberField(page, { page = it }, "Estou na página", Modifier.weight(1f))
            }
            Text("Status", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookStatus.entries.forEach { s ->
                    FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                }
            }
        }
        if (!isNew) {
            Text("Cor da capa", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until AreaPalette.size) {
                    FilterChip(
                        selected = color == i,
                        onClick = { color = i },
                        label = { Text(AreaPalette.names[i]) },
                        leadingIcon = { BookSpine(i, Modifier) },
                    )
                }
            }
        }
        if ((manual || picked) && (status == BookStatus.Done || status == BookStatus.Dropped || rating != null || review.isNotBlank())) {
            Text("Minha nota", style = MaterialTheme.typography.labelLarge)
            RatingDots(rating, DesempenhoTheme.colors.area(color), { rating = it }, label = "Nota do livro")
            OutlinedTextField(review, { review = it }, Modifier.fillMaxWidth(), label = { Text("O que achei") }, minLines = 2, maxLines = 6)
        }
        SaveRow(
            onDelete = onDelete?.let { d -> { d(initial); onDismiss() } },
            enabled = title.isNotBlank(),
        ) {
            val p = pages.toIntOrNull() ?: 0
            val cur = (page.toIntOrNull() ?: 0).let { if (p > 0) it.coerceAtMost(p) else it }
            val base = initial.copy(
                title = title, author = author, pages = p, currentPage = cur, colorIndex = color,
                rating = rating, review = review, isbn = isbn.trim(), cover = cover,
            )
            onSave(if (status != initial.status || initial.id == 0L) Reading.withStatus(base, status, today) else base)
            onDismiss()
        }
    }
}

/** Lançar (ou corrigir) uma sessão à mão: livro, dia, minutos, página em que parou. */
@Composable
fun SessionSheet(
    initial: ReadingSession,
    books: List<Book>,
    today: Long,
    sessions: List<ReadingSession>,
    onSave: (ReadingSession) -> Unit,
    onDelete: ((ReadingSession) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var bookId by rememberSaveable { mutableStateOf(initial.bookId) }
    var minutes by rememberSaveable { mutableStateOf(initial.minutes.takeIf { it > 0 }?.toString() ?: "") }
    var pagesRead by rememberSaveable { mutableStateOf(initial.pages.takeIf { it > 0 }?.toString() ?: "") }
    var endPage by rememberSaveable { mutableStateOf(initial.endPage?.toString() ?: "") }
    var daysAgo by rememberSaveable { mutableIntStateOf((today - initial.day).toInt().coerceIn(0, 6)) }
    val isNew = initial.id == 0L
    val book = books.firstOrNull { it.id == bookId }
    ReadingSheet(if (isNew) "Lançar leitura" else "Sessão de leitura", onDismiss) {
        BookPicker(books, bookId) { id ->
            if (id != bookId) endPage = ""
            bookId = id
        }
        Text("Quando", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0..6) {
                FilterChip(
                    selected = daysAgo == i,
                    onClick = { daysAgo = i },
                    label = { Text(when (i) { 0 -> "Hoje"; 1 -> "Ontem"; else -> shortDate(today - i) }) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(minutes, { minutes = it }, "Minutos", Modifier.weight(1f), suffix = "min")
            if (isNew && book != null) {
                NumberField(
                    endPage,
                    { endPage = it },
                    "Parei na página",
                    Modifier.weight(1f),
                )
            } else {
                NumberField(pagesRead, { pagesRead = it }, "Páginas lidas", Modifier.weight(1f))
            }
        }
        QuickChips(listOf(10, 15, 20, 30, 45, 60), minutes.toIntOrNull(), { "$it min" }) { minutes = it.toString() }
        if (isNew && book != null) {
            PageChips(endPage, { endPage = it }, from = book.currentPage, total = book.pages)
            val read = (endPage.toIntOrNull() ?: 0) - book.currentPage
            if (minutes.isEmpty()) {
                Reading.guessMinutes(book.id, read, sessions)?.let { m ->
                    AssistChip(onClick = { minutes = m.toString() }, label = { Text("$read páginas no seu ritmo: cerca de $m min") })
                }
            }
            Text(
                "Estava na página ${book.currentPage}" + if (book.pages > 0) " de ${book.pages}." else ".",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
        }
        SaveRow(
            onDelete = onDelete?.let { d -> { d(initial); onDismiss() } },
            enabled = (minutes.toIntOrNull() ?: 0) > 0 || (pagesRead.toIntOrNull() ?: 0) > 0 || endPage.isNotEmpty(),
        ) {
            val end = endPage.toIntOrNull()
            val pages = if (isNew && book != null) {
                end?.let { (it - book.currentPage).coerceAtLeast(0) } ?: 0
            } else {
                pagesRead.toIntOrNull() ?: 0
            }
            onSave(
                initial.copy(
                    bookId = bookId,
                    day = today - daysAgo,
                    seconds = (minutes.toIntOrNull() ?: 0) * 60,
                    pages = pages,
                    endPage = if (isNew) end else initial.endPage,
                ),
            )
            onDismiss()
        }
    }
}

/** Fim do cronômetro: onde parou e, se quiser, o que aprendeu. */
@Composable
fun FinishSheet(
    seconds: Int,
    book: Book?,
    startPage: Int?,
    sessions: List<ReadingSession>,
    onSave: (seconds: Int, endPage: Int?, note: String, kind: NoteKind) -> Unit,
    onDismiss: () -> Unit,
) {
    val from = startPage ?: book?.currentPage ?: 0
    var secs by rememberSaveable { mutableIntStateOf(seconds) }
    var endPage by rememberSaveable { mutableStateOf(from.takeIf { it > 0 }?.toString() ?: "") }
    var note by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(NoteKind.Insight) }
    ReadingSheet("Sessão de ${Reading.duration(secs)}", onDismiss) {
        if (seconds >= 2 * 3600) {
            Text("Esqueceu o cronômetro ligado? Toque no tempo que leu de verdade.", style = MaterialTheme.typography.bodyMedium)
            QuickChips(listOf(15, 20, 30, 45, 60, 90), (secs / 60).takeIf { secs != seconds }, { "$it min" }) { secs = it * 60 }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { secs -= 300 }, enabled = secs > 300, label = { Text("−5 min") })
                AssistChip(onClick = { secs += 300 }, label = { Text("+5 min") })
            }
        }
        if (book != null) {
            Text(book.title, style = MaterialTheme.typography.titleSmall)
            NumberField(endPage, { endPage = it }, "Parei na página", Modifier.fillMaxWidth())
            PageChips(endPage, { endPage = it }, from, book.pages, guess = Reading.guessEndPage(book, from, secs, sessions))
            val read = (endPage.toIntOrNull() ?: from) - from
            if (read > 0) {
                Text("$read páginas nesta sessão.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.better)
            }
        }
        Text("O que ficou desta leitura? (opcional)", style = MaterialTheme.typography.labelLarge)
        NoteInput(note, { note = it }, "Com as suas palavras", startOpen = false, onPhoto = { wasEmpty -> if (wasEmpty) kind = NoteKind.Quote })
        SaveRow(onDelete = null, enabled = true, saveText = "Salvar sessão") {
            onSave(secs, endPage.toIntOrNull(), note, kind)
            onDismiss()
        }
    }
}

/** Valores prontos para escolher com um toque. */
@Composable
private fun QuickChips(values: List<Int>, selected: Int?, label: (Int) -> String, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { v -> FilterChip(selected = selected == v, onClick = { onPick(v) }, label = { Text(label(v)) }) }
    }
}

/** Avança a página por toque: +1, +5, +10, +20, a página provável pelo ritmo ([guess]) e o fim do livro. */
@Composable
private fun PageChips(value: String, onChange: (String) -> Unit, from: Int, total: Int, guess: Int? = null) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (guess != null) {
            AssistChip(onClick = { onChange(guess.toString()) }, label = { Text("Pelo seu ritmo: p. $guess") })
        }
        listOf(1, 5, 10, 20).forEach { n ->
            AssistChip(
                onClick = {
                    val page = (value.toIntOrNull() ?: from) + n
                    onChange((if (total > 0) page.coerceAtMost(total) else page).toString())
                },
                label = { Text("+$n") },
            )
        }
        if (total > 0) AssistChip(onClick = { onChange(total.toString()) }, label = { Text("Terminei o livro") })
    }
}

/**
 * Texto da anotação sem precisar digitar: falar (reconhecimento de voz do Android) ou fotografar
 * o trecho. O que chega vai para o fim do texto. Com [startOpen] falso o campo só aparece quando
 * há texto ou a pessoa escolhe escrever. [onPhoto] recebe se a anotação estava vazia antes da foto.
 */
@Composable
private fun NoteInput(text: String, onText: (String) -> Unit, label: String, startOpen: Boolean, onPhoto: (wasEmpty: Boolean) -> Unit) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    var scanning by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    fun add(more: String) {
        if (more.isNotBlank()) onText(if (text.isBlank()) more.trim() else text.trimEnd() + " " + more.trim())
    }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        add(r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty())
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scanning = true else error = "Sem permissão da câmera não dá para fotografar o trecho."
    }
    if (open || text.isNotBlank()) {
        OutlinedTextField(text, onText, Modifier.fillMaxWidth(), label = { Text(label) }, minLines = 3, maxLines = 10)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(
            onClick = {
                error = null
                val ask = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale o que ficou da leitura")
                try {
                    voice.launch(ask)
                } catch (e: ActivityNotFoundException) {
                    error = "Este celular não tem reconhecimento de voz instalado."
                }
            },
            label = { Text("Falar") },
            leadingIcon = { Icon(Icons.Rounded.Mic, null, Modifier.size(18.dp)) },
        )
        AssistChip(
            onClick = {
                error = null
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) scanning = true
                else camera.launch(Manifest.permission.CAMERA)
            },
            label = { Text("Fotografar trecho") },
            leadingIcon = { Icon(Icons.Rounded.DocumentScanner, null, Modifier.size(18.dp)) },
        )
        if (!open && text.isBlank()) AssistChip(onClick = { open = true }, label = { Text("Escrever") })
    }
    error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    if (scanning) {
        PageScanner(
            onResult = { found -> scanning = false; onPhoto(text.isBlank()); add(found) },
            onDismiss = { scanning = false },
        )
    }
}

/** Anotar ou editar um aprendizado, trecho, pergunta ou ação. */
@Composable
fun NoteSheet(
    initial: BookNote,
    books: List<Book>,
    onSave: (BookNote) -> Unit,
    onDelete: ((BookNote) -> Unit)?,
    onDismiss: () -> Unit,
) {
    var kind by rememberSaveable { mutableStateOf(initial.kind) }
    var text by rememberSaveable { mutableStateOf(initial.text) }
    var page by rememberSaveable { mutableStateOf(initial.page?.toString() ?: "") }
    var bookId by rememberSaveable { mutableStateOf(initial.bookId) }
    var favorite by rememberSaveable { mutableStateOf(initial.favorite) }
    var daily by rememberSaveable { mutableStateOf(initial.daily) }
    ReadingSheet(if (initial.id == 0L) "Nova anotação" else "Anotação", onDismiss) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteKind.entries.forEach { k ->
                FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text("${k.emoji} ${k.label}") })
            }
        }
        NoteInput(text, { text = it }, kindHint(kind), startOpen = true, onPhoto = { wasEmpty -> if (wasEmpty) kind = NoteKind.Quote })
        BookPicker(books, bookId) { bookId = it }
        NumberField(page, { page = it }, "Página (opcional)", Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Favorita", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(favorite, { favorite = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Na frase do dia", style = MaterialTheme.typography.bodyLarge)
                Text("Aparece em Hoje, alternando com as frases estoicas.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(daily, { daily = it })
        }
        SaveRow(
            onDelete = onDelete?.let { d -> { d(initial); onDismiss() } },
            enabled = text.isNotBlank(),
        ) {
            onSave(initial.copy(kind = kind, text = text, page = page.toIntOrNull(), bookId = bookId, favorite = favorite, daily = daily))
            onDismiss()
        }
    }
}

private fun kindHint(k: NoteKind) = when (k) {
    NoteKind.Insight -> "O que aprendi, com as minhas palavras"
    NoteKind.Quote -> "Trecho do livro"
    NoteKind.Question -> "Pergunta que ficou"
    NoteKind.Action -> "O que vou colocar em prática"
}

/** Metas: minutos por dia, minutos por semana e livros no ano. */
@Composable
fun GoalsSheet(initial: ReadingGoals, onSave: (ReadingGoals) -> Unit, onDismiss: () -> Unit) {
    var daily by rememberSaveable { mutableStateOf(initial.dailyMinutes.toString()) }
    var weekly by rememberSaveable { mutableStateOf(initial.weeklyMinutes.toString()) }
    var year by rememberSaveable { mutableStateOf(initial.yearBooks.toString()) }
    ReadingSheet("Metas de leitura", onDismiss) {
        NumberField(daily, { daily = it }, "Por dia", Modifier.fillMaxWidth(), suffix = "min")
        QuickChips(listOf(10, 15, 20, 30, 45, 60), daily.toIntOrNull(), { "$it" }) { daily = it.toString() }
        NumberField(weekly, { weekly = it }, "Por semana", Modifier.fillMaxWidth(), suffix = "min")
        QuickChips(listOf(60, 90, 120, 180, 240, 300), weekly.toIntOrNull(), { "$it" }) { weekly = it.toString() }
        NumberField(year, { year = it }, "Livros no ano", Modifier.fillMaxWidth(), suffix = "livros")
        QuickChips(listOf(6, 12, 18, 24, 36), year.toIntOrNull(), { "$it" }) { year = it.toString() }
        Text(
            "Comece pequeno: 10 a 20 minutos por dia, todo dia, rendem mais que maratonas de fim de semana.",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        SaveRow(onDelete = null, enabled = true) {
            onSave(
                ReadingGoals(
                    dailyMinutes = daily.toIntOrNull() ?: 0,
                    weeklyMinutes = weekly.toIntOrNull() ?: 0,
                    yearBooks = year.toIntOrNull() ?: 0,
                ),
            )
            onDismiss()
        }
    }
}

/** Escolha do livro (só os que estão sendo lidos ou na fila, mais o atual). */
@Composable
internal fun BookPicker(books: List<Book>, selected: Long?, onSelect: (Long?) -> Unit) {
    val options = books.filter { it.status == BookStatus.Reading || it.id == selected } +
        books.filter { it.status == BookStatus.Want && it.id != selected }
    Text("Livro", style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { b ->
            FilterChip(
                selected = selected == b.id,
                onClick = { onSelect(b.id) },
                label = { Text(b.title, maxLines = 1) },
                leadingIcon = { BookSpine(b.colorIndex, Modifier) },
            )
        }
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Sem livro") })
    }
}

/** Campo de busca (título, autor ou ISBN) com a lista de resultados; tocar num resultado preenche o livro. */
@Composable
private fun LookupBox(initialQuery: String, onFail: (String, BookLookup.Found?) -> Unit, onPick: (BookLookup.Found) -> Unit) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf<List<BookLookup.Found>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var guess by remember { mutableStateOf<BookLookup.Found?>(null) }
    var unsure by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var scanIsbn by remember { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scanning = true
        else error = "Sem permissão da câmera não dá para escanear. Libere em Ajustes do Android › Apps › Desempenho, ou busque pelo título."
    }
    fun go(spine: SpineText.Reading? = null) {
        if (query.isBlank() || loading) return
        unsure = false
        guess = spine?.let { BookLookup.guessOf(it) }
        keyboard?.hide()
        loading = true
        error = null
        scope.launch {
            try {
                val r = withContext(Dispatchers.IO) {
                    if (spine == null) BookLookup.search(query)
                    else BookLookup.searchSpine(spine).let { unsure = !it.sure; guess = it.guess; it.found }
                }
                results = r
                if (r.isEmpty()) { error = BookLookup.emptyMessage(query); onFail(query, guess) }
            } catch (e: Exception) {
                results = null
                error = "Não deu para buscar agora: sem internet ou as bases de livros não responderam. Tente de novo ou preencha os dados abaixo."
                onFail(query, guess)
            } finally {
                loading = false
            }
        }
    }
    OutlinedTextField(
        query, { query = it }, Modifier.fillMaxWidth(),
        label = { Text("Buscar por título, autor ou ISBN") },
        singleLine = true,
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = {
            if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else TextButton(onClick = { go() }, enabled = query.isNotBlank()) { Text("Buscar") }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { go() }),
    )
    fun scan(isbn: Boolean) {
        keyboard?.hide()
        error = null
        scanIsbn = isbn
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) scanning = true
        else cameraPermission.launch(Manifest.permission.CAMERA)
    }
    OutlinedButton(
        onClick = {
            scan(isbn = false)
        },
        enabled = !loading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Rounded.DocumentScanner, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Escanear a lombada")
    }
    TextButton(onClick = { scan(isbn = true) }, enabled = !loading) { Text("Fotografar o ISBN (atrás do livro)") }
    if (scanning && scanIsbn) {
        IsbnScanner(
            onResult = { code ->
                scanning = false
                query = code
                go()
            },
            onDismiss = { scanning = false },
        )
    } else if (scanning) {
        SpineScanner(
            onResult = { r ->
                scanning = false
                query = r.queries.first()
                go(r)
            },
            onDismiss = { scanning = false },
        )
    }
    error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    results?.takeIf { it.isNotEmpty() }?.let { list ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (unsure) {
                Text(
                    "Não tenho certeza de qual é. Veja se é um destes.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            list.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(f); results = null; error = null }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverImage(f.cover, 56, save = false) {
                        Box(
                            Modifier.size(width = 38.dp, height = 56.dp).clip(RoundedCornerShape(4.dp))
                                .background(DesempenhoTheme.colors.track),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(
                                f.author.takeIf { it.isNotBlank() },
                                f.publisher.takeIf { it.isNotBlank() },
                                f.pages.takeIf { it > 0 }?.let { "$it páginas" },
                            ).joinToString(" · ").ifEmpty { f.source },
                            style = MaterialTheme.typography.bodySmall,
                            color = DesempenhoTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            guess?.let { g ->
                OutlinedButton(
                    onClick = { onPick(g); results = null; error = null },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Nenhum destes: usar \"${g.title}\"" + if (g.author.isNotBlank()) ", ${g.author}" else "")
                }
            }
            Text(
                "Fonte: ${list.first().source}. Confira os dados antes de salvar.",
                style = MaterialTheme.typography.labelSmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
        }
    }
}
