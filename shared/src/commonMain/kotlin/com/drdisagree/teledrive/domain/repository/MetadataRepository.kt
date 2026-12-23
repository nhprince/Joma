package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.data.local.dao.FolderSizeSummary
import kotlinx.coroutines.flow.Flow

data class FileTag(
    val id: String,
    val chatId: Long?,
    val name: String,
    val colorHex: String? = null,
    val createdAt: Long
)

interface MetadataRepository {
    fun observeTags(chatId: Long? = null): Flow<List<FileTag>>
    fun observeTagsForFile(fileId: String): Flow<List<FileTag>>
    suspend fun saveTag(tag: FileTag)
    suspend fun deleteTag(tagId: String)
    suspend fun attachTag(fileId: String, tagId: String, nowMs: Long)
    suspend fun detachTag(fileId: String, tagId: String)
    suspend fun fileIdsForTag(tagId: String): List<String>

    fun observeFolderColors(): Flow<Map<String, String>>
    suspend fun setFolderColor(folderId: String, colorHex: String?, nowMs: Long)
    suspend fun folderSizeSummary(folderId: String): FolderSizeSummary
}
