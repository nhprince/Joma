package com.drdisagree.teledrive.data.repository

import com.drdisagree.teledrive.data.local.dao.BackupProfileDao
import com.drdisagree.teledrive.data.local.entity.BackupProfileEntity
import com.drdisagree.teledrive.domain.repository.BackupProfile
import com.drdisagree.teledrive.domain.repository.BackupProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupProfileRepositoryImpl(
    private val dao: BackupProfileDao
) : BackupProfileRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override fun observeProfiles(chatId: Long?): Flow<List<BackupProfile>> =
        dao.observeProfiles(chatId).map { list -> list.map(::toDomain) }

    override suspend fun getById(id: String): BackupProfile? =
        dao.byId(id)?.let(::toDomain)

    override suspend fun listForChat(chatId: Long): List<BackupProfile> =
        dao.listForChat(chatId).map(::toDomain)

    override suspend fun save(profile: BackupProfile) {
        require(profile.name.isNotBlank()) { "Profile name must not be blank" }
        require(profile.intervalMinutes >= 5) { "Interval must be at least 5 minutes" }
        dao.upsert(toEntity(profile))
    }

    override suspend fun setEnabled(id: String, enabled: Boolean, nowMs: Long) {
        dao.setEnabled(id, enabled, nowMs)
    }

    override suspend fun markRun(id: String, nowMs: Long) {
        dao.markRun(id, nowMs)
    }

    override suspend fun delete(id: String) {
        dao.deleteById(id)
    }

    private fun toDomain(entity: BackupProfileEntity): BackupProfile = BackupProfile(
        id = entity.id,
        name = entity.name,
        chatId = entity.chatId,
        sourcePaths = runCatching { json.decodeFromString<List<String>>(entity.sourcePathsJson) }
            .getOrDefault(emptyList()),
        targetFolderId = entity.targetFolderId,
        enabled = entity.enabled,
        wifiOnly = entity.wifiOnly,
        chargingOnly = entity.chargingOnly,
        intervalMinutes = entity.intervalMinutes,
        lastRunAt = entity.lastRunAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt
    )

    private fun toEntity(profile: BackupProfile): BackupProfileEntity = BackupProfileEntity(
        id = profile.id,
        name = profile.name.trim(),
        chatId = profile.chatId,
        sourcePathsJson = json.encodeToString(profile.sourcePaths.distinct()),
        targetFolderId = profile.targetFolderId,
        enabled = profile.enabled,
        wifiOnly = profile.wifiOnly,
        chargingOnly = profile.chargingOnly,
        intervalMinutes = profile.intervalMinutes,
        lastRunAt = profile.lastRunAt,
        createdAt = profile.createdAt,
        updatedAt = profile.updatedAt
    )
}
