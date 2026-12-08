@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.study

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Card
import com.hiago.desempenho.data.Study
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.reading.ReadingSheet
import com.hiago.desempenho.ui.reading.SaveRow
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/**
 * Revisão de flashcards: mostra a frente, toque para ver o verso e responda como foi.
 * A fila é tirada uma vez ao abrir; o "Errei" volta para o fim da fila de hoje.
 */
@Composable
fun ReviewScreen(state: AppState, vm: MainViewModel, deckId: Long?, onBack: () -> Unit) {
    val today = state.today
    var queue by remember { mutableStateOf(Study.due(state.cards, today, deckId).map { it.id }) }
    var shown by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableIntStateOf(0) }
    val colors = DesempenhoTheme.colors
    val current = queue.firstOrNull()?.let { id -> state.cards.firstOrNull { it.id == id } }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.deck(deckId)?.name ?: "Revisão") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
                actions = { Text("${queue.size} restam", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 16.dp)) },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (current == null) {
                EmptyState("🎉", "Revisão feita", if (done > 0) "$done cartões revisados. Os próximos voltam no dia certo." else "Nada para revisar agora.", action = "Voltar", onAction = onBack)
                return@Column
            }
            Surface(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).clickable { shown = true },
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(current.front, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    if (shown) {
                        Spacer(Modifier.height(24.dp))
                        Text(current.back, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    } else {
                        Spacer(Modifier.height(24.dp))
                        Text("Toque para ver a resposta", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
            if (shown) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Study.Grade.entries.forEach { g ->
                        val button = @Composable {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(g.label, maxLines = 1)
                                Text(Study.preview(current, g, today), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        val onClick = {
                            vm.answerCard(current, g)
                            shown = false
                            done++
                            queue = if (g == Study.Grade.Again) queue.drop(1) + current.id else queue.drop(1)
                        }
                        if (g == Study.Grade.Good) {
                            Button(onClick = onClick, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { button() }
                        } else {
                            OutlinedButton(
                                onClick = onClick,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(4.dp),
                                colors = if (g == Study.Grade.Again) ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error) else ButtonDefaults.outlinedButtonColors(),
                            ) { button() }
                        }
                    }
                }
            } else {
                Button(onClick = { shown = true }, modifier = Modifier.fillMaxWidth()) { Text("Mostrar resposta") }
            }
        }
    }
}

/** Baralho: lista de cartões, adicionar, editar e revisar. */
@Composable
fun DeckScreen(state: AppState, vm: MainViewModel, deckId: Long, onReview: (Long) -> Unit, onBack: () -> Unit) {
    val deck = state.deck(deckId)
    if (deck == null) {
        androidx.compose.runtime.LaunchedEffect(state.loaded) { if (state.loaded) onBack() }
        return
    }
    val today = state.today
    val colors = DesempenhoTheme.colors
    var card by remember { mutableStateOf<Card?>(null) }
    var editDeck by remember { mutableStateOf(false) }
    val cards = state.cards.filter { it.deckId == deckId }.sortedBy { it.dueDay }
    val due = cards.count { it.dueDay <= today }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(deck.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
                actions = { TextButton(onClick = { editDeck = true }) { Text("Editar") } },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { card = Card(deckId = deckId, front = "", back = "", dueDay = today, createdDay = today) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Novo cartão")
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "topo") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${cards.size} cartões · ${Study.mature(cards)} aprendidos · $due para hoje", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    if (due > 0) Button(onClick = { onReview(deckId) }, modifier = Modifier.fillMaxWidth()) { Text("Revisar $due") }
                    if (cards.isEmpty()) EmptyState("🃏", "Baralho vazio", "Toque no + para criar cartões: pergunta na frente, resposta no verso.")
                }
            }
            items(cards, key = { it.id }) { c ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { card = c }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(c.front, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(c.back, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        if (c.dueDay <= today) "hoje" else shortDate(c.dueDay),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (c.dueDay <= today) MaterialTheme.colorScheme.primary else colors.textSecondary,
                    )
                }
            }
        }
    }
    card?.let { c -> CardSheet(c, onSave = vm::saveCard, onDelete = if (c.id == 0L) null else vm::deleteCard, onDismiss = { card = null }) }
    if (editDeck) DeckSheet(deck, onSave = vm::saveDeck, onDelete = { vm.deleteDeck(it); onBack() }, onDismiss = { editDeck = false })
}

/** Novo cartão (com "Salvar e próximo") ou editar um. */
@Composable
private fun CardSheet(initial: Card, onSave: (Card) -> Unit, onDelete: ((Card) -> Unit)?, onDismiss: () -> Unit) {
    var front by rememberSaveable { mutableStateOf(initial.front) }
    var back by rememberSaveable { mutableStateOf(initial.back) }
    var added by rememberSaveable { mutableIntStateOf(0) }
    val isNew = initial.id == 0L
    ReadingSheet(if (isNew) "Novo cartão" else "Cartão", onDismiss) {
        OutlinedTextField(
            front, { front = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Frente (pergunta)") }, minLines = 2, maxLines = 5,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        OutlinedTextField(
            back, { back = it.take(1000) }, Modifier.fillMaxWidth(), label = { Text("Verso (resposta)") }, minLines = 2, maxLines = 6,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (isNew) {
            if (added > 0) Text("$added adicionados", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.better)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSave(initial.copy(front = front, back = back)); front = ""; back = ""; added++ },
                    enabled = front.isNotBlank(),
                    modifier = Modifier.weight(1f),
                ) { Text("Salvar e próximo") }
                Button(onClick = { onSave(initial.copy(front = front, back = back)); onDismiss() }, enabled = front.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Text("Salvar")
                }
            }
        } else {
            Text(
                "Volta em ${shortDate(initial.dueDay)} · intervalo de ${Study.span(initial.interval.coerceAtLeast(1))}" + if (initial.lapses > 0) " · errou ${initial.lapses}x" else "",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = front.isNotBlank()) {
                onSave(initial.copy(front = front, back = back))
                onDismiss()
            }
        }
    }
}
