package com.aefiles.es.core.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class AppLockPinTest {

    @Test
    fun `isValidPin accepts 4 to 8 numeric digits only`() {
        assertTrue(AppLockRepository.isValidPin("1234"))
        assertTrue(AppLockRepository.isValidPin("000000"))
        assertTrue(AppLockRepository.isValidPin("98765432"))

        assertFalse(AppLockRepository.isValidPin(""))
        assertFalse(AppLockRepository.isValidPin("123"))
        assertFalse(AppLockRepository.isValidPin("123456789"))
        assertFalse(AppLockRepository.isValidPin("12a4"))
    }

    @Test
    fun `hashPin and verifyPinHash match correct PIN and reject wrong PIN or salt`() {
        val salt1 = ByteArray(16) { it.toByte() }
        val salt2 = ByteArray(16) { (it + 1).toByte() }
        val salt1B64 = Base64.getEncoder().encodeToString(salt1)
        val salt2B64 = Base64.getEncoder().encodeToString(salt2)

        val hash1 = AppLockRepository.hashPin("2580", salt1)
        val hash2 = AppLockRepository.hashPin("2580", salt2)

        assertNotEquals("Different salts must yield different hashes", hash1, hash2)
        assertTrue(AppLockRepository.verifyPinHash("2580", salt1B64, hash1))
        assertFalse(AppLockRepository.verifyPinHash("2581", salt1B64, hash1))
        assertFalse(AppLockRepository.verifyPinHash("2580", salt2B64, hash1))
        assertFalse(AppLockRepository.verifyPinHash("", salt1B64, hash1))
        assertFalse(AppLockRepository.verifyPinHash("2580", "not-base64!!!", hash1))
    }
}
