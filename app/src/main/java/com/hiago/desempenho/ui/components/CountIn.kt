@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** "Contar no dia em": escolhe o item que recebe os minutos (ou páginas) da atividade, ou nenhum. */
@Composable
fun CountInRow(options: List<Item>, selected: Long?, onSelect: (Long?) -> Unit, hint: String? = null) {
    if (options.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Contar no dia em", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { i ->
                FilterChip(
                    selected = selected == i.id,
                    onClick = { onSelect(i.id) },
                    label = { Text("${i.icon} ${i.name}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Não contar") })
        }
        if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
    }
}
