@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
    onBackup: () -> Unit,
    onCatalog: () -> Unit,
    onAreasItems: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        Text("Ajustes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))

        SectionHeader("Organização")
        AppCard(padding = 0) {
            SettingsRow(Icons.Rounded.Category, "Áreas e itens", "Criar, editar, reordenar e arquivar", onAreasItems)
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

        SectionHeader("Dados")
        AppCard(padding = 0) {
            SettingsRow(Icons.Rounded.SaveAlt, "Backup", "Exportar e restaurar os seus dados", onBackup)
        }

        SectionHeader("Sobre")
        AppCard(padding = 0) {
            SettingsRow(Icons.Rounded.Info, "Desempenho $version", "Baixar a versão mais nova") {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASE_URL)))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            SettingsRow(Icons.Rounded.Widgets, "Catálogo de componentes", "Todos os componentes nos dois temas", onCatalog)
        }
    }
}

@Composable
fun SettingsRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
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
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.textSecondary)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = DesempenhoTheme.colors.textSecondary)
    }
}
