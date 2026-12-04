package com.hiago.desempenho.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.ui.areas.AreasScreen
import com.hiago.desempenho.ui.editor.AreasItemsScreen
import com.hiago.desempenho.ui.editor.ItemEditorScreen
import com.hiago.desempenho.ui.today.TodayScreen

enum class Tab(val label: String, val icon: ImageVector) {
    Hoje("Hoje", Icons.Rounded.Today),
    Areas("Áreas", Icons.Rounded.DonutLarge),
    Dinheiro("Dinheiro", Icons.Rounded.AccountBalanceWallet),
    Insights("Insights", Icons.Rounded.Insights),
    Ajustes("Ajustes", Icons.Rounded.Tune),
}

/** Telas empilhadas por cima das abas ("" = nenhuma). */
private object Route {
    const val NONE = ""
    const val BACKUP = "backup"
    const val CATALOG = "catalogo"
    const val AREAS_ITEMS = "areas-itens"
    const val NEW_ITEM = "novo"
    fun detail(id: Long) = "detalhe:$id"
    fun edit(id: Long) = "editar:$id"
    fun idOf(route: String, prefix: String): Long? =
        if (route.startsWith("$prefix:")) route.substringAfter(':').toLongOrNull() else null
}

/**
 * Barra inferior com 5 abas. O voltar do Android fecha a tela empilhada primeiro,
 * depois volta para Hoje, e só então sai do app.
 */
@Composable
fun AppNav(vm: MainViewModel, prefs: Prefs) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Hoje) }
    // pilha simples: a tela de baixo volta quando a de cima fecha (ex.: Áreas e itens › Editor)
    var stack by rememberSaveable { mutableStateOf(listOf<String>()) }
    val route = stack.lastOrNull() ?: Route.NONE
    val snackbar = remember { SnackbarHostState() }
    fun push(r: String) { stack = stack + r }
    fun pop() { stack = stack.dropLast(1) }

    BackHandler(enabled = route != Route.NONE) { pop() }
    BackHandler(enabled = route == Route.NONE && tab != Tab.Hoje) { tab = Tab.Hoje }

    val findItem = { id: Long -> state.items.firstOrNull { it.id == id } ?: state.archived.firstOrNull { it.id == id } }

    when {
        route == Route.BACKUP -> { BackupScreen(vm, onBack = ::pop); return }
        route == Route.CATALOG -> { CatalogScreen(onBack = ::pop); return }
        route == Route.AREAS_ITEMS -> {
            AreasItemsScreen(
                state = state,
                vm = vm,
                onEditItem = { push(Route.edit(it.id)) },
                onNewItem = { push(Route.NEW_ITEM) },
                onBack = ::pop,
            )
            return
        }
        route == Route.NEW_ITEM -> {
            ItemEditorScreen(
                initial = Item(name = "", createdDay = state.today),
                areas = state.areas,
                onSave = { vm.saveItem(it); pop() },
                onArchive = null,
                onClose = ::pop,
            )
            return
        }
        Route.idOf(route, "editar") != null -> {
            val item = findItem(Route.idOf(route, "editar")!!)
            if (item == null) {
                LaunchedEffect(state.loaded) { if (state.loaded) pop() }
            } else {
                ItemEditorScreen(
                    initial = item,
                    areas = state.areas,
                    onSave = { vm.saveItem(it); pop() },
                    onArchive = { vm.setArchived(it, !it.archived); pop() },
                    onClose = ::pop,
                )
            }
            return
        }
        Route.idOf(route, "detalhe") != null -> {
            val item = findItem(Route.idOf(route, "detalhe")!!)
            if (item == null) {
                // item apagado (ou backup restaurado): volta
                LaunchedEffect(state.loaded) { if (state.loaded) pop() }
            } else {
                ItemDetailScreen(
                    item = item,
                    area = state.area(item.areaId),
                    byDay = state.byDay(item.id),
                    today = state.today,
                    vm = vm,
                    prefs = prefs,
                    onEdit = { push(Route.edit(item.id)) },
                    onBack = ::pop,
                )
            }
            return
        }
    }

    val groupByArea by prefs.groupByArea.collectAsStateWithLifecycle()
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { pad ->
        val m = Modifier.fillMaxSize().padding(pad)
        when (tab) {
            Tab.Hoje -> TodayScreen(
                state = state,
                vm = vm,
                snackbar = snackbar,
                groupByArea = groupByArea,
                onOpen = { push(Route.detail(it)) },
                onEdit = { push(Route.edit(it.id)) },
                onNew = { push(Route.NEW_ITEM) },
                modifier = m,
            )
            Tab.Areas -> AreasScreen(
                state = state,
                prefs = prefs,
                onOpenItem = { push(Route.detail(it)) },
                onNewItem = { push(Route.NEW_ITEM) },
                onManage = { push(Route.AREAS_ITEMS) },
                modifier = m,
            )
            Tab.Dinheiro -> ComingSoon(
                emoji = "👛",
                title = "Dinheiro",
                text = "Orçamento do mês, metas e lançamentos. Chega numa das próximas versões.",
                modifier = m,
            )
            Tab.Insights -> ComingSoon(
                emoji = "🔎",
                title = "Insights",
                text = "Padrões e o gargalo do que puxa o resto para baixo. Aparecem depois de 10 dias de registro.",
                modifier = m,
            )
            Tab.Ajustes -> SettingsScreen(
                prefs = prefs,
                onBackup = { push(Route.BACKUP) },
                onCatalog = { push(Route.CATALOG) },
                onAreasItems = { push(Route.AREAS_ITEMS) },
                modifier = m,
            )
        }
    }
}
