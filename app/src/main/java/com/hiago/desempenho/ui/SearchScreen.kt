package com.hiago.desempenho.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.data.GlobalSearch
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Busca global: itens, livros e destaques, diário, dinheiro, tarefas e estudos. */
@Composable
fun SearchScreen(state: AppState, onOpen: (GlobalSearch.Target) -> Unit, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val hits by produceState(emptyList<GlobalSearch.Hit>(), query, state) {
        delay(150) // espera a pessoa parar de digitar
        value = withContext(Dispatchers.Default) {
            GlobalSearch.search(
                query,
                GlobalSearch.Input(
                    areas = state.areas, items = state.items + state.archived, books = state.books, bookNotes = state.bookNotes,
                    reviews = state.reviews, notes = state.notes.values, moods = state.moods, gratitude = state.gratitude,
                    control = state.control, practices = state.practices, money = state.money, moneyCategories = state.moneyCategories,
                    tasks = state.tasks, projects = state.projects, courses = state.courses, decks = state.decks, cards = state.cards,
                ),
            )
        }
    }
    val groups = hits.groupBy { it.group }
    val secondary = DesempenhoTheme.colors.textSecondary

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f).focusRequester(focus),
                placeholder = { Text("Buscar em todo o app") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
            )
            TextButton(onClick = onClose) { Text("Fechar") }
        }
        val summary = when {
            query.trim().length < 2 -> "Itens, livros e destaques, diário, dinheiro, tarefas e estudos."
            hits.isEmpty() -> "Nada encontrado para \"${query.trim()}\"."
            else -> "${hits.size} ${if (hits.size == 1) "resultado" else "resultados"} em ${groups.size} ${if (groups.size == 1) "lugar" else "lugares"}"
        }
        Text(summary, style = MaterialTheme.typography.bodySmall, color = secondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            groups.forEach { (group, list) ->
                item(key = "h-${group.name}") {
                    Text(
                        group.label.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = secondary,
                        modifier = Modifier.padding(top = 10.dp, start = 4.dp),
                    )
                }
                item(key = "g-${group.name}") {
                    AppCard(padding = 0) {
                        list.forEachIndexed { i, h ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onOpen(h.target) }.padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(h.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = listOfNotNull(
                                    h.amount?.let { (if (it < 0) "−" else "+") + fmtMoney(kotlin.math.abs(it)) },
                                    h.day?.let(::shortDate),
                                    h.subtitle.ifBlank { null },
                                ).joinToString(" · ")
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
