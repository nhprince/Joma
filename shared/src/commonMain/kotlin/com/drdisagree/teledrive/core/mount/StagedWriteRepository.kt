package com.drdisagree.teledrive.core.mount

import kotlinx.coroutines.flow.Flow

/**
 * Durable local staging contract for virtual-drive writes (`ADR-006`).
 * Staged entries remain pending until uploaded, verified, and atomically committed.
 */
interface StagedWriteRepository {
    fun observePending(): Flow<List<StagedWrite>>

    suspend fun beginWrite(virtualPath: String): StagedWrite

    suspend fun writeChunk(id: String, offset: Long, data: ByteArray)

    /** Marks a staged write ready for upload (`PartUploader` -> `UploadVerifier`). */
    suspend fun commit(id: String, totalSizeBytes: Long)

    suspend fun discard(id: String)

    suspend fun markUploaded(id: String)

    suspend fun markFailed(id: String, reason: String)
}

data class StagedWrite(
    val id: String,
    val virtualPath: String,
    val sizeBytes: Long,
    val state: StagedWriteState,
    val updatedAtMs: Long,
    val failureReason: String? = null
)

enum class StagedWriteState {
    OPEN,
    PENDING_UPLOAD,
    UPLOADING,
    COMPLETED,
    FAILED
}
