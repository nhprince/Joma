package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.dao.FolderSizeSummary
import com.drdisagree.teledrive.data.local.dao.FolderStyleDao
import com.drdisagree.teledrive.data.local.dao.TagDao
import com.drdisagree.teledrive.data.local.entity.FileTagEntity
import com.drdisagree.teledrive.data.local.entity.FolderStyleEntity
import com.drdisagree.teledrive.data.local.entity.TagEntity
import com.drdisagree.teledrive.domain.repository.FileTag
import com.drdisagree.teledrive.domain.repository.MetadataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MetadataRepositoryImpl(
    private val tagDao: TagDao,
    private val folderStyleDao: FolderStyleDao
) : MetadataRepository {

    override fun observeTags(chatId: Long?): Flow<List<FileTag>> =
        tagDao.observeTags(chatId).map { list -> list.map(::toDomain) }

    override fun observeTagsForFile(fileId: String): Flow<List<FileTag>> =
        tagDao.observeTagsForFile(fileId).map { list -> list.map(::toDomain) }

    override suspend fun saveTag(tag: FileTag) {
        val cleanName = tag.name.trim()
        require(cleanName.isNotEmpty()) { "Tag name must not be blank" }
        val normalizedColor = tag.colorHex?.trim()?.takeIf { it.isNotEmpty() }
        if (normalizedColor != null) {
            require(HEX_COLOR.matches(normalizedColor)) { "Invalid color hex: $normalizedColor" }
        }
        tagDao.upsertTag(
            TagEntity(
                id = tag.id,
                chatId = tag.chatId,
                name = cleanName,
                colorHex = normalizedColor,
                createdAt = tag.createdAt
            )
        )
    }

    override suspend fun deleteTag(tagId: String) {
        tagDao.clearTagAssignments(tagId)
        tagDao.deleteTag(tagId)
    }

    override suspend fun attachTag(fileId: String, tagId: String, nowMs: Long) {
        tagDao.attachTag(FileTagEntity(fileId = fileId, tagId = tagId, addedAt = nowMs))
    }

    override suspend fun detachTag(fileId: String, tagId: String) {
        tagDao.detachTag(fileId, tagId)
    }

    override suspend fun fileIdsForTag(tagId: String): List<String> =
        tagDao.fileIdsForTag(tagId)

    override fun observeFolderColors(): Flow<Map<String, String>> =
        folderStyleDao.observeStyles().map { rows ->
            buildMap {
                rows.forEach { row ->
                    val color = row.colorHex
                    if (!color.isNullOrBlank()) put(row.folderId, color)
                }
            }
        }

    override suspend fun setFolderColor(folderId: String, colorHex: String?, nowMs: Long) {
        val normalized = colorHex?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized == null) {
            folderStyleDao.clear(folderId)
            return
        }
        require(HEX_COLOR.matches(normalized)) { "Invalid color hex: $normalized" }
        folderStyleDao.upsert(
            FolderStyleEntity(folderId = folderId, colorHex = normalized, updatedAt = nowMs)
        )
    }

    override suspend fun folderSizeSummary(folderId: String): FolderSizeSummary =
        folderStyleDao.folderSizeSummary(folderId)

    private fun toDomain(entity: TagEntity): FileTag = FileTag(
        id = entity.id,
        chatId = entity.chatId,
        name = entity.name,
        colorHex = entity.colorHex,
        createdAt = entity.createdAt
    )

    companion object {
        private val HEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")
    }
}
