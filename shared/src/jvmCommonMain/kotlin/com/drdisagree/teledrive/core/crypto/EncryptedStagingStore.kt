package com.drdisagree.teledrive.core.crypto

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * Encrypted local staging/cache store for mounted writes and encrypted transfers (`SEC-07`).
 *
 * Each staged file is written as a `TDE2` authenticated stream bound to its `stagingId` so swapped
 * or tampered cache files are rejected on read and plaintext bytes never sit on disk unencrypted.
 */
class EncryptedStagingStore(
    private val stagingDir: File,
    private val streamCrypto: StreamCrypto,
    private val secureFileDeleter: SecureFileDeleter = SecureFileDeleter()
) {

    fun stage(stagingId: String, key: ByteArray, input: InputStream): File {
        val target = fileFor(stagingId)
        stagingDir.mkdirs()
        val temp = File(stagingDir, "${target.name}.tmp")
        val context = StreamAadContext(fileId = stagingId, partIndex = 0)
        try {
            FileOutputStream(temp).use { out ->
                streamCrypto.encryptStreamV2(key, input, out, context)
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            return target
        } catch (t: Throwable) {
            if (temp.exists()) secureFileDeleter.delete(temp)
            throw t
        }
    }

    fun readInto(stagingId: String, key: ByteArray, output: OutputStream) {
        val target = fileFor(stagingId)
        val context = StreamAadContext(fileId = stagingId, partIndex = 0)
        FileInputStream(target).use { input ->
            streamCrypto.decryptStream(key, input, output, context)
        }
    }

    fun exists(stagingId: String): Boolean = fileFor(stagingId).exists()

    fun discard(stagingId: String): Boolean {
        val target = fileFor(stagingId)
        if (!target.exists()) return false
        secureFileDeleter.delete(target)
        return !target.exists()
    }

    fun clearAll() {
        val files = stagingDir.listFiles() ?: return
        for (file in files) {
            if (file.isFile && (file.name.endsWith(SUFFIX) || file.name.endsWith("$SUFFIX.tmp"))) {
                secureFileDeleter.delete(file)
            }
        }
    }

    private fun fileFor(stagingId: String): File {
        require(stagingId.isNotBlank()) { "stagingId must not be blank" }
        require(VALID_ID.matches(stagingId)) { "Invalid stagingId: $stagingId" }
        return File(stagingDir, "$stagingId$SUFFIX")
    }

    companion object {
        private const val SUFFIX = ".jstage"
        private val VALID_ID = Regex("^[A-Za-z0-9._-]+$")
    }
}
