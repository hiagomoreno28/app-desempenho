package com.hiago.desempenho.ui.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.NextAction
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Minuto do dia que se atualiza sozinho a cada virada de minuto. */
@Composable
internal fun rememberMinute(): Int {
    var minute by remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalTime.now()
            minute = now.hour * 60 + now.minute
            delay((60 - now.second) * 1000L)
        }
    }
    return minute
}

/** "Próxima ação": uma coisa só, com o botão que resolve e o que vem depois. */
@Composable
internal fun NextActionCard(actions: List<NextAction.Action>, onAct: (NextAction.Action) -> Unit) {
    val first = actions.firstOrNull() ?: return
    val colors = DesempenhoTheme.colors
    AppCard(padding = 14) {
        Text("Próxima ação", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(first.title, style = MaterialTheme.typography.titleMedium)
                Text(first.detail, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Spacer(Modifier.size(12.dp))
            Button(onClick = { onAct(first) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(first.button) }
        }
        actions.getOrNull(1)?.let { next ->
            Spacer(Modifier.size(6.dp))
            Text("Depois: ${next.title}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}
