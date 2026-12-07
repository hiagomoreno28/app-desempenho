package com.hiago.desempenho.data

import java.time.LocalDate

/** Data digitada como dd/mm/aaaa: guarda só os dígitos e mostra as barras sozinhas. */
object DateInput {
    /** Mantém só os dígitos, no máximo 8 (ddmmaaaa). */
    fun digits(text: String): String = text.filter { it.isDigit() }.take(8)

    fun fromDay(day: Long?): String = day?.let {
        val d = LocalDate.ofEpochDay(it)
        "%02d%02d%04d".format(d.dayOfMonth, d.monthValue, d.year)
    } ?: ""

    /** "2806" -> "28/06"; "28062003" -> "28/06/2003". */
    fun mask(digits: String): String = buildString {
        digits.forEachIndexed { i, c ->
            if (i == 2 || i == 4) append('/')
            append(c)
        }
    }

    /** Posição no texto com barras para uma posição nos dígitos. */
    fun toMasked(offset: Int, length: Int): Int {
        val o = offset.coerceIn(0, length)
        return when {
            o <= 2 -> o
            o <= 4 -> o + 1
            else -> o + 2
        }
    }

    /** Posição nos dígitos para uma posição no texto com barras. */
    fun toDigits(offset: Int, length: Int): Int = when {
        offset <= 2 -> offset
        offset <= 5 -> offset - 1
        else -> offset - 2
    }.coerceIn(0, length)

    /** Data válida, de 1900 em diante e antes de hoje; null se incompleta ou inválida. */
    fun parse(digits: String, today: LocalDate = LocalDate.now()): LocalDate? {
        if (digits.length != 8) return null
        val d = runCatching {
            LocalDate.of(digits.substring(4).toInt(), digits.substring(2, 4).toInt(), digits.substring(0, 2).toInt())
        }.getOrNull() ?: return null
        return d.takeIf { it.isBefore(today) && it.year > 1900 }
    }
}
