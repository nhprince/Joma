package com.drdisagree.teledrive.data.local

import com.drdisagree.teledrive.data.repository.MetadataRepositoryImpl
import com.drdisagree.teledrive.domain.model.SmartCollection
import com.drdisagree.teledrive.domain.repository.FileTag
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataMigrationTest {

    @Test
    fun `migrates v30 through v32 and supports tags folder colors and summaries`() = runBlocking {
        val file = File.createTempFile("joma-v30-meta", ".db")
        file.delete()
        createLegacyDatabase(file, version = 30)

        val database = openMigrated(file)
        try {
            val repo = MetadataRepositoryImpl(database.tagDao(), database.folderStyleDao())

            // Tag CRUD & file attachment
            repo.saveTag(
                FileTag(
                    id = "t1",
                    chatId = -1001L,
                    name = "Invoices",
                    colorHex = "#E6B422",
                    createdAt = 100L
                )
            )
            assertEquals(1, repo.observeTags(-1001L).first().size)

            repo.attachTag("f1", "t1", 200L)
            repo.attachTag("f2", "t1", 201L)
            assertEquals(listOf("f1", "f2"), repo.fileIdsForTag("t1").sorted())
            assertEquals(listOf("t1"), repo.observeTagsForFile("f1").first().map { it.id })

            repo.detachTag("f2", "t1")
            assertEquals(listOf("f1"), repo.fileIdsForTag("t1"))

            repo.deleteTag("t1")
            assertTrue(repo.observeTags(-1001L).first().isEmpty())
            assertTrue(repo.fileIdsForTag("t1").isEmpty())

            // Folder color styles
            repo.setFolderColor("folder-1", "#F5D76E", 300L)
            assertEquals(mapOf("folder-1" to "#F5D76E"), repo.observeFolderColors().first())
            repo.setFolderColor("folder-1", null, 301L)
            assertTrue(repo.observeFolderColors().first().isEmpty())

            // Empty folder summary
            val summary = repo.folderSizeSummary("folder-1")
            assertEquals(0, summary.fileCount)
            assertEquals(0L, summary.totalBytes)

            // Smart collections defaults sanity check
            assertTrue(SmartCollection.defaults.size >= 5)
            assertEquals(
                SmartCollection.defaults.size,
                SmartCollection.defaults.map { it.id }.toSet().size
            )
        } finally {
            database.close()
            file.delete()
        }
    }

    @Test
    fun `rejects invalid color hex and blank tag name`() {
        val file = File.createTempFile("joma-v30-meta-val", ".db")
        file.delete()
        createLegacyDatabase(file, version = 30)
        val database = openMigrated(file)
        try {
            val repo = MetadataRepositoryImpl(database.tagDao(), database.folderStyleDao())
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repo.saveTag(FileTag("bad1", 1L, "   ", null, 1L))
                }
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repo.saveTag(FileTag("bad2", 1L, "Work", "not-a-hex", 1L))
                }
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repo.setFolderColor("f1", "#12345", 1L)
                }
            }
        } finally {
            database.close()
            file.delete()
        }
    }
}
