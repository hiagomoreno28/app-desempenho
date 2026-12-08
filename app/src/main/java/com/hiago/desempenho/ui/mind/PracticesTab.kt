@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.mind

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.DiarySearch
import com.hiago.desempenho.data.Practices
import com.hiago.desempenho.data.StoicPractice
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme

private fun meta(e: Practices.Exercise) = listOfNotNull(e.minutes?.let { "$it min" }, e.moment).joinToString(" · ")

/** Práticas estoicas: a do dia em destaque e a biblioteca, com o que ficou de cada vez. */
@Composable
fun PracticesTab(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    var doing by remember { mutableStateOf<Practices.Exercise?>(null) }
    val today = Practices.ofDay(state.today, state.practices)
    val doneToday = state.practices.filter { it.day == state.today }
    AppCard(padding = 14) {
        Text("PRÁTICA DO DIA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(today.name, style = MaterialTheme.typography.titleMedium)
        Text(today.how, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.size(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val n = Practices.timesDone(today.key, state.practices)
            Text(
                listOfNotNull(meta(today), if (n > 0) "feita ${if (n == 1) "1 vez" else "$n vezes"}" else null).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (doneToday.any { it.exercise == today.key }) {
                Text("feita hoje", style = MaterialTheme.typography.labelLarge, color = colors.better)
            } else {
                Button(onClick = { doing = today }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Fazer agora") }
            }
        }
    }
    SectionHeader("Biblioteca · ${Practices.all.size} exercícios")
    Practices.all.forEach { e ->
        val n = Practices.timesDone(e.key, state.practices)
        AppCard(Modifier.clip(RoundedCornerShape(16.dp)).clickable { doing = e }, padding = 12) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.name, style = MaterialTheme.typography.bodyLarge)
                    Text(meta(e), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                if (n > 0) Text("${n}×", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            }
        }
    }
    val withNotes = state.practices.filter { it.note.isNotBlank() }.take(10)
    if (withNotes.isNotEmpty()) {
        SectionHeader("O que ficou")
        withNotes.forEach { p ->
            AppCard(padding = 12) {
                Text("${Practices.byKey(p.exercise)?.name ?: "Prática"} · ${shortDate(p.day)}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(p.note, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    doing?.let { e ->
        PracticeSheet(e, onSave = { note -> vm.savePractice(StoicPractice(day = state.today, exercise = e.key, note = note)); doing = null }, onDismiss = { doing = null })
    }
}

@Composable
private fun PracticeSheet(e: Practices.Exercise, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(e.name, style = MaterialTheme.typography.titleLarge)
            Text(meta(e), style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            Text(e.how, style = MaterialTheme.typography.bodyLarge)
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("O que ficou (opcional)") }, minLines = 3, maxLines = 8)
            Row {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Fechar") }
                Spacer(Modifier.weight(1f))
                Button(onClick = { onSave(note) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Marcar como feita") }
            }
        }
    }
}

/** Busca no diário: revisões, notas, humor, gratidão, controle e práticas, com filtro de humor. */
@Composable
fun DiarySearchTab(state: AppState) {
    val colors = DesempenhoTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(DiarySearch.MoodFilter.All) }
    OutlinedTextField(
        query, { query = it }, Modifier.fillMaxWidth(),
        placeholder = { Text("Buscar no diário") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Humor:", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        DiarySearch.MoodFilter.entries.forEach { f ->
            FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) }, modifier = Modifier.heightIn(min = 48.dp))
        }
    }
    val hits = remember(query, filter, state.reviews, state.notes, state.moods, state.gratitude, state.control, state.practices) {
        if (query.isBlank() && filter == DiarySearch.MoodFilter.All) emptyList()
        else DiarySearch.search(query, filter, state.reviews, state.notes.values, state.moods, state.gratitude, state.control, state.practices)
    }
    if (query.isBlank() && filter == DiarySearch.MoodFilter.All) {
        Text(
            "Digite uma palavra ou escolha um humor para ver os dias parecidos.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        return
    }
    if (hits.isEmpty()) {
        Text("Nada encontrado.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        return
    }
    Text(if (hits.size == 1) "1 resultado" else "${hits.size} resultados", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
    hits.forEach { h ->
        AppCard(padding = 12) {
            Text(
                listOfNotNull(shortDate(h.day), h.mood?.let { "humor $it" }, h.source).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Text(h.snippet, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
