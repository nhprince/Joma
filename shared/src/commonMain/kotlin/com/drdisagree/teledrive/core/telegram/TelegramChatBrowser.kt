package com.drdisagree.teledrive.core.telegram

/**
 * Pure read-only Telegram chat/channel browser contract and selective import planner (`FUT-02`).
 *
 * Prefers server-side message forwarding (`ImportMode.SERVER_FORWARD`) so eligible documents are
 * imported into a Joma drive channel without downloading or re-uploading bytes.
 */
interface TelegramChatBrowser {
    suspend fun listBrowsableChats(): List<RemoteChatSummary>
    suspend fun listDocuments(chatId: Long, limit: Int = 50, fromMessageId: Long = 0L): List<RemoteDocumentItem>
    suspend fun forwardToDrive(sourceChatId: Long, messageIds: List<Long>, targetDriveChatId: Long): Result<Int>
}

data class RemoteChatSummary(
    val chatId: Long,
    val title: String,
    val isChannel: Boolean,
    val isProtectedContent: Boolean = false
)

data class RemoteDocumentItem(
    val chatId: Long,
    val messageId: Long,
    val fileName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val isProtectedContent: Boolean = false,
    val isEncrypted: Boolean = false
)

enum class ImportMode {
    /** Zero-bandwidth Telegram server-side forward into the target drive channel. */
    SERVER_FORWARD,

    /** Requires local download and re-upload (e.g. when encrypting on import). */
    DOWNLOAD_REUPLOAD,

    /** Cannot be imported (e.g. Telegram protected/no-forwards chat). */
    BLOCKED_PROTECTED
}

data class SelectiveImportDecision(
    val item: RemoteDocumentItem,
    val mode: ImportMode,
    val reason: String
)

data class SelectiveImportPlan(
    val decisions: List<SelectiveImportDecision>
) {
    val forwardable: List<RemoteDocumentItem>
        get() = decisions.filter { it.mode == ImportMode.SERVER_FORWARD }.map { it.item }
    val requiresReupload: List<RemoteDocumentItem>
        get() = decisions.filter { it.mode == ImportMode.DOWNLOAD_REUPLOAD }.map { it.item }
    val blocked: List<RemoteDocumentItem>
        get() = decisions.filter { it.mode == ImportMode.BLOCKED_PROTECTED }.map { it.item }
    val estimatedReuploadBytes: Long
        get() = requiresReupload.sumOf { it.sizeBytes }
}

object SelectiveImportPlanner {

    fun plan(
        items: List<RemoteDocumentItem>,
        targetDriveEncrypted: Boolean,
        existingMessageIds: Set<Long> = emptySet()
    ): SelectiveImportPlan {
        val decisions = items
            .distinctBy { it.chatId to it.messageId }
            .filterNot { it.messageId in existingMessageIds }
            .map { item ->
                when {
                    item.isProtectedContent -> SelectiveImportDecision(
                        item = item,
                        mode = ImportMode.BLOCKED_PROTECTED,
                        reason = "Source chat blocks forwarding"
                    )
                    targetDriveEncrypted && !item.isEncrypted -> SelectiveImportDecision(
                        item = item,
                        mode = ImportMode.DOWNLOAD_REUPLOAD,
                        reason = "Target drive requires encryption on import"
                    )
                    else -> SelectiveImportDecision(
                        item = item,
                        mode = ImportMode.SERVER_FORWARD,
                        reason = "Eligible for zero-bandwidth server-side forward"
                    )
                }
            }
        return SelectiveImportPlan(decisions)
    }
}
