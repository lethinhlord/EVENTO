package com.eventconcierge.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.eventconcierge.app.data.local.entity.ConflictLogEntity
import com.eventconcierge.app.data.local.entity.PendingActionEntity
import com.eventconcierge.app.data.local.entity.SyncMetadataEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncDao {
    @Query("SELECT * FROM sync_metadata LIMIT 1")
    fun observeMetadata(): Flow<SyncMetadataEntity?>

    @Query("SELECT * FROM sync_metadata LIMIT 1")
    suspend fun getMetadata(): SyncMetadataEntity?

    @Query("SELECT * FROM pending_actions ORDER BY createdAt ASC")
    suspend fun getPendingActions(): List<PendingActionEntity>

    @Query("SELECT * FROM pending_actions ORDER BY createdAt ASC")
    fun observePendingActions(): Flow<List<PendingActionEntity>>

    @Query("SELECT * FROM conflict_log ORDER BY rowid DESC")
    fun observeConflicts(): Flow<List<ConflictLogEntity>>

    @Upsert
    suspend fun upsertMetadata(metadata: SyncMetadataEntity)

    @Upsert
    suspend fun upsertPendingActions(actions: List<PendingActionEntity>)

    @Upsert
    suspend fun upsertConflicts(conflicts: List<ConflictLogEntity>)

    @Query("DELETE FROM pending_actions WHERE id IN (:ids)")
    suspend fun deletePendingActions(ids: List<String>)

    @Query("DELETE FROM conflict_log")
    suspend fun deleteAllConflicts()
}
