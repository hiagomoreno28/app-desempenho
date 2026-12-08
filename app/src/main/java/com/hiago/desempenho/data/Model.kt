package com.hiago.desempenho.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Como um item é registrado. Hábito = Sim/não. */
enum class ItemType(val label: String) {
    YesNo("Sim/não"), Counter("Contador"), Rating("Nota 1 a 5"), Number("Número")
}

enum class Frequency { Daily, Weekdays, TimesPerWeek }

enum class DayPeriod(val label: String) {
    Morning("Manhã"), Afternoon("Tarde"), Night("Noite"), Anytime("Qualquer hora")
}

/** Como os valores de vários dias viram o valor de um período. */
enum class Aggregation(val label: String) { Sum("Soma"), Average("Média"), Last("Último valor") }

enum class BetterWhen(val label: String) { Higher("Maior"), Lower("Menor"), Neutral("Tanto faz") }

/** Uma parte da vida (Saúde, Estudos...). Datas são "epoch days" (dias desde 01/01/1970). */
@Entity(tableName = "areas")
data class Area(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "⭐",
    val colorIndex: Int = 0,
    val position: Int = 0,
    val hidden: Boolean = false,
)

/** Um hábito ou métrica. */
@Entity(tableName = "items", indices = [Index("areaId")])
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val areaId: Long? = null,
    val name: String,
    val icon: String = "✅",
    val colorIndex: Int = 0,
    val type: ItemType = ItemType.YesNo,
    /** Unidade mostrada ao lado do valor: "min", "h", "kg", "págs". */
    val unit: String = "",
    /** Passo do contador (+ e −). */
    val step: Double = 1.0,
    /** Atalhos do contador, separados por vírgula: "30,45,60,90". */
    val shortcuts: String = "",
    val frequency: Frequency = Frequency.Daily,
    /** Dias da semana para Frequency.Weekdays: bit 0 = segunda ... bit 6 = domingo. */
    val weekdays: Int = 0b1111111,
    /** Vezes por semana para Frequency.TimesPerWeek. */
    val timesPerWeek: Int = 0,
    /** Meta (por dia, ou por semana se goalWeekly). */
    val goal: Double? = null,
    val goalWeekly: Boolean = false,
    val dayPeriod: DayPeriod = DayPeriod.Anytime,
    val aggregation: Aggregation = Aggregation.Sum,
    val betterWhen: BetterWhen = BetterWhen.Higher,
    /** Pode ser apontado como gargalo nos Insights. */
    val bottleneck: Boolean = true,
    /** Aparece no fim de semana leve. */
    val essential: Boolean = false,
    val createdDay: Long,
    val position: Int = 0,
    val archived: Boolean = false,
    /** Blocos de horário em minutos do dia: "840-900,1200-1230" (14:00 às 15:00 e 20:00 às 20:30). */
    @ColumnInfo(defaultValue = "") val slots: String = "",
    /** Metas parciais ao longo do dia, acumuladas: "900=0.5;1260=1" (até 15:00, 0,5; até 21:00, 1). */
    @ColumnInfo(defaultValue = "") val milestones: String = "",
    /** Avisar no começo de cada bloco, se ainda estiver pendente. */
    @ColumnInfo(defaultValue = "0") val slotReminder: Boolean = false,
) {
    val shortcutValues: List<Double>
        get() = shortcuts.split(',').mapNotNull { it.trim().replace(',', '.').toDoubleOrNull() }
}

/**
 * Registro de um item num dia. Sim/não: value = 1. Contador: total do dia. Nota: 1 a 5. Número: o valor.
 * skipped = pulado de propósito (não quebra a sequência).
 */
@Entity(
    tableName = "entries",
    primaryKeys = ["itemId", "day"],
    foreignKeys = [
        ForeignKey(
            entity = Item::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("day")],
)
data class Entry(
    val itemId: Long,
    val day: Long,
    val value: Double? = null,
    val skipped: Boolean = false,
    val note: String? = null,
)

/** Nota do dia: três perguntas curtas opcionais e um texto livre (versão 3 do banco). */
@Entity(tableName = "day_notes")
data class DayNote(
    @PrimaryKey val day: Long,
    val energy: String = "",
    val drain: String = "",
    val tomorrow: String = "",
    @ColumnInfo(defaultValue = "") val free: String = "",
) {
    val isEmpty get() = energy.isBlank() && drain.isBlank() && tomorrow.isBlank() && free.isBlank()
}

/** As 8 cores de área do tema (ARGB do claro), usadas para converter cores antigas. */
val PaletteArgb: List<Long> = listOf(
    0xFF2E9E6A, 0xFF3B7BE0, 0xFF8A5CD6, 0xFFE0483E,
    0xFFD9527F, 0xFFE8833A, 0xFFC9971A, 0xFF1E9BB0,
)

/** Cores do app Hábitos antigo (PR #1) na ordem do seletor, mapeadas para o índice mais parecido. */
private val OldColors: Map<Long, Int> = mapOf(
    0xFF3DDC97 to 0, 0xFF4EA8FF to 1, 0xFFFFB547 to 6, 0xFFFF6B6B to 3,
    0xFFB28DFF to 2, 0xFF2ED3D3 to 7, 0xFFFF8AD8 to 4, 0xFFC5E063 to 0,
)

fun colorIndexFromArgb(argb: Long): Int {
    val v = argb or 0xFF000000L
    PaletteArgb.indexOf(v).takeIf { it >= 0 }?.let { return it }
    OldColors[v]?.let { return it }
    return 0
}
