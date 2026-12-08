package com.hiago.desempenho.ui.insights

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.data.Logic
import com.hiago.desempenho.data.WeekPanel
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.theme.DesempenhoTheme

/** Séries do app entre [from] e [to] (sono, foco, humor, gastos...). */
internal fun panelInput(state: AppState, from: Long, to: Long): WeekPanel.Input = WeekPanel.input(
    state.items, state.entries, state.sleep, state.pomodoros, state.sessions, state.moods, state.water, state.money, from, to,
)

/** Painel semanal: cada série desta semana contra os mesmos dias da semana passada. */
@Composable
internal fun WeekPanelCard(state: AppState) {
    val start = Logic.weekStart(state.today)
    val metrics = WeekPanel.metrics(panelInput(state, start - 7, state.today), start, state.today)
    if (metrics.isEmpty()) return
    val colors = DesempenhoTheme.colors
    AppCard(padding = 14) {
        Text("PAINEL SEMANAL · comparado com a semana passada", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Spacer(Modifier.size(8.dp))
        metrics.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { m ->
                    Column(Modifier.weight(1f)) {
                        Text(m.series.label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(m.now?.let { WeekPanel.format(m.series, it) } ?: "—", style = MaterialTheme.typography.titleMedium)
                        val d = m.delta
                        Text(
                            if (d == null) "sem comparação" else if (m.trend == 0) "igual" else WeekPanel.formatDelta(m.series, d),
                            style = MaterialTheme.typography.labelSmall,
                            color = when (m.trend) { 1 -> colors.better; -1 -> colors.worse; else -> colors.textSecondary },
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.size(6.dp))
        Text(WeekPanel.verdict(metrics), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Correlações entre áreas nos últimos 60 dias (só as que aparecem com força). */
@Composable
internal fun CrossAreaCard(state: AppState) {
    val from = state.today - 59
    val links = WeekPanel.links(panelInput(state, from, state.today), from, state.today).take(4)
    if (links.isEmpty()) return
    val colors = DesempenhoTheme.colors
    AppCard(padding = 14) {
        Text("Correlações entre áreas", style = MaterialTheme.typography.titleSmall)
        links.forEach { l ->
            Text("• " + WeekPanel.phrase(l), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.size(6.dp))
        Text(
            "Com base nos últimos 60 dias. Correlação não é causa.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

/** Linha que abre o relatório do mês. */
@Composable
internal fun ReportRow(onOpen: () -> Unit) {
    AppCard(modifier = Modifier.clickable(onClick = onOpen), padding = 0) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Relatório do mês", style = MaterialTheme.typography.bodyLarge)
                Text("PDF ou planilha, para guardar ou compartilhar", style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}
