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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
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
    ReadingSheet(if (initial.id == 0L) "Novo livro" else "Editar livro", onDismiss) {
        LookupBox(initialQuery = initial.title) { f ->
            title = f.title
            author = f.author
            if (f.pages > 0) pages = f.pages.toString()
            isbn = f.isbn
            cover = f.cover
        }
        if (cover.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CoverImage(cover, 96) { BookSpine(color, Modifier, 96) }
                Column(Modifier.weight(1f)) {
                    if (isbn.isNotBlank()) Text("ISBN $isbn", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                    TextButton(onClick = { cover = "" }) { Text("Tirar a capa") }
                }
            }
        }
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título") }, singleLine = true)
        OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), label = { Text("Autor (opcional)") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(pages, { pages = it }, "Total de páginas", Modifier.weight(1f))
            NumberField(page, { page = it }, "Estou na página", Modifier.weight(1f))
        }
        Text("Status", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BookStatus.entries.forEach { s ->
                FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
            }
        }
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
        if (status == BookStatus.Done || status == BookStatus.Dropped || rating != null || review.isNotBlank()) {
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
        if (isNew && book != null) {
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
    onSave: (endPage: Int?, note: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var endPage by rememberSaveable { mutableStateOf((startPage ?: book?.currentPage)?.takeIf { it > 0 }?.toString() ?: "") }
    var note by rememberSaveable { mutableStateOf("") }
    ReadingSheet("Sessão de ${Reading.duration(seconds)}", onDismiss) {
        if (book != null) {
            Text(book.title, style = MaterialTheme.typography.titleSmall)
            NumberField(endPage, { endPage = it }, "Parei na página", Modifier.fillMaxWidth())
            val from = startPage ?: book.currentPage
            val read = (endPage.toIntOrNull() ?: from) - from
            if (read > 0) {
                Text("$read páginas nesta sessão.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.better)
            }
        }
        OutlinedTextField(
            note, { note = it }, Modifier.fillMaxWidth(),
            label = { Text("O que ficou desta leitura? (opcional)") },
            minLines = 3, maxLines = 8,
        )
        Text(
            "Escrever com as suas palavras logo depois de ler é o que mais ajuda a lembrar.",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
        )
        SaveRow(onDelete = null, enabled = true, saveText = "Salvar sessão") {
            onSave(endPage.toIntOrNull(), note)
            onDismiss()
        }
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
        OutlinedTextField(
            text, { text = it }, Modifier.fillMaxWidth(),
            label = { Text(kindHint(kind)) },
            minLines = 3, maxLines = 10,
        )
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
        NumberField(weekly, { weekly = it }, "Por semana", Modifier.fillMaxWidth(), suffix = "min")
        NumberField(year, { year = it }, "Livros no ano", Modifier.fillMaxWidth(), suffix = "livros")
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
private fun LookupBox(initialQuery: String, onPick: (BookLookup.Found) -> Unit) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var results by remember { mutableStateOf<List<BookLookup.Found>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    var scanning by remember { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) scanning = true
        else error = "Sem permissão da câmera não dá para escanear. Libere em Ajustes do Android › Apps › Desempenho, ou busque pelo título."
    }
    fun go() {
        if (query.isBlank() || loading) return
        keyboard?.hide()
        loading = true
        error = null
        scope.launch {
            try {
                val r = withContext(Dispatchers.IO) { BookLookup.search(query) }
                results = r
                if (r.isEmpty()) error = BookLookup.emptyMessage(query)
            } catch (e: Exception) {
                results = null
                error = "Não deu para buscar agora: sem internet ou as bases de livros não responderam. Tente de novo ou preencha os dados abaixo."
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
            else TextButton(onClick = ::go, enabled = query.isNotBlank()) { Text("Buscar") }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { go() }),
    )
    OutlinedButton(
        onClick = {
            keyboard?.hide()
            error = null
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) scanning = true
            else cameraPermission.launch(Manifest.permission.CAMERA)
        },
        enabled = !loading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Rounded.DocumentScanner, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Escanear a lombada")
    }
    if (scanning) {
        SpineScanner(
            onResult = { q ->
                scanning = false
                query = q
                go()
            },
            onDismiss = { scanning = false },
        )
    }
    error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    results?.takeIf { it.isNotEmpty() }?.let { list ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            Text(
                "Fonte: ${list.first().source}. Confira os dados antes de salvar.",
                style = MaterialTheme.typography.labelSmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
        }
    }
}
