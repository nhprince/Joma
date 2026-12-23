package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.drdisagree.teledrive.data.local.entity.FileTagEntity
import com.drdisagree.teledrive.data.local.entity.FolderStyleEntity
import com.drdisagree.teledrive.data.local.entity.TagEntity
import kotlinx.coroutines.flow.Flow

data class FolderSizeSummary(
    val fileCount: Int,
    val totalBytes: Long
)

@Dao
interface TagDao {

    @Query("SELECT * FROM tags WHERE (:chatId IS NULL OR chatId = :chatId) ORDER BY name COLLATE NOCASE ASC")
    fun observeTags(chatId: Long?): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun byId(id: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTag(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun attachTag(crossRef: FileTagEntity)

    @Query("DELETE FROM file_tags WHERE fileId = :fileId AND tagId = :tagId")
    suspend fun detachTag(fileId: String, tagId: String)

    @Query("DELETE FROM file_tags WHERE tagId = :tagId")
    suspend fun clearTagAssignments(tagId: String)

    @Query("DELETE FROM file_tags WHERE fileId = :fileId")
    suspend fun clearFileTags(fileId: String)

    @Query(
        """SELECT tags.* FROM tags
           JOIN file_tags ON file_tags.tagId = tags.id
           WHERE file_tags.fileId = :fileId
           ORDER BY tags.name COLLATE NOCASE ASC"""
    )
    fun observeTagsForFile(fileId: String): Flow<List<TagEntity>>

    @Query("SELECT fileId FROM file_tags WHERE tagId = :tagId")
    suspend fun fileIdsForTag(tagId: String): List<String>

    @Query("SELECT COUNT(*) FROM file_tags WHERE tagId = :tagId")
    suspend fun fileCountForTag(tagId: String): Int
}

@Dao
interface FolderStyleDao {

    @Query("SELECT * FROM folder_styles")
    fun observeStyles(): Flow<List<FolderStyleEntity>>

    @Query("SELECT * FROM folder_styles WHERE folderId = :folderId")
    suspend fun byFolderId(folderId: String): FolderStyleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(style: FolderStyleEntity)

    @Query("DELETE FROM folder_styles WHERE folderId = :folderId")
    suspend fun clear(folderId: String)

    @Query(
        """SELECT COUNT(*) AS fileCount, COALESCE(SUM(sizeBytes), 0) AS totalBytes
           FROM files
           WHERE folderId = :folderId AND trashedAt IS NULL"""
    )
    suspend fun folderSizeSummary(folderId: String): FolderSizeSummary
}
