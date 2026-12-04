package com.hiago.desempenho.ui.components

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val PtBr: Locale = Locale.forLanguageTag("pt-BR")

/** Número em pt-BR: vírgula decimal, ponto de milhar, até [decimals] casas. */
fun fmt(value: Double, decimals: Int = 1): String {
    val nf = NumberFormat.getNumberInstance(PtBr)
    nf.maximumFractionDigits = decimals
    nf.minimumFractionDigits = 0
    return nf.format(value)
}

fun fmtMoney(value: Double): String {
    val nf = NumberFormat.getNumberInstance(PtBr)
    nf.minimumFractionDigits = 2
    nf.maximumFractionDigits = 2
    return "R$ " + nf.format(value)
}

fun diasText(n: Int) = if (n == 1) "1 dia" else "$n dias"

/** "quinta, 4 de dezembro" */
fun longDate(day: Long): String =
    LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PtBr))
        .replace("-feira", "")

/** "qui, 4 dez" */
fun shortDate(day: Long): String {
    val d = LocalDate.ofEpochDay(day)
    return "${weekdayShort(day).lowercase()}, ${d.dayOfMonth} " +
        d.month.getDisplayName(TextStyle.SHORT, PtBr).replace(".", "")
}

/** "Seg", "Ter"... */
fun weekdayShort(day: Long): String =
    LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.SHORT, PtBr)
        .replace(".", "").take(3).replaceFirstChar { it.uppercase() }

/** "S", "T", "Q"... */
fun weekdayLetter(day: Long): String = weekdayShort(day).take(1)
