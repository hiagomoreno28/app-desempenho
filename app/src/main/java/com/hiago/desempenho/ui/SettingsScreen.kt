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
import androidx.compose.material.icons.rounded.Widgets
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
import com.hiago.desempenho.ui.theme.ThemeMode

const val RELEASE_URL = "https://github.com/hiagomoreno28/app-desempenho/releases/download/ultima/desempenho.apk"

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
    onDailyReminders: (com.hiago.desempenho.data.DailyReminders) -> Unit = {},
) {
    var challenges by remember { androidx.compose.runtime.mutableStateOf(false) }
    if (challenges) {
        com.hiago.desempenho.ui.stoic.ChallengesDialog(existingItems, onAddChallenges) { challenges = false }
    }
    val theme by prefs.theme.collectAsStateWithLifecycle()
    val groupByArea by prefs.groupByArea.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader("Organização")
        AppCard(padding = 0) {
            SettingsRow(Icons.Rounded.Category, "Áreas e itens", "Criar, editar, reordenar e arquivar", onAreasItems)
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            SettingsRow(Icons.Rounded.AcUnit, "Desafios de desconforto", "Banho frio, jejum, dia sem redes... na área Disciplina", onClick = { challenges = true })
        }

        SectionHeader("Aparência")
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
                    ) { Text(m.label) }
                }
            }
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
        }

        SectionHeader("Lembretes")
        val reminders by prefs.dailyReminders.collectAsStateWithLifecycle()
        DailyRemindersCard(reminders, onDailyReminders)

        SectionHeader("Dados")
        AppCard(padding = 0) {
            val last by prefs.lastBackup.collectAsStateWithLifecycle()
            val today = remember { LocalDate.now().toEpochDay() }
            val late = hasData && (last == null || today - last!! > BACKUP_LATE_DAYS)
            SettingsRow(Icons.Rounded.SaveAlt, "Backup", backupText(last, today), onBackup, warn = late)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            SettingsRow(Icons.Rounded.Visibility, "Ver dados de exemplo", "Conhecer o app com 9 semanas inventadas. Nada é salvo.", onDemo)
        }

        SectionHeader("Forja")
        AppCard(padding = 0) {
            val forja by prefs.forja.collectAsStateWithLifecycle()
            val error by prefs.forjaError.collectAsStateWithLifecycle()
            val f = forja
            val launch = remember { context.packageManager.getLaunchIntentForPackage(Forja.PACKAGE) }
            SettingsRow(
                Icons.Rounded.FitnessCenter,
                when {
                    f != null -> "Forja conectado"
                    error != null -> "Forja instalado, mas sem conexão"
                    else -> "Forja não encontrado"
                },
                when {
                    f == null && error != null -> "Motivo: $error. Toque para tentar de novo."
                    f == null -> "Com o Forja instalado, o treino terminado marca Academia sozinho. Toque para procurar de novo."
                    f.lastWorkout != null -> "Último treino lido: " + forjaTime(f.lastWorkout) + ". Toque para ler agora."
                    else -> "Nenhum treino nos últimos 30 dias. Toque para ler agora."
                },
                onClick = onForjaSync,
                warn = f == null && error != null,
            )
            if (launch != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SettingsRow(Icons.Rounded.FitnessCenter, "Abrir o Forja", null, onClick = { context.startActivity(launch) })
            }
        }

        SectionHeader("Sobre")
        AppCard(padding = 0) {
            SettingsRow(Icons.Rounded.Info, "Desempenho $version", "Baixar a versão mais nova", onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASE_URL)))
            })
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            SettingsRow(Icons.Rounded.Widgets, "Catálogo de componentes", "Todos os componentes nos dois temas", onCatalog)
        }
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
