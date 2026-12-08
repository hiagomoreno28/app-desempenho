@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiago.desempenho.ui.money

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.data.Statement
import com.hiago.desempenho.ui.components.AppCard
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.shortDate
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Lê o arquivo como UTF-8; se vier cheio de caracteres trocados, tenta Latin-1 (bancos antigos). */
private fun readText(bytes: ByteArray): String {
    val utf = String(bytes, Charsets.UTF_8)
    return if (utf.count { it == '�' } > 2) String(bytes, Charsets.ISO_8859_1) else utf
}

/** Importar extrato: escolhe o arquivo, confere a categoria de cada linha e importa os novos. */
@Composable
fun StatementScreen(state: AppState, vm: MainViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fileName by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val rows = remember { mutableStateListOf<Statement.Row>() }
    val skip = remember { mutableStateListOf<Int>() }
    val cats = state.moneyCategories.filter { !it.archived }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("arquivo vazio")
                    Statement.rows(Statement.parse(readText(bytes)), state.money, fallback = null)
                }
            }
            rows.clear(); skip.clear()
            result.onSuccess { list ->
                rows.addAll(list)
                list.forEachIndexed { i, r -> if (r.duplicate) skip += i }
                error = if (list.isEmpty()) "Não achei lançamentos nesse arquivo. Ele é OFX ou CSV do banco?" else null
                fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "extrato"
            }.onFailure { error = "Não deu para ler o arquivo: ${it.message}" }
        }
    }
    val chosen = rows.indices.filter { it !in skip }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importar extrato") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") } },
            )
        },
        bottomBar = {
            if (rows.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack) { Text("Cancelar") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { vm.importStatement(chosen.map { rows[it].toEntry() }) { onBack() } },
                        enabled = chosen.isNotEmpty(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(if (chosen.size == 1) "Importar 1 lançamento" else "Importar ${chosen.size} lançamentos") }
                }
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "arquivo") {
                AppCard(padding = 14) {
                    if (fileName == null) {
                        Text("Escolha o arquivo do extrato", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Aceita OFX e CSV da maioria dos bancos. O app aprende: a categoria vem do que você já lançou com a mesma descrição.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DesempenhoTheme.colors.textSecondary,
                        )
                        Spacer(Modifier.size(8.dp))
                        Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Escolher arquivo") }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(fileName!!, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (rows.isNotEmpty()) {
                                    Text(
                                        "${rows.size} lançamentos · ${shortDate(rows.first().line.day)} a ${shortDate(rows.last().line.day)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DesempenhoTheme.colors.textSecondary,
                                    )
                                }
                            }
                            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Trocar") }
                        }
                        if (rows.isNotEmpty()) {
                            val dups = rows.count { it.duplicate }
                            val learned = rows.count { it.learned }
                            Text(
                                "${rows.size - dups} novos" + (if (dups > 0) " · $dups já estavam no app" else "") +
                                    (if (learned > 0) " · $learned categorizados sozinhos" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = DesempenhoTheme.colors.worse, modifier = Modifier.padding(top = 6.dp)) }
                }
            }
            itemsIndexed(rows, key = { i, _ -> i }) { i, r ->
                var menu by remember { mutableStateOf(false) }
                val cat = cats.firstOrNull { it.id == r.categoryId }
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = i !in skip, onCheckedChange = { on -> if (on) skip.remove(i) else skip.add(i) })
                    Column(Modifier.weight(1f)) {
                        Text(r.line.description, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            shortDate(r.line.day) + " · " + when {
                                r.duplicate -> "já lançado"
                                r.kind == MoneyKind.Income -> "Entrada"
                                cat != null -> cat.icon + " " + cat.name
                                else -> "Escolher categoria"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (r.kind == MoneyKind.Expense && cat == null && !r.duplicate) MaterialTheme.colorScheme.primary else DesempenhoTheme.colors.textSecondary,
                        )
                    }
                    Box {
                        TextButton(onClick = { if (r.kind == MoneyKind.Expense) menu = true }) {
                            Text(
                                (if (r.line.amount < 0) "−" else "+") + fmtMoney(kotlin.math.abs(r.line.amount)),
                                color = if (r.line.amount < 0) MaterialTheme.colorScheme.onSurface else DesempenhoTheme.colors.better,
                            )
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            cats.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.icon} ${c.name}") },
                                    onClick = {
                                        menu = false
                                        // a mesma descrição no resto do extrato ganha a mesma categoria
                                        val k = Statement.key(r.line.description)
                                        rows.indices.forEach { j ->
                                            val x = rows[j]
                                            if (j == i || (x.categoryId == null && x.kind == MoneyKind.Expense && Statement.key(x.line.description) == k)) {
                                                rows[j] = x.copy(categoryId = c.id)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
