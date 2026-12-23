package com.drdisagree.teledrive.domain.repository

enum class StorageHealthSeverity {
    INFO,
    WARNING,
    ERROR
}

enum class StorageHealthIssueKind {
    MISSING_FILE_PARTS,
    ORPHAN_FILE_PARTS,
    BACKED_UP_WITHOUT_REMOTE,
    REMOTE_WITH_STALE_STATE,
    QUEUED_WITHOUT_TRANSFER,
    STRAY_FOLDER_OWNER,
    PENDING_DELETES_BACKLOG,
    PENDING_PUBLISH_BACKLOG
}

data class StorageHealthIssue(
    val kind: StorageHealthIssueKind,
    val severity: StorageHealthSeverity,
    val count: Int,
    val sampleIds: List<String> = emptyList(),
    val summary: String,
    val repairable: Boolean
)

data class StorageHealthReport(
    val generatedAtEpochMs: Long,
    val chatId: Long?,
    val totalFiles: Int,
    val multipartFiles: Int,
    val issues: List<StorageHealthIssue>
) {
    val isHealthy: Boolean get() = issues.isEmpty()
    val warningCount: Int get() = issues.count { it.severity == StorageHealthSeverity.WARNING }
    val errorCount: Int get() = issues.count { it.severity == StorageHealthSeverity.ERROR }
    val repairableCount: Int get() = issues.count { it.repairable }
}

/**
 * Read-only integrity audit and non-destructive repair preview for the local drive index.
 *
 * Neither [audit] nor [previewRepair] modifies Room tables or remote Telegram messages.
 * Any actual repair operation must be executed separately after explicit user confirmation.
 */
interface StorageHealthRepository {
    suspend fun audit(chatId: Long? = null): StorageHealthReport
    suspend fun previewRepair(report: StorageHealthReport): List<String>
}
