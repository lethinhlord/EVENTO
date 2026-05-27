package com.eventconcierge.app.data.repository

import android.util.Log
import android.content.Context
import com.eventconcierge.app.data.AppNotification
import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.AnonymousFeedbackResponse
import com.eventconcierge.app.data.BudgetItem
import com.eventconcierge.app.data.BudgetStatus
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventDraft
import com.eventconcierge.app.data.EventStatus
import com.eventconcierge.app.data.FeedbackMetric
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.Invitation
import com.eventconcierge.app.data.MockEventPlannerRepository
import com.eventconcierge.app.data.NegotiationStatus
import com.eventconcierge.app.data.ScheduleItem
import com.eventconcierge.app.data.ScheduleStatus
import com.eventconcierge.app.data.SubTask
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.VendorCategory
import com.eventconcierge.app.data.VendorStatus
import com.eventconcierge.app.data.VenueLocation
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class OfflineFirstEventPlannerRepository(
    @Suppress("UNUSED_PARAMETER") context: Context,
) : EventPlannerRepository {
    private companion object {
        const val TAG = "OfflineFirstRepo"
    }

    // Module Offline-first: delegate cập nhật UI tức thời, Firestore đồng bộ nền để app vẫn phản hồi nhanh.
    private val delegate = MockEventPlannerRepository()
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentUserId: String = "guest_user"
    private var eventListener: ListenerRegistration? = null
    private var vendorListener: ListenerRegistration? = null
    private var notificationListener: ListenerRegistration? = null

    override val state: StateFlow<AppState> = delegate.state

    override fun setUserId(userId: String) {
        currentUserId = userId
        delegate.setUserId(userId)
        clearListeners()
        if (userId == "logged_out" || userId == "guest_user") {
            delegate.replaceEvents(emptyList())
            delegate.replaceVendors(emptyList())
            delegate.replaceNotifications(emptyList())
            return
        }
        attachSnapshotListeners(userId)
    }

    override fun createEvent(userId: String, draft: EventDraft): String {
        val eventId = delegate.createEvent(userId, draft)
        persistEvent(eventId)
        return eventId
    }

    override fun updateEvent(userId: String, eventId: String, draft: EventDraft) {
        delegate.updateEvent(userId, eventId, draft)
        persistEvent(eventId)
    }

    override fun deleteEvent(userId: String, eventId: String) {
        delegate.deleteEvent(userId, eventId)
        launchFirestoreWrite("delete the event") {
            eventsCollection().document(eventId).delete().await()
        }
    }

    override fun createGuest(userId: String, eventId: String, guest: Guest): String {
        val guestId = delegate.createGuest(userId, eventId, guest)
        persistEvent(eventId)
        return guestId
    }

    override fun updateGuest(userId: String, eventId: String, guest: Guest) {
        delegate.updateGuest(userId, eventId, guest)
        persistEvent(eventId)
    }

    override fun deleteGuest(userId: String, eventId: String, guestId: String) {
        delegate.deleteGuest(userId, eventId, guestId)
        persistEvent(eventId)
    }

    override fun updateGuestStatus(userId: String, eventId: String, guestId: String, status: GuestStatus) {
        delegate.updateGuestStatus(userId, eventId, guestId, status)
        persistEvent(eventId)
        createGuestResponseNotification(eventId, guestId, status)
    }

    override fun sendInvites(userId: String, eventId: String, guestIds: Set<String>, channels: List<String>) {
        // Chức năng Lời mời/RSVP: cập nhật trạng thái local trước rồi ghi hàng đợi gửi Gmail/Zalo lên Firestore.
        delegate.sendInvites(userId, eventId, guestIds, channels)
        persistEvent(eventId)

        val event = delegate.eventById(eventId) ?: return
        val selectedGuests = event.guests.filter { guestIds.isEmpty() || it.id in guestIds }
        val isReminder = channels.any { it.equals("reminder", ignoreCase = true) }
        val channelLabel = channels.filterNot { it.equals("reminder", ignoreCase = true) }.joinToString(", ").ifBlank { "Gmail" }
        val notification = AppNotification(
            id = "invite-${UUID.randomUUID()}",
            title = if (isReminder) "Reminder sent" else "Invitations sent",
            body = if (isReminder) {
                "Sent a reminder via $channelLabel to ${selectedGuests.size} guest(s) for ${event.title}."
            } else {
                "Sent $channelLabel invitations to ${selectedGuests.size} guest(s) for ${event.title}."
            },
            timeLabel = "Just now",
            read = false,
        )
        delegate.upsertNotification(notification)
        persistNotification(notification)
        persistInvitationDispatch(event, selectedGuests.map { it.id }, channels)
    }

    override fun updateInvitationMessage(userId: String, eventId: String, message: String) {
        delegate.updateInvitationMessage(userId, eventId, message)
        persistEvent(eventId)
    }

    override fun completeEvent(userId: String, eventId: String) {
        // Chức năng Phản hồi sau sự kiện: khi kết thúc sự kiện, tự tạo dispatch khảo sát cho khách đã Accepted.
        delegate.completeEvent(userId, eventId)
        persistEvent(eventId)
        delegate.eventById(eventId)?.let { event ->
            val notification = AppNotification(
                id = "feedback-queued-${UUID.randomUUID()}",
                title = "Feedback survey queued",
                body = "Queued anonymous feedback for ${event.guests.count { it.status == GuestStatus.Accepted || it.status == GuestStatus.FeedbackSent }} accepted guests from ${event.title}.",
                timeLabel = "Just now",
                read = false,
            )
            delegate.upsertNotification(notification)
            persistNotification(notification)
            persistFeedbackDispatch(event)
        }
    }

    override fun attachVenue(userId: String, eventId: String, venue: VenueLocation) {
        // Chức năng Địa điểm/Bản đồ: lưu placeId, tọa độ và Google Maps URL vào chính bản ghi sự kiện.
        delegate.attachVenue(userId, eventId, venue)
        persistEvent(eventId)
    }

    override fun addBudgetItem(userId: String, eventId: String, item: BudgetItem) {
        // Chức năng Ngân sách: mọi thay đổi chi phí đều persist lại Event để giữ tổng chi tiêu nhất quán.
        delegate.addBudgetItem(userId, eventId, item)
        persistEvent(eventId)
    }

    override fun updateBudgetItem(userId: String, eventId: String, item: BudgetItem) {
        delegate.updateBudgetItem(userId, eventId, item)
        persistEvent(eventId)
    }

    override fun deleteBudgetItem(userId: String, eventId: String, itemId: String) {
        delegate.deleteBudgetItem(userId, eventId, itemId)
        persistEvent(eventId)
    }

    override fun addScheduleItem(userId: String, eventId: String, item: ScheduleItem) {
        // Chức năng Công việc/Lịch trình: task được lưu trong Event để dashboard và timeline đọc cùng một nguồn dữ liệu.
        delegate.addScheduleItem(userId, eventId, item)
        persistEvent(eventId)
    }

    override fun updateScheduleItem(userId: String, eventId: String, item: ScheduleItem) {
        delegate.updateScheduleItem(userId, eventId, item)
        persistEvent(eventId)
    }

    override fun deleteScheduleItem(userId: String, eventId: String, itemId: String) {
        delegate.deleteScheduleItem(userId, eventId, itemId)
        persistEvent(eventId)
    }

    override fun createVendor(userId: String, vendor: Vendor): String {
        // Chức năng Nhà cung cấp: lưu vendor dùng lại được, sau đó Event chỉ cần tham chiếu danh sách vendorId.
        val vendorId = delegate.createVendor(userId, vendor)
        persistVendor(vendorId)
        return vendorId
    }

    override fun updateVendor(userId: String, vendor: Vendor) {
        delegate.updateVendor(userId, vendor)
        persistVendor(vendor.id)
    }

    override fun deleteVendor(userId: String, vendorId: String) {
        delegate.deleteVendor(userId, vendorId)
        launchFirestoreWrite("delete the vendor") {
            vendorsCollection().document(vendorId).delete().await()
        }
    }

    override fun toggleVendor(userId: String, eventId: String, vendorId: String) {
        delegate.toggleVendor(userId, eventId, vendorId)
        persistEvent(eventId)
    }

    override fun saveVendorDraft(userId: String, vendor: Vendor) = delegate.saveVendorDraft(userId, vendor)

    override fun commitVendorChanges(userId: String, vendor: Vendor) {
        delegate.commitVendorChanges(userId, vendor)
        persistVendor(vendor.id)
    }

    override fun discardVendorDraft(userId: String, vendorId: String) = delegate.discardVendorDraft(userId, vendorId)

    override fun markNotificationRead(userId: String, notificationId: String) {
        delegate.markNotificationRead(userId, notificationId)
        delegate.currentState().notifications.firstOrNull { it.id == notificationId }?.let(::persistNotification)
    }

    override fun runSync() {
        delegate.runSync()
    }

    override fun clearUserData(userId: String) {
        delegate.clearUserData(userId)
    }

    override fun eventById(eventId: String?): Event? = delegate.eventById(eventId)

    override fun vendorById(vendorId: String?): Vendor? = delegate.vendorById(vendorId)

    private fun attachSnapshotListeners(userId: String) {
        // Module Đồng bộ dữ liệu: listener theo user giúp cập nhật realtime cho events, vendors và notifications.
        eventListener = firestore.collection("users").document(userId).collection("events")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                val events = snapshot.documents
                    .mapNotNull { document ->
                        document.toEvent()?.let { event -> event to (document.getLong("updatedAt") ?: 0L) }
                    }
                    .sortedByDescending { it.second }
                    .map { it.first }
                delegate.replaceEvents(events)
            }

        vendorListener = firestore.collection("users").document(userId).collection("vendors")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                val vendors = snapshot.documents
                    .mapNotNull { document ->
                        document.toVendor()?.let { vendor -> vendor to (document.getLong("updatedAt") ?: 0L) }
                    }
                    .sortedByDescending { it.second }
                    .map { it.first }
                delegate.replaceVendors(vendors)
            }

        notificationListener = firestore.collection("users").document(userId).collection("notifications")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                val notifications = snapshot.documents
                    .mapNotNull { document ->
                        document.toNotification()?.let { notification ->
                            notification to (document.getLong("updatedAt") ?: 0L)
                        }
                    }
                    .sortedByDescending { it.second }
                    .map { it.first }
                delegate.replaceNotifications(notifications)
            }
    }

    private fun clearListeners() {
        eventListener?.remove()
        vendorListener?.remove()
        notificationListener?.remove()
        eventListener = null
        vendorListener = null
        notificationListener = null
    }

    private fun eventsCollection() = firestore.collection("users").document(currentUserId).collection("events")

    private fun vendorsCollection() = firestore.collection("users").document(currentUserId).collection("vendors")

    private fun notificationsCollection() = firestore.collection("users").document(currentUserId).collection("notifications")

    private fun invitationDispatchesCollection() = firestore.collection("users").document(currentUserId).collection("invitationDispatches")

    private fun feedbackDispatchesCollection() = firestore.collection("users").document(currentUserId).collection("feedbackDispatches")

    private fun persistEvent(eventId: String) {
        val event = delegate.eventById(eventId) ?: return
        launchFirestoreWrite("sync event changes") {
            eventsCollection().document(event.id).set(event.toMap()).await()
        }
    }

    private fun persistVendor(vendorId: String) {
        val vendor = delegate.vendorById(vendorId) ?: return
        launchFirestoreWrite("sync vendor changes") {
            vendorsCollection().document(vendor.id).set(vendor.toMap()).await()
        }
    }

    private fun persistNotification(notification: AppNotification) {
        scope.launch {
            runCatching {
                notificationsCollection().document(notification.id).set(notification.toMap()).await()
            }.onFailure { throwable ->
                Log.w(TAG, "Failed to persist notification ${notification.id}", throwable)
            }
        }
    }

    private fun createGuestResponseNotification(eventId: String, guestId: String, status: GuestStatus) {
        if (status !in listOf(GuestStatus.Accepted, GuestStatus.Denied)) return
        val event = delegate.eventById(eventId) ?: return
        val guest = event.guests.firstOrNull { it.id == guestId } ?: return
        val notification = AppNotification(
            id = "rsvp-${UUID.randomUUID()}",
            title = if (status == GuestStatus.Accepted) "Guest accepted" else "Guest declined",
            body = "${guest.name} ${if (status == GuestStatus.Accepted) "accepted" else "declined"} ${event.title}.",
            timeLabel = "Just now",
            read = false,
        )
        delegate.upsertNotification(notification)
        persistNotification(notification)
    }

    private fun persistInvitationDispatch(event: Event, guestIds: List<String>, channels: List<String>) {
        // API gọi ngoài: backend/functions đọc collection này để gửi Gmail/Zalo và cập nhật trạng thái giao gửi.
        val isReminder = channels.any { it.equals("reminder", ignoreCase = true) }
        launchFirestoreWrite(if (isReminder) "queue invitation reminder" else "queue invitation delivery") {
            invitationDispatchesCollection()
                .document(UUID.randomUUID().toString())
                .set(
                    mapOf(
                        "eventId" to event.id,
                        "eventTitle" to event.title,
                        "dateLabel" to event.dateLabel,
                        "timeLabel" to event.timeLabel,
                        "venueName" to (event.location?.name ?: ""),
                        "venueAddress" to (event.location?.address ?: ""),
                        "googleMapsUrl" to (event.location?.googleMapsUrl ?: ""),
                        "invitationMessage" to event.invitation.message,
                        "guestIds" to guestIds,
                        "channels" to channels,
                        "isReminder" to isReminder,
                        "timeRemainingLabel" to buildTimeRemainingLabel(event),
                        "senderEmail" to auth.currentUser?.email.orEmpty(),
                        "status" to "queued",
                        "createdAt" to System.currentTimeMillis(),
                    )
                )
                .await()
        }
    }

    private fun persistFeedbackDispatch(event: Event) {
        // API phản hồi: chỉ gửi khảo sát cho khách Accepted/FeedbackSent, bảo toàn nguyên tắc phản hồi ẩn danh.
        val acceptedGuests = event.guests.filter { it.status == GuestStatus.Accepted || it.status == GuestStatus.FeedbackSent }
        if (acceptedGuests.isEmpty()) return
        launchFirestoreWrite("queue feedback survey") {
            feedbackDispatchesCollection()
                .document(UUID.randomUUID().toString())
                .set(
                    mapOf(
                        "eventId" to event.id,
                        "eventTitle" to event.title,
                        "eventType" to event.type,
                        "dateLabel" to event.dateLabel,
                        "timeLabel" to event.timeLabel,
                        "venueName" to (event.location?.name ?: ""),
                        "venueAddress" to (event.location?.address ?: ""),
                        "googleMapsUrl" to (event.location?.googleMapsUrl ?: ""),
                        "guestIds" to acceptedGuests.map { it.id },
                        "status" to "queued",
                        "createdAt" to System.currentTimeMillis(),
                    )
                )
                .await()
        }
    }

    private fun launchFirestoreWrite(actionLabel: String, block: suspend () -> Unit) {
        scope.launch {
            runCatching { block() }
                .onFailure { throwable ->
                    Log.w(TAG, "Failed to $actionLabel", throwable)
                    delegate.upsertNotification(
                        AppNotification(
                            id = "sync-${UUID.randomUUID()}",
                            title = "Sync issue",
                            body = "Couldn't $actionLabel. We'll keep trying in the background.",
                            timeLabel = "Just now",
                            read = false,
                        )
                    )
                }
        }
    }
}

private fun Event.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "title" to title,
    "type" to type,
    "status" to status.label,
    "dateLabel" to dateLabel,
    "timeLabel" to timeLabel,
    "description" to description,
    "notes" to notes,
    "location" to location?.toMap(),
    "guests" to guests.map { it.toMap() },
    "vendors" to vendors,
    "schedule" to schedule.map { it.toMap() },
    "budgetItems" to budgetItems.map { it.toMap() },
    "budgetGoal" to budgetGoal,
    "feedbackMetrics" to feedbackMetrics.map { it.toMap() },
    "feedbackResponses" to feedbackResponses.map { it.toMap() },
    "invitation" to invitation.toMap(),
    "progress" to progress.toDouble(),
    "coverUri" to coverUri,
    "updatedAt" to System.currentTimeMillis(),
)

private fun Vendor.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "category" to category.label,
    "description" to description,
    "priceEstimate" to priceEstimate,
    "address" to address,
    "contact" to contact,
    "imageLabel" to imageLabel,
    "note" to note,
    "selected" to selected,
    "phone" to phone,
    "email" to email,
    "websiteUrl" to websiteUrl,
    "estimatedAmount" to estimatedAmount,
    "dueDate" to dueDate,
    "paymentStatus" to paymentStatus.label,
    "tagline" to tagline,
    "portfolioUri" to portfolioUri,
    "coordinatorNotes" to coordinatorNotes,
    "studioAddress" to studioAddress,
    "committedAmount" to committedAmount,
    "paidAmount" to paidAmount,
    "syncConfirmed" to syncConfirmed,
    "negotiationStatus" to negotiationStatus.label,
    "updatedAt" to System.currentTimeMillis(),
)

private fun AppNotification.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "title" to title,
    "body" to body,
    "timeLabel" to timeLabel,
    "read" to read,
    "updatedAt" to System.currentTimeMillis(),
)

private fun VenueLocation.toMap(): Map<String, Any?> = mapOf(
    "placeId" to placeId,
    "name" to name,
    "address" to address,
    "latitude" to latitude,
    "longitude" to longitude,
    "googleMapsUrl" to googleMapsUrl,
)

private fun Guest.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "email" to email,
    "phone" to phone,
    "zaloId" to zaloId,
    "status" to status.label,
    "inviteChannels" to inviteChannels,
    "category" to category,
)

private fun ScheduleItem.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "time" to time,
    "title" to title,
    "description" to description,
    "owner" to owner,
    "status" to status.label,
    "category" to category,
    "dueDate" to dueDate,
    "note" to note,
    "responsibleParty" to responsibleParty,
    "vendorId" to vendorId,
    "isCritical" to isCritical,
    "subtasks" to subtasks.map { mapOf("id" to it.id, "title" to it.title, "isCompleted" to it.isCompleted) },
)

private fun BudgetItem.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "title" to title,
    "category" to category,
    "amount" to amount,
    "date" to date,
    "status" to status.label,
    "note" to note,
)

private fun FeedbackMetric.toMap(): Map<String, Any?> = mapOf(
    "questionId" to questionId,
    "label" to label,
    "average" to average,
)

private fun AnonymousFeedbackResponse.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "submittedAtLabel" to submittedAtLabel,
    "overallAverage" to overallAverage,
    "answers" to answers.map { it.toMap() },
)

private fun Invitation.toMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "eventId" to eventId,
    "guestId" to guestId,
    "sentChannels" to sentChannels,
    "inviteImageLabel" to inviteImageLabel,
    "message" to message,
)

private fun com.google.firebase.firestore.DocumentSnapshot.toEvent(): Event? {
    val eventId = getString("id") ?: id
    return Event(
        id = eventId,
        title = getString("title").orEmpty(),
        type = getString("type").orEmpty(),
        status = eventStatusOf(getString("status")),
        dateLabel = getString("dateLabel").orEmpty(),
        timeLabel = getString("timeLabel").orEmpty(),
        description = getString("description").orEmpty(),
        notes = getString("notes").orEmpty(),
        location = (get("location") as? Map<*, *>)?.toVenueLocation(),
        guests = (get("guests") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toGuest() }.orEmpty(),
        vendors = (get("vendors") as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
        schedule = (get("schedule") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toScheduleItem() }.orEmpty(),
        budgetItems = (get("budgetItems") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toBudgetItem() }.orEmpty(),
        budgetGoal = getDouble("budgetGoal") ?: 0.0,
        feedbackMetrics = (get("feedbackMetrics") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toFeedbackMetric() }.orEmpty(),
        feedbackResponses = (get("feedbackResponses") as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toAnonymousFeedbackResponse() }.orEmpty(),
        invitation = (get("invitation") as? Map<*, *>)?.toInvitation(eventId)
            ?: Invitation(
                id = "invitation-$eventId",
                eventId = eventId,
                guestId = "",
                sentChannels = emptyList(),
                inviteImageLabel = "",
                message = "",
            ),
        progress = (getDouble("progress") ?: 0.0).toFloat(),
        coverUri = getString("coverUri"),
    )
}

private fun com.google.firebase.firestore.DocumentSnapshot.toVendor(): Vendor? {
    val vendorId = getString("id") ?: id
    return Vendor(
        id = vendorId,
        name = getString("name").orEmpty(),
        category = vendorCategoryOf(getString("category")),
        description = getString("description").orEmpty(),
        priceEstimate = getString("priceEstimate").orEmpty(),
        address = getString("address").orEmpty(),
        contact = getString("contact").orEmpty(),
        imageLabel = getString("imageLabel").orEmpty(),
        note = getString("note").orEmpty(),
        selected = getBoolean("selected") ?: false,
        phone = getString("phone").orEmpty(),
        email = getString("email").orEmpty(),
        websiteUrl = getString("websiteUrl").orEmpty(),
        estimatedAmount = getDouble("estimatedAmount") ?: 0.0,
        dueDate = getString("dueDate").orEmpty(),
        paymentStatus = vendorStatusOf(getString("paymentStatus")),
        tagline = getString("tagline").orEmpty(),
        portfolioUri = getString("portfolioUri").orEmpty(),
        coordinatorNotes = getString("coordinatorNotes").orEmpty(),
        studioAddress = getString("studioAddress").orEmpty(),
        committedAmount = getDouble("committedAmount") ?: 0.0,
        paidAmount = getDouble("paidAmount") ?: 0.0,
        syncConfirmed = getBoolean("syncConfirmed") ?: true,
        negotiationStatus = negotiationStatusOf(getString("negotiationStatus")),
    )
}

private fun com.google.firebase.firestore.DocumentSnapshot.toNotification(): AppNotification? = AppNotification(
    id = getString("id") ?: id,
    title = getString("title").orEmpty(),
    body = getString("body").orEmpty(),
    timeLabel = getString("timeLabel").orEmpty().ifBlank { "Vừa xong" },
    read = getBoolean("read") ?: false,
)

private fun Map<*, *>.toVenueLocation(): VenueLocation = VenueLocation(
    placeId = this["placeId"] as? String ?: UUID.randomUUID().toString(),
    name = this["name"] as? String ?: "",
    address = this["address"] as? String ?: "",
    latitude = (this["latitude"] as? Number)?.toDouble() ?: 0.0,
    longitude = (this["longitude"] as? Number)?.toDouble() ?: 0.0,
    googleMapsUrl = this["googleMapsUrl"] as? String ?: "",
)

private fun Map<*, *>.toGuest(): Guest = Guest(
    id = this["id"] as? String ?: UUID.randomUUID().toString(),
    name = this["name"] as? String ?: "",
    email = this["email"] as? String ?: "",
    phone = this["phone"] as? String ?: "",
    zaloId = this["zaloId"] as? String,
    status = guestStatusOf(this["status"] as? String),
    inviteChannels = (this["inviteChannels"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
    category = this["category"] as? String ?: "Guest",
)

private fun Map<*, *>.toScheduleItem(): ScheduleItem = ScheduleItem(
    id = this["id"] as? String ?: UUID.randomUUID().toString(),
    time = this["time"] as? String ?: "",
    title = this["title"] as? String ?: "",
    description = this["description"] as? String ?: "",
    owner = this["owner"] as? String ?: "",
    status = scheduleStatusOf(this["status"] as? String),
    category = this["category"] as? String ?: "Other",
    dueDate = this["dueDate"] as? String,
    note = this["note"] as? String ?: "",
    responsibleParty = this["responsibleParty"] as? String ?: "Internal Staff",
    vendorId = this["vendorId"] as? String,
    isCritical = this["isCritical"] as? Boolean ?: false,
    subtasks = (this["subtasks"] as? List<*>)?.mapNotNull { raw ->
        (raw as? Map<*, *>)?.let {
            SubTask(
                id = it["id"] as? String ?: UUID.randomUUID().toString(),
                title = it["title"] as? String ?: "",
                isCompleted = it["isCompleted"] as? Boolean ?: false,
            )
        }
    }.orEmpty(),
)

private fun Map<*, *>.toBudgetItem(): BudgetItem = BudgetItem(
    id = this["id"] as? String ?: UUID.randomUUID().toString(),
    title = this["title"] as? String ?: "",
    category = this["category"] as? String ?: "",
    amount = (this["amount"] as? Number)?.toDouble() ?: 0.0,
    date = this["date"] as? String ?: "",
    status = budgetStatusOf(this["status"] as? String),
    note = this["note"] as? String ?: "",
)

private fun Map<*, *>.toFeedbackMetric(): FeedbackMetric = FeedbackMetric(
    questionId = this["questionId"] as? String ?: UUID.randomUUID().toString(),
    label = this["label"] as? String ?: "",
    average = (this["average"] as? Number)?.toDouble() ?: 0.0,
)

private fun Map<*, *>.toAnonymousFeedbackResponse(): AnonymousFeedbackResponse = AnonymousFeedbackResponse(
    id = this["id"] as? String ?: UUID.randomUUID().toString(),
    submittedAtLabel = this["submittedAtLabel"] as? String ?: "",
    overallAverage = (this["overallAverage"] as? Number)?.toDouble() ?: 0.0,
    answers = (this["answers"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toFeedbackMetric() }.orEmpty(),
)

private fun Map<*, *>.toInvitation(eventId: String): Invitation = Invitation(
    id = this["id"] as? String ?: "invitation-$eventId",
    eventId = this["eventId"] as? String ?: eventId,
    guestId = this["guestId"] as? String ?: "",
    sentChannels = (this["sentChannels"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
    inviteImageLabel = this["inviteImageLabel"] as? String ?: "",
    message = this["message"] as? String ?: "",
)

private fun eventStatusOf(raw: String?): EventStatus =
    EventStatus.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: EventStatus.Completed

private fun guestStatusOf(raw: String?): GuestStatus =
    GuestStatus.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: GuestStatus.Pending

private fun vendorCategoryOf(raw: String?): VendorCategory =
    VendorCategory.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: VendorCategory.Other

private fun vendorStatusOf(raw: String?): VendorStatus =
    VendorStatus.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: VendorStatus.Pending

private fun negotiationStatusOf(raw: String?): NegotiationStatus =
    NegotiationStatus.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: NegotiationStatus.Negotiating

private fun scheduleStatusOf(raw: String?): ScheduleStatus =
    ScheduleStatus.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: ScheduleStatus.Pending

private fun budgetStatusOf(raw: String?): BudgetStatus =
    BudgetStatus.entries.firstOrNull { it.label.equals(raw, true) || it.name.equals(raw, true) } ?: BudgetStatus.Pending

private fun buildTimeRemainingLabel(event: Event): String {
    val targetDate = parseEventDateLabel(event.dateLabel) ?: return ""
    val targetDateTime = targetDate.atTime(23, 59)
    val now = LocalDateTime.now()
    if (!targetDateTime.isAfter(now)) return "Happening now"
    val duration = java.time.Duration.between(now, targetDateTime)
    val days = duration.toDays()
    val hours = duration.toHours() % 24
    return when {
        days > 0 -> "$days day(s) and $hours hour(s) remaining"
        hours > 0 -> "$hours hour(s) remaining"
        else -> "${duration.toMinutes().coerceAtLeast(1)} minute(s) remaining"
    }
}

private fun parseEventDateLabel(value: String): LocalDate? {
    val patterns = listOf("dd MMM yyyy", "dd/MM/yyyy", "M/d/yyyy", "yyyy-MM-dd")
    return patterns.firstNotNullOfOrNull { pattern ->
        runCatching {
            LocalDate.parse(value.trim(), DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
        }.getOrNull()
    }
}
