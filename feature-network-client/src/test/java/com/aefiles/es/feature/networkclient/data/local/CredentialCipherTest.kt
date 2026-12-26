package com.aefiles.es.feature.networkclient.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class CredentialCipherTest {

    private fun generateTestKey(): SecretKey {
        val generator = KeyGenerator.getInstance("AES")
        generator.init(256)
        return generator.generateKey()
    }

    @Test
    fun `encryptWithKey and decryptWithKey round-trip secret text`() {
        val key = generateTestKey()
        val secret = "s3cr3t!P@ssw0rd-with-utf8-✓"

        val encrypted = CredentialCipher.encryptWithKey(key, secret)
        assertTrue(encrypted.startsWith(CredentialCipher.PREFIX))
        assertNotEquals(secret, encrypted)

        val decrypted = CredentialCipher.decryptWithKey(key, encrypted)
        assertEquals(secret, decrypted)
    }

    @Test
    fun `encryptWithKey uses random IV producing distinct ciphertexts`() {
        val key = generateTestKey()
        val a = CredentialCipher.encryptWithKey(key, "same-password")
        val b = CredentialCipher.encryptWithKey(key, "same-password")
        assertNotEquals(a, b)
        assertEquals("same-password", CredentialCipher.decryptWithKey(key, a))
        assertEquals("same-password", CredentialCipher.decryptWithKey(key, b))
    }

    @Test
    fun `decryptWithKey passes legacy plaintext values through unchanged`() {
        val key = generateTestKey()
        assertEquals("legacy-plain", CredentialCipher.decryptWithKey(key, "legacy-plain"))
    }
}
