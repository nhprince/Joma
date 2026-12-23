package com.drdisagree.teledrive.core.crypto

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyBackupCodecTest {

    private val kdf = PassphraseKdf()
    private val streamCrypto = StreamCrypto()
    private val codec = KeyBackupCodec(kdf, streamCrypto)

    @Test
    fun encodesV3WithAuthenticatedHeaderAndRoundTrips() {
        val contentKey = ByteArray(32) { it.toByte() }
        val pass = "correct horse battery staple".toCharArray()

        val blob = codec.encode(contentKey, pass, hint = "notebook", ownKey = true)
        assertEquals(3.toByte(), blob[4])
        assertTrue(pass.all { it == '\u0000' })

        val info = codec.readInfo(blob)
        assertNotNull(info)
        assertEquals("notebook", info!!.hint)
        assertTrue(info.ownKey)

        val decoded = codec.decode(blob, "correct horse battery staple".toCharArray())
        assertArrayEquals(contentKey, decoded)
    }

    @Test
    fun rejectsV3BlobWhenHeaderScopeOrHintIsModified() {
        val contentKey = ByteArray(32) { (it * 3).toByte() }
        val blob = codec.encode(contentKey, "my-passphrase".toCharArray(), hint = "work", ownKey = true)

        val flippedScope = blob.copyOf()
        flippedScope[5] = 0 // change SCOPE_DRIVE -> SCOPE_SHARED
        assertNull(codec.decode(flippedScope, "my-passphrase".toCharArray()))

        val flippedHint = blob.copyOf()
        flippedHint[4 + 2 + 4 + 16 + 2] = (flippedHint[4 + 2 + 4 + 16 + 2].toInt() xor 0x01).toByte()
        assertNull(codec.decode(flippedHint, "my-passphrase".toCharArray()))
    }

    @Test
    fun decodesLegacyV2BlobWithoutAad() {
        val contentKey = ByteArray(32) { (it + 7).toByte() }
        val passphrase = "legacy-pass".toCharArray()
        val salt = kdf.newSalt()
        val kek = kdf.deriveKey(passphrase, salt, PassphraseKdf.ITERATIONS)
        val sealed = streamCrypto.encryptBytes(kek, contentKey)
        kek.fill(0)
        val hintBytes = "old-hint".toByteArray(StandardCharsets.UTF_8)

        val v2Blob = ByteBuffer.allocate(4 + 2 + 4 + salt.size + 2 + hintBytes.size + sealed.size)
            .put(byteArrayOf(0x54, 0x44, 0x4B, 0x42)) // TDKB
            .put(2.toByte())
            .put(1.toByte()) // SCOPE_DRIVE
            .putInt(PassphraseKdf.ITERATIONS)
            .put(salt)
            .putShort(hintBytes.size.toShort())
            .put(hintBytes)
            .put(sealed)
            .array()

        val decoded = codec.decode(v2Blob, passphrase.copyOf())
        assertArrayEquals(contentKey, decoded)
    }
}
