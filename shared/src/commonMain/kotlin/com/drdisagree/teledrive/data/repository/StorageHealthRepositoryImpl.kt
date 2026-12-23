package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.dao.FileDao
import com.drdisagree.teledrive.data.local.dao.FilePartDao
import com.drdisagree.teledrive.data.local.dao.FolderDao
import com.drdisagree.teledrive.data.local.dao.PendingDeleteDao
import com.drdisagree.teledrive.domain.repository.StorageHealthIssue
import com.drdisagree.teledrive.domain.repository.StorageHealthIssueKind
import com.drdisagree.teledrive.domain.repository.StorageHealthReport
import com.drdisagree.teledrive.domain.repository.StorageHealthRepository
import com.drdisagree.teledrive.domain.repository.StorageHealthSeverity

data class StorageHealthSnapshot(
    val generatedAtEpochMs: Long,
    val chatId: Long?,
    val totalFiles: Int,
    val multipartFiles: Int,
    val missingPartFileIds: List<String>,
    val orphanPartFileIds: List<String>,
    val backedUpWithoutRemoteIds: List<String>,
    val remoteWithStaleStateIds: List<String>,
    val queuedWithoutTransferIds: List<String>,
    val strayFolderOwnerIds: List<String>,
    val pendingDeletesCount: Int,
    val pendingPublishCount: Int
)

object StorageHealthAnalyzer {

    private const val MAX_SAMPLE_IDS = 10

    fun analyze(snapshot: StorageHealthSnapshot): StorageHealthReport {
        val issues = mutableListOf<StorageHealthIssue>()

        if (snapshot.missingPartFileIds.isNotEmpty()) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.MISSING_FILE_PARTS,
                severity = StorageHealthSeverity.ERROR,
                count = snapshot.missingPartFileIds.size,
                sampleIds = snapshot.missingPartFileIds.take(MAX_SAMPLE_IDS),
                summary = "${snapshot.missingPartFileIds.size} multipart file(s) have missing or mismatched part records.",
                repairable = false
            )
        }

        if (snapshot.orphanPartFileIds.isNotEmpty()) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.ORPHAN_FILE_PARTS,
                severity = StorageHealthSeverity.WARNING,
                count = snapshot.orphanPartFileIds.size,
                sampleIds = snapshot.orphanPartFileIds.take(MAX_SAMPLE_IDS),
                summary = "${snapshot.orphanPartFileIds.size} orphan part group(s) reference deleted file records.",
                repairable = true
            )
        }

        if (snapshot.backedUpWithoutRemoteIds.isNotEmpty()) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.BACKED_UP_WITHOUT_REMOTE,
                severity = StorageHealthSeverity.ERROR,
                count = snapshot.backedUpWithoutRemoteIds.size,
                sampleIds = snapshot.backedUpWithoutRemoteIds.take(MAX_SAMPLE_IDS),
                summary = "${snapshot.backedUpWithoutRemoteIds.size} file(s) are marked backed up without a remote message ID.",
                repairable = true
            )
        }

        if (snapshot.remoteWithStaleStateIds.isNotEmpty()) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.REMOTE_WITH_STALE_STATE,
                severity = StorageHealthSeverity.WARNING,
                count = snapshot.remoteWithStaleStateIds.size,
                sampleIds = snapshot.remoteWithStaleStateIds.take(MAX_SAMPLE_IDS),
                summary = "${snapshot.remoteWithStaleStateIds.size} remote file(s) have a stale backup state.",
                repairable = true
            )
        }

        if (snapshot.queuedWithoutTransferIds.isNotEmpty()) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.QUEUED_WITHOUT_TRANSFER,
                severity = StorageHealthSeverity.WARNING,
                count = snapshot.queuedWithoutTransferIds.size,
                sampleIds = snapshot.queuedWithoutTransferIds.take(MAX_SAMPLE_IDS),
                summary = "${snapshot.queuedWithoutTransferIds.size} file(s) are queued with no active transfer row.",
                repairable = true
            )
        }

        if (snapshot.strayFolderOwnerIds.isNotEmpty()) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.STRAY_FOLDER_OWNER,
                severity = StorageHealthSeverity.WARNING,
                count = snapshot.strayFolderOwnerIds.size,
                sampleIds = snapshot.strayFolderOwnerIds.take(MAX_SAMPLE_IDS),
                summary = "${snapshot.strayFolderOwnerIds.size} file(s) live in a folder owned by a different storage channel.",
                repairable = true
            )
        }

        if (snapshot.pendingDeletesCount > 0) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.PENDING_DELETES_BACKLOG,
                severity = StorageHealthSeverity.INFO,
                count = snapshot.pendingDeletesCount,
                summary = "${snapshot.pendingDeletesCount} remote message deletion(s) are waiting to be replayed.",
                repairable = true
            )
        }

        if (snapshot.pendingPublishCount > 0) {
            issues += StorageHealthIssue(
                kind = StorageHealthIssueKind.PENDING_PUBLISH_BACKLOG,
                severity = StorageHealthSeverity.INFO,
                count = snapshot.pendingPublishCount,
                summary = "${snapshot.pendingPublishCount} metadata change(s) are waiting to be published to the index.",
                repairable = true
            )
        }

        return StorageHealthReport(
            generatedAtEpochMs = snapshot.generatedAtEpochMs,
            chatId = snapshot.chatId,
            totalFiles = snapshot.totalFiles,
            multipartFiles = snapshot.multipartFiles,
            issues = issues
        )
    }

    fun previewRepair(report: StorageHealthReport): List<String> {
        if (report.isHealthy) return emptyList()
        return report.issues.map { issue ->
            when (issue.kind) {
                StorageHealthIssueKind.MISSING_FILE_PARTS ->
                    "Manual review required: re-upload or verify ${issue.count} multipart file(s) with missing/mismatched parts."
                StorageHealthIssueKind.ORPHAN_FILE_PARTS ->
                    "Delete orphan rows in file_parts for ${issue.count} removed file ID(s)."
                StorageHealthIssueKind.BACKED_UP_WITHOUT_REMOTE ->
                    "Reset backupState to NONE for ${issue.count} file(s) missing a remote message ID so they can be re-backed up."
                StorageHealthIssueKind.REMOTE_WITH_STALE_STATE ->
                    "Promote backupState to BACKED_UP for ${issue.count} file(s) that already have a remote message ID."
                StorageHealthIssueKind.QUEUED_WITHOUT_TRANSFER ->
                    "Clear stale QUEUED state for ${issue.count} file(s) with no active transfer entry."
                StorageHealthIssueKind.STRAY_FOLDER_OWNER ->
                    "Detach folderId on ${issue.count} file(s) whose parent folder belongs to a different channel."
                StorageHealthIssueKind.PENDING_DELETES_BACKLOG ->
                    "Replay ${issue.count} queued remote message deletion(s) on next online sync."
                StorageHealthIssueKind.PENDING_PUBLISH_BACKLOG ->
                    "Publish ${issue.count} pending metadata/folder index change(s) on next sync."
            }
        }
    }
}

class StorageHealthRepositoryImpl(
    private val fileDao: FileDao,
    private val filePartDao: FilePartDao,
    private val folderDao: FolderDao,
    private val pendingDeleteDao: PendingDeleteDao,
    private val nowMs: () -> Long
) : StorageHealthRepository {

    override suspend fun audit(chatId: Long?): StorageHealthReport {
        val totalFiles = fileDao.fileCount(chatId)
        val multipart = fileDao.multipartFiles(chatId)
        val missingPartFileIds = if (multipart.isEmpty()) {
            emptyList()
        } else {
            val partsByFile = filePartDao.partsOfAll(multipart.map { it.id }).groupBy { it.fileId }
            multipart.filter { file ->
                val actual = partsByFile[file.id].orEmpty()
                actual.size != file.partCount ||
                    actual.map { it.partIndex }.toSet().size != file.partCount
            }.map { it.id }
        }

        val orphanPartFileIds = filePartDao.orphanFileIds()
        val backedUpWithoutRemoteIds = fileDao.backedUpWithoutRemoteIds(chatId)
        val remoteWithStaleStateIds = fileDao.remoteWithStaleStateIds(chatId)
        val queuedWithoutTransferIds = fileDao.queuedWithoutTransferFileIds(chatId)
        val strayFolderOwnerIds = fileDao.strayFiles()
            .filter { chatId == null || it.chatId == chatId }
            .map { it.id }
        val pendingDeletesCount = pendingDeleteDao.countForChat(chatId)
        val pendingPublishCount = fileDao.pendingPublishCount() + folderDao.pendingPublishCount()

        return StorageHealthAnalyzer.analyze(
            StorageHealthSnapshot(
                generatedAtEpochMs = nowMs(),
                chatId = chatId,
                totalFiles = totalFiles,
                multipartFiles = multipart.size,
                missingPartFileIds = missingPartFileIds,
                orphanPartFileIds = orphanPartFileIds,
                backedUpWithoutRemoteIds = backedUpWithoutRemoteIds,
                remoteWithStaleStateIds = remoteWithStaleStateIds,
                queuedWithoutTransferIds = queuedWithoutTransferIds,
                strayFolderOwnerIds = strayFolderOwnerIds,
                pendingDeletesCount = pendingDeletesCount,
                pendingPublishCount = pendingPublishCount
            )
        )
    }

    override suspend fun previewRepair(report: StorageHealthReport): List<String> =
        StorageHealthAnalyzer.previewRepair(report)
}
