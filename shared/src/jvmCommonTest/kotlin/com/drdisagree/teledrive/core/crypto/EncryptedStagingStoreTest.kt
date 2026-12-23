package com.drdisagree.teledrive.core.crypto

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedStagingStoreTest {

    private val key = ByteArray(32) { (it * 5 + 1).toByte() }

    @Test
    fun `stages encrypted bytes at rest and reads back plaintext`() {
        val dir = Files.createTempDirectory("joma-staging-test").toFile()
        try {
            val store = EncryptedStagingStore(dir, StreamCrypto())
            val plaintext = "top-secret-mount-write-payload".toByteArray(Charsets.UTF_8)

            val staged = store.stage("write-001", key, ByteArrayInputStream(plaintext))
            assertTrue(staged.exists())
            assertTrue(store.exists("write-001"))

            // Stored bytes must start with TDE2 and not contain plaintext.
            val raw = staged.readBytes()
            assertTrue(raw.copyOfRange(0, 4).contentEquals(byteArrayOf(0x54, 0x44, 0x45, 0x32)))
            assertFalse(String(raw, Charsets.ISO_8859_1).contains("top-secret-mount-write-payload"))

            val out = ByteArrayOutputStream()
            store.readInto("write-001", key, out)
            assertArrayEquals(plaintext, out.toByteArray())

            assertTrue(store.discard("write-001"))
            assertFalse(store.exists("write-001"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `rejects swapped staging file due to aad binding`() {
        val dir = Files.createTempDirectory("joma-staging-swap").toFile()
        try {
            val store = EncryptedStagingStore(dir, StreamCrypto())
            val fileA = store.stage("item-a", key, ByteArrayInputStream("data-a".toByteArray()))
            val fileB = dir.resolve("item-b.jstage")
            fileA.copyTo(fileB, overwrite = true)

            assertThrows(Exception::class.java) {
                store.readInto("item-b", key, ByteArrayOutputStream())
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `rejects path traversal staging ids`() {
        val dir = Files.createTempDirectory("joma-staging-trav").toFile()
        try {
            val store = EncryptedStagingStore(dir, StreamCrypto())
            assertThrows(IllegalArgumentException::class.java) {
                store.stage("../escape", key, ByteArrayInputStream(byteArrayOf(1)))
            }
            assertThrows(IllegalArgumentException::class.java) {
                store.exists("sub/dir")
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}
