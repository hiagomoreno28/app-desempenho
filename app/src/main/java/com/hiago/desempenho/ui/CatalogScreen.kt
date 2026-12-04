@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hiago.desempenho.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.ChartKind
import com.hiago.desempenho.ui.components.CheckCircle
import com.hiago.desempenho.ui.components.CheckState
import com.hiago.desempenho.ui.components.DayMark
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.Heatmap
import com.hiago.desempenho.ui.components.InsightCard
import com.hiago.desempenho.ui.components.ItemRow
import com.hiago.desempenho.ui.components.MetricChart
import com.hiago.desempenho.ui.components.Period
import com.hiago.desempenho.ui.components.PeriodSelector
import com.hiago.desempenho.ui.components.ProgressRing
import com.hiago.desempenho.ui.components.RatingDots
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.components.Sparkline
import com.hiago.desempenho.ui.components.StatTile
import com.hiago.desempenho.ui.components.Stepper
import com.hiago.desempenho.ui.components.Strength
import com.hiago.desempenho.ui.components.ValueChip
import com.hiago.desempenho.ui.components.WeekStrip
import com.hiago.desempenho.ui.components.fmt
import com.hiago.desempenho.ui.components.showUndo
import com.hiago.desempenho.ui.theme.AreaPalette
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import com.hiago.desempenho.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Tela interna com todos os componentes; a chave no topo troca entre claro e escuro. */
@Composable
fun CatalogScreen(onBack: () -> Unit) {
    var mode by remember { mutableStateOf(ThemeMode.Light) }
    DesempenhoTheme(mode) {
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Catálogo") },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar") }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { pad ->
            Column(
                Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SingleChoiceSegmentedButtonRow {
                    listOf(ThemeMode.Light, ThemeMode.Dark).forEachIndexed { i, m ->
                        SegmentedButton(
                            selected = mode == m,
                            onClick = { mode = m },
                            shape = SegmentedButtonDefaults.itemShape(i, 2),
                            icon = {},
                        ) { Text(m.label) }
                    }
                }
                Content(onUndo = { scope.launch { snackbar.showUndo("Feito") {} } })
            }
        }
    }
}

@Composable
private fun Content(onUndo: () -> Unit) {
    val today = LocalDate.now().toEpochDay()
    val c = DesempenhoTheme.colors

    SectionHeader("Cores")
    AppCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in 0 until AreaPalette.size) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(c.area(i)))
                    Text(AreaPalette.names[i], style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                Text("Primária", style = MaterialTheme.typography.labelSmall)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(c.better))
                Text("Melhorou", style = MaterialTheme.typography.labelSmall)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(c.worse))
                Text("Piorou", style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    SectionHeader("Tipografia")
    AppCard {
        Text("72", style = MaterialTheme.typography.displaySmall)
        Text("Hoje", style = MaterialTheme.typography.titleLarge)
        SectionHeader("Manhã · 2 de 3")
        Text("Ler 20 páginas", style = MaterialTheme.typography.bodyLarge)
        Text("sequência de 12 dias", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
    }

    SectionHeader("Linhas de item (4 tipos)")
    var done by remember { mutableStateOf(false) }
    var minutes by remember { mutableDoubleStateOf(45.0) }
    var rating by remember { mutableStateOf<Int?>(4) }
    var weight by remember { mutableStateOf<String?>(null) }
    ItemRow("🧘", c.area(0), "Meditar", "sequência de 12 dias", onOpen = {}) {
        CheckCircle(if (done) CheckState.Done else CheckState.Empty, c.area(0), onClick = { done = !done; if (done) onUndo() }, label = "Meditar")
    }
    ItemRow("📚", c.area(2), "Estudo", "${fmt(minutes, 0)} de 240 min na semana", onOpen = {}) {
        Stepper(
            "${fmt(minutes, 0)}",
            onMinus = { minutes = (minutes - 5).coerceAtLeast(0.0) },
            onPlus = { minutes += 5 },
            onValueClick = {},
            color = c.area(2),
            label = "Estudo",
            stepText = "5 minutos",
        )
    }
    ItemRow("⚡", c.area(1), "Produtividade", "nota do dia", onOpen = {}) {
        RatingDots(rating, c.area(1), onChange = { rating = it }, label = "Produtividade")
    }
    ItemRow("⚖️", c.area(0), "Peso", "último: 78,4 kg", onOpen = {}, badge = "FORJA") {
        ValueChip(weight, onClick = { weight = if (weight == null) "78,2 kg" else null }, color = c.area(0), label = "Peso")
    }

    SectionHeader("Círculo Sim/não")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckCircle(CheckState.Empty, c.area(3), onClick = {})
        CheckCircle(CheckState.Done, c.area(3), onClick = {})
        CheckCircle(CheckState.Skipped, c.area(3), onClick = {})
    }

    SectionHeader("Anéis")
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        ProgressRing(0.4f, size = 28.dp)
        ProgressRing(0.66f, size = 56.dp, color = c.area(0))
        ProgressRing(0.72f, size = 140.dp) { Text("72", style = MaterialTheme.typography.displaySmall) }
    }

    SectionHeader("Faixa da semana")
    var sel by remember { mutableStateOf(today) }
    WeekStrip(today, sel, progressOf = { d -> ((d * 37) % 10) / 10f }, onSelect = { sel = it })

    SectionHeader("Calendário")
    AppCard {
        Heatmap(
            today = today,
            color = c.area(4),
            markOf = { d ->
                when ((d * 7 % 5).toInt()) {
                    0, 1 -> DayMark.Done
                    2 -> DayMark.Partial
                    3 -> DayMark.Skipped
                    else -> DayMark.None
                }
            },
            onDayClick = {},
        )
    }

    SectionHeader("Gráficos")
    val sample = listOf(3.0, 5.0, 4.5, 6.0, 2.0, 7.0, 5.5, null, 6.5, 7.5, 6.0, 8.0)
    AppCard {
        MetricChart(sample, listOf("S1", "", "", "S4", "", "", "S7", "", "", "S10", "", "S12"), c.area(2), ChartKind.Bars, goal = 6.0)
    }
    AppCard {
        MetricChart(sample, emptyList(), c.area(1), ChartKind.Line, goal = 5.0)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Sparkline(sample.take(14), c.area(0))
        Text("↑ 12%", color = c.better, style = MaterialTheme.typography.bodySmall)
        Sparkline(sample.reversed(), c.area(3))
        Text("↓ 4%", color = c.worse, style = MaterialTheme.typography.bodySmall)
    }

    SectionHeader("Números")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile("Sequência atual", "12 dias", Modifier.weight(1f))
        StatTile("Variação", "+0,8 h", Modifier.weight(1f), support = "↑ melhor que a semana passada", supportColor = c.better)
    }
    var period by remember { mutableStateOf(Period.D30) }
    PeriodSelector(period, { period = it })

    SectionHeader("Insights")
    InsightCard(
        "Nos dias em que você dorme menos de 6,5 h, sua produtividade no dia seguinte cai em média 1,2 ponto.",
        Strength.Strong, "base: 34 dias", highlight = true,
    )
    InsightCard("Treinar costuma vir junto de mais energia no dia.", Strength.Medium, "base: 28 dias")

    SectionHeader("Estado vazio e desfazer")
    AppCard {
        EmptyState("🌱", "Esta área ainda não tem itens", "Adicione o primeiro item para acompanhar.", action = "Adicionar item")
    }
    Button(onClick = onUndo) { Text("Mostrar \"Feito · Desfazer\"") }
}
