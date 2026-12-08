@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.study

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Course
import com.hiago.desempenho.data.CourseStatus
import com.hiago.desempenho.data.Deck
import com.hiago.desempenho.data.LanguageEntry
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.data.Study
import com.hiago.desempenho.data.StudySession
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.prod.AreaChips
import com.hiago.desempenho.ui.prod.hm
import com.hiago.desempenho.ui.reading.NumberField
import com.hiago.desempenho.ui.reading.ReadingSheet
import com.hiago.desempenho.ui.reading.SaveRow
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Partes do Estudo (na aba Mente). */
enum class StudyTab(val label: String) { Flashcards("Flashcards"), Cursos("Cursos"), Idiomas("Idiomas") }

private fun dayName(today: Long, day: Long) = when (day) { today -> "Hoje"; today - 1 -> "Ontem"; else -> shortDate(day) }

/** Mente › Estudo: resumo, e as abas de flashcards, cursos e idiomas. */
@Composable
fun StudyContent(
    state: AppState,
    vm: MainViewModel,
    tab: StudyTab,
    onTab: (StudyTab) -> Unit,
    onReview: (deckId: Long?) -> Unit,
    onOpenDeck: (Long) -> Unit,
) {
    val today = state.today
    val week = Stoic.weekStart(today)
    val days = state.studySessions.map { it.day }.toSet() + state.languages.map { it.day }.toSet()
    val streak = Study.streak(days, today)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile("Hoje", hm(Study.minutes(state.studySessions, state.languages, today, today)), Modifier.weight(1f))
        StatTile("Semana", hm(Study.minutes(state.studySessions, state.languages, week, today)), Modifier.weight(1f))
        StatTile("Revisar", Study.due(state.cards, today).size.toString(), Modifier.weight(1f), support = if (streak > 0) "🔥 ${diasText(streak)}" else null)
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StudyTab.entries.forEach { t -> FilterChip(selected = tab == t, onClick = { onTab(t) }, label = { Text(t.label) }) }
    }
    when (tab) {
        StudyTab.Flashcards -> Flashcards(state, vm, onReview, onOpenDeck)
        StudyTab.Cursos -> Courses(state, vm)
        StudyTab.Idiomas -> Languages(state, vm)
    }
}

@Composable
private fun Flashcards(state: AppState, vm: MainViewModel, onReview: (Long?) -> Unit, onOpenDeck: (Long) -> Unit) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    var deck by remember { mutableStateOf<Deck?>(null) }
    val due = Study.due(state.cards, today)
    if (due.isNotEmpty()) {
        Button(onClick = { onReview(null) }, modifier = Modifier.fillMaxWidth()) { Text("Revisar ${due.size} cartões") }
    }
    if (state.decks.isEmpty()) {
        EmptyState(
            "🗂️", "Nenhum baralho", "Crie um baralho e adicione cartões (pergunta e resposta). O app mostra cada um no dia certo para não esquecer.",
            action = "Criar baralho", onAction = { deck = Deck(name = "") },
        )
    } else {
        state.decks.forEach { d ->
            val cards = state.cards.filter { it.deckId == d.id }
            val dueN = cards.count { it.dueDay <= today }
            AppCard(Modifier.clickable { onOpenDeck(d.id) }, padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.name, style = MaterialTheme.typography.titleSmall, color = colors.area(d.colorIndex))
                        Text(
                            "${cards.size} cartões · ${Study.mature(cards)} aprendidos",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    if (dueN > 0) TextButton(onClick = { onReview(d.id) }) { Text("Revisar $dueN") }
                    else Text("em dia ✓", style = MaterialTheme.typography.bodySmall, color = colors.better)
                }
            }
        }
        TextButton(onClick = { deck = Deck(name = "") }) { Text("+ Baralho") }
    }
    deck?.let { d -> DeckSheet(d, onSave = vm::saveDeck, onDelete = null, onDismiss = { deck = null }) }
}

@Composable
fun DeckSheet(initial: Deck, onSave: (Deck) -> Unit, onDelete: ((Deck) -> Unit)?, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var color by rememberSaveable { mutableIntStateOf(initial.colorIndex) }
    ReadingSheet(if (initial.id == 0L) "Novo baralho" else "Baralho", onDismiss) {
        OutlinedTextField(
            name, { name = it.take(80) }, Modifier.fillMaxWidth(), label = { Text("Nome (ex.: Inglês, Anatomia)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until AreaPalette.size) {
                FilterChip(selected = color == i, onClick = { color = i }, label = { Text("●", color = DesempenhoTheme.colors.area(i)) })
            }
        }
        if (onDelete != null) {
            Text("Apagar o baralho apaga os cartões dele.", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
        }
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = name.isNotBlank()) {
            onSave(initial.copy(name = name, colorIndex = color))
            onDismiss()
        }
    }
}

@Composable
private fun Courses(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    var course by remember { mutableStateOf<Course?>(null) }
    var session by remember { mutableStateOf<StudySession?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { session = StudySession(courseId = state.courses.firstOrNull { it.status == CourseStatus.Doing }?.id, day = today, minutes = 0) }, modifier = Modifier.weight(1f)) {
            Text("Lançar estudo")
        }
        OutlinedButton(onClick = { course = Course(name = "") }, modifier = Modifier.weight(1f)) { Text("+ Curso") }
    }
    if (state.courses.isEmpty() && state.studySessions.isEmpty()) {
        EmptyState("🎓", "Nenhum curso", "Cadastre cursos com as horas previstas e lance o tempo estudado para ver o andamento.")
    }
    state.courses.forEach { c ->
        val min = Study.courseMinutes(state.studySessions, c.id)
        val progress = Study.courseProgress(c, state.studySessions)
        AppCard(Modifier.clickable { course = c }, padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(c.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(
                            c.status.label,
                            c.platform.takeIf { it.isNotBlank() },
                            hm(min) + if (c.totalHours > 0) " de ${hm((c.totalHours * 60).toInt())}" else "",
                            state.area(c.areaId)?.let { "${it.icon} ${it.name}" },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (c.status == CourseStatus.Doing) {
                    TextButton(onClick = { session = StudySession(courseId = c.id, day = today, minutes = 0) }) { Text("+ tempo") }
                }
            }
            if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
    if (state.studySessions.isNotEmpty()) {
        SectionHeader("Histórico")
        state.studySessions.take(20).forEach { s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { session = s }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(dayName(today, s.day), Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium)
                Text(state.course(s.courseId)?.name ?: "Estudo livre", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(hm(s.minutes), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
    course?.let { c ->
        CourseSheet(c, state, onSave = vm::saveCourse, onDelete = if (c.id == 0L) null else vm::deleteCourse, onDismiss = { course = null })
    }
    session?.let { s ->
        StudySheet(s, state, onSave = vm::saveStudySession, onDelete = if (s.id == 0L) null else vm::deleteStudySession, onDismiss = { session = null })
    }
}

@Composable
private fun CourseSheet(initial: Course, state: AppState, onSave: (Course) -> Unit, onDelete: ((Course) -> Unit)?, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var platform by rememberSaveable { mutableStateOf(initial.platform) }
    var hours by rememberSaveable { mutableStateOf(if (initial.totalHours > 0) initial.totalHours.toInt().toString() else "") }
    var status by rememberSaveable { mutableStateOf(initial.status) }
    var area by rememberSaveable { mutableStateOf(initial.areaId) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    ReadingSheet(if (initial.id == 0L) "Novo curso" else "Curso", onDismiss) {
        OutlinedTextField(
            name, { name = it.take(120) }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        OutlinedTextField(platform, { platform = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Onde (plataforma, escola…)") }, singleLine = true)
        NumberField(hours, { hours = it }, "Horas previstas (opcional)", Modifier.fillMaxWidth(), suffix = "h")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CourseStatus.entries.forEach { s -> FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) }) }
        }
        if (state.areas.any { !it.hidden }) {
            Text("Área", style = MaterialTheme.typography.labelLarge)
            AreaChips(state.areas, area) { area = it }
        }
        OutlinedTextField(note, { note = it.take(1000) }, Modifier.fillMaxWidth(), label = { Text("Notas") }, minLines = 2, maxLines = 5)
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = name.isNotBlank()) {
            onSave(initial.copy(name = name, platform = platform, totalHours = hours.toDoubleOrNull() ?: 0.0, status = status, areaId = area, note = note))
            onDismiss()
        }
    }
}

@Composable
private fun StudySheet(initial: StudySession, state: AppState, onSave: (StudySession) -> Unit, onDelete: ((StudySession) -> Unit)?, onDismiss: () -> Unit) {
    val today = state.today
    var course by rememberSaveable { mutableStateOf(initial.courseId) }
    var minutes by rememberSaveable { mutableStateOf(initial.minutes.takeIf { it > 0 }?.toString() ?: "") }
    var daysAgo by rememberSaveable { mutableIntStateOf((today - initial.day).toInt().coerceIn(0, 6)) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    ReadingSheet(if (initial.id == 0L) "Lançar estudo" else "Estudo", onDismiss) {
        val options = state.courses.filter { it.status != CourseStatus.Done || it.id == course }
        if (options.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = course == null, onClick = { course = null }, label = { Text("Livre") })
                options.forEach { c -> FilterChip(selected = course == c.id, onClick = { course = c.id }, label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0..6) FilterChip(selected = daysAgo == i, onClick = { daysAgo = i }, label = { Text(dayName(today, today - i)) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberField(minutes, { minutes = it }, "Minutos", Modifier.weight(1f), suffix = "min")
            listOf(25, 50, 90).forEach { m -> TextButton(onClick = { minutes = m.toString() }) { Text("$m") } }
        }
        OutlinedTextField(note, { note = it.take(300) }, Modifier.fillMaxWidth(), label = { Text("O que estudei (opcional)") }, maxLines = 3)
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = (minutes.toIntOrNull() ?: 0) > 0) {
            onSave(initial.copy(courseId = course, minutes = minutes.toIntOrNull() ?: 0, day = today - daysAgo, note = note))
            onDismiss()
        }
    }
}

@Composable
private fun Languages(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    val langs = Study.languages(state.languages)
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<LanguageEntry?>(null) }
    Button(onClick = { open = LanguageEntry(language = filter ?: langs.firstOrNull() ?: "Inglês", day = today) }, modifier = Modifier.fillMaxWidth()) {
        Text("Escrever no diário")
    }
    if (langs.size > 1) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("Todos") })
            langs.forEach { l -> FilterChip(selected = filter == l, onClick = { filter = l }, label = { Text(l) }) }
        }
    }
    val list = state.languages.filter { filter == null || it.language == filter }
    if (list.isEmpty()) {
        EmptyState("🗣️", "Diário vazio", "Escreva algumas frases no idioma que está aprendendo, anote palavras novas e o tempo praticado.")
    } else {
        val words = list.sumOf { it.wordList.size }
        Text(
            "${list.size} entradas · $words palavras novas · ${hm(list.sumOf { it.minutes })} praticados",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
    list.take(30).forEach { e ->
        AppCard(Modifier.clickable { open = e }, padding = 14) {
            Row {
                Text("${e.language} · ${dayName(today, e.day)}", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                if (e.minutes > 0) Text(hm(e.minutes), style = MaterialTheme.typography.labelLarge)
            }
            if (e.text.isNotBlank()) Text(e.text, style = MaterialTheme.typography.bodyLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
            if (e.wordList.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("📌 " + e.wordList.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    open?.let { e ->
        LanguageSheet(e, today, langs, onSave = vm::saveLanguageEntry, onDelete = if (e.id == 0L) null else vm::deleteLanguageEntry, onDismiss = { open = null })
    }
}

@Composable
private fun LanguageSheet(initial: LanguageEntry, today: Long, langs: List<String>, onSave: (LanguageEntry) -> Unit, onDelete: ((LanguageEntry) -> Unit)?, onDismiss: () -> Unit) {
    var language by rememberSaveable { mutableStateOf(initial.language) }
    var text by rememberSaveable { mutableStateOf(initial.text) }
    var words by rememberSaveable { mutableStateOf(initial.words) }
    var minutes by rememberSaveable { mutableStateOf(initial.minutes.takeIf { it > 0 }?.toString() ?: "") }
    ReadingSheet("Diário de idiomas · ${dayName(today, initial.day)}", onDismiss) {
        val suggestions = (langs + listOf("Inglês", "Espanhol", "Francês", "Italiano", "Alemão", "Japonês")).distinct().take(8)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { l -> FilterChip(selected = language == l, onClick = { language = l }, label = { Text(l) }) }
        }
        OutlinedTextField(language, { language = it.take(30) }, Modifier.fillMaxWidth(), label = { Text("Idioma") }, singleLine = true)
        OutlinedTextField(text, { text = it.take(4000) }, Modifier.fillMaxWidth(), label = { Text("Escreva no idioma: como foi o dia, o que aprendeu…") }, minLines = 4, maxLines = 10)
        OutlinedTextField(
            words, { words = it.take(2000) }, Modifier.fillMaxWidth(), label = { Text("Palavras novas (uma por linha: palavra = tradução)") }, minLines = 2, maxLines = 6,
        )
        NumberField(minutes, { minutes = it }, "Minutos praticados (app, aula, série…)", Modifier.fillMaxWidth(), suffix = "min")
        SaveRow(
            onDelete = onDelete?.let { d -> { d(initial); onDismiss() } },
            enabled = language.isNotBlank() && (text.isNotBlank() || words.isNotBlank() || (minutes.toIntOrNull() ?: 0) > 0),
        ) {
            onSave(initial.copy(language = language, text = text, words = words, minutes = minutes.toIntOrNull() ?: 0))
            onDismiss()
        }
    }
}

/** Cartão em Hoje quando há flashcards para revisar. */
@Composable
fun StudyTodayCard(state: AppState, onReview: () -> Unit, onOpen: () -> Unit) {
    val due = Study.due(state.cards, state.today).size
    AppCard(Modifier.clickable(onClick = onOpen), padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🗂️", fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (due == 1) "1 flashcard para revisar" else "$due flashcards para revisar", style = MaterialTheme.typography.titleSmall)
                Text("Alguns minutos mantêm tudo fresco", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
            TextButton(onClick = onReview) { Text("Revisar") }
        }
    }
}
