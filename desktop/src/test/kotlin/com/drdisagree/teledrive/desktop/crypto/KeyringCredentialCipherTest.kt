package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.crypto.CredentialCipher
import java.io.IOException
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyringCredentialCipherTest {

    private class FakeKeyringBackend(
        override val name: String = "Fake Keyring",
        var available: Boolean = true
    ) : OsKeyringBackend {
        private val keys = mutableMapOf<String, ByteArray>()
        var storeCalls = 0

        override fun readKey(service: String, account: String): ByteArray? =
            if (available) keys["$service::$account"]?.copyOf() else null

        override fun storeKey(service: String, account: String, key: ByteArray): Boolean {
            if (!available) return false
            storeCalls++
            keys["$service::$account"] = key.copyOf()
            return true
        }
    }

    private class FakeFallbackCipher : CredentialCipher {
        var encryptCalls = 0
        var decryptCalls = 0

        override fun encrypt(plaintext: ByteArray): ByteArray {
            encryptCalls++
            return byteArrayOf(0x01) + plaintext
        }

        override fun decrypt(ciphertext: ByteArray): ByteArray {
            decryptCalls++
            return ciphertext.copyOfRange(1, ciphertext.size)
        }
    }

    @Test
    fun encryptsAndDecryptsUsingOsKeyringWithoutTouchingFallback() {
        val backend = FakeKeyringBackend()
        val fallback = FakeFallbackCipher()
        val cipher = KeyringCredentialCipher(backend, fallback)
        val secret = "joma-session-token".toByteArray(StandardCharsets.UTF_8)

        val sealed = cipher.encrypt(secret)
        assertEquals(1, backend.storeCalls)
        assertEquals(0, fallback.encryptCalls)
        assertEquals("JKR1", String(sealed.copyOfRange(0, 4), StandardCharsets.US_ASCII))

        val opened = cipher.decrypt(sealed)
        assertArrayEquals(secret, opened)
        assertEquals(0, fallback.decryptCalls)
    }

    @Test
    fun fallsBackExplicitlyWhenKeyringUnavailable() {
        val backend = FakeKeyringBackend(available = false)
        val fallback = FakeFallbackCipher()
        val cipher = KeyringCredentialCipher(backend, fallback)
        val secret = "fallback-secret".toByteArray(StandardCharsets.UTF_8)

        val sealed = cipher.encrypt(secret)
        assertEquals(1, fallback.encryptCalls)
        val opened = cipher.decrypt(sealed)
        assertEquals(1, fallback.decryptCalls)
        assertArrayEquals(secret, opened)
    }

    @Test
    fun throwsIfKeyringProtectedDataReadWhileKeyringUnavailable() {
        val backend = FakeKeyringBackend(available = true)
        val fallback = FakeFallbackCipher()
        val cipher = KeyringCredentialCipher(backend, fallback)
        val sealed = cipher.encrypt("protected".toByteArray(StandardCharsets.UTF_8))

        backend.available = false
        val ex = assertThrows(IOException::class.java) { cipher.decrypt(sealed) }
        assertNotNull(ex.message)
        assertTrue(ex.message!!.contains("unavailable"))
    }
}
