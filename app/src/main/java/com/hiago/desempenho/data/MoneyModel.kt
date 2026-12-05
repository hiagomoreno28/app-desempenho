package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tipo de lançamento: gasto, entrada (renda) ou aporte (dinheiro guardado/investido). */
enum class MoneyKind(val label: String) { Expense("Gasto"), Income("Entrada"), Investment("Aporte") }

/** Categoria de gasto, com orçamento mensal opcional. */
@Entity(tableName = "money_categories")
data class MoneyCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "💸",
    val colorIndex: Int = 0,
    /** Orçamento por mês; null = sem orçamento. */
    val budget: Double? = null,
    val position: Int = 0,
    val archived: Boolean = false,
)

/**
 * Um lançamento. Compra parcelada vira uma linha por mês com o mesmo [installmentGroup]
 * ([installment] de 1 a [installments]). Conta fixa lançada sozinha tem [recurringId] e
 * fica [confirmed] = false até a pessoa conferir.
 */
@Entity(tableName = "money_entries", indices = [Index("day")])
data class MoneyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val kind: MoneyKind = MoneyKind.Expense,
    /** Sempre positivo. */
    val amount: Double,
    val categoryId: Long? = null,
    val description: String = "",
    val payment: String = "",
    val installmentGroup: Long? = null,
    val installment: Int = 0,
    val installments: Int = 0,
    val recurringId: Long? = null,
    val confirmed: Boolean = true,
) {
    val isInstallment get() = installments > 1
}

/** Conta fixa: entra sozinha todo mês no dia do vencimento. */
@Entity(tableName = "money_recurring")
data class Recurring(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: MoneyKind = MoneyKind.Expense,
    val amount: Double,
    val categoryId: Long? = null,
    /** Dia do vencimento (1 a 31; em meses curtos vale o último dia). */
    val dayOfMonth: Int,
    val active: Boolean = true,
    /** Último mês lançado, como aaaamm (0 = nunca). */
    val lastMonth: Int = 0,
)

/** Patrimônio investido informado à mão (normalmente uma vez por mês). */
@Entity(tableName = "money_wealth")
data class WealthSnapshot(
    @PrimaryKey val day: Long,
    val value: Double,
)
