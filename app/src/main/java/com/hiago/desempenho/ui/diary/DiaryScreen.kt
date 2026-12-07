package com.hiago.desempenho.ui.diary

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.SettingsButton
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.ui.stoic.QuoteCard

/** Abas internas do Diário. */
enum class DiaryTab(val label: String) { Revisoes("Revisões"), Controle("Controle"), Frases("Frases"), Memento("Memento mori") }

/**
 * Aba Diário: revisões da manhã e da noite, dicotomia do controle, frases favoritas e
 * memento mori. Cada parte chega num PR; por enquanto as que faltam mostram o que vem.
 */
@Composable
fun DiaryScreen(
    state: AppState,
    onSettings: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableStateOf(DiaryTab.Revisoes) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(top = 8.dp)) {
                Text("Diário", style = MaterialTheme.typography.titleLarge)
                Text("revisões, controle e frases", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
            SettingsButton(onSettings)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DiaryTab.entries.forEach { t ->
                FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t.label) })
            }
        }
        when (tab) {
            DiaryTab.Revisoes -> EmptyState(
                emoji = "🌅",
                title = "Revisões da manhã e da noite",
                text = "De manhã: intenção do dia e o obstáculo que pode aparecer. À noite: o que fiz bem, onde errei e o que faltou. Chega na próxima atualização.",
            )
            DiaryTab.Controle -> EmptyState(
                emoji = "⚖️",
                title = "Dicotomia do controle",
                text = "Anote o que te incomoda e separe o que depende de você do que não depende.",
            )
            DiaryTab.Frases -> {
                val favs = state.favorites.mapNotNull { Stoic.quote(it.quoteId) }
                if (favs.isEmpty()) {
                    EmptyState(
                        emoji = "📜",
                        title = "Nenhuma frase salva",
                        text = "Toque no coração da citação do dia, em Hoje, para guardar aqui.",
                    )
                } else {
                    favs.forEach { q -> QuoteCard(q, null, favorite = true, onToggle = { onToggleFavorite(q.id) }) }
                }
            }
            DiaryTab.Memento -> EmptyState(
                emoji = "⏳",
                title = "Memento mori",
                text = "A grade com as semanas da sua vida: as que passaram e as que ainda vêm.",
            )
        }
    }
}
