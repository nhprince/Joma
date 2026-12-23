package com.drdisagree.teledrive.core.telegram

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectiveImportPlannerTest {

    @Test
    fun `prefers server forward and blocks protected content`() {
        val items = listOf(
            RemoteDocumentItem(chatId = 1L, messageId = 10L, fileName = "doc.pdf", sizeBytes = 100L, mimeType = "application/pdf"),
            RemoteDocumentItem(chatId = 1L, messageId = 11L, fileName = "locked.pdf", sizeBytes = 200L, mimeType = "application/pdf", isProtectedContent = true),
            RemoteDocumentItem(chatId = 1L, messageId = 12L, fileName = "dup.pdf", sizeBytes = 300L, mimeType = "application/pdf"),
            RemoteDocumentItem(chatId = 1L, messageId = 10L, fileName = "doc.pdf", sizeBytes = 100L, mimeType = "application/pdf")
        )
        val plan = SelectiveImportPlanner.plan(
            items = items,
            targetDriveEncrypted = false,
            existingMessageIds = setOf(12L)
        )
        assertEquals(2, plan.decisions.size)
        assertEquals(listOf(10L), plan.forwardable.map { it.messageId })
        assertEquals(listOf(11L), plan.blocked.map { it.messageId })
        assertEquals(0L, plan.estimatedReuploadBytes)
    }

    @Test
    fun `requires reupload when importing plaintext into encrypted drive`() {
        val items = listOf(
            RemoteDocumentItem(chatId = 2L, messageId = 20L, fileName = "raw.zip", sizeBytes = 500L, mimeType = "application/zip", isEncrypted = false),
            RemoteDocumentItem(chatId = 2L, messageId = 21L, fileName = "sealed.bin", sizeBytes = 900L, mimeType = "application/octet-stream", isEncrypted = true)
        )
        val plan = SelectiveImportPlanner.plan(items = items, targetDriveEncrypted = true)
        assertEquals(listOf(20L), plan.requiresReupload.map { it.messageId })
        assertEquals(listOf(21L), plan.forwardable.map { it.messageId })
        assertEquals(500L, plan.estimatedReuploadBytes)
    }
}
