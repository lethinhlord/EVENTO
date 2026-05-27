package com.eventconcierge.app.data.local

import com.eventconcierge.app.data.AppNotification
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.NegotiationStatus
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.VendorCategory
import com.eventconcierge.app.data.VendorStatus
import com.eventconcierge.app.data.local.entity.GuestEntity
import com.eventconcierge.app.data.local.entity.NotificationEntity
import com.eventconcierge.app.data.local.entity.VendorDraftEntity
import com.eventconcierge.app.data.local.entity.VendorEntity
import com.eventconcierge.app.data.remote.GuestResponseDto
import com.eventconcierge.app.data.remote.VendorResponseDto

fun Guest.toEntity(
    userId: String,
    eventId: String,
    updatedAtEpochMillis: Long = System.currentTimeMillis(),
    version: Int = 1,
    deleted: Boolean = false,
): GuestEntity = GuestEntity(
    id = id,
    userId = userId,
    eventId = eventId,
    name = name,
    email = email,
    phone = phone,
    zaloId = zaloId,
    status = status.name,
    inviteChannelsCsv = inviteChannels.joinToString(","),
    category = category,
    updatedAt = updatedAtEpochMillis,
    version = version,
    deleted = deleted,
)

fun GuestEntity.toGuest(): Guest = Guest(
    id = id,
    name = name,
    email = email,
    phone = phone,
    zaloId = zaloId,
    status = enumValueOf<GuestStatus>(status),
    inviteChannels = inviteChannelsCsv.toStringList(),
    category = category,
)

fun GuestResponseDto.toEntity(userId: String, version: Int = 1): GuestEntity = GuestEntity(
    id = id,
    userId = userId,
    eventId = eventId,
    name = name,
    email = email,
    phone = phone,
    zaloId = zaloId,
    status = status,
    inviteChannelsCsv = inviteChannels.joinToString(","),
    category = "Guest", // Default for remote sync if not provided
    updatedAt = updatedAt,
    version = version,
    deleted = false,
)

fun Vendor.toEntity(
    userId: String,
    updatedAtEpochMillis: Long = System.currentTimeMillis(),
    version: Int = 1,
    deleted: Boolean = false,
): VendorEntity = VendorEntity(
    id = id,
    userId = userId,
    name = name,
    category = category.label,
    description = description,
    priceEstimate = priceEstimate,
    address = address,
    contact = contact,
    imageLabel = imageLabel,
    note = note,
    selected = selected,
    phone = phone,
    email = email,
    websiteUrl = websiteUrl,
    estimatedAmount = estimatedAmount,
    dueDate = dueDate,
    paymentStatus = paymentStatus.name,
    tagline = tagline,
    portfolioUri = portfolioUri,
    coordinatorNotes = coordinatorNotes,
    studioAddress = studioAddress,
    committedAmount = committedAmount,
    paidAmount = paidAmount,
    negotiationStatus = negotiationStatus.name,
    updatedAt = updatedAtEpochMillis,
    version = version,
    deleted = deleted,
)

fun VendorEntity.toVendor(baseVendor: Vendor? = null): Vendor = Vendor(
    id = id,
    name = name,
    category = category.toVendorCategory(),
    description = description,
    priceEstimate = priceEstimate,
    address = address,
    contact = contact,
    imageLabel = imageLabel,
    note = note,
    selected = baseVendor?.selected ?: selected,
    phone = phone,
    email = email,
    websiteUrl = websiteUrl,
    estimatedAmount = estimatedAmount,
    dueDate = dueDate,
    paymentStatus = runCatching { enumValueOf<VendorStatus>(paymentStatus) }.getOrDefault(VendorStatus.Pending),
    tagline = tagline,
    portfolioUri = portfolioUri,
    coordinatorNotes = coordinatorNotes,
    studioAddress = studioAddress,
    committedAmount = committedAmount,
    paidAmount = paidAmount,
    syncConfirmed = true, // Main table represents confirmed state
    negotiationStatus = runCatching { enumValueOf<NegotiationStatus>(negotiationStatus) }.getOrDefault(NegotiationStatus.Negotiating),
)

fun VendorResponseDto.toEntity(userId: String, version: Int = 1): VendorEntity = VendorEntity(
    id = id,
    userId = userId,
    name = name,
    category = category,
    description = description,
    priceEstimate = priceEstimate,
    address = address,
    contact = contact,
    imageLabel = imageLabel,
    note = note,
    selected = selected,
    phone = phone,
    email = email,
    websiteUrl = websiteUrl,
    estimatedAmount = estimatedAmount,
    dueDate = dueDate,
    paymentStatus = paymentStatus,
    tagline = tagline,
    portfolioUri = portfolioUri,
    coordinatorNotes = coordinatorNotes,
    studioAddress = studioAddress,
    committedAmount = committedAmount,
    paidAmount = paidAmount,
    negotiationStatus = negotiationStatus,
    updatedAt = updatedAt,
    version = version,
    deleted = false,
)

fun Vendor.toDraftEntity(userId: String): VendorDraftEntity = VendorDraftEntity(
    id = id,
    userId = userId,
    name = name,
    category = category.label,
    tagline = tagline,
    coordinatorNotes = coordinatorNotes,
    committedAmount = committedAmount,
    paidAmount = paidAmount,
    negotiationStatus = negotiationStatus.name,
    dueDate = dueDate,
    phone = phone,
    email = email,
    studioAddress = studioAddress,
    websiteUrl = websiteUrl,
    updatedAt = System.currentTimeMillis()
)

fun VendorDraftEntity.applyTo(vendor: Vendor): Vendor = vendor.copy(
    name = name,
    category = runCatching { VendorCategory.values().first { it.label == category } }.getOrDefault(vendor.category),
    tagline = tagline,
    coordinatorNotes = coordinatorNotes,
    committedAmount = committedAmount,
    paidAmount = paidAmount,
    negotiationStatus = runCatching { enumValueOf<NegotiationStatus>(negotiationStatus) }.getOrDefault(vendor.negotiationStatus),
    dueDate = dueDate,
    phone = phone,
    email = email,
    studioAddress = studioAddress,
    websiteUrl = websiteUrl,
    syncConfirmed = false // Draft exists, so mark as unconfirmed
)

fun AppNotification.toEntity(
    userId: String,
    updatedAtEpochMillis: Long = System.currentTimeMillis(),
    version: Int = 1,
    deleted: Boolean = false,
): NotificationEntity = NotificationEntity(
    id = id,
    userId = userId,
    title = title,
    body = body,
    timeLabel = timeLabel,
    read = read,
    updatedAt = updatedAtEpochMillis,
    version = version,
    deleted = deleted,
)

fun NotificationEntity.toAppNotification(): AppNotification = AppNotification(
    id = id,
    title = title,
    body = body,
    timeLabel = timeLabel,
    read = read,
)

private fun String.toGuestStatus(): GuestStatus =
    GuestStatus.entries.firstOrNull { it.label == this } ?: GuestStatus.Pending

private fun String.toVendorCategory(): VendorCategory =
    VendorCategory.entries.firstOrNull { it.label == this } ?: VendorCategory.Other

private fun String.toStringList(): List<String> =
    split(",").map { it.trim() }.filter { it.isNotEmpty() }
