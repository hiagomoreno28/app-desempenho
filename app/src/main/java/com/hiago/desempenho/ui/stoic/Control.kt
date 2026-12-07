package com.hiago.desempenho.ui.stoic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.ControlNote
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Diário › Controle: botão para anotar e a lista do que incomodou, em duas colunas. */
@Composable
fun ControlList(notes: List<ControlNote>, onNew: () -> Unit, onOpen: (ControlNote) -> Unit) {
    Text(
        "“Algumas coisas dependem de nós, outras não.” Epicteto, Manual 1",
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
        color = DesempenhoTheme.colors.textSecondary,
    )
    Button(onClick = onNew, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Anotar o que está incomodando") }
    notes.forEach { n -> ControlCard(n) { onOpen(n) } }
}

@Composable
private fun ControlCard(n: ControlNote, onClick: () -> Unit) {
    val colors = DesempenhoTheme.colors
    AppCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row {
            Text(n.text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(shortDate(n.day), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.size(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                Modifier.weight(1f).background(colors.better.copy(alpha = 0.14f), RoundedCornerShape(12.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Depende de mim", style = MaterialTheme.typography.labelMedium, color = colors.better)
                Text(n.mine.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium)
            }
            Column(
                Modifier.weight(1f).background(colors.track, RoundedCornerShape(12.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Não depende", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(n.notMine.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Folha para anotar ou editar: o que incomoda, o que depende de mim e o que não depende. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlSheet(initial: ControlNote, onSave: (ControlNote) -> Unit, onDelete: ((ControlNote) -> Unit)?, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by rememberSaveable { mutableStateOf(initial.text) }
    var mine by rememberSaveable { mutableStateOf(initial.mine) }
    var notMine by rememberSaveable { mutableStateOf(initial.notMine) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Dicotomia do controle", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("O que está te incomodando?") }, maxLines = 3)
            OutlinedTextField(mine, { mine = it }, Modifier.fillMaxWidth(), label = { Text("O que depende de mim") }, minLines = 2, maxLines = 5)
            OutlinedTextField(notMine, { notMine = it }, Modifier.fillMaxWidth(), label = { Text("O que não depende de mim") }, minLines = 2, maxLines = 5)
            Text(
                "Ponha energia só na primeira coluna. A segunda é para aceitar.",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
            )
            Row(Modifier.fillMaxWidth()) {
                if (onDelete != null) {
                    TextButton(onClick = { onDelete(initial); onDismiss() }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onSave(initial.copy(text = text, mine = mine, notMine = notMine)); onDismiss() },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Salvar") }
            }
        }
    }
}
