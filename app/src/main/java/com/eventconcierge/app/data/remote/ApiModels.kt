package com.eventconcierge.app.data.remote

data class VenueSuggestionDto(
    val placeId: String,
    val name: String,
    val formattedAddress: String,
    val latitude: Double,
    val longitude: Double,
    val googleMapsUrl: String,
)

data class InvitationDispatchRequest(
    val eventId: String,
    val guestIds: List<String>,
    val channels: List<String>,
    val senderEmail: String? = null,
)

data class InvitationDispatchResponse(
    val queued: Boolean,
    val message: String,
)

data class FeedbackDispatchRequest(
    val eventId: String,
    val acceptedGuestIds: List<String>,
)

data class FeedbackDispatchResponse(
    val queued: Boolean,
    val message: String,
)

data class GoogleContactsImportRequest(
    val serverAuthCode: String,
)

data class GoogleContactDto(
    val name: String,
    val email: String,
    val phone: String,
)

data class GoogleContactsImportResponse(
    val imported: Boolean,
    val source: String,
    val contactCount: Int,
    val contacts: List<GoogleContactDto>,
)

data class UpdateEventVenueRequest(
    val placeId: String,
    val name: String,
    val formattedAddress: String,
    val latitude: Double,
    val longitude: Double,
    val googleMapsUrl: String,
)

data class UpdateEventVenueResponse(
    val id: String,
    val title: String,
    val type: String,
    val status: String,
    val dateLabel: String,
    val timeLabel: String,
    val description: String,
    val notes: String,
    val location: EventLocationDto?,
    val vendorIds: List<String>,
    val scheduleItems: List<ScheduleItemDto>,
    val budgetItems: List<BudgetItemDto>,
    val budgetGoal: Double,
    val feedbackMetrics: List<FeedbackMetricDto>,
    val progress: Float,
    val createdAt: Long,
    val updatedAt: Long,
)

data class EventLocationDto(
    val placeId: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val googleMapsUrl: String,
)

data class CreateEventRequest(
    val eventId: String,
    val title: String,
    val type: String,
    val status: String,
    val dateLabel: String,
    val timeLabel: String,
    val description: String,
    val notes: String,
    val location: EventLocationDto?,
    val vendorIds: List<String>,
    val scheduleItems: List<ScheduleItemDto>,
    val budgetItems: List<BudgetItemDto>,
    val budgetGoal: Double,
    val feedbackMetrics: List<FeedbackMetricDto>,
    val progress: Float,
)

data class UpdateEventRequest(
    val title: String,
    val type: String,
    val status: String,
    val dateLabel: String,
    val timeLabel: String,
    val description: String,
    val notes: String,
    val location: EventLocationDto?,
    val vendorIds: List<String>,
    val scheduleItems: List<ScheduleItemDto>,
    val budgetItems: List<BudgetItemDto>,
    val budgetGoal: Double,
    val feedbackMetrics: List<FeedbackMetricDto>,
    val progress: Float,
)

data class EventResponseDto(
    val id: String,
    val title: String,
    val type: String,
    val status: String,
    val dateLabel: String,
    val timeLabel: String,
    val description: String,
    val notes: String,
    val location: EventLocationDto?,
    val vendorIds: List<String>,
    val scheduleItems: List<ScheduleItemDto>,
    val budgetItems: List<BudgetItemDto>,
    val budgetGoal: Double,
    val feedbackMetrics: List<FeedbackMetricDto>,
    val progress: Float,
    val createdAt: Long,
    val updatedAt: Long,
)

data class SubTaskDto(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
)

data class ScheduleItemDto(
    val id: String,
    val time: String,
    val title: String,
    val description: String,
    val owner: String,
    val status: String,
    val category: String,
    val dueDate: String?,
    val note: String,
    val responsibleParty: String,
    val vendorId: String?,
    val isCritical: Boolean,
    val subtasks: List<SubTaskDto>,
)

data class BudgetItemDto(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val date: String,
    val status: String,
    val note: String,
)

data class FeedbackMetricDto(
    val questionId: String,
    val label: String,
    val average: Double,
)

data class DeleteEventResponse(
    val deleted: Boolean,
    val eventId: String,
)

data class GuestResponseDto(
    val id: String,
    val eventId: String,
    val name: String,
    val email: String,
    val phone: String,
    val zaloId: String?,
    val status: String,
    val inviteChannels: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
)

data class UpdateGuestRequest(
    val eventId: String,
    val name: String,
    val email: String,
    val phone: String,
    val zaloId: String?,
    val status: String,
    val inviteChannels: List<String>,
)

data class CreateGuestRequest(
    val guestId: String,
    val eventId: String,
    val name: String,
    val email: String,
    val phone: String,
    val zaloId: String?,
    val status: String,
    val inviteChannels: List<String>,
)

data class DeleteGuestResponse(
    val deleted: Boolean,
    val guestId: String,
)

data class VendorResponseDto(
    val id: String,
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
    val paymentStatus: String,
    val tagline: String,
    val portfolioUri: String,
    val coordinatorNotes: String,
    val studioAddress: String,
    val committedAmount: Double,
    val paidAmount: Double,
    val negotiationStatus: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class CreateVendorRequest(
    val vendorId: String,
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
    val paymentStatus: String,
    val tagline: String,
    val portfolioUri: String,
    val coordinatorNotes: String,
    val studioAddress: String,
    val committedAmount: Double,
    val paidAmount: Double,
    val negotiationStatus: String,
)

data class UpdateVendorRequest(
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
    val paymentStatus: String,
    val tagline: String,
    val portfolioUri: String,
    val coordinatorNotes: String,
    val studioAddress: String,
    val committedAmount: Double,
    val paidAmount: Double,
    val negotiationStatus: String,
)

data class DeleteVendorResponse(
    val deleted: Boolean,
    val vendorId: String,
)
