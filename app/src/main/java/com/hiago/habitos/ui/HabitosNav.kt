package com.hiago.habitos.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hiago.habitos.MainViewModel

/** Navegação simples: 0 = início, -1 = backup, >0 = detalhe do hábito com esse id. */
@Composable
fun HabitosNav(vm: MainViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(0L) }

    BackHandler(enabled = screen != 0L) { screen = 0L }

    when {
        screen == -1L -> BackupScreen(vm, onBack = { screen = 0L })
        screen > 0L -> {
            val habit = state.habits.firstOrNull { it.habit.id == screen }
            if (habit == null) {
                // hábito apagado (ou backup restaurado): volta para o início
                LaunchedEffect(state.loaded) { if (state.loaded) screen = 0L }
            } else {
                HabitDetailScreen(
                    item = habit,
                    today = state.today,
                    onBack = { screen = 0L },
                    onToggle = { day, done -> vm.toggle(habit.habit.id, day, done) },
                    onSave = { name, icon, color -> vm.saveHabit(habit.habit, name, icon, color) },
                    onDelete = {
                        vm.deleteHabit(habit.habit)
                        screen = 0L
                    },
                )
            }
        }
        else -> HomeScreen(
            state = state,
            onToggle = vm::toggle,
            onOpen = { screen = it },
            onAdd = { name, icon, color -> vm.saveHabit(null, name, icon, color) },
            onBackup = { screen = -1L },
        )
    }
}
