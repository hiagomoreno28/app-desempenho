package com.hiago.desempenho.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.hiago.desempenho.AppState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.ui.components.diasText
import com.hiago.desempenho.ui.components.shortDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(vm: MainViewModel, prefs: Prefs, onBack: () -> Unit, state: AppState? = null, onDemo: (() -> Unit)? = null) {
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    val pending by vm.pendingImport.collectAsStateWithLifecycle()
    val last by prefs.lastBackup.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now().toEpochDay() }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportTo(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.previewImport(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup e dados") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Seus dados ficam só neste celular. Para trocar de aparelho ou se precaver, salve um backup " +
                    "em JSON (no Google Drive, por exemplo) e restaure quando precisar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Section(
                title = "Exportar",
                body = "Salva áreas, itens, registros e notas num arquivo .json. " + backupText(last, today) + ".",
            ) {
                Button(
                    onClick = { exportLauncher.launch("desempenho-backup-${LocalDate.now()}.json") },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Salvar backup") }
            }
            Section(
                title = "Restaurar",
                body = "Aceita backup deste app, do app Hábitos antigo ou do painel web (Painel da Vida). " +
                    "Antes de trocar, mostra o que tem no arquivo.",
            ) {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Escolher arquivo de backup") }
            }
            if (state != null && !state.demo) {
                Section(title = "O que tem no app", body = "Tudo guardado só neste celular.") {
                    val stats = listOf(
                        state.daysWithEntries.size to "dias registrados",
                        state.items.size to "itens",
                        state.money.size to "lançamentos",
                        state.books.size to "livros",
                        state.reviews.size to "revisões",
                        state.pomodoros.size to "pomodoros",
                    )
                    stats.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            row.forEach { (n, label) ->
                                Column(Modifier.weight(1f)) {
                                    Text("%,d".format(n).replace(',', '.'), style = MaterialTheme.typography.titleLarge)
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            if (onDemo != null) {
                Section(title = "Ver dados de exemplo", body = "Conhecer o app com 9 semanas inventadas. Nada é salvo e seus dados continuam aqui.") {
                    OutlinedButton(onClick = onDemo, modifier = Modifier.fillMaxWidth()) { Text("Abrir o exemplo") }
                }
            }
        }
    }

    pending?.let { c ->
        val origin = when (c.origin) {
            "painel-vida" -> "Painel web"
            "habitos" -> "App Hábitos antigo"
            else -> "Desempenho"
        }
        val period = if (c.firstDay != null && c.lastDay != null) {
            "de ${shortDate(c.firstDay!!)} a ${shortDate(c.lastDay!!)}"
        } else {
            "sem registros"
        }
        val archived = c.items.count { it.archived }
        AlertDialog(
            onDismissRequest = vm::cancelImport,
            title = { Text("Restaurar backup?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Origem: $origin")
                    Text(
                        "${c.areas.size} áreas · ${c.items.size} itens" +
                            (if (archived > 0) " ($archived arquivados)" else "") +
                            "\n${diasText(c.days)} com registro, $period" +
                            (if (c.dayNotes.isNotEmpty()) "\n${c.dayNotes.size} notas do dia" else "") +
                            (if (c.hasReading) "\n${c.books.size} livros · ${c.sessions.size} sessões de leitura · ${c.bookNotes.size} aprendizados" else ""),
                    )
                    Text(
                        (if (c.money.isNotEmpty()) "${c.money.size} lançamentos de dinheiro\n" else "") +
                            "Tudo o que está no app agora será substituído. Se quiser guardar, salve um backup antes.",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            confirmButton = { TextButton(onClick = vm::confirmImport) { Text("Restaurar") } },
            dismissButton = { TextButton(onClick = vm::cancelImport) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Section(title: String, body: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
