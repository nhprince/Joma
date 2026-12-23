package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["chatId"]),
        Index(value = ["chatId", "name"], unique = true)
    ]
)
data class TagEntity(
    @PrimaryKey val id: String,
    val chatId: Long?,
    val name: String,
    val colorHex: String? = null,
    val createdAt: Long
)

@Entity(
    tableName = "file_tags",
    primaryKeys = ["fileId", "tagId"],
    indices = [
        Index(value = ["fileId"]),
        Index(value = ["tagId"])
    ]
)
data class FileTagEntity(
    val fileId: String,
    val tagId: String,
    val addedAt: Long
)

@Entity(tableName = "folder_styles")
data class FolderStyleEntity(
    @PrimaryKey val folderId: String,
    val colorHex: String?,
    val updatedAt: Long
)
