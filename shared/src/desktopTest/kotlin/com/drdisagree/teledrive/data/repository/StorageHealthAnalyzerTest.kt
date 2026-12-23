package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.domain.repository.StorageHealthIssueKind
import com.drdisagree.teledrive.domain.repository.StorageHealthSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageHealthAnalyzerTest {

    @Test
    fun cleanSnapshotProducesHealthyReportAndEmptyRepairPreview() {
        val report = StorageHealthAnalyzer.analyze(
            StorageHealthSnapshot(
                generatedAtEpochMs = 1_000L,
                chatId = -100123L,
                totalFiles = 42,
                multipartFiles = 3,
                missingPartFileIds = emptyList(),
                orphanPartFileIds = emptyList(),
                backedUpWithoutRemoteIds = emptyList(),
                remoteWithStaleStateIds = emptyList(),
                queuedWithoutTransferIds = emptyList(),
                strayFolderOwnerIds = emptyList(),
                pendingDeletesCount = 0,
                pendingPublishCount = 0
            )
        )

        assertTrue(report.isHealthy)
        assertEquals(0, report.errorCount)
        assertEquals(0, report.warningCount)
        assertEquals(0, report.repairableCount)
        assertEquals(42, report.totalFiles)
        assertEquals(3, report.multipartFiles)
        assertTrue(StorageHealthAnalyzer.previewRepair(report).isEmpty())
    }

    @Test
    fun detectsAllIssueKindsWithExpectedSeverityAndRepairability() {
        val report = StorageHealthAnalyzer.analyze(
            StorageHealthSnapshot(
                generatedAtEpochMs = 2_000L,
                chatId = null,
                totalFiles = 100,
                multipartFiles = 5,
                missingPartFileIds = listOf("f1", "f2"),
                orphanPartFileIds = listOf("gone-1"),
                backedUpWithoutRemoteIds = listOf("f3"),
                remoteWithStaleStateIds = listOf("f4", "f5"),
                queuedWithoutTransferIds = listOf("f6"),
                strayFolderOwnerIds = listOf("f7"),
                pendingDeletesCount = 4,
                pendingPublishCount = 9
            )
        )

        assertFalse(report.isHealthy)
        assertEquals(8, report.issues.size)
        assertEquals(2, report.errorCount)
        assertEquals(4, report.warningCount)
        assertEquals(7, report.repairableCount)

        val missing = report.issues.first { it.kind == StorageHealthIssueKind.MISSING_FILE_PARTS }
        assertEquals(StorageHealthSeverity.ERROR, missing.severity)
        assertFalse(missing.repairable)
        assertEquals(2, missing.count)

        val orphan = report.issues.first { it.kind == StorageHealthIssueKind.ORPHAN_FILE_PARTS }
        assertEquals(StorageHealthSeverity.WARNING, orphan.severity)
        assertTrue(orphan.repairable)

        val pendingDeletes = report.issues.first { it.kind == StorageHealthIssueKind.PENDING_DELETES_BACKLOG }
        assertEquals(StorageHealthSeverity.INFO, pendingDeletes.severity)
        assertEquals(4, pendingDeletes.count)

        val preview = StorageHealthAnalyzer.previewRepair(report)
        assertEquals(8, preview.size)
        assertTrue(preview.first().contains("Manual review required"))
    }

    @Test
    fun capsSampleIdsAtTenPerIssue() {
        val ids = (1..25).map { "file-$it" }
        val report = StorageHealthAnalyzer.analyze(
            StorageHealthSnapshot(
                generatedAtEpochMs = 3_000L,
                chatId = 1L,
                totalFiles = 25,
                multipartFiles = 0,
                missingPartFileIds = emptyList(),
                orphanPartFileIds = emptyList(),
                backedUpWithoutRemoteIds = ids,
                remoteWithStaleStateIds = emptyList(),
                queuedWithoutTransferIds = emptyList(),
                strayFolderOwnerIds = emptyList(),
                pendingDeletesCount = 0,
                pendingPublishCount = 0
            )
        )

        val issue = report.issues.single()
        assertEquals(25, issue.count)
        assertEquals(10, issue.sampleIds.size)
        assertEquals("file-1", issue.sampleIds.first())
        assertEquals("file-10", issue.sampleIds.last())
    }
}
