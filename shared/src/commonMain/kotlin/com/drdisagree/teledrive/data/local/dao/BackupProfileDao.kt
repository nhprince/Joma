package com.drdisagree.teledrive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.drdisagree.teledrive.data.local.entity.BackupProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupProfileDao {

    @Query("SELECT * FROM backup_profiles WHERE (:chatId IS NULL OR chatId = :chatId) ORDER BY name COLLATE NOCASE ASC")
    fun observeProfiles(chatId: Long?): Flow<List<BackupProfileEntity>>

    @Query("SELECT * FROM backup_profiles WHERE id = :id")
    suspend fun byId(id: String): BackupProfileEntity?

    @Query("SELECT * FROM backup_profiles WHERE chatId = :chatId ORDER BY name COLLATE NOCASE ASC")
    suspend fun listForChat(chatId: Long): List<BackupProfileEntity>

    @Query("SELECT * FROM backup_profiles WHERE enabled = 1 AND (:chatId IS NULL OR chatId = :chatId)")
    suspend fun enabledProfiles(chatId: Long?): List<BackupProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: BackupProfileEntity)

    @Update
    suspend fun update(profile: BackupProfileEntity)

    @Query("UPDATE backup_profiles SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE backup_profiles SET lastRunAt = :lastRunAt, updatedAt = :lastRunAt WHERE id = :id")
    suspend fun markRun(id: String, lastRunAt: Long)

    @Query("DELETE FROM backup_profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM backup_profiles WHERE chatId = :chatId")
    suspend fun deleteForChat(chatId: Long)
}
