package com.drdisagree.teledrive.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyBackupCodecTest {

    private val codec = KeyBackupCodec(PassphraseKdf(), StreamCrypto())
    private val contentKey = ByteArray(32) { (it * 3).toByte() }

    @Test
    fun `round trip with correct passphrase`() {
        val blob = codec.encode(contentKey, "correct horse".toCharArray(), hint = null)
        assertArrayEquals(contentKey, codec.decode(blob, "correct horse".toCharArray()))
    }

    @Test
    fun `wrong passphrase returns null`() {
        val blob = codec.encode(contentKey, "correct horse".toCharArray(), hint = null)
        assertNull(codec.decode(blob, "wrong".toCharArray()))
    }

    @Test
    fun `hint is readable without passphrase`() {
        val blob = codec.encode(contentKey, "pw".toCharArray(), hint = "favorite color")
        assertEquals("favorite color", codec.readInfo(blob)?.hint)
    }

    @Test
    fun `missing hint reads as null`() {
        val blob = codec.encode(contentKey, "pw".toCharArray(), hint = null)
        assertNull(codec.readInfo(blob)?.hint)
    }

    @Test
    fun `decode with hint still works`() {
        val blob = codec.encode(contentKey, "pw".toCharArray(), hint = "some hint")
        assertArrayEquals(contentKey, codec.decode(blob, "pw".toCharArray()))
    }

    @Test
    fun `drive scope survives the round trip`() {
        val blob = codec.encode(contentKey, "pw".toCharArray(), hint = "h", ownKey = true)
        assertTrue(codec.readInfo(blob)!!.ownKey)
        assertArrayEquals(contentKey, codec.decode(blob, "pw".toCharArray()))
        assertFalse(codec.readInfo(codec.encode(contentKey, "pw".toCharArray(), null))!!.ownKey)
    }

    @Test
    fun `version 1 backups still open as shared`() {
        val current = codec.encode(contentKey, "pw".toCharArray(), hint = "old")
        val legacy = current.copyOfRange(0, 4) + byteArrayOf(1) + current.copyOfRange(6, current.size)
        assertNull(codec.decode(legacy, "pw".toCharArray()))
        assertEquals("old", codec.readInfo(legacy)?.hint)
        assertFalse(codec.readInfo(legacy)!!.ownKey)
    }

    @Test
    fun `version 3 backups reject modified scope or hint`() {
        val blob = codec.encode(contentKey, "pw".toCharArray(), hint = "work", ownKey = true)
        assertEquals(3.toByte(), blob[4])

        val flippedScope = blob.copyOf()
        flippedScope[5] = 0 // SCOPE_DRIVE -> SCOPE_SHARED
        assertNull(codec.decode(flippedScope, "pw".toCharArray()))

        val flippedHint = blob.copyOf()
        val hintStart = 4 + 2 + 4 + 16 + 2
        flippedHint[hintStart] = (flippedHint[hintStart].toInt() xor 0x01).toByte()
        assertNull(codec.decode(flippedHint, "pw".toCharArray()))
    }

    @Test
    fun `legacy version 1 and 2 backups without AAD still open`() {
        val kdf = PassphraseKdf()
        val streamCrypto = StreamCrypto()
        val salt = kdf.newSalt()
        val passphrase = "pw".toCharArray()
        val kek = kdf.deriveKey(passphrase, salt, PassphraseKdf.ITERATIONS)
        val sealed = streamCrypto.encryptBytes(kek, contentKey)
        kek.fill(0)
        val hintBytes = "old".toByteArray(Charsets.UTF_8)

        val v2Blob = java.nio.ByteBuffer.allocate(4 + 2 + 4 + salt.size + 2 + hintBytes.size + sealed.size)
            .put(byteArrayOf(0x54, 0x44, 0x4B, 0x42))
            .put(2.toByte())
            .put(1.toByte())
            .putInt(PassphraseKdf.ITERATIONS)
            .put(salt)
            .putShort(hintBytes.size.toShort())
            .put(hintBytes)
            .put(sealed)
            .array()
        assertArrayEquals(contentKey, codec.decode(v2Blob, passphrase.copyOf()))
        assertTrue(codec.readInfo(v2Blob)!!.ownKey)

        val v1Blob = java.nio.ByteBuffer.allocate(4 + 1 + 4 + salt.size + 2 + hintBytes.size + sealed.size)
            .put(byteArrayOf(0x54, 0x44, 0x4B, 0x42))
            .put(1.toByte())
            .putInt(PassphraseKdf.ITERATIONS)
            .put(salt)
            .putShort(hintBytes.size.toShort())
            .put(hintBytes)
            .put(sealed)
            .array()
        assertArrayEquals(contentKey, codec.decode(v1Blob, passphrase.copyOf()))
        assertFalse(codec.readInfo(v1Blob)!!.ownKey)
    }

    @Test
    fun `garbage blob returns null`() {
        assertNull(codec.decode(ByteArray(64) { 1 }, "pw".toCharArray()))
    }

    @Test
    fun `encode and decode zero passphrase buffers`() {
        val encodePw = "secret-passphrase".toCharArray()
        val blob = codec.encode(contentKey, encodePw, hint = null)
        assertTrue(encodePw.all { it == '\u0000' })

        val decodePw = "secret-passphrase".toCharArray()
        assertArrayEquals(contentKey, codec.decode(blob, decodePw))
        assertTrue(decodePw.all { it == '\u0000' })

        val wrongPw = "wrong-passphrase".toCharArray()
        assertNull(codec.decode(blob, wrongPw))
        assertTrue(wrongPw.all { it == '\u0000' })
    }
}
