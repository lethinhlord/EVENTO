package com.eventconcierge.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String, 
    val name: String,
    val email: String,
    val password: String?,
    val provider: String, // 'password' or 'google'
    val role: String,
    val gender: String,
    val dob: String,
    val phoneNumber: String,
    val updatedAt: Long,
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val userId: String, // References users(id)
    val title: String,
    val type: String,
    val status: String,
    val dateLabel: String,
    val timeLabel: String,
    val description: String,
    val notes: String,
    val venuePlaceId: String?,
    val venueName: String?,
    val venueAddress: String?,
    val venueLatitude: Double?,
    val venueLongitude: Double?,
    val venueMapsUrl: String?,
    val vendorIdsCsv: String,
    val scheduleItemsJson: String,
    val budgetItemsJson: String,
    val feedbackMetricsJson: String,
    val progress: Float,
    val coverUri: String?,
    val budgetGoal: Double,
    val updatedAt: Long,
    val version: Int,
    val deleted: Boolean,
)

@Entity(tableName = "guests")
data class GuestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val eventId: String,
    val name: String,
    val email: String,
    val phone: String,
    val zaloId: String?,
    val status: String,
    val inviteChannelsCsv: String,
    val category: String,
    val updatedAt: Long,
    val version: Int,
    val deleted: Boolean,
)

@Entity(tableName = "vendors")
data class VendorEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val description: String,
    val priceEstimate: String,
    val address: String,
    val contact: String,
    val imageLabel: String,
    val note: String,
    val selected: Boolean,
    val phone: String,
    val email: String,
    val websiteUrl: String,
    val estimatedAmount: Double,
    val dueDate: String,
    val paymentStatus: String, // String representation of VendorStatus
    val tagline: String,
    val portfolioUri: String,
    val coordinatorNotes: String,
    val studioAddress: String,
    val committedAmount: Double,
    val paidAmount: Double,
    val negotiationStatus: String, // String representation of NegotiationStatus
    val updatedAt: Long,
    val version: Int,
    val deleted: Boolean,
)

@Entity(tableName = "vendor_drafts")
data class VendorDraftEntity(
    @PrimaryKey val id: String, // Same as VendorEntity.id
    val userId: String,
    val name: String,
    val category: String,
    val tagline: String,
    val coordinatorNotes: String,
    val committedAmount: Double,
    val paidAmount: Double,
    val negotiationStatus: String,
    val dueDate: String,
    val phone: String,
    val email: String,
    val studioAddress: String,
    val websiteUrl: String,
    val updatedAt: Long,
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val read: Boolean,
    val updatedAt: Long,
    val version: Int,
    val deleted: Boolean,
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val deviceId: String,
    val lastSyncAt: Long,
)

@Entity(tableName = "pending_actions")
data class PendingActionEntity(
    @PrimaryKey val id: String,
    val entity: String,
    val entityId: String,
    val action: String,
    val payload: String,
    val createdAt: Long,
    val retryCount: Int,
)

@Entity(tableName = "conflict_log")
data class ConflictLogEntity(
    @PrimaryKey val id: String,
    val entityId: String,
    val localVersion: Int,
    val serverVersion: Int,
    val resolved: Boolean,
)
