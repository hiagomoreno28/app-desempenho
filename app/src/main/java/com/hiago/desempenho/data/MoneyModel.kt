package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tipo de lançamento: gasto, entrada (renda), aporte (dinheiro que vai para uma caixinha)
 * ou resgate (dinheiro que sai de uma caixinha e volta para a conta).
 */
enum class MoneyKind(val label: String) {
    Expense("Gasto"), Income("Entrada"), Investment("Aporte"), Withdrawal("Resgate");

    /** Aporte e resgate movimentam uma caixinha. */
    val movesAccount get() = this == Investment || this == Withdrawal
}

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
    /** Caixinha do aporte/resgate (null nos outros tipos). */
    val accountId: Long? = null,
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
    /** Caixinha, se for um aporte fixo. */
    val accountId: Long? = null,
)

/**
 * Caixinha de investimento (reserva de emergência, ações, ...). O saldo vem do último valor
 * informado ([AccountBalance]) mais os aportes e resgates lançados depois dele.
 */
@Entity(tableName = "money_accounts")
data class MoneyAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "🏦",
    /** Meta em meses de gasto (reserva de emergência); null = sem meta. */
    val targetMonths: Int? = null,
    val position: Int = 0,
    val archived: Boolean = false,
)

/** Saldo de uma caixinha informado à mão num dia (valor da carteira, rendimento da reserva). */
@Entity(tableName = "money_balances", primaryKeys = ["accountId", "day"])
data class AccountBalance(
    val accountId: Long,
    val day: Long,
    val value: Double,
)

/** Patrimônio total informado à mão antes das caixinhas (fica como histórico). */
@Entity(tableName = "money_wealth")
data class WealthSnapshot(
    @PrimaryKey val day: Long,
    val value: Double,
)
