package com.drdisagree.teledrive.data.local

import com.drdisagree.teledrive.data.repository.BackupProfileRepositoryImpl
import com.drdisagree.teledrive.domain.repository.BackupProfile
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupProfileMigrationTest {

    @Test
    fun `migrates v30 to v31 and supports backup profile CRUD`() = runBlocking {
        val file = File.createTempFile("joma-v30-profiles", ".db")
        file.delete()
        createLegacyDatabase(file, version = 30)

        val database = openMigrated(file)
        try {
            val repo = BackupProfileRepositoryImpl(database.backupProfileDao())
            assertTrue(repo.listForChat(-1001L).isEmpty())

            val created = BackupProfile(
                id = "prof-1",
                name = "Photos",
                chatId = -1001L,
                sourcePaths = listOf("/DCIM/Camera", "/DCIM/Camera", "/Pictures"),
                targetFolderId = "folder-photos",
                enabled = true,
                wifiOnly = true,
                chargingOnly = false,
                intervalMinutes = 30,
                lastRunAt = null,
                createdAt = 1_000L,
                updatedAt = 1_000L
            )
            repo.save(created)

            val loaded = repo.getById("prof-1")
            assertNotNull(loaded)
            assertEquals("Photos", loaded!!.name)
            assertEquals(listOf("/DCIM/Camera", "/Pictures"), loaded.sourcePaths)
            assertTrue(loaded.enabled)

            repo.setEnabled("prof-1", false, 2_000L)
            assertFalse(repo.getById("prof-1")!!.enabled)

            repo.markRun("prof-1", 3_000L)
            assertEquals(3_000L, repo.getById("prof-1")!!.lastRunAt)

            val observed = repo.observeProfiles(-1001L).first()
            assertEquals(1, observed.size)

            repo.delete("prof-1")
            assertNull(repo.getById("prof-1"))
        } finally {
            database.close()
            file.delete()
        }
    }

    @Test
    fun `rejects blank name and short interval`() {
        val file = File.createTempFile("joma-v30-profiles-val", ".db")
        file.delete()
        createLegacyDatabase(file, version = 30)
        val database = openMigrated(file)
        try {
            val repo = BackupProfileRepositoryImpl(database.backupProfileDao())
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repo.save(
                        BackupProfile(
                            id = "p-bad-name",
                            name = "   ",
                            chatId = 1L,
                            sourcePaths = emptyList(),
                            createdAt = 1L,
                            updatedAt = 1L
                        )
                    )
                }
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repo.save(
                        BackupProfile(
                            id = "p-bad-interval",
                            name = "Docs",
                            chatId = 1L,
                            sourcePaths = emptyList(),
                            intervalMinutes = 1,
                            createdAt = 1L,
                            updatedAt = 1L
                        )
                    )
                }
            }
        } finally {
            database.close()
            file.delete()
        }
    }
}
