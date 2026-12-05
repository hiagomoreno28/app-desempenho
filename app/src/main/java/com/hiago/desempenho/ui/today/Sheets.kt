@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.DayNote
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.ui.ItemText
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** "7,5" ou "7.5" → 7.5; vazio → null. */
fun parseNumber(s: String): Double? = s.trim().replace(".", "").replace(',', '.').let {
    // "1.234,5" vira "1234.5"; "7.5" (sem vírgula) vira "75" pela linha acima, então trata à parte
    if (s.contains(',')) it.toDoubleOrNull() else s.trim().toDoubleOrNull()
}

private fun numberText(v: Double?): String = v?.let { fmt(it, 2).replace(".", "") } ?: ""

/**
 * Folha "Lançar valor": teclado numérico, atalhos (contador) e "Repetir último" (número).
 * Salva ao tocar em Salvar ou no Enter; "Limpar" apaga o valor do dia.
 */
@Composable
fun ValueSheet(
    item: Item,
    day: Long,
    current: Double?,
    last: Double?,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf(numberText(current)) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val save = { onSave(parseNumber(text)) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
        ) {
            Text("${item.icon}  ${item.name}", style = MaterialTheme.typography.titleLarge)
            Text(shortDate(day), style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { v -> text = v.filter { it.isDigit() || it == ',' || it == '.' }.take(12) },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                textStyle = MaterialTheme.typography.headlineMedium,
                suffix = { if (item.unit.isNotBlank()) Text(item.unit) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )
            val shortcuts = if (item.type == ItemType.Counter) item.shortcutValues else emptyList()
            if (shortcuts.isNotEmpty() || last != null) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (last != null && item.type == ItemType.Number) {
                        AssistChip(
                            onClick = { onSave(last) },
                            label = { Text("Repetir último: ${ItemText.value(item, last)}") },
                        )
                    }
                    shortcuts.forEach { v ->
                        SuggestionChip(onClick = { onSave(v) }, label = { Text(ItemText.value(item, v) ?: "") })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (current != null) TextButton(onClick = { onSave(null) }) { Text("Limpar") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Button(onClick = save) { Text("Salvar") }
            }
        }
    }
}

/** Nota do dia: três perguntas curtas e um texto livre, tudo opcional. Salva ao fechar. */
@Composable
fun DayNoteSheet(note: DayNote, onSave: (DayNote) -> Unit, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var energy by remember { mutableStateOf(note.energy) }
    var drain by remember { mutableStateOf(note.drain) }
    var tomorrow by remember { mutableStateOf(note.tomorrow) }
    var free by remember { mutableStateOf(note.free) }
    val close = {
        onSave(note.copy(energy = energy.trim(), drain = drain.trim(), tomorrow = tomorrow.trim(), free = free.trim()))
        onDismiss()
    }
    ModalBottomSheet(onDismissRequest = close, sheetState = state) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Nota do dia", style = MaterialTheme.typography.titleLarge)
            Text(
                "${shortDate(note.day)} · tudo opcional",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            OutlinedTextField(energy, { energy = it }, Modifier.fillMaxWidth(), label = { Text("O que me deu energia?") })
            OutlinedTextField(drain, { drain = it }, Modifier.fillMaxWidth(), label = { Text("O que me esgotou?") })
            OutlinedTextField(tomorrow, { tomorrow = it }, Modifier.fillMaxWidth(), label = { Text("O que importa amanhã?") })
            OutlinedTextField(free, { free = it }, Modifier.fillMaxWidth(), label = { Text("Anotações") }, minLines = 2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = close) { Text("Pronto") }
            }
        }
    }
}

/** Nota de um registro (toque longo › Nota). */
@Composable
fun EntryNoteSheet(item: Item, day: Long, note: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf(note) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("${item.icon}  ${item.name}", style = MaterialTheme.typography.titleLarge)
            Text(shortDate(day), style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Nota") }, minLines = 2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancelar") }
                Button(onClick = { onSave(text); onDismiss() }) { Text("Salvar") }
            }
        }
    }
}
