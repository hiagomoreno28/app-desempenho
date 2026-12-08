@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.today

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.DayPeriod
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.Review
import com.hiago.desempenho.data.ReviewKind
import com.hiago.desempenho.data.Slots
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.CheckCircle
import com.hiago.desempenho.ui.components.CheckState
import com.hiago.desempenho.ui.components.itemColor
import com.hiago.desempenho.ui.stoic.QuoteCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/**
 * Rotina da manhã guiada, em 4 passos: a frase do dia, os hábitos da manhã,
 * a intenção (vira a revisão da manhã) e o plano do dia.
 */
@Composable
fun MorningScreen(state: AppState, vm: MainViewModel, onClose: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val saved = state.review(state.today, ReviewKind.Morning)
    var intention by rememberSaveable { mutableStateOf(saved?.intention.orEmpty()) }
    var obstacle by rememberSaveable { mutableStateOf(saved?.obstacle.orEmpty()) }
    var response by rememberSaveable { mutableStateOf(saved?.response.orEmpty()) }
    val titles = listOf("Frase do dia", "Hábitos da manhã", "Intenção", "Plano do dia")
    val last = titles.size - 1

    fun saveIntention() {
        val r = (saved ?: Review(state.today, ReviewKind.Morning)).copy(
            intention = intention.trim(), obstacle = obstacle.trim(), response = response.trim(),
        )
        if (!r.isEmpty || saved != null) vm.saveReview(r)
    }
    fun next() {
        if (step == 2) saveIntention()
        if (step == last) onClose() else step++
    }
    BackHandler { if (step > 0) step-- else onClose() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manhã · ${step + 1} de ${titles.size}") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Fechar") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) TextButton(onClick = { step-- }) { Text("Voltar") }
                Spacer(Modifier.weight(1f))
                if (step in 1 until last) TextButton(onClick = { step++ }) { Text("Pular") }
                Button(onClick = ::next, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (step == last) "Começar o dia" else "Continuar")
                }
            }
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LinearProgressIndicator(
                progress = { (step + 1f) / titles.size },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                trackColor = DesempenhoTheme.colors.track,
                drawStopIndicator = {},
            )
            Text(titles[step], style = MaterialTheme.typography.headlineSmall)
            when (step) {
                0 -> {
                    val q = Stoic.quoteOf(state.today)
                    QuoteCard(q, Stoic.virtueOf(state.today), state.isFavorite(q.id), onToggle = { vm.toggleFavorite(q.id) })
                    Text(
                        "Leia devagar. Qual parte serve para hoje?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                }
                1 -> MorningHabits(state, vm)
                2 -> {
                    Text(
                        "Prever o que pode dar errado tira a força do imprevisto.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                    OutlinedTextField(intention, { intention = it }, Modifier.fillMaxWidth(), label = { Text("Intenção do dia") })
                    OutlinedTextField(obstacle, { obstacle = it }, Modifier.fillMaxWidth(), label = { Text("Obstáculo que pode aparecer") })
                    OutlinedTextField(response, { response = it }, Modifier.fillMaxWidth(), label = { Text("Como vou responder") })
                }
                else -> DayPlan(state, intention)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MorningHabits(state: AppState, vm: MainViewModel) {
    val day = state.today
    val list = state.items.filter {
        it.createdDay <= day && Logic.isScheduled(it, day) && it.dayPeriod == DayPeriod.Morning
    }
    if (list.isEmpty()) {
        Text(
            "Nenhum hábito marcado como da manhã. No editor do item, escolha o período Manhã para ele aparecer aqui.",
            style = MaterialTheme.typography.bodyMedium,
            color = DesempenhoTheme.colors.textSecondary,
        )
        return
    }
    list.forEach { item ->
        val entry = state.entry(item.id, day)
        val done = Logic.isHandled(item, entry)
        AppCard(padding = 12) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.icon, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        ItemText.support(item, state.byDay(item.id), day, day),
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                }
                if (item.type == ItemType.YesNo || item.type == ItemType.Counter) {
                    CheckCircle(
                        state = if (done) CheckState.Done else CheckState.Empty,
                        color = itemColor(item),
                        onClick = { if (done) vm.setDone(item, day, false) else vm.quickComplete(item, day) },
                        label = item.name,
                    )
                } else {
                    Text(if (done) "feito" else "em Hoje", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun DayPlan(state: AppState, intention: String) {
    val day = state.today
    val colors = DesempenhoTheme.colors
    if (intention.isNotBlank()) {
        AppCard(padding = 12) {
            Text("Intenção", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Text(intention.trim(), style = MaterialTheme.typography.bodyLarge)
        }
    }
    val tasks = state.tasks.filter { !it.done && it.dueDay != null && it.dueDay <= day }
        .sortedByDescending { it.important }
    val timed = state.items.filter { it.createdDay <= day && Logic.isScheduled(it, day) && it.slots.isNotBlank() }
        .flatMap { i -> Slots.parse(i.slots).map { s -> s to i } }
        .sortedBy { it.first.start }
    val pending = state.items.count { it.createdDay <= day && Logic.isScheduled(it, day) && !Logic.isHandled(it, state.entry(it.id, day)) }
    AppCard(padding = 12) {
        Text("Hoje", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.size(4.dp))
        Text(
            if (pending == 1) "1 item para fazer" else "$pending itens para fazer",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (tasks.isNotEmpty()) {
            Text(
                if (tasks.size == 1) "1 tarefa para hoje" else "${tasks.size} tarefas para hoje",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    if (timed.isNotEmpty()) {
        AppCard(padding = 12) {
            Text("Horários", style = MaterialTheme.typography.titleSmall)
            timed.forEach { (s, i) ->
                Row(Modifier.padding(top = 6.dp)) {
                    Text("${Slots.hhmm(s.start)}–${Slots.hhmm(s.end)}", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    Spacer(Modifier.size(12.dp))
                    Text("${i.icon} ${i.name}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    if (tasks.isNotEmpty()) {
        AppCard(padding = 12) {
            Text("Tarefas", style = MaterialTheme.typography.titleSmall)
            tasks.take(6).forEach { t ->
                Text(
                    (if (t.important) "★ " else "• ") + t.title + if (t.dueDay!! < day) " (atrasada)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
