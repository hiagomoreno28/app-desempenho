package com.hiago.desempenho.data

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Bloqueio do app. O PIN (4 a 6 dígitos) nunca é guardado: fica só o hash SHA-256 com sal,
 * no formato "sal:hash" em hexadecimal. Nada disso vai para o backup.
 */
object AppLock {
    /** Depois de quanto tempo fora do app ele pede o PIN de novo. */
    const val GRACE_MS = 60_000L
    val PIN_LENGTH = 4..6

    fun validPin(pin: String): Boolean = pin.length in PIN_LENGTH && pin.all(Char::isDigit)

    fun hash(pin: String, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }): String =
        salt.hex() + ":" + digest(salt, pin).hex()

    fun check(pin: String, stored: String?): Boolean {
        if (stored == null) return false
        val parts = stored.split(':')
        if (parts.size != 2) return false
        val salt = runCatching { parts[0].unhex() }.getOrNull() ?: return false
        return MessageDigest.isEqual(digest(salt, pin).hex().toByteArray(), parts[1].toByteArray())
    }

    /** Volta a pedir o PIN? [leftAt] = quando o app foi para segundo plano (null = acabou de abrir). */
    fun shouldLock(enabled: Boolean, leftAt: Long?, now: Long): Boolean =
        enabled && (leftAt == null || now - leftAt >= GRACE_MS)

    /** Espera depois de errar: 5 erros seguidos = 30 s, e dobra a cada 5 a mais (até 10 min). */
    fun waitMs(failures: Int): Long {
        if (failures < 5) return 0
        val rounds = (failures / 5 - 1).coerceAtMost(5)
        return (30_000L shl rounds).coerceAtMost(600_000L)
    }

    private fun digest(salt: ByteArray, pin: String): ByteArray =
        MessageDigest.getInstance("SHA-256").run { update(salt); digest(pin.toByteArray()) }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.unhex() = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
