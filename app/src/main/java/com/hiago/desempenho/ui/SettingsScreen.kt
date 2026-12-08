@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.FitnessCenter
import com.hiago.desempenho.data.Forja
import java.time.LocalDate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.RoundedCornerShape
import com.hiago.desempenho.data.Body
import com.hiago.desempenho.ui.body.TimeStepper
import com.hiago.desempenho.ui.theme.ThemeMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.SectionHeader
import com.hiago.desempenho.ui.theme.DesempenhoTheme

const val RELEASE_URL = "https://github.com/hiagomoreno28/app-desempenho/releases/download/ultima/desempenho.apk"

/** Uma linha dos Ajustes, com palavras extras para a busca. */
private class SettingEntry(
    val section: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String?,
    val keywords: String,
    val onClick: () -> Unit,
    val warn: Boolean = false,
)

@Composable
fun SettingsScreen(
    prefs: Prefs,
    hasData: Boolean,
    onDemo: () -> Unit,
    onForjaSync: () -> Unit,
    onBackup: () -> Unit,
    onCatalog: () -> Unit,
    onAreasItems: () -> Unit,
    modifier: Modifier = Modifier,
    existingItems: Set<String> = emptySet(),
    onAddChallenges: (Set<String>) -> Unit = {},
    onReminders: () -> Unit = {},
    onRoutine: (wake: Int, sleep: Int) -> Unit = { _, _ -> },
    onRestartTips: () -> Unit = {},
    areas: List<com.hiago.desempenho.data.Area> = emptyList(),
    onAreaColor: (com.hiago.desempenho.data.Area, Int) -> Unit = { _, _ -> },
) {
    var lockOpen by remember { mutableStateOf(false) }
    if (lockOpen) LockDialog(prefs) { lockOpen = false }
    val lockHash by prefs.lockHash.collectAsStateWithLifecycle()
    var challenges by remember { mutableStateOf(false) }
    if (challenges) {
        com.hiago.desempenho.ui.stoic.ChallengesDialog(existingItems, onAddChallenges) { challenges = false }
    }
    var routineOpen by remember { mutableStateOf(false) }
    val theme by prefs.theme.collectAsStateWithLifecycle()
    val groupByArea by prefs.groupByArea.collectAsStateWithLifecycle()
    val daily by prefs.dailyReminders.collectAsStateWithLifecycle()
    val body by prefs.bodyReminders.collectAsStateWithLifecycle()
    val routine by prefs.routine.collectAsStateWithLifecycle()
    val last by prefs.lastBackup.collectAsStateWithLifecycle()
    val forja by prefs.forja.collectAsStateWithLifecycle()
    val forjaError by prefs.forjaError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    val today = remember { LocalDate.now().toEpochDay() }
    val forjaLaunch = remember { context.packageManager.getLaunchIntentForPackage(Forja.PACKAGE) }
    var query by rememberSaveable { mutableStateOf("") }

    if (routineOpen) {
        var wake by remember { mutableIntStateOf(routine.first) }
        var sleep by remember { mutableIntStateOf(routine.second) }
        AlertDialog(
            onDismissRequest = { routineOpen = false },
            title = { Text("Horários do dia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeStepper("Acordo", wake, { wake = it })
                    TimeStepper("Durmo", sleep, { sleep = it })
                    Text(
                        "Usados na próxima ação, na rotina da manhã e no silêncio dos lembretes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { onRoutine(wake, sleep); routineOpen = false }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { routineOpen = false }) { Text("Cancelar") } },
        )
    }

    val activeReminders = listOf(daily.morning, daily.habits, daily.review, daily.reading, body.water, body.sleep, body.fastEnd).count { it }
    val late = hasData && (last == null || today - last!! > BACKUP_LATE_DAYS)
    val entries = buildList {
        add(SettingEntry("Rotina", Icons.Rounded.Notifications, "Lembretes",
            if (activeReminders == 0) "Nenhum ligado" else "$activeReminders ligados" + if (daily.morning) " · manhã ${Body.clock(daily.morningAt)}" else "",
            "notificação aviso água sono jejum leitura revisão assinatura silêncio", onReminders))
        add(SettingEntry("Rotina", Icons.Rounded.Schedule, "Horários do dia",
            "Acordo ${Body.clock(routine.first)} · durmo ${Body.clock(routine.second)}", "acordar dormir rotina manhã noite", { routineOpen = true }))
        add(SettingEntry("Organização", Icons.Rounded.Category, "Áreas e itens", "Criar, editar, cores, reordenar e arquivar", "hábito meta área cor", onAreasItems))
        add(SettingEntry("Organização", Icons.Rounded.AcUnit, "Desafios de desconforto", "Banho frio, jejum, dia sem redes... na área Disciplina", "estoico disciplina", { challenges = true }))
        add(SettingEntry("Privacidade e dados", Icons.Rounded.Lock, "Bloqueio com digital ou PIN",
            if (lockHash != null) "Ligado · pede ao abrir e depois de 1 min fora do app" else "Desligado",
            "senha pin digital biometria privacidade bloquear", { lockOpen = true }))
        add(SettingEntry("Privacidade e dados", Icons.Rounded.SaveAlt, "Backup e dados", backupText(last, today), "exportar restaurar importar exemplo json", onBackup, warn = late))
        add(SettingEntry("Privacidade e dados", Icons.Rounded.FitnessCenter,
            when {
                forja != null -> "Forja conectado"
                forjaError != null -> "Forja instalado, mas sem conexão"
                else -> "Forja não encontrado"
            },
            when {
                forja == null && forjaError != null -> "Motivo: $forjaError. Toque para tentar de novo."
                forja == null -> "Com o Forja instalado, o treino terminado marca Academia sozinho."
                forja!!.lastWorkout != null -> "Último treino lido: " + forjaTime(forja!!.lastWorkout!!) + ". Toque para ler agora."
                else -> "Nenhum treino nos últimos 30 dias. Toque para ler agora."
            },
            "integração treino academia", onForjaSync, warn = forja == null && forjaError != null))
        if (forjaLaunch != null) add(SettingEntry("Privacidade e dados", Icons.Rounded.FitnessCenter, "Abrir o Forja", null, "integração treino", { context.startActivity(forjaLaunch) }))
        add(SettingEntry("Ajuda", Icons.Rounded.Lightbulb, "Rever as dicas", "As 3 dicas voltam para a tela Hoje", "tour ajuda tutorial", onRestartTips))
        add(SettingEntry("Ajuda", Icons.Rounded.Info, "Desempenho $version", "Baixar a versão mais nova", "sobre versão atualizar", {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASE_URL)))
        }))
        add(SettingEntry("Ajuda", Icons.Rounded.Widgets, "Catálogo de componentes", "Todos os componentes nos temas", "design", onCatalog))
    }
    val q = query.trim().lowercase()
    val shown = if (q.isEmpty()) entries else entries.filter { "${it.section} ${it.title} ${it.subtitle.orEmpty()} ${it.keywords}".lowercase().contains(q) }
    val showLook = q.isEmpty() || "aparência tema escuro claro preto cor destaque área hoje agrupar frase".contains(q)

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Buscar nos ajustes") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
        )
        val sections = listOf("Rotina", "Organização", "Aparência", "Privacidade e dados", "Ajuda")
        sections.forEach { section ->
            if (section == "Aparência") {
                if (showLook) {
                    SectionHeader("Aparência")
                    LookCard(theme, groupByArea, prefs)
                    if (areas.isNotEmpty()) {
                        SectionHeader("Cores por área")
                        AreaColorsCard(areas, onAreaColor)
                    }
                }
                return@forEach
            }
            val rows = shown.filter { it.section == section }
            if (rows.isEmpty()) return@forEach
            SectionHeader(section)
            AppCard(padding = 0) {
                rows.forEachIndexed { i, e ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(e.icon, e.title, e.subtitle, e.onClick, warn = e.warn)
                }
            }
        }
        if (shown.isEmpty() && !showLook) {
            Text("Nada encontrado para \"$query\".", color = DesempenhoTheme.colors.textSecondary, modifier = Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun LookCard(theme: ThemeMode, groupByArea: Boolean, prefs: Prefs) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = DesempenhoTheme.colors.textSecondary)
            Spacer(Modifier.width(12.dp))
            Text("Tema", style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.padding(top = 12.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = theme == m,
                    onClick = { prefs.setTheme(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                    icon = {},
                ) { Text(m.label, maxLines = 1) }
            }
        }
        if (theme == ThemeMode.Black) {
            Text(
                "Preto: fundo totalmente escuro, gasta menos bateria em telas OLED.",
                style = MaterialTheme.typography.bodySmall,
                color = DesempenhoTheme.colors.textSecondary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.padding(top = 8.dp))
        AccentRow(prefs)
        Spacer(Modifier.padding(top = 16.dp))
        Text("Agrupar Hoje por", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.padding(top = 8.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(false to "Período do dia", true to "Área").forEachIndexed { i, (v, label) ->
                SegmentedButton(
                    selected = groupByArea == v,
                    onClick = { prefs.setGroupByArea(v) },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                    icon = {},
                ) { Text(label) }
            }
        }
        Spacer(Modifier.padding(top = 16.dp))
        val mix by prefs.quoteMix.collectAsStateWithLifecycle()
        Text("Frase do dia", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.padding(top = 8.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            com.hiago.desempenho.data.DailyQuote.Mix.entries.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = mix == m,
                    onClick = { prefs.setQuoteMix(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, 3),
                    icon = {},
                ) { Text(when (m) { com.hiago.desempenho.data.DailyQuote.Mix.Stoic -> "Estoicas"; com.hiago.desempenho.data.DailyQuote.Mix.Both -> "Misturar"; else -> "Meus livros" }, maxLines = 1) }
            }
        }
        Text(
            "Os destaques entram marcando \"Na frase do dia\" num trecho do livro.",
            style = MaterialTheme.typography.bodySmall,
            color = DesempenhoTheme.colors.textSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** "qui, 4 dez · 19:52" */
fun forjaTime(ms: Long): String {
    val t = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault())
    return com.hiago.desempenho.ui.components.shortDate(t.toLocalDate().toEpochDay()) + " · " +
        t.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
}

/** Depois de quantos dias sem backup o app avisa. */
const val BACKUP_LATE_DAYS = 14

/** "Último backup: hoje" / "há 3 dias" / "Nunca feito". */
fun backupText(last: Long?, today: Long): String = when {
    last == null -> "Nunca feito. Exporte para não perder nada."
    today - last <= 0 -> "Último backup: hoje"
    today - last == 1L -> "Último backup: ontem"
    else -> "Último backup: há ${today - last} dias"
}

@Composable
fun SettingsRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit, warn: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = DesempenhoTheme.colors.textSecondary)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (warn) DesempenhoTheme.colors.warn else DesempenhoTheme.colors.textSecondary,
                )
            }
        }
        if (warn) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(DesempenhoTheme.colors.warn).semantics { contentDescription = "Backup atrasado" })
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = DesempenhoTheme.colors.textSecondary)
    }
}
