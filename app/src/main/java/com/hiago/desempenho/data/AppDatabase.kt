package com.hiago.desempenho.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Area::class, Item::class, Entry::class, DayNote::class],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "desempenho.db")
                .addMigrations(MIGRATION_1_2)
                .build()

        /** Versão 1 (só hábitos: tabelas habits e checks) → versão 2 (áreas, itens de 4 tipos, registros). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema2.create(db)
                db.query("SELECT id, name, icon, color, createdDay, position, archived FROM habits").use { c ->
                    while (c.moveToNext()) {
                        val v = ContentValues().apply {
                            put("id", c.getLong(0))
                            put("name", c.getString(1))
                            put("icon", c.getString(2))
                            put("colorIndex", colorIndexFromArgb(c.getLong(3)))
                            put("type", ItemType.YesNo.name)
                            put("unit", "")
                            put("step", 1.0)
                            put("shortcuts", "")
                            put("frequency", Frequency.Daily.name)
                            put("weekdays", 0b1111111)
                            put("timesPerWeek", 0)
                            put("goalWeekly", 0)
                            put("dayPeriod", DayPeriod.Anytime.name)
                            put("aggregation", Aggregation.Sum.name)
                            put("betterWhen", BetterWhen.Higher.name)
                            put("bottleneck", 1)
                            put("essential", 0)
                            put("createdDay", c.getLong(4))
                            put("position", c.getInt(5))
                            put("archived", c.getInt(6))
                        }
                        db.insert("items", SQLiteDatabase.CONFLICT_REPLACE, v)
                    }
                }
                db.execSQL("INSERT OR REPLACE INTO entries (itemId, day, value, skipped, note) SELECT habitId, day, 1.0, 0, NULL FROM checks")
                db.execSQL("DROP TABLE checks")
                db.execSQL("DROP TABLE habits")
            }
        }
    }
}

/** SQL da versão 2, igual ao que o Room gera (app/schemas/.../2.json). */
internal object Schema2 {
    fun create(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `areas` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
                "`icon` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `position` INTEGER NOT NULL, `hidden` INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `areaId` INTEGER, " +
                "`name` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorIndex` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                "`unit` TEXT NOT NULL, `step` REAL NOT NULL, `shortcuts` TEXT NOT NULL, `frequency` TEXT NOT NULL, " +
                "`weekdays` INTEGER NOT NULL, `timesPerWeek` INTEGER NOT NULL, `goal` REAL, `goalWeekly` INTEGER NOT NULL, " +
                "`dayPeriod` TEXT NOT NULL, `aggregation` TEXT NOT NULL, `betterWhen` TEXT NOT NULL, " +
                "`bottleneck` INTEGER NOT NULL, `essential` INTEGER NOT NULL, `createdDay` INTEGER NOT NULL, " +
                "`position` INTEGER NOT NULL, `archived` INTEGER NOT NULL)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_items_areaId` ON `items` (`areaId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `entries` (`itemId` INTEGER NOT NULL, `day` INTEGER NOT NULL, `value` REAL, " +
                "`skipped` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`itemId`, `day`), " +
                "FOREIGN KEY(`itemId`) REFERENCES `items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_day` ON `entries` (`day`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `day_notes` (`day` INTEGER NOT NULL, `energy` TEXT NOT NULL, " +
                "`drain` TEXT NOT NULL, `tomorrow` TEXT NOT NULL, PRIMARY KEY(`day`))",
        )
    }
}
