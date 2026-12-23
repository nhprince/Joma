package com.drdisagree.teledrive.domain.repository

import kotlinx.coroutines.flow.Flow

data class BackupProfile(
    val id: String,
    val name: String,
    val chatId: Long,
    val sourcePaths: List<String>,
    val targetFolderId: String? = null,
    val enabled: Boolean = true,
    val wifiOnly: Boolean = true,
    val chargingOnly: Boolean = false,
    val intervalMinutes: Int = 60,
    val lastRunAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

interface BackupProfileRepository {
    fun observeProfiles(chatId: Long? = null): Flow<List<BackupProfile>>
    suspend fun getById(id: String): BackupProfile?
    suspend fun listForChat(chatId: Long): List<BackupProfile>
    suspend fun save(profile: BackupProfile)
    suspend fun setEnabled(id: String, enabled: Boolean, nowMs: Long)
    suspend fun markRun(id: String, nowMs: Long)
    suspend fun delete(id: String)
}
