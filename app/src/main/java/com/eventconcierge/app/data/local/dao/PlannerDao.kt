package com.eventconcierge.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.eventconcierge.app.data.local.entity.EventEntity
import com.eventconcierge.app.data.local.entity.GuestEntity
import com.eventconcierge.app.data.local.entity.NotificationEntity
import com.eventconcierge.app.data.local.entity.VendorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannerDao {
    @Query("SELECT * FROM events WHERE userId = :userId AND deleted = 0 ORDER BY updatedAt DESC")
    fun observeEvents(userId: String): Flow<List<EventEntity>>

    @Query("SELECT id FROM events WHERE userId = :userId")
    suspend fun getAllEventIds(userId: String): List<String>

    @Query("SELECT * FROM events WHERE userId = :userId")
    suspend fun getAllEvents(userId: String): List<EventEntity>

    @Query("SELECT * FROM events WHERE userId = :userId AND id = :eventId LIMIT 1")
    suspend fun getEventById(userId: String, eventId: String): EventEntity?

    @Query("SELECT * FROM guests WHERE userId = :userId AND eventId = :eventId AND deleted = 0 ORDER BY name ASC")
    fun observeGuests(userId: String, eventId: String): Flow<List<GuestEntity>>

    @Query("SELECT * FROM guests WHERE userId = :userId AND deleted = 0 ORDER BY updatedAt DESC")
    fun observeAllGuests(userId: String): Flow<List<GuestEntity>>

    @Query("SELECT * FROM guests WHERE userId = :userId AND id = :guestId LIMIT 1")
    suspend fun getGuestById(userId: String, guestId: String): GuestEntity?

    @Query("SELECT * FROM vendors WHERE (userId = :userId OR userId = 'system') AND deleted = 0 ORDER BY updatedAt DESC")
    fun observeVendors(userId: String): Flow<List<VendorEntity>>

    @Query("SELECT * FROM vendors WHERE userId = :userId AND id = :vendorId LIMIT 1")
    suspend fun getVendorById(userId: String, vendorId: String): VendorEntity?

    @Query("SELECT * FROM notifications WHERE userId = :userId AND deleted = 0 ORDER BY updatedAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE userId = :userId AND id = :notificationId LIMIT 1")
    suspend fun getNotificationById(userId: String, notificationId: String): NotificationEntity?

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId")
    suspend fun getNotificationCount(userId: String): Int

    @Upsert
    suspend fun upsertEvents(items: List<EventEntity>)

    @Upsert
    suspend fun upsertEvent(item: EventEntity)

    @Upsert
    suspend fun upsertGuests(items: List<GuestEntity>)

    @Upsert
    suspend fun upsertVendors(items: List<VendorEntity>)

    @Upsert
    suspend fun upsertNotifications(items: List<NotificationEntity>)

    @Query("DELETE FROM events WHERE userId = :userId")
    suspend fun deleteEventsForUser(userId: String)

    @Query("DELETE FROM guests WHERE userId = :userId")
    suspend fun deleteGuestsForUser(userId: String)

    @Query("DELETE FROM vendors WHERE userId = :userId")
    suspend fun deleteVendorsForUser(userId: String)

    @Query("DELETE FROM notifications WHERE userId = :userId")
    suspend fun deleteNotificationsForUser(userId: String)

    @Transaction
    suspend fun deleteUserData(userId: String) {
        deleteGuestsForUser(userId)
        deleteEventsForUser(userId)
        deleteVendorsForUser(userId)
        deleteNotificationsForUser(userId)
    }
}
