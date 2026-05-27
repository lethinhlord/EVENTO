package com.eventconcierge.app.data

import androidx.compose.ui.graphics.Color
import com.eventconcierge.app.ui.theme.BerrySecondary
import com.eventconcierge.app.ui.theme.CoralAccent
import com.eventconcierge.app.ui.theme.DeniedRed
import com.eventconcierge.app.ui.theme.InfoBlue
import com.eventconcierge.app.ui.theme.RosePrimary
import com.eventconcierge.app.ui.theme.SuccessGreen
import com.eventconcierge.app.ui.theme.WarningAmber

enum class EventStatus(val label: String) {
    Draft("Draft"),
    Upcoming("Upcoming"),
    Ongoing("Ongoing"),
    Completed("Completed"),
    Cancelled("Cancelled"),
}

// Module Khách mời/RSVP: các trạng thái này được dùng thống nhất ở danh sách khách, lời mời và phản hồi sau sự kiện.
enum class GuestStatus(val label: String) {
    Pending("Pending"),
    Accepted("Accepted"),
    Denied("Denied"),
    Maybe("Maybe"),
    ReminderSent("Reminder Sent"),
    CheckedIn("Checked-in"),
    FeedbackSent("Feedback Sent"),
    FeedbackSubmitted("Feedback Submitted"),
}

// Module Nhà cung cấp: Venue được xem là một loại vendor để gắn địa điểm và dịch vụ vào cùng luồng quản lý.
enum class VendorCategory(val label: String) {
    Venue("Venue / Location"),
    Catering("Catering"),
    Decor("Decoration"),
    PhotoVideo("Photo / Video"),
    SoundLighting("Sound / Lighting"),
    Entertainment("Entertainment"),
    Other("Other Services"),
}

enum class VendorStatus(val label: String) {
    Pending("Pending"),
    Paid("Paid"),
}

enum class NegotiationStatus(val label: String) {
    Negotiating("Negotiating"),
    Confirmed("Confirmed"),
    Cancelled("Cancelled"),
}

enum class ScheduleStatus(val label: String) {
    Pending("Pending"),
    Ready("Ready"),
    Live("Live"),
    Done("Done"),
}

enum class UserGender {
    Female,
    Male,
    NonBinary,
}

data class User(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val gender: UserGender,
    val dob: String = "January 15, 1990",
    val phoneNumber: String = "+84 123 456 789",
) {
    companion object {
        const val GUEST_ID = "guest_user"
        val GUEST = User(
            id = GUEST_ID,
            name = "Guest User",
            email = "guest@eventconcierge.app",
            role = "Guest",
            gender = UserGender.Female,
        )
    }
}

data class VenueLocation(
    val placeId: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val googleMapsUrl: String,
)

data class Guest(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val zaloId: String?,
    val status: GuestStatus,
    val inviteChannels: List<String>,
    val category: String = "Guest",
)

data class Invitation(
    val id: String,
    val eventId: String,
    val guestId: String,
    val sentChannels: List<String>,
    val inviteImageLabel: String,
    val message: String,
)

data class Vendor(
    val id: String,
    val name: String,
    val category: VendorCategory,
    val description: String,
    val priceEstimate: String,
    val address: String, // Keep as generic address if needed
    val contact: String,
    val imageLabel: String,
    val note: String,
    val selected: Boolean = false,
    // Modernized fields
    val phone: String = "",
    val email: String = "",
    val websiteUrl: String = "",
    val estimatedAmount: Double = 0.0,
    val dueDate: String = "", // ISO format
    val paymentStatus: VendorStatus = VendorStatus.Pending,
    // Detailed refinement fields
    val tagline: String = "",
    val portfolioUri: String = "",
    val coordinatorNotes: String = "",
    val studioAddress: String = "",
    val committedAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val syncConfirmed: Boolean = true, // To track if draft is confirmed
    val negotiationStatus: NegotiationStatus = NegotiationStatus.Negotiating,
)

data class SubTask(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false,
)

data class ScheduleItem(
    val id: String,
    val time: String,
    val title: String,
    val description: String,
    val owner: String,
    val status: ScheduleStatus,
    val category: String = "Other",
    val dueDate: String? = null, // ISO format
    val note: String = "",
    val responsibleParty: String = "Internal Staff",
    val vendorId: String? = null,
    val isCritical: Boolean = false,
    val subtasks: List<SubTask> = emptyList(),
)

enum class BudgetStatus(val label: String) {
    Pending("Pending"),
    Paid("Paid"),
}

data class BudgetItem(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val date: String, // ISO format
    val status: BudgetStatus,
    val note: String = "",
)

data class FeedbackQuestion(
    val id: String,
    val prompt: String,
)

data class FeedbackMetric(
    val questionId: String,
    val label: String,
    val average: Double,
)

data class AnonymousFeedbackResponse(
    val id: String,
    val submittedAtLabel: String,
    val answers: List<FeedbackMetric>,
    val overallAverage: Double,
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val read: Boolean,
)

data class PendingAction(
    val id: String,
    val entity: String,
    val entityId: String,
    val action: String,
    val payloadPreview: String,
    val createdAt: String,
    val retryCount: Int,
)

data class SyncConflict(
    val id: String,
    val entityId: String,
    val localVersion: Int,
    val serverVersion: Int,
    val resolved: Boolean,
)

data class SyncOverview(
    val deviceId: String,
    val lastSyncAt: String,
    val pendingActions: List<PendingAction>,
    val conflicts: List<SyncConflict>,
)

data class Event(
    val id: String,
    val title: String,
    val type: String,
    val status: EventStatus,
    val dateLabel: String,
    val timeLabel: String,
    val description: String,
    val notes: String,
    val location: VenueLocation?,
    val guests: List<Guest>,
    val vendors: List<String>,
    val schedule: List<ScheduleItem>,
    val budgetItems: List<BudgetItem>,
    val budgetGoal: Double = 0.0,
    val feedbackMetrics: List<FeedbackMetric>,
    val feedbackResponses: List<AnonymousFeedbackResponse> = emptyList(),
    val invitation: Invitation,
    val progress: Float,
    val coverUri: String? = null,
)

data class AppState(
    val currentUser: User,
    val events: List<Event>,
    val vendors: List<Vendor>,
    val venueSuggestions: List<VenueLocation>,
    val notifications: List<AppNotification>,
    val syncOverview: SyncOverview,
)

data class EventDraft(
    val title: String = "",
    val type: String = "",
    val dateLabel: String = "24 Apr 2026",
    val timeLabel: String = "09:00 - 17:00",
    val description: String = "",
    val notes: String = "",
    val budgetGoal: Double = 0.0,
    val location: VenueLocation? = null,
    val coverUri: String? = null,
)

data class StatusPalette(
    val container: Color,
    val content: Color
)

fun BudgetStatus.palette(): StatusPalette = when (this) {
    BudgetStatus.Paid -> StatusPalette(Color(0xFFDCFCE7), Color(0xFF166534))
    BudgetStatus.Pending -> StatusPalette(Color(0xFFFEF3C7), Color(0xFF92400E))
}

fun EventStatus.palette(): StatusPalette = when (this) {
    EventStatus.Draft -> StatusPalette(SurfaceTone(RosePrimary, 0.12f), RosePrimary)
    EventStatus.Upcoming -> StatusPalette(SurfaceTone(CoralAccent, 0.18f), RosePrimary)
    EventStatus.Ongoing -> StatusPalette(SurfaceTone(InfoBlue, 0.18f), InfoBlue)
    EventStatus.Completed -> StatusPalette(SurfaceTone(SuccessGreen, 0.18f), SuccessGreen)
    EventStatus.Cancelled -> StatusPalette(SurfaceTone(DeniedRed, 0.16f), DeniedRed)
}

fun GuestStatus.palette(): StatusPalette = when (this) {
    GuestStatus.Pending -> StatusPalette(SurfaceTone(WarningAmber, 0.16f), WarningAmber)
    GuestStatus.Accepted -> StatusPalette(SurfaceTone(SuccessGreen, 0.16f), SuccessGreen)
    GuestStatus.Denied -> StatusPalette(SurfaceTone(DeniedRed, 0.16f), DeniedRed)
    GuestStatus.Maybe -> StatusPalette(SurfaceTone(BerrySecondary, 0.16f), BerrySecondary)
    GuestStatus.ReminderSent -> StatusPalette(SurfaceTone(CoralAccent, 0.16f), RosePrimary)
    GuestStatus.CheckedIn -> StatusPalette(SurfaceTone(InfoBlue, 0.16f), InfoBlue)
    GuestStatus.FeedbackSent -> StatusPalette(SurfaceTone(CoralAccent, 0.16f), RosePrimary)
    GuestStatus.FeedbackSubmitted -> StatusPalette(SurfaceTone(SuccessGreen, 0.16f), SuccessGreen)
}

private fun SurfaceTone(color: Color, alpha: Float): Color = color.copy(alpha = alpha)
