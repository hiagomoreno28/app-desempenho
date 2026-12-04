package com.hiago.desempenho.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Habit::class, Check::class], version = 1, exportSchema = true)
abstract class HabitDatabase : RoomDatabase() {
    abstract fun dao(): HabitDao

    companion object {
        fun create(context: Context): HabitDatabase =
            Room.databaseBuilder(context, HabitDatabase::class.java, "desempenho.db").build()
    }
}
