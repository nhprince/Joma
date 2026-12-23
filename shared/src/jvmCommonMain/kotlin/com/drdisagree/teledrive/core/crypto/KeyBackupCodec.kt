package com.drdisagree.teledrive.core.crypto

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

/**
 * Layout: MAGIC(4) VERSION(1) iterations(4) salt(16) hintLength(2) hint(utf-8), then the AES-GCM
 * blob. Version 2 adds a scope byte after VERSION. Version 3 binds the full header (magic, version,
 * scope, iterations, salt, hint length, and hint bytes) as AES-GCM AAD so any header modification
 * fails authentication. Versions 1 and 2 remain readable for backward compatibility. The hint is
 * plaintext, so the UI must warn against putting the passphrase in it.
 */
class KeyBackupCodec(
    private val passphraseKdf: PassphraseKdf,
    private val streamCrypto: StreamCrypto
) {

    fun encode(
        contentKey: ByteArray,
        passphrase: CharArray,
        hint: String?,
        ownKey: Boolean = false
    ): ByteArray {
        val salt = passphraseKdf.newSalt()
        val hintBytes = hint.orEmpty().take(MAX_HINT_LENGTH).toByteArray(StandardCharsets.UTF_8)
        val scope = if (ownKey) SCOPE_DRIVE else SCOPE_SHARED
        val header = ByteBuffer.allocate(MAGIC.size + 2 + 4 + salt.size + 2 + hintBytes.size)
            .put(MAGIC)
            .put(VERSION)
            .put(scope)
            .putInt(PassphraseKdf.ITERATIONS)
            .put(salt)
            .putShort(hintBytes.size.toShort())
            .put(hintBytes)
            .array()
        val kek = try {
            passphraseKdf.deriveKey(passphrase, salt)
        } finally {
            passphrase.fill('\u0000')
        }
        val sealed = try {
            streamCrypto.encryptBytes(kek, contentKey, aad = header)
        } finally {
            kek.fill(0)
        }
        return ByteBuffer.allocate(header.size + sealed.size)
            .put(header)
            .put(sealed)
            .array()
    }

    fun readInfo(blob: ByteArray): KeyBackupInfo? = runCatching {
        val buffer = header(blob)
        val hintLength = buffer.short.toInt()
        val hintBytes = ByteArray(hintLength).also(buffer::get)
        KeyBackupInfo(
            hint = String(hintBytes, StandardCharsets.UTF_8).takeIf { it.isNotEmpty() },
            ownKey = scopeOf(blob) == SCOPE_DRIVE
        )
    }.getOrNull()

    /** Returns null when the passphrase is wrong or the blob/header is corrupt or tampered with. */
    fun decode(blob: ByteArray, passphrase: CharArray): ByteArray? = try {
        runCatching {
            val buffer = ByteBuffer.wrap(blob)
            val magic = ByteArray(MAGIC.size).also(buffer::get)
            require(magic.contentEquals(MAGIC)) { "Not a key backup" }
            val version = buffer.get()
            readScope(version, buffer)
            val iterations = buffer.int
            require(iterations in 10_000..10_000_000) { "Implausible iteration count" }
            val salt = ByteArray(SALT_LENGTH).also(buffer::get)
            val hintLength = buffer.short.toInt()
            require(hintLength in 0..MAX_HINT_LENGTH * 4) { "Invalid hint length" }
            buffer.position(buffer.position() + hintLength)
            val headerEnd = buffer.position()
            val aad = if (version == VERSION) blob.copyOfRange(0, headerEnd) else null
            val sealed = ByteArray(buffer.remaining()).also(buffer::get)
            val kek = passphraseKdf.deriveKey(passphrase, salt, iterations)
            try {
                streamCrypto.decryptBytes(kek, sealed, aad = aad)
            } finally {
                kek.fill(0)
            }
        }.getOrNull()
    } finally {
        passphrase.fill('\u0000')
    }

    private fun header(blob: ByteArray): ByteBuffer {
        val buffer = ByteBuffer.wrap(blob)
        val magic = ByteArray(MAGIC.size).also(buffer::get)
        require(magic.contentEquals(MAGIC)) { "Not a key backup" }
        readScope(buffer.get(), buffer)
        buffer.int
        buffer.position(buffer.position() + SALT_LENGTH)
        return buffer
    }

    private fun readScope(version: Byte, buffer: ByteBuffer): Byte = when (version) {
        LEGACY_VERSION -> SCOPE_SHARED
        V2_VERSION, VERSION -> buffer.get()
        else -> throw IllegalArgumentException("Unsupported version")
    }

    private fun scopeOf(blob: ByteArray): Byte {
        val buffer = ByteBuffer.wrap(blob)
        buffer.position(MAGIC.size)
        return readScope(buffer.get(), buffer)
    }

    companion object {
        private val MAGIC = byteArrayOf(0x54, 0x44, 0x4B, 0x42) // "TDKB"
        private const val LEGACY_VERSION: Byte = 1
        private const val V2_VERSION: Byte = 2
        private const val VERSION: Byte = 3
        private const val SCOPE_SHARED: Byte = 0
        private const val SCOPE_DRIVE: Byte = 1
        private const val SALT_LENGTH = 16
        private const val MAX_HINT_LENGTH = 128
        const val BACKUP_FILE_NAME = "teledrive.keybackup"
    }
}
