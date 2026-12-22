package com.drdisagree.teledrive.core.mount

/**
 * Virtual-path filesystem operations exposed over the authenticated loopback bridge (`ADR-004`).
 * Implementations must reject traversal (`..`), NUL bytes, and reserved Windows device names.
 */
interface FilesystemOperations {
    suspend fun stat(virtualPath: String): VirtualEntry?

    suspend fun listDirectory(virtualPath: String): List<VirtualEntry>

    /** Reads up to [length] bytes starting at [offset] (0-indexed) from a virtual file. */
    suspend fun readRange(virtualPath: String, offset: Long, length: Int): ByteArray

    /** Moves a virtual file or folder to Trash rather than issuing a permanent delete. */
    suspend fun moveToTrash(virtualPath: String): Boolean

    suspend fun rename(sourcePath: String, targetPath: String): Boolean

    suspend fun createDirectory(virtualPath: String): Boolean
}

data class VirtualEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val modifiedAtMs: Long,
    val createdAtMs: Long,
    val isEncrypted: Boolean = false,
    val isPendingUpload: Boolean = false
)
