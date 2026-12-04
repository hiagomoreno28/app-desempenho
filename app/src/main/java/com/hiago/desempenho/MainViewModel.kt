package com.hiago.desempenho

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.hiago.desempenho.data.Backup
import com.hiago.desempenho.data.Check
import com.hiago.desempenho.data.Habit
import com.hiago.desempenho.data.Streaks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Um hábito com tudo o que as telas precisam já calculado. */
data class HabitUi(
    val habit: Habit,
    val doneDays: Set<Long>,
    val doneToday: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val rate30: Float,
)

data class HomeState(
    val today: Long = LocalDate.now().toEpochDay(),
    val habits: List<HabitUi> = emptyList(),
    val loaded: Boolean = false,
) {
    val doneCount get() = habits.count { it.doneToday }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = (app as DesempenhoApp).db
    private val dao = db.dao()

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    val state: StateFlow<HomeState> =
        combine(dao.habits(), dao.checks(), today) { habits, checks, t ->
            val byHabit = checks.groupBy({ it.habitId }, { it.day }).mapValues { it.value.toSet() }
            HomeState(
                today = t,
                loaded = true,
                habits = habits.map { h ->
                    val days = byHabit[h.id].orEmpty()
                    HabitUi(
                        habit = h,
                        doneDays = days,
                        doneToday = t in days,
                        currentStreak = Streaks.current(days, t),
                        bestStreak = Streaks.best(days),
                        rate30 = Streaks.rate(days, t, h.createdDay),
                    )
                },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Mensagem curta para mostrar num Snackbar (resultado de backup etc.). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun messageShown() { _message.value = null }

    fun refreshToday() { today.value = LocalDate.now().toEpochDay() }

    fun toggle(habitId: Long, day: Long, done: Boolean) {
        viewModelScope.launch {
            if (day > today.value) return@launch // não marca o futuro
            if (done) dao.insertCheck(Check(habitId, day)) else dao.deleteCheck(habitId, day)
        }
    }

    fun saveHabit(existing: Habit?, name: String, icon: String, color: Long) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) return@launch
            val cleanIcon = icon.trim().ifEmpty { "✅" }
            if (existing == null) {
                dao.insertHabit(
                    Habit(
                        name = cleanName, icon = cleanIcon, color = color,
                        createdDay = today.value, position = dao.nextPosition(),
                    ),
                )
            } else {
                dao.updateHabit(existing.copy(name = cleanName, icon = cleanIcon, color = color))
            }
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch { dao.deleteHabit(habit) }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = Backup.toJson(dao.allHabitsOnce(), dao.allChecksOnce(), LocalDate.now())
                withContext(Dispatchers.IO) {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: error("não foi possível abrir o arquivo")
                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                _message.value = "Backup salvo."
            } catch (e: Exception) {
                _message.value = "Erro ao salvar backup: ${e.message}"
            }
        }
    }

    /** Substitui todos os dados pelos do backup. */
    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("não foi possível abrir o arquivo")
                    input.use { it.readBytes().toString(Charsets.UTF_8) }
                }
                val content = Backup.fromJson(text)
                db.withTransaction {
                    dao.deleteAllChecks()
                    dao.deleteAllHabits()
                    dao.insertHabits(content.habits)
                    dao.insertChecks(content.checks)
                }
                _message.value = "Backup restaurado: ${content.habits.size} hábitos, ${content.checks.size} marcações."
            } catch (e: IllegalArgumentException) {
                _message.value = e.message
            } catch (e: Exception) {
                _message.value = "Erro ao restaurar backup: ${e.message}"
            }
        }
    }
}
