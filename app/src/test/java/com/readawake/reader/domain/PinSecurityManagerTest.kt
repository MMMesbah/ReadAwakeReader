package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinSecurityManagerTest {

    @Test
    fun validatesFourDigitPinFormat() {
        assertTrue(PinSecurityManager.isValidPin("0429"))
        assertFalse(PinSecurityManager.isValidPin(""))
        assertFalse(PinSecurityManager.isValidPin("123"))
        assertFalse(PinSecurityManager.isValidPin("12345"))
        assertFalse(PinSecurityManager.isValidPin("12a4"))
    }

    @Test
    fun saltedSha256HashVerifiesCorrectPinAndRejectsWrongPinOrSalt() {
        val salt1 = PinSecurityManager.generateSalt()
        val salt2 = PinSecurityManager.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash1 = PinSecurityManager.hashPin("2580", salt1)
        val hash2 = PinSecurityManager.hashPin("2580", salt2)
        assertEquals(64, hash1.length)
        assertNotEquals(hash1, hash2)

        assertTrue(PinSecurityManager.verifyPin("2580", salt1, hash1))
        assertFalse(PinSecurityManager.verifyPin("0852", salt1, hash1))
        assertFalse(PinSecurityManager.verifyPin("2580", salt2, hash1))
        assertFalse(PinSecurityManager.verifyPin("25", salt1, hash1))
    }
}
