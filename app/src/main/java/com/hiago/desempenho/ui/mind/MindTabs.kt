@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.mind

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.hiago.desempenho.data.Counting
import com.hiago.desempenho.ui.components.CountInRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.BreathKind
import com.hiago.desempenho.data.BreathSession
import com.hiago.desempenho.data.Gratitude
import com.hiago.desempenho.data.Mind
import com.hiago.desempenho.data.MoodLog
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.components.weekdayLetter
import com.hiago.desempenho.ui.reading.ReadingSheet
import com.hiago.desempenho.ui.reading.SaveRow
import com.hiago.desempenho.ui.theme.DesempenhoTheme

private fun dayName(today: Long, day: Long) = when (day) { today -> "Hoje"; today - 1 -> "Ontem"; else -> shortDate(day) }

/** Os 5 emojis do humor; o escolhido fica destacado. */
@Composable
fun MoodPicker(selected: Int?, onPick: (Int) -> Unit, modifier: Modifier = Modifier, size: Int = 44) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (m in 1..5) {
            val sel = selected == m
            Box(
                Modifier
                    .size(size.dp)
                    .clip(CircleShape)
                    .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClickLabel = Mind.label(m)) { onPick(m) },
                contentAlignment = Alignment.Center,
            ) {
                Text(Mind.emoji(m), fontSize = (size * 0.5f).sp, modifier = Modifier.padding(2.dp))
            }
        }
    }
}

/** Cartão em Hoje: humor do dia e gratidão rápida. */
@Composable
fun MindTodayCard(state: AppState, onMood: (Int) -> Unit, onGratitude: (String) -> Unit, onOpen: () -> Unit) {
    val colors = DesempenhoTheme.colors
    val mood = state.moodOn(state.today)
    val grateful = state.gratitudeOn(state.today)
    var text by rememberSaveable { mutableStateOf("") }
    AppCard(padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (mood == null) "Como você está hoje?" else "Hoje: ${Mind.label(mood.mood).lowercase()}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onOpen) { Text("Ver") }
        }
        MoodPicker(mood?.mood, onMood, size = 40)
        Spacer(Modifier.height(10.dp))
        grateful.forEach { g ->
            Text("🙏 ${g.text}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
        }
        if (grateful.size < 3) {
            fun send() { if (text.isNotBlank()) { onGratitude(text); text = "" } }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(200) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(if (grateful.isEmpty()) "Hoje sou grato por…" else "Mais uma coisa boa…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { send() }),
                trailingIcon = {
                    IconButton(onClick = { send() }, enabled = text.isNotBlank()) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Anotar gratidão")
                    }
                },
            )
        } else {
            Text("Três coisas boas anotadas hoje ✓", style = MaterialTheme.typography.bodySmall, color = colors.better)
        }
    }
}

/** Diário › Humor: histórico, médias e o humor cruzado com os hábitos. */
@Composable
fun MoodTab(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    var open by remember { mutableStateOf<MoodLog?>(null) }
    AppCard {
        Text("Como você está hoje?", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        MoodPicker(state.moodOn(today)?.mood, { vm.saveMood(today, it) })
        TextButton(onClick = { open = state.moodOn(today) ?: MoodLog(today, 3) }) { Text("Anotar o porquê") }
    }
    if (state.moods.isEmpty()) {
        EmptyState("🙂", "Nenhum humor registrado", "Escolha um emoji por dia. Com algumas semanas, o app mostra quais hábitos andam junto com os dias bons.")
        open?.let { MoodSheet(it, today, onSave = { m -> vm.saveMood(m.day, m.mood, m.note) }, onDelete = null, onDismiss = { open = null }) }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile(label = "7 dias", value = Mind.average(state.moods, today - 6, today)?.let { fmt(it) } ?: "—", modifier = Modifier.weight(1f))
        StatTile(label = "30 dias", value = Mind.average(state.moods, today - 29, today)?.let { fmt(it) } ?: "—", modifier = Modifier.weight(1f))
        StatTile(label = "Registros", value = state.moods.size.toString(), modifier = Modifier.weight(1f))
    }
    AppCard {
        SectionHeader("Últimas 4 semanas")
        val days = (27 downTo 0).map { today - it }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                week.forEach { d ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(state.moodOn(d)?.let { Mind.emoji(it.mood) } ?: "·", fontSize = 20.sp, color = colors.textSecondary)
                        Text(weekdayLetter(d), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
    val links = Mind.links(state.moods, state.items, state.entries)
    AppCard {
        SectionHeader("Humor × hábitos")
        if (links.isEmpty()) {
            Text(
                "Aparece quando houver pelo menos ${Mind.MIN_DAYS_EACH} dias com humor em que o hábito foi feito e ${Mind.MIN_DAYS_EACH} em que não foi.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        } else {
            links.take(6).forEach { l ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(l.item.icon, fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.item.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Com: ${fmt(l.withMood)} (${diasText(l.daysWith)}) · sem: ${fmt(l.withoutMood)} (${diasText(l.daysWithout)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Text(
                        (if (l.diff >= 0) "+" else "") + fmt(l.diff),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (l.diff >= 0.25) colors.better else if (l.diff <= -0.25) colors.worse else colors.textSecondary,
                    )
                }
            }
            Text("Diferença no humor médio (1 a 5). Mostra o que anda junto, não prova causa.", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }
    state.moods.take(30).forEach { m ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = m }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(Mind.emoji(m.mood), fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(dayName(today, m.day), style = MaterialTheme.typography.bodyLarge)
                if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
    open?.let { m ->
        MoodSheet(m, today, onSave = { vm.saveMood(it.day, it.mood, it.note) }, onDelete = if (state.moodOn(m.day) != null) { x -> vm.saveMood(x.day, 0) } else null, onDismiss = { open = null })
    }
}

@Composable
private fun MoodSheet(initial: MoodLog, today: Long, onSave: (MoodLog) -> Unit, onDelete: ((MoodLog) -> Unit)?, onDismiss: () -> Unit) {
    var mood by rememberSaveable { mutableIntStateOf(initial.mood) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    ReadingSheet("Humor · ${dayName(today, initial.day)}", onDismiss) {
        MoodPicker(mood, { mood = it })
        OutlinedTextField(note, { note = it.take(300) }, Modifier.fillMaxWidth(), label = { Text("Por quê? (opcional)") }, minLines = 2, maxLines = 4)
        SaveRow(onDelete = onDelete?.let { d -> { d(initial); onDismiss() } }, enabled = mood in 1..5) {
            onSave(initial.copy(mood = mood, note = note))
            onDismiss()
        }
    }
}

/** Diário › Gratidão: anotar, sequência e uma lembrança antiga. */
@Composable
fun GratitudeTab(state: AppState, vm: MainViewModel) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    var text by rememberSaveable { mutableStateOf("") }
    var open by remember { mutableStateOf<Gratitude?>(null) }
    val days = state.gratitude.map { it.day }.toSet()
    val streak = Mind.gratitudeStreak(days, today)
    fun send() { if (text.isNotBlank()) { vm.saveGratitude(Gratitude(day = today, text = text)); text = "" } }
    AppCard {
        Text("Três coisas boas de hoje", style = MaterialTheme.typography.titleSmall)
        Text(
            if (streak > 0) "${diasText(streak)} seguidos anotando" else "Pequenas valem: um café, uma conversa, um treino.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(200) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Hoje sou grato por…") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { send() }),
            trailingIcon = { IconButton(onClick = { send() }, enabled = text.isNotBlank()) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Anotar") } },
        )
    }
    val old = remember(state.gratitude.size, today) { state.gratitude.filter { it.day <= today - 30 }.randomOrNull() }
    if (old != null) {
        AppCard {
            Text("Lembrança de ${shortDate(old.day)}", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Text("🙏 ${old.text}", style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (state.gratitude.isEmpty()) {
        EmptyState("🙏", "Nada anotado ainda", "Anote uma coisa boa por dia aqui ou no cartão de Hoje.")
    }
    state.gratitude.groupBy { it.day }.entries.take(30).forEach { (day, list) ->
        Text(dayName(today, day), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary, modifier = Modifier.padding(top = 4.dp))
        list.forEach { g ->
            Text(
                "🙏 ${g.text}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = g }.padding(vertical = 6.dp),
            )
        }
    }
    open?.let { g ->
        var t by rememberSaveable(g.id) { mutableStateOf(g.text) }
        ReadingSheet("Gratidão · ${dayName(today, g.day)}", onDismiss = { open = null }) {
            OutlinedTextField(t, { t = it.take(200) }, Modifier.fillMaxWidth(), maxLines = 3)
            SaveRow(onDelete = { vm.deleteGratitude(g); open = null }, enabled = t.isNotBlank()) {
                vm.saveGratitude(g.copy(text = t))
                open = null
            }
        }
    }
}

/** Diário › Respirar: escolher prática e duração, e o histórico. */
@Composable
fun BreathTab(state: AppState, vm: MainViewModel, onStart: (BreathKind, Int) -> Unit) {
    val colors = DesempenhoTheme.colors
    val today = state.today
    var minutes by rememberSaveable { mutableIntStateOf(5) }
    val week = state.breath.filter { it.day > today - 7 }.sumOf { it.seconds } / 60
    Text(
        if (week > 0) "$week min nos últimos 7 dias" else "Alguns minutos já mudam o dia.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1, 3, 5, 10, 15, 20).forEach { m -> FilterChip(selected = minutes == m, onClick = { minutes = m }, label = { Text("$m min") }) }
    }
    var countItem by remember(state.items) { mutableStateOf(vm.countItemFor(Counting.Kind.Breath)) }
    CountInRow(Counting.options(state.items, Counting.Kind.Breath), countItem, { countItem = it; vm.setCountItem(Counting.Kind.Breath, it) })
    BreathKind.entries.forEach { k ->
        AppCard(Modifier.clickable { onStart(k, minutes) }, padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(k.emoji, fontSize = 24.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(k.label, style = MaterialTheme.typography.titleSmall)
                    Text(k.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Text("$minutes min", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    if (state.breath.isNotEmpty()) {
        SectionHeader("Histórico")
        var del by remember { mutableStateOf<BreathSession?>(null) }
        state.breath.take(20).forEach { b ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { del = b }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(b.kind.emoji, fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text("${dayName(today, b.day)} · ${b.kind.label}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text("${(b.seconds + 30) / 60} min", style = MaterialTheme.typography.titleSmall)
            }
        }
        del?.let { b ->
            ReadingSheet("${b.kind.label} · ${dayName(today, b.day)}", onDismiss = { del = null }) {
                Text("${(b.seconds + 30) / 60} minutos.", style = MaterialTheme.typography.bodyLarge)
                SaveRow(onDelete = { vm.deleteBreath(b); del = null }, enabled = true, saveText = "Fechar") { del = null }
            }
        }
    }
}
