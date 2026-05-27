package com.eventconcierge.app.data.local.dao

import androidx.room.*
import com.eventconcierge.app.data.local.entity.VendorDraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VendorDraftDao {
    @Query("SELECT * FROM vendor_drafts WHERE userId = :userId AND id = :id")
    suspend fun getDraft(userId: String, id: String): VendorDraftEntity?

    @Query("SELECT * FROM vendor_drafts WHERE userId = :userId")
    fun getAllDrafts(userId: String): Flow<List<VendorDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(draft: VendorDraftEntity)

    @Query("DELETE FROM vendor_drafts WHERE userId = :userId AND id = :id")
    suspend fun deleteDraft(userId: String, id: String)

    @Query("DELETE FROM vendor_drafts WHERE userId = :userId")
    suspend fun deleteAllDrafts(userId: String)
}
