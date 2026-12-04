package com.hiago.desempenho

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.hiago.desempenho.data.Area
import com.hiago.desempenho.data.Backup
import com.hiago.desempenho.data.DayNote
import com.hiago.desempenho.data.Entry
import com.hiago.desempenho.data.Item
import com.hiago.desempenho.data.ItemType
import com.hiago.desempenho.data.Logic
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

/** Tudo o que as telas precisam, já agrupado. */
data class AppState(
    val today: Long = LocalDate.now().toEpochDay(),
    val loaded: Boolean = false,
    val areas: List<Area> = emptyList(),
    /** Itens ativos (não arquivados), na ordem. */
    val items: List<Item> = emptyList(),
    val archived: List<Item> = emptyList(),
    /** itemId → (dia → registro). */
    val entries: Map<Long, Map<Long, Entry>> = emptyMap(),
    val notes: Map<Long, DayNote> = emptyMap(),
) {
    fun byDay(itemId: Long): Map<Long, Entry> = entries[itemId].orEmpty()
    fun entry(itemId: Long, day: Long): Entry? = entries[itemId]?.get(day)
    fun area(id: Long?): Area? = id?.let { a -> areas.firstOrNull { it.id == a } }

    /** Dias com pelo menos um registro (para a sequência de registro e a faixa da semana). */
    val daysWithEntries: Set<Long> by lazy { entries.values.flatMap { it.keys }.toSet() }
    val loggingStreak: Int by lazy { Logic.loggingStreak(daysWithEntries, today) }

    /** Fração dos itens programados no dia que já foram resolvidos (anéis da faixa da semana). */
    fun dayProgress(day: Long): Float {
        val due = items.filter { it.createdDay <= day && Logic.isScheduled(it, day) }
        if (due.isEmpty()) return if (day in daysWithEntries) 1f else 0f
        return due.count { Logic.isHandled(it, entry(it.id, day)) }.toFloat() / due.size
    }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = (app as DesempenhoApp).db
    private val dao = db.dao()

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    val state: StateFlow<AppState> =
        combine(dao.areas(), dao.items(), dao.entries(), dao.dayNotes(), today) { areas, items, entries, notes, t ->
            AppState(
                today = t,
                loaded = true,
                areas = areas,
                items = items.filter { !it.archived },
                archived = items.filter { it.archived },
                entries = entries.groupBy { it.itemId }.mapValues { (_, list) -> list.associateBy { it.day } },
                notes = notes.associateBy { it.day },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    /** Mensagem curta para mostrar num Snackbar (resultado de backup etc.). */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun messageShown() { _message.value = null }

    fun refreshToday() { today.value = LocalDate.now().toEpochDay() }

    // ---------- registro ----------

    /** Grava (ou apaga, se vazio) o registro e devolve o anterior, para o Desfazer. */
    private suspend fun put(itemId: Long, day: Long, value: Double?, skipped: Boolean, keepNote: Boolean = true): Entry? {
        val prev = dao.entry(itemId, day)
        val note = if (keepNote) prev?.note else null
        if (value == null && !skipped && note.isNullOrBlank()) {
            dao.deleteEntry(itemId, day)
        } else {
            dao.upsertEntry(Entry(itemId, day, value, skipped, note))
        }
        return prev
    }

    /** Volta o registro ao que era antes (Desfazer). */
    fun restore(itemId: Long, day: Long, previous: Entry?) {
        viewModelScope.launch {
            if (previous == null) dao.deleteEntry(itemId, day) else dao.upsertEntry(previous)
        }
    }

    private fun guard(day: Long) = day <= today.value // não registra o futuro

    fun setDone(item: Item, day: Long, done: Boolean, onPrev: (Entry?) -> Unit = {}) {
        if (!guard(day)) return
        viewModelScope.launch { onPrev(put(item.id, day, if (done) 1.0 else null, false)) }
    }

    fun setValue(item: Item, day: Long, value: Double?, onPrev: (Entry?) -> Unit = {}) {
        if (!guard(day)) return
        viewModelScope.launch { onPrev(put(item.id, day, value, false)) }
    }

    fun step(item: Item, day: Long, delta: Int) {
        if (!guard(day)) return
        viewModelScope.launch {
            val cur = dao.entry(item.id, day)?.takeIf { !it.skipped }?.value
            val next = Logic.stepped(cur, item.step, delta)
            put(item.id, day, if (next == 0.0) null else next, false)
        }
    }

    fun skip(item: Item, day: Long, skipped: Boolean, onPrev: (Entry?) -> Unit = {}) {
        if (!guard(day)) return
        viewModelScope.launch { onPrev(put(item.id, day, null, skipped)) }
    }

    /** Deslizar para a direita: Sim/não marca feito; contador aplica a meta do dia. */
    fun quickComplete(item: Item, day: Long, onPrev: (Entry?) -> Unit = {}) {
        when (item.type) {
            ItemType.YesNo -> setDone(item, day, true, onPrev)
            ItemType.Counter -> {
                val g = item.goal?.let { if (item.goalWeekly) it / 7.0 else it } ?: item.step
                setValue(item, day, item.shortcutValues.firstOrNull { it >= g } ?: g, onPrev)
            }
            else -> {}
        }
    }

    fun setEntryNote(item: Item, day: Long, note: String) {
        viewModelScope.launch {
            val prev = dao.entry(item.id, day)
            val clean = note.trim().ifEmpty { null }
            if (prev == null && clean == null) return@launch
            if (prev != null && prev.value == null && !prev.skipped && clean == null) {
                dao.deleteEntry(item.id, day)
            } else {
                dao.upsertEntry((prev ?: Entry(item.id, day)).copy(note = clean))
            }
        }
    }

    fun saveDayNote(note: DayNote) {
        viewModelScope.launch {
            if (note.isEmpty) dao.deleteDayNote(note.day) else dao.upsertDayNote(note)
        }
    }

    // ---------- itens ----------

    fun saveItem(item: Item) {
        viewModelScope.launch {
            val clean = item.copy(name = item.name.trim(), icon = item.icon.trim().ifEmpty { "✅" })
            if (clean.name.isEmpty()) return@launch
            if (clean.id == 0L) {
                dao.insertItem(clean.copy(createdDay = today.value, position = dao.nextItemPosition()))
            } else {
                dao.updateItem(clean)
            }
        }
    }

    fun deleteItem(item: Item) {
        viewModelScope.launch { dao.deleteItem(item) }
    }

    fun setArchived(item: Item, archived: Boolean) {
        viewModelScope.launch { dao.updateItem(item.copy(archived = archived)) }
    }

    /** Grava a nova ordem (posição = índice na lista). */
    fun reorderItems(ordered: List<Item>) {
        viewModelScope.launch {
            dao.updateItems(ordered.mapIndexed { i, it -> it.copy(position = i) }.filterIndexed { i, it -> ordered[i].position != i })
        }
    }

    fun reorderAreas(ordered: List<Area>) {
        viewModelScope.launch {
            dao.updateAreas(ordered.mapIndexed { i, it -> it.copy(position = i) }.filterIndexed { i, it -> ordered[i].position != i })
        }
    }

    fun saveArea(area: Area) {
        viewModelScope.launch {
            val clean = area.copy(name = area.name.trim())
            if (clean.name.isEmpty()) return@launch
            if (clean.id == 0L) dao.insertArea(clean.copy(position = dao.nextAreaPosition())) else dao.updateArea(clean)
        }
    }

    /** Apaga a área; os itens dela ficam sem área (nada se perde). */
    fun deleteArea(area: Area) {
        viewModelScope.launch {
            db.withTransaction {
                dao.detachItems(area.id)
                dao.deleteArea(area)
            }
        }
    }

    // ---------- backup ----------

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            try {
                val content = Backup.Content(dao.allAreasOnce(), dao.allItemsOnce(), dao.allEntriesOnce(), dao.allDayNotesOnce())
                val json = Backup.toJson(content, LocalDate.now())
                withContext(Dispatchers.IO) {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: error("não foi possível abrir o arquivo")
                    out.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                _message.value = "Backup salvo."
            } catch (e: Exception) {
                _message.value = "Não deu para salvar o backup: ${e.message}"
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
                val c = Backup.fromJson(text)
                db.withTransaction {
                    dao.deleteAllEntries()
                    dao.deleteAllItems()
                    dao.deleteAllAreas()
                    dao.deleteAllDayNotes()
                    dao.insertAreas(c.areas)
                    dao.insertItems(c.items)
                    dao.insertEntries(c.entries)
                    dao.insertDayNotes(c.dayNotes)
                }
                _message.value = "Backup restaurado: ${c.items.size} itens, ${c.days} dias com registro."
            } catch (e: IllegalArgumentException) {
                _message.value = e.message
            } catch (e: Exception) {
                _message.value = "Não deu para restaurar o backup: ${e.message}"
            }
        }
    }
}
