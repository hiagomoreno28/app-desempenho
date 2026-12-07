package com.hiago.desempenho.ui.stoic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Stoic
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Escolher desafios de desconforto voluntário: viram hábitos Sim/não na área Disciplina, com sequência. */
@Composable
fun ChallengesDialog(existing: Set<String>, onAdd: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    var picked by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Desafios de desconforto") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "“Reserve alguns dias em que se contente com pouco e pergunte-se: era isto que eu temia?” Sêneca, Cartas 18",
                    style = MaterialTheme.typography.bodySmall,
                    color = DesempenhoTheme.colors.textSecondary,
                )
                Stoic.challenges.forEach { c ->
                    val has = c.name in existing
                    val on = has || c.name in picked
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(
                            value = on,
                            enabled = !has,
                            role = Role.Checkbox,
                            onValueChange = { picked = if (it) picked + c.name else picked - c.name },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = on, onCheckedChange = null, enabled = !has)
                        Column(Modifier.weight(1f)) {
                            Text("${c.icon} ${c.name}", style = MaterialTheme.typography.bodyLarge)
                            Text(if (has) "já está em Hoje" else c.text, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(picked); onDismiss() }, enabled = picked.isNotEmpty()) { Text("Adicionar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
