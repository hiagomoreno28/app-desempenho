package com.hiago.desempenho.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hiago.desempenho.data.Habit
import com.hiago.desempenho.data.HabitColors
import com.hiago.desempenho.ui.components.itemColor

private val HabitIcons = listOf("✅", "💧", "📚", "🏃", "🏋️", "🧘", "😴", "🥗", "✍️", "🎯", "💰", "🎸", "🧹", "💊", "📵", "🙏")

/** Criar (initial = null) ou editar um hábito. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(
    initial: Habit?,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, color: Long) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: HabitIcons.first()) }
    var color by remember { mutableLongStateOf(initial?.color ?: HabitColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo hábito" else "Editar hábito") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nome") },
                    placeholder = { Text("Ex.: Beber 2 L de água") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Text("Ícone", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in HabitIcons) {
                        val selected = i == icon
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) itemColor(color).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { icon = i },
                            contentAlignment = Alignment.Center,
                        ) { Text(i, fontSize = 18.sp) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Cor", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in HabitColors) {
                        val selected = c == color
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(itemColor(c))
                                .border(3.dp, if (selected) MaterialTheme.colorScheme.onSurface else itemColor(c), CircleShape)
                                .clickable { color = c },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, icon, color) }, enabled = name.isNotBlank()) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
