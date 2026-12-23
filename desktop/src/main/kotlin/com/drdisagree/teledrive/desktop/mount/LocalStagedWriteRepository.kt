package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.mount.StagedWrite
import com.drdisagree.teledrive.core.mount.StagedWriteRepository
import com.drdisagree.teledrive.core.mount.StagedWriteState
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Durable local staging repository for virtual-drive writes (`FS-05`, `ADR-006`).
 *
 * Each write owns an isolated `<id>.part` payload file and a durable `<id>.meta` sidecar written
 * atomically via temp-file + move. On restart, previously open/pending/uploading entries are
 * reloaded so incomplete writes are never silently treated as backed up or completed.
 */
class LocalStagedWriteRepository(
    private val stagingDir: File,
    private val clock: () -> Long = System::currentTimeMillis
) : StagedWriteRepository {

    private val mutex = Mutex()
    private val entries = ConcurrentHashMap<String, StagedWrite>()
    private val stateFlow = MutableStateFlow<List<StagedWrite>>(emptyList())

    init {
        stagingDir.mkdirs()
        reloadFromDisk()
    }

    override fun observePending(): Flow<List<StagedWrite>> =
        stateFlow.map { list ->
            list.filter { it.state != StagedWriteState.COMPLETED }
                .sortedByDescending { it.updatedAtMs }
        }

    override suspend fun beginWrite(virtualPath: String): StagedWrite = mutex.withLock {
        val normalized = MountPathValidator.normalize(virtualPath)
            ?: throw IllegalArgumentException("Invalid virtual path: $virtualPath")
        val id = UUID.randomUUID().toString()
        val entry = StagedWrite(
            id = id,
            virtualPath = normalized,
            sizeBytes = 0L,
            state = StagedWriteState.OPEN,
            updatedAtMs = clock(),
            failureReason = null
        )
        partFile(id).createNewFile()
        persistMeta(entry)
        entries[id] = entry
        publish()
        entry
    }

    override suspend fun writeChunk(id: String, offset: Long, data: ByteArray) = mutex.withLock {
        require(offset >= 0L) { "offset must be non-negative" }
        val current = entries[id] ?: throw IllegalStateException("Unknown staged write: $id")
        require(current.state == StagedWriteState.OPEN) {
            "Cannot write chunk in state ${current.state}"
        }
        val file = partFile(id)
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(offset)
            raf.write(data)
        }
        val newSize = maxOf(current.sizeBytes, offset + data.size.toLong())
        val updated = current.copy(sizeBytes = newSize, updatedAtMs = clock())
        persistMeta(updated)
        entries[id] = updated
        publish()
    }

    override suspend fun commit(id: String, totalSizeBytes: Long) = mutex.withLock {
        require(totalSizeBytes >= 0L) { "totalSizeBytes must be non-negative" }
        val current = entries[id] ?: throw IllegalStateException("Unknown staged write: $id")
        val file = partFile(id)
        val actualLength = if (file.exists()) file.length() else 0L
        require(actualLength >= totalSizeBytes) {
            "Staged payload shorter than committed size ($actualLength < $totalSizeBytes)"
        }
        val updated = current.copy(
            sizeBytes = totalSizeBytes,
            state = StagedWriteState.PENDING_UPLOAD,
            updatedAtMs = clock(),
            failureReason = null
        )
        persistMeta(updated)
        entries[id] = updated
        publish()
    }

    override suspend fun discard(id: String) = mutex.withLock {
        entries.remove(id)
        runCatching { partFile(id).delete() }
        runCatching { metaFile(id).delete() }
        publish()
    }

    override suspend fun markUploaded(id: String) = mutex.withLock {
        val current = entries[id] ?: return@withLock
        val updated = current.copy(
            state = StagedWriteState.COMPLETED,
            updatedAtMs = clock(),
            failureReason = null
        )
        persistMeta(updated)
        runCatching { partFile(id).delete() }
        entries[id] = updated
        publish()
    }

    override suspend fun markFailed(id: String, reason: String) = mutex.withLock {
        val current = entries[id] ?: return@withLock
        val updated = current.copy(
            state = StagedWriteState.FAILED,
            updatedAtMs = clock(),
            failureReason = reason
        )
        persistMeta(updated)
        entries[id] = updated
        publish()
    }

    fun stagedPayloadFile(id: String): File = partFile(id)

    fun entryOf(id: String): StagedWrite? = entries[id]

    private fun partFile(id: String): File = File(stagingDir, "$id.part")

    private fun metaFile(id: String): File = File(stagingDir, "$id.meta")

    private fun publish() {
        stateFlow.value = entries.values.toList()
    }

    private fun reloadFromDisk() {
        val metaFiles = stagingDir.listFiles { _, name -> name.endsWith(".meta") }.orEmpty()
        for (file in metaFiles) {
            val loaded = runCatching { readMeta(file) }.getOrNull()
            if (loaded != null) {
                entries[loaded.id] = loaded
            } else {
                SafeLog.w(TAG, "Skipping unreadable staged write metadata: ${file.name}")
            }
        }
        publish()
    }

    private fun persistMeta(entry: StagedWrite) {
        val target = metaFile(entry.id)
        val tmp = File(stagingDir, "${entry.id}.meta.tmp")
        val content = buildString {
            appendLine(entry.id)
            appendLine(entry.virtualPath)
            appendLine(entry.sizeBytes)
            appendLine(entry.state.name)
            appendLine(entry.updatedAtMs)
            appendLine(entry.failureReason.orEmpty().replace('\n', ' ').replace('\r', ' '))
        }
        tmp.writeText(content, StandardCharsets.UTF_8)
        try {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        }
    }

    private fun readMeta(file: File): StagedWrite? {
        val lines = file.readLines(StandardCharsets.UTF_8)
        if (lines.size < 5) return null
        val id = lines[0].trim().takeIf(String::isNotEmpty) ?: return null
        val path = lines[1].takeIf { MountPathValidator.normalize(it) != null } ?: return null
        val size = lines[2].toLongOrNull()?.takeIf { it >= 0L } ?: return null
        val state = runCatching { StagedWriteState.valueOf(lines[3].trim()) }.getOrNull() ?: return null
        val updated = lines[4].toLongOrNull() ?: return null
        val reason = lines.getOrNull(5)?.takeIf(String::isNotEmpty)
        return StagedWrite(
            id = id,
            virtualPath = path,
            sizeBytes = size,
            state = state,
            updatedAtMs = updated,
            failureReason = reason
        )
    }

    private companion object {
        const val TAG = "LocalStagedWriteRepo"
    }
}
