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
import com.hiago.desempenho.ui.stoic.ReviewSheet
import com.hiago.desempenho.ui.stoic.ReviewsList
import com.hiago.desempenho.data.Review
import com.hiago.desempenho.data.ControlNote
import com.hiago.desempenho.ui.stoic.ControlList
import com.hiago.desempenho.ui.stoic.ControlSheet
import com.hiago.desempenho.data.ReviewKind
import androidx.compose.runtime.remember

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
    onSaveReview: (Review) -> Unit,
    onSaveControl: (ControlNote) -> Unit,
    onDeleteControl: (ControlNote) -> Unit,
    modifier: Modifier = Modifier,
    tab: DiaryTab = DiaryTab.Revisoes,
    onTab: (DiaryTab) -> Unit = {},
) {
    var open by remember { mutableStateOf<Review?>(null) }
    var control by remember { mutableStateOf<ControlNote?>(null) }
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
                FilterChip(selected = tab == t, onClick = { onTab(t) }, label = { Text(t.label) })
            }
        }
        when (tab) {
            DiaryTab.Revisoes -> if (state.reviews.isEmpty()) {
                EmptyState(
                    emoji = "🌅",
                    title = "Nenhuma revisão ainda",
                    text = "Em Hoje: de manhã, a intenção e o obstáculo do dia; à noite, o que fiz bem, onde errei e o que faltou.",
                )
            } else {
                ReviewsList(state.reviews, state.today) { open = it }
            }
            DiaryTab.Controle -> ControlList(
                state.control,
                onNew = { control = ControlNote(day = state.today, text = "") },
                onOpen = { control = it },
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
    control?.let { c ->
        ControlSheet(
            initial = c,
            onSave = onSaveControl,
            onDelete = if (c.id != 0L) onDeleteControl else null,
            onDismiss = { control = null },
        )
    }
    open?.let { r ->
        ReviewSheet(
            day = r.day,
            kind = r.kind,
            initial = r,
            morning = state.review(r.day, ReviewKind.Morning),
            onSave = onSaveReview,
            onControl = null,
            onDismiss = { open = null },
        )
    }
}
