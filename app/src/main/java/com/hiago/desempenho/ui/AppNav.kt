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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.desempenho.MainViewModel
import com.hiago.desempenho.Prefs

enum class Tab(val label: String, val icon: ImageVector) {
    Hoje("Hoje", Icons.Rounded.Today),
    Areas("Áreas", Icons.Rounded.DonutLarge),
    Dinheiro("Dinheiro", Icons.Rounded.AccountBalanceWallet),
    Insights("Insights", Icons.Rounded.Insights),
    Ajustes("Ajustes", Icons.Rounded.Tune),
}

/** Telas empilhadas por cima das abas. */
private object Overlay {
    const val NONE = 0L
    const val BACKUP = -1L
    const val CATALOG = -2L
    // > 0: detalhe do item com esse id
}

/**
 * Barra inferior com 5 abas. O voltar do Android fecha a tela empilhada primeiro,
 * depois volta para Hoje, e só então sai do app.
 */
@Composable
fun AppNav(vm: MainViewModel, prefs: Prefs) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Hoje) }
    var overlay by rememberSaveable { mutableLongStateOf(Overlay.NONE) }
    val snackbar = remember { SnackbarHostState() }

    BackHandler(enabled = overlay != Overlay.NONE) { overlay = Overlay.NONE }
    BackHandler(enabled = overlay == Overlay.NONE && tab != Tab.Hoje) { tab = Tab.Hoje }

    when {
        overlay == Overlay.BACKUP -> {
            BackupScreen(vm, onBack = { overlay = Overlay.NONE })
            return
        }
        overlay == Overlay.CATALOG -> {
            CatalogScreen(onBack = { overlay = Overlay.NONE })
            return
        }
        overlay > 0L -> {
            val item = state.habits.firstOrNull { it.habit.id == overlay }
            if (item == null) {
                // item apagado (ou backup restaurado): volta para as abas
                LaunchedEffect(state.loaded) { if (state.loaded) overlay = Overlay.NONE }
            } else {
                HabitDetailScreen(
                    item = item,
                    today = state.today,
                    onBack = { overlay = Overlay.NONE },
                    onToggle = { day, done -> vm.toggle(item.habit.id, day, done) },
                    onSave = { name, icon, color -> vm.saveHabit(item.habit, name, icon, color) },
                    onDelete = {
                        vm.deleteHabit(item.habit)
                        overlay = Overlay.NONE
                    },
                )
            }
            return
        }
    }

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
                snackbar = snackbar,
                onToggle = vm::toggle,
                onOpen = { overlay = it },
                onAdd = { name, icon, color -> vm.saveHabit(null, name, icon, color) },
                modifier = m,
            )
            Tab.Areas -> ComingSoon(
                emoji = "🍩",
                title = "Áreas",
                text = "Pontuação de cada parte da vida, variação e minigráficos. Chega numa das próximas versões.",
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
                onBackup = { overlay = Overlay.BACKUP },
                onCatalog = { overlay = Overlay.CATALOG },
                modifier = m,
            )
        }
    }
}
