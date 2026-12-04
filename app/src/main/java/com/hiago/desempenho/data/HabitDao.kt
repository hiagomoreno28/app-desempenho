package com.hiago.desempenho.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY position, id")
    fun habits(): Flow<List<Habit>>

    @Query("SELECT * FROM checks")
    fun checks(): Flow<List<Check>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM habits")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insertHabit(habit: Habit): Long

    @Update
    suspend fun updateHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCheck(check: Check)

    @Query("DELETE FROM checks WHERE habitId = :habitId AND day = :day")
    suspend fun deleteCheck(habitId: Long, day: Long)

    // --- backup ---

    @Query("SELECT * FROM habits ORDER BY position, id")
    suspend fun allHabitsOnce(): List<Habit>

    @Query("SELECT * FROM checks ORDER BY habitId, day")
    suspend fun allChecksOnce(): List<Check>

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("DELETE FROM checks")
    suspend fun deleteAllChecks()

    @Insert
    suspend fun insertHabits(habits: List<Habit>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChecks(checks: List<Check>)
}
