package com.hiago.desempenho.data

import java.util.Locale

/** Registrar com um toque: deslizar em Hoje e os botões dos lembretes. */
object QuickLog {
    /** Quantos botões o Android mostra numa notificação. */
    const val MAX_BUTTONS = 3

    /** O valor de "feito": 1 no Sim/não, a meta do dia no contador. null = precisa abrir o app (nota, número). */
    fun value(item: Item): Double? = when (item.type) {
        ItemType.YesNo -> 1.0
        ItemType.Counter -> {
            val g = item.goal?.let { if (item.goalWeekly) it / 7.0 else it } ?: item.step
            item.shortcutValues.firstOrNull { it >= g } ?: g
        }
        else -> null
    }

    /** Botões do lembrete: um por item, com o que será registrado no contador ("Leitura 20 min"). */
    fun buttons(items: List<Item>): List<Pair<Item, String>> =
        items.filter { value(it) != null }.take(MAX_BUTTONS).map { i ->
            val done = if (items.size == 1) "Feito" else i.name
            i to if (i.type == ItemType.YesNo) done else "$done ${number(value(i)!!)} ${i.unit}".trim()
        }

    private fun number(v: Double): String =
        if (v == Math.floor(v)) v.toLong().toString() else String.format(Locale.forLanguageTag("pt-BR"), "%.1f", v)
}

/** Grava (ou apaga, se vazio) o registro do dia e devolve o anterior, para o Desfazer. */
suspend fun AppDao.record(itemId: Long, day: Long, value: Double?, skipped: Boolean, keepNote: Boolean = true): Entry? {
    if (MoneyMetrics.isVirtual(itemId)) return null // métricas do Dinheiro vêm dos lançamentos
    val prev = entry(itemId, day)
    // corrigir um registro do Forja o torna manual: a próxima leitura não desfaz
    val note = if (Forja.isFromForja(prev)) Forja.MANUAL else if (keepNote) prev?.note else null
    if (value == null && !skipped && note.isNullOrBlank()) {
        deleteEntry(itemId, day)
    } else {
        upsertEntry(Entry(itemId, day, value, skipped, note))
    }
    return prev
}
