package com.hiago.desempenho

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.hiago.desempenho.data.SleepLog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Health Connect: lê passos do dia, a última noite de sono e o peso mais recente.
 * Só leitura; nada sai do celular. Tudo opcional: sem o Health Connect, o resto do app segue igual.
 */
object HealthSync {
    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    enum class Status { Unavailable, NeedsUpdate, Available }

    fun status(context: Context): Status = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> Status.Available
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Status.NeedsUpdate
        else -> Status.Unavailable
    }

    suspend fun granted(context: Context): Set<String> =
        if (status(context) != Status.Available) emptySet()
        else HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().intersect(permissions)

    /** O que veio do Health Connect para [day]. */
    data class Reading(val steps: Long?, val sleep: SleepLog?, val weight: Pair<Long, Double>?)

    suspend fun read(context: Context, day: Long): Reading {
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        val zone = ZoneId.systemDefault()
        val date = LocalDate.ofEpochDay(day)
        val start = date.atStartOfDay(zone).toInstant()
        val now = Instant.now()

        val steps = if (HealthPermission.getReadPermission(StepsRecord::class) !in granted) null else runCatching {
            client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(start, now)))[StepsRecord.COUNT_TOTAL]
        }.getOrNull()

        // noite de sono: a sessão mais longa entre as 18h de ontem e as 14h de hoje
        val sleep = if (HealthPermission.getReadPermission(SleepSessionRecord::class) !in granted) null else runCatching {
            val from = date.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
            val to = date.atTime(14, 0).atZone(zone).toInstant()
            client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(from, to))).records
                .maxByOrNull { it.endTime.epochSecond - it.startTime.epochSecond }
                ?.let { s ->
                    val bed = s.startTime.atZone(zone).toLocalTime()
                    val wake = s.endTime.atZone(zone).toLocalTime()
                    SleepLog(day = day, bedMinute = bed.hour * 60 + bed.minute, wakeMinute = wake.hour * 60 + wake.minute)
                }
        }.getOrNull()

        val weight = if (HealthPermission.getReadPermission(WeightRecord::class) !in granted) null else runCatching {
            val from = date.minusDays(30).atStartOfDay(zone).toInstant()
            client.readRecords(ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.between(from, now))).records
                .maxByOrNull { it.time }
                ?.let { it.time.atZone(zone).toLocalDate().toEpochDay() to it.weight.inKilograms }
        }.getOrNull()

        return Reading(steps, sleep, weight)
    }
}
