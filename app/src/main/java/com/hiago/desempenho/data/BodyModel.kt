package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Água bebida no dia, em mililitros. */
@Entity(tableName = "body_water")
data class WaterDay(
    @PrimaryKey val day: Long,
    val ml: Int,
)

/**
 * Uma noite de sono, guardada no dia em que acordou. Os horários são minutos desde a meia-noite
 * (23:30 = 1410); dormir antes da meia-noite e acordar depois é o caso normal.
 */
@Entity(tableName = "body_sleep")
data class SleepLog(
    @PrimaryKey val day: Long,
    val bedMinute: Int,
    val wakeMinute: Int,
    /** Como acordou, de 1 a 5 (null = não informado). */
    val quality: Int? = null,
) {
    val minutes: Int get() = Body.sleepMinutes(bedMinute, wakeMinute)
}

/** Jejum: [endAt] null = em andamento. Horários em epoch ms. */
@Entity(tableName = "body_fasts")
data class Fast(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startAt: Long,
    val endAt: Long? = null,
    val goalHours: Int = 16,
) {
    val running: Boolean get() = endAt == null
    fun elapsedMs(now: Long): Long = ((endAt ?: now) - startAt).coerceAtLeast(0)
    val goalMs: Long get() = goalHours * 3_600_000L
    fun reached(now: Long): Boolean = goalHours > 0 && elapsedMs(now) >= goalMs
}

/**
 * Foto de progresso. O arquivo fica só no celular (pasta "fotos" do app) e não vai no backup.
 * [file] é o nome do arquivo dentro dessa pasta.
 */
@Entity(tableName = "body_photos")
data class BodyPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val file: String,
    val note: String = "",
)

/** Metas e lembretes do Corpo (ficam nos ajustes; as metas vão no backup). */
data class BodyGoals(
    val waterMl: Int = 2000,
    val cupMl: Int = 250,
    val sleepMinutes: Int = 480,
    val fastHours: Int = 16,
)

/** Lembretes do Corpo. Horas inteiras (0–23); [sleepAt] em minutos desde a meia-noite. */
data class BodyReminders(
    val water: Boolean = false,
    val waterEvery: Int = 2,
    val waterFrom: Int = 9,
    val waterTo: Int = 21,
    val sleep: Boolean = false,
    val sleepAt: Int = 22 * 60 + 30,
    val fastEnd: Boolean = true,
)
