package com.drdisagree.teledrive.desktop.crypto

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.crypto.CredentialCipher
import java.io.IOException
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Abstraction over OS-native secret storage (macOS Keychain, Linux Secret Service). */
interface OsKeyringBackend {
    val name: String
    fun readKey(service: String, account: String): ByteArray?
    fun storeKey(service: String, account: String, key: ByteArray): Boolean
}

/**
 * Encrypts desktop credentials with a 256-bit AES-GCM master key kept in the OS keyring rather than
 * alongside app data. Falls back to [fallback] with an explicit warning when the keyring is
 * unavailable (e.g., headless Linux session without Secret Service).
 */
class KeyringCredentialCipher(
    private val backend: OsKeyringBackend,
    private val fallback: CredentialCipher,
    private val service: String = DEFAULT_SERVICE,
    private val account: String = DEFAULT_ACCOUNT
) : CredentialCipher {

    private val random = SecureRandom()

    @Volatile
    private var warnedFallback = false

    @Synchronized
    private fun resolveMasterKey(): ByteArray? {
        val existing = runCatching { backend.readKey(service, account) }.getOrNull()
        if (existing != null && existing.size == KEY_SIZE) return existing

        val fresh = ByteArray(KEY_SIZE).also(random::nextBytes)
        val stored = runCatching { backend.storeKey(service, account, fresh) }.getOrDefault(false)
        if (stored) return fresh

        fresh.fill(0)
        if (!warnedFallback) {
            warnedFallback = true
            SafeLog.w(TAG, "${backend.name} unavailable; falling back to local master key file")
        }
        return null
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val key = resolveMasterKey() ?: return fallback.encrypt(plaintext)
        return try {
            val nonce = ByteArray(NONCE_SIZE).also(random::nextBytes)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, ALGORITHM), GCMParameterSpec(TAG_BITS, nonce))
            val sealed = cipher.doFinal(plaintext)
            ByteBuffer.allocate(MAGIC.size + nonce.size + sealed.size)
                .put(MAGIC)
                .put(nonce)
                .put(sealed)
                .array()
        } finally {
            key.fill(0)
        }
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        if (!hasKeyringPrefix(ciphertext)) return fallback.decrypt(ciphertext)
        val key = resolveMasterKey()
            ?: throw IOException("${backend.name} is unavailable to decrypt keyring-protected credential")
        return try {
            val nonceStart = MAGIC.size
            val sealedStart = nonceStart + NONCE_SIZE
            val nonce = ciphertext.copyOfRange(nonceStart, sealedStart)
            val sealed = ciphertext.copyOfRange(sealedStart, ciphertext.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, ALGORITHM), GCMParameterSpec(TAG_BITS, nonce))
            cipher.doFinal(sealed)
        } finally {
            key.fill(0)
        }
    }

    private fun hasKeyringPrefix(data: ByteArray): Boolean {
        if (data.size <= MAGIC.size + NONCE_SIZE) return false
        for (i in MAGIC.indices) {
            if (data[i] != MAGIC[i]) return false
        }
        return true
    }

    companion object {
        private const val TAG = "KeyringCipher"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ALGORITHM = "AES"
        private const val KEY_SIZE = 32
        private const val NONCE_SIZE = 12
        private const val TAG_BITS = 128
        private val MAGIC = byteArrayOf(0x4A, 0x4B, 0x52, 0x31) // "JKR1"
        const val DEFAULT_SERVICE = "com.nhprince.joma.masterkey"
        const val DEFAULT_ACCOUNT = "joma-master-key"
    }
}

/** macOS Keychain backend using `/usr/bin/security`. */
object MacKeychainBackend : OsKeyringBackend {
    override val name: String = "macOS Keychain"

    override fun readKey(service: String, account: String): ByteArray? {
        val out = runCommand(
            listOf("/usr/bin/security", "find-generic-password", "-s", service, "-a", account, "-w"),
            stdin = null
        ) ?: return null
        return runCatching { Base64.getDecoder().decode(out.trim()) }.getOrNull()
    }

    override fun storeKey(service: String, account: String, key: ByteArray): Boolean {
        val encoded = Base64.getEncoder().encodeToString(key)
        return runCommand(
            listOf(
                "/usr/bin/security",
                "add-generic-password",
                "-U",
                "-s", service,
                "-a", account,
                "-w", encoded
            ),
            stdin = null
        ) != null
    }
}

/** Linux Secret Service backend using `secret-tool` (libsecret). */
object LinuxSecretToolBackend : OsKeyringBackend {
    override val name: String = "Linux Secret Service"

    override fun readKey(service: String, account: String): ByteArray? {
        val out = runCommand(
            listOf("secret-tool", "lookup", "service", service, "account", account),
            stdin = null
        ) ?: return null
        return runCatching { Base64.getDecoder().decode(out.trim()) }.getOrNull()
    }

    override fun storeKey(service: String, account: String, key: ByteArray): Boolean {
        val encoded = Base64.getEncoder().encodeToString(key)
        return runCommand(
            listOf(
                "secret-tool",
                "store",
                "--label=Joma Master Key",
                "service", service,
                "account", account
            ),
            stdin = encoded
        ) != null
    }
}

private fun runCommand(command: List<String>, stdin: String?, timeoutSeconds: Long = 5): String? {
    val process = try {
        ProcessBuilder(command).redirectErrorStream(false).start()
    } catch (_: IOException) {
        return null
    }
    if (stdin != null) {
        process.outputStream.bufferedWriter().use { it.write(stdin) }
    } else {
        process.outputStream.close()
    }
    val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
    if (!finished) {
        process.destroyForcibly()
        return null
    }
    if (process.exitValue() != 0) return null
    return process.inputStream.bufferedReader().use { it.readText() }
}
