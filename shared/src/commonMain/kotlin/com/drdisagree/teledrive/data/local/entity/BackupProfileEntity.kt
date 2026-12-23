package com.drdisagree.teledrive.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Named backup profile (`CORE-04`).
 *
 * Each profile targets a single storage channel (`chatId`), owns a JSON-serialized list of source
 * folder paths (`sourcePathsJson`), an optional schedule interval in minutes, and an optional
 * exclusion pattern list.
 */
@Entity(
    tableName = "backup_profiles",
    indices = [
        Index(value = ["chatId"]),
        Index(value = ["chatId", "name"], unique = true)
    ]
)
data class BackupProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val chatId: Long,
    val sourcePathsJson: String = "[]",
    val targetFolderId: String? = null,
    val enabled: Boolean = true,
    val wifiOnly: Boolean = true,
    val chargingOnly: Boolean = false,
    val intervalMinutes: Int = 60,
    val lastRunAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)
