package com.hiago.desempenho.ui.money

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.AppState
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.data.Money
import com.hiago.desempenho.data.MoneyEntry
import com.hiago.desempenho.data.MoneyKind
import com.hiago.desempenho.ui.components.EmptyState
import com.hiago.desempenho.ui.components.fmtMoney
import com.hiago.desempenho.ui.components.longDate
import com.hiago.desempenho.ui.components.showUndo
import com.hiago.desempenho.ui.theme.DesempenhoTheme
import kotlinx.coroutines.launch
import java.text.Normalizer

private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")

/** Todos os lançamentos, por dia, com busca e filtro por categoria. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyListScreen(state: AppState, vm: MainViewModel, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<Long?>(null) } // null = todas; -2 = entradas
    var sheet by remember { mutableStateOf<MoneyEntry?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val q = plain(query.trim())
    val list = state.money.filter { e ->
        (filter == null || (filter == -2L && e.kind == MoneyKind.Income) || e.categoryId == filter) &&
            (q.isEmpty() || plain(e.description + " " + (state.moneyCategory(e.categoryId)?.name ?: "") + " " + e.payment).contains(q))
    }
    val byDay = list.groupBy { it.day }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lançamentos") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad)) {
            item {
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text("Buscar") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(filter == null, { filter = null }, { Text("Todas") }, Modifier.heightIn(min = 48.dp))
                    FilterChip(filter == -2L, { filter = if (filter == -2L) null else -2L }, { Text("💰 Entradas") }, Modifier.heightIn(min = 48.dp))
                    state.moneyCategories.filter { !it.archived }.forEach { c ->
                        FilterChip(
                            filter == c.id,
                            { filter = if (filter == c.id) null else c.id },
                            { Text("${c.icon} ${c.name}") },
                            Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (list.isNotEmpty()) {
                    Text(
                        "${list.size} lançamentos · ${fmtMoney(Money.outflow(list))} de saída",
                        style = MaterialTheme.typography.bodySmall,
                        color = DesempenhoTheme.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (list.isEmpty()) {
                item { EmptyState(emoji = "🔎", title = "Nada encontrado", text = "Tente outra busca ou outra categoria.") }
            }
            byDay.forEach { (day, entries) ->
                item(key = "d$day") {
                    Text(
                        longDate(day).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = DesempenhoTheme.colors.textSecondary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(entries, key = { it.id }) { e ->
                    MoneyRow(e, state.moneyCategory(e.categoryId), showDate = false, account = state.account(e.accountId)) { sheet = e }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(start = 64.dp))
                }
            }
        }
    }

    sheet?.let { e ->
        MoneySheet(
            initial = e,
            categories = state.moneyCategories,
            suggestedCategory = null,
            last = null,
            today = state.today,
            accounts = state.accounts,
            onSave = { entry, n -> vm.addMoney(entry, n) },
            onDelete = { del ->
                vm.deleteMoney(del) { removed ->
                    scope.launch { snackbar.showUndo("Lançamento apagado") { vm.restoreMoney(removed) } }
                }
            },
            onDismiss = { sheet = null },
        )
    }
}
