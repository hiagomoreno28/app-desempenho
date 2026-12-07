package com.hiago.desempenho.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Desejo de compra com contagem até poder comprar: o dinheiro vem do que já foi guardado
 * (ou do saldo de uma caixinha) mais um valor por mês, e há uma espera mínima contra impulso.
 */
@Entity(tableName = "wishes")
data class Wish(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val price: Double,
    /** Já guardado para isso (ignorado se ligado a uma caixinha). */
    val saved: Double = 0.0,
    /** Quanto separo por mês para isso. */
    val monthly: Double = 0.0,
    /** Caixinha cujo saldo conta como guardado (null = valor manual). */
    val accountId: Long? = null,
    val addedDay: Long,
    /** Dias de espera antes de comprar (0 = sem espera). */
    val waitDays: Int = 30,
    val boughtDay: Long? = null,
    val position: Int = 0,
    val note: String = "",
)

enum class Cycle(val label: String, val months: Int) { Monthly("Mensal", 1), Quarterly("Trimestral", 3), Semiannual("Semestral", 6), Yearly("Anual", 12) }

/** Assinatura com data de renovação e aviso alguns dias antes. */
@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double,
    val cycle: Cycle = Cycle.Monthly,
    /** Próxima renovação (epochDay). */
    val nextDay: Long,
    val categoryId: Long? = null,
    /** Avisar quantos dias antes (0 = no dia). */
    val remindDays: Int = 3,
    val active: Boolean = true,
    /** Ao renovar, lança o gasto (a conferir) no Dinheiro. */
    val autoLog: Boolean = false,
    val note: String = "",
)
