package com.readawake.reader.domain

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurityManager {

    private const val SALT_BYTES = 16
    private val random = SecureRandom()

    fun isValidPin(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() }

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        random.nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPin(pin: String, salt: String): String {
        require(isValidPin(pin)) { "PIN must be exactly 4 digits." }
        require(salt.isNotBlank()) { "Salt must not be blank." }
        val input = "$salt:$pin".toByteArray(StandardCharsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(input)
        return digest.toHexString()
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (!isValidPin(pin) || salt.isBlank() || expectedHash.isBlank()) {
            return false
        }
        val actualHash = hashPin(pin, salt)
        return MessageDigest.isEqual(
            actualHash.toByteArray(StandardCharsets.UTF_8),
            expectedHash.lowercase().toByteArray(StandardCharsets.UTF_8)
        )
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }
}
