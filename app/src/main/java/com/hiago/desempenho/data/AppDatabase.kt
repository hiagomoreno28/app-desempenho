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
    entities = [
        Area::class, Item::class, Entry::class, DayNote::class,
        MoneyCategory::class, MoneyEntry::class, Recurring::class, WealthSnapshot::class,
        MoneyAccount::class, AccountBalance::class,
        Review::class, FavoriteQuote::class, ControlNote::class, WeeklyReview::class,
        Book::class, ReadingSession::class, BookNote::class,
        WaterDay::class, SleepLog::class, Fast::class, BodyPhoto::class,
        MoodLog::class, Gratitude::class, BreathSession::class,
        Project::class, Task::class, Pomodoro::class, WeekPlan::class,
        Deck::class, Card::class, Course::class, StudySession::class, LanguageEntry::class,
        Wish::class, Subscription::class,
        AreaGoal::class,
        Workout::class, WorkoutSet::class, BodyMeasure::class, StoicPractice::class,
    ],
    version = 16,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "desempenho.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16)
                .build()

        /** Versão 15 → 16: treinos, peso e medidas, exercícios estoicos e destaques na frase do dia. */
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema16.plan.forEach(db::execSQL)
            }
        }

        /** Versão 14 → 15: metas com prazo por área. */
        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema15.plan.forEach(db::execSQL)
            }
        }

        /** Versão 13 → 14: horários e metas parciais nos itens. */
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema14.plan.forEach(db::execSQL)
            }
        }

        /** Versão 12 → 13: Dinheiro (lista de desejos e assinaturas). */
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema13.plan.forEach(db::execSQL)
            }
        }

        /** Versão 11 → 12: Estudo (flashcards, cursos, sessões e diário de idiomas). */
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema12.study.forEach(db::execSQL)
            }
        }

        /** Versão 10 → 11: Produtividade (projetos, tarefas, pomodoros e planejamento da semana). */
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema11.prod.forEach(db::execSQL)
            }
        }

        /** Versão 9 → 10: Mente (humor, gratidão e meditação/respiração). */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema10.mind.forEach(db::execSQL)
            }
        }

        /** Versão 8 → 9: Corpo (água, sono, jejum e fotos de progresso). */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema9.body.forEach(db::execSQL)
            }
        }

        /** Versão 7 → 8: ISBN e capa dos livros. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema8.alter.forEach(db::execSQL)
            }
        }

        /** Versão 6 → 7: leitura (estante, sessões e aprendizados). */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema7.reading.forEach(db::execSQL)
            }
        }

        /** Versão 5 → 6: revisões estoicas, frases favoritas, dicotomia do controle e revisão de domingo. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema6.stoic.forEach(db::execSQL)
            }
        }

        /** Versão 4 → 5: caixinhas de investimento (as padrão são criadas ao abrir o Dinheiro). */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema5.accounts.forEach(db::execSQL)
                Schema5.alter.forEach(db::execSQL)
            }
        }

        /** Versão 3 → 4: tabelas da aba Dinheiro. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema4.money.forEach(db::execSQL)
            }
        }

        /** Versão 2 → 3: texto livre na nota do dia (anotações importadas do painel web). */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(Schema3.MIGRATE_2_3)
            }
        }

        /** Versão 1 (só hábitos: tabelas habits e checks) → versão 2 (áreas, itens de 4 tipos, registros). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                Schema2.statements.forEach(db::execSQL)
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
