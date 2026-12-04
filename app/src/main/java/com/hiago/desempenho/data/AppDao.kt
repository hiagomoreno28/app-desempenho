package com.hiago.desempenho.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- áreas ---
    @Query("SELECT * FROM areas ORDER BY position, id")
    fun areas(): Flow<List<Area>>

    @Insert
    suspend fun insertArea(area: Area): Long

    @Update
    suspend fun updateArea(area: Area)

    @Update
    suspend fun updateAreas(areas: List<Area>)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM areas")
    suspend fun nextAreaPosition(): Int

    @Query("UPDATE items SET areaId = NULL WHERE areaId = :areaId")
    suspend fun detachItems(areaId: Long)

    @Delete
    suspend fun deleteArea(area: Area)

    // --- itens ---
    @Query("SELECT * FROM items ORDER BY position, id")
    fun items(): Flow<List<Item>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM items")
    suspend fun nextItemPosition(): Int

    @Insert
    suspend fun insertItem(item: Item): Long

    @Update
    suspend fun updateItem(item: Item)

    @Update
    suspend fun updateItems(items: List<Item>)

    @Delete
    suspend fun deleteItem(item: Item)

    // --- registros ---
    @Query("SELECT * FROM entries")
    fun entries(): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE itemId = :itemId AND day = :day")
    suspend fun entry(itemId: Long, day: Long): Entry?

    @Upsert
    suspend fun upsertEntry(entry: Entry)

    @Query("DELETE FROM entries WHERE itemId = :itemId AND day = :day")
    suspend fun deleteEntry(itemId: Long, day: Long)

    // --- nota do dia ---
    @Query("SELECT * FROM day_notes")
    fun dayNotes(): Flow<List<DayNote>>

    @Upsert
    suspend fun upsertDayNote(note: DayNote)

    @Query("DELETE FROM day_notes WHERE day = :day")
    suspend fun deleteDayNote(day: Long)

    // --- backup ---
    @Query("SELECT * FROM areas ORDER BY position, id")
    suspend fun allAreasOnce(): List<Area>

    @Query("SELECT * FROM items ORDER BY position, id")
    suspend fun allItemsOnce(): List<Item>

    @Query("SELECT * FROM entries ORDER BY itemId, day")
    suspend fun allEntriesOnce(): List<Entry>

    @Query("SELECT * FROM day_notes ORDER BY day")
    suspend fun allDayNotesOnce(): List<DayNote>

    @Query("DELETE FROM entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM areas")
    suspend fun deleteAllAreas()

    @Query("DELETE FROM day_notes")
    suspend fun deleteAllDayNotes()

    @Insert
    suspend fun insertAreas(areas: List<Area>)

    @Insert
    suspend fun insertItems(items: List<Item>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<Entry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDayNotes(notes: List<DayNote>)
}
