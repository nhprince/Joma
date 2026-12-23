package com.drdisagree.teledrive.desktop.mount

import com.drdisagree.teledrive.core.mount.StagedWriteState
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalStagedWriteRepositoryTest {

    @Test
    fun `staged write persists across restart and tracks full lifecycle`() = runBlocking {
        val dir = Files.createTempDirectory("joma-staged-writes").toFile()
        try {
            var now = 1000L
            val repo = LocalStagedWriteRepository(dir) { now }
            val created = repo.beginWrite("/Docs/report.bin")
            assertEquals(StagedWriteState.OPEN, created.state)

            now = 1010L
            repo.writeChunk(created.id, 0L, byteArrayOf(1, 2, 3))
            repo.writeChunk(created.id, 3L, byteArrayOf(4, 5))
            repo.commit(created.id, 5L)

            // Simulate process restart with a fresh repository instance over the same directory
            val reloaded = LocalStagedWriteRepository(dir) { now }
            val pending = reloaded.observePending().first()
            assertEquals(1, pending.size)
            assertEquals(created.id, pending.first().id)
            assertEquals("/Docs/report.bin", pending.first().virtualPath)
            assertEquals(5L, pending.first().sizeBytes)
            assertEquals(StagedWriteState.PENDING_UPLOAD, pending.first().state)
            assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5), reloaded.stagedPayloadFile(created.id).readBytes())

            reloaded.markFailed(created.id, "network timeout")
            val failed = reloaded.entryOf(created.id)
            assertNotNull(failed)
            assertEquals(StagedWriteState.FAILED, failed?.state)
            assertEquals("network timeout", failed?.failureReason)

            reloaded.markUploaded(created.id)
            assertEquals(StagedWriteState.COMPLETED, reloaded.entryOf(created.id)?.state)
            assertFalse(reloaded.stagedPayloadFile(created.id).exists())
            assertTrue(reloaded.observePending().first().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `discard removes payload and metadata`() = runBlocking {
        val dir = Files.createTempDirectory("joma-staged-discard").toFile()
        try {
            val repo = LocalStagedWriteRepository(dir)
            val created = repo.beginWrite("/temp.txt")
            repo.writeChunk(created.id, 0L, "hello".toByteArray())
            assertTrue(repo.stagedPayloadFile(created.id).exists())

            repo.discard(created.id)
            assertNull(repo.entryOf(created.id))
            assertFalse(repo.stagedPayloadFile(created.id).exists())
            assertTrue(repo.observePending().first().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects traversal virtual path`() {
        runBlocking {
            val dir = Files.createTempDirectory("joma-staged-invalid").toFile()
            try {
                val repo = LocalStagedWriteRepository(dir)
                repo.beginWrite("/../secret.txt")
            } finally {
                dir.deleteRecursively()
            }
        }
    }
}
