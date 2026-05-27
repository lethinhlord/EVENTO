package com.eventconcierge.app.data

import com.eventconcierge.app.data.repository.EventPlannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class MockEventPlannerRepository : EventPlannerRepository {
    private val _state = MutableStateFlow(initialState())
    override val state: StateFlow<AppState> = _state.asStateFlow()

    fun currentState(): AppState = _state.value

    fun replaceEvents(events: List<Event>) {
        _state.update { current -> current.copy(events = events) }
    }

    fun replaceVendors(vendors: List<Vendor>) {
        _state.update { current -> current.copy(vendors = vendors) }
    }

    fun replaceNotifications(notifications: List<AppNotification>) {
        _state.update { current -> current.copy(notifications = notifications) }
    }

    fun replaceVenueSuggestions(suggestions: List<VenueLocation>) {
        _state.update { current -> current.copy(venueSuggestions = suggestions) }
    }

    fun upsertNotification(notification: AppNotification) {
        _state.update { current ->
            val others = current.notifications.filterNot { it.id == notification.id }
            current.copy(notifications = listOf(notification) + others)
        }
    }

    override fun setUserId(userId: String) = Unit

    override fun createEvent(userId: String, draft: EventDraft): String {
        val eventId = UUID.randomUUID().toString()
        val event = Event(
            id = eventId,
            title = draft.title.ifBlank { "New Event" },
            type = draft.type,
            status = EventStatus.Draft,
            dateLabel = draft.dateLabel,
            timeLabel = draft.timeLabel,
            description = draft.description,
            notes = draft.notes,
            location = draft.location,
            guests = emptyList(),
            vendors = emptyList(),
            schedule = emptyList(),
            budgetItems = emptyList(),
            budgetGoal = draft.budgetGoal,
            feedbackMetrics = emptyList(),
            invitation = Invitation(
                id = "invitation-$eventId",
                eventId = eventId,
                guestId = "",
                sentChannels = emptyList(),
                inviteImageLabel = "",
                message = "",
            ),
            progress = 0.1f,
            coverUri = draft.coverUri,
        )
        _state.update { current -> current.copy(events = listOf(event) + current.events) }
        return eventId
    }

    override fun updateEvent(userId: String, eventId: String, draft: EventDraft) {
        mutateEvent(eventId) { event ->
            event.copy(
                title = draft.title.ifBlank { event.title },
                type = draft.type,
                dateLabel = draft.dateLabel,
                timeLabel = draft.timeLabel,
                description = draft.description,
                notes = draft.notes,
                budgetGoal = draft.budgetGoal,
                location = draft.location ?: event.location,
                coverUri = draft.coverUri ?: event.coverUri,
            )
        }
    }

    override fun deleteEvent(userId: String, eventId: String) {
        _state.update { current -> current.copy(events = current.events.filterNot { it.id == eventId }) }
    }

    override fun createGuest(userId: String, eventId: String, guest: Guest): String {
        if (isEventLocked(eventId)) return guest.id.ifBlank { UUID.randomUUID().toString() }
        val guestId = guest.id.ifBlank { UUID.randomUUID().toString() }
        mutateEvent(eventId) { event -> event.copy(guests = event.guests + guest.copy(id = guestId)) }
        return guestId
    }

    override fun updateGuest(userId: String, eventId: String, guest: Guest) {
        mutateEvent(eventId) { event ->
            event.copy(guests = event.guests.map { if (it.id == guest.id) guest else it })
        }
    }

    override fun deleteGuest(userId: String, eventId: String, guestId: String) {
        mutateEvent(eventId) { event -> event.copy(guests = event.guests.filterNot { it.id == guestId }) }
    }

    override fun updateGuestStatus(userId: String, eventId: String, guestId: String, status: GuestStatus) {
        mutateEvent(eventId) { event ->
            event.copy(guests = event.guests.map { if (it.id == guestId) it.copy(status = status) else it })
        }
    }

    override fun sendInvites(userId: String, eventId: String, guestIds: Set<String>, channels: List<String>) {
        val isReminder = channels.any { it.equals("reminder", ignoreCase = true) }
        mutateEvent(eventId) { event ->
            event.copy(
                invitation = event.invitation.copy(
                    sentChannels = (event.invitation.sentChannels + channels.filterNot { it.equals("reminder", ignoreCase = true) }).distinct(),
                ),
                guests = event.guests.map { guest ->
                    if ((guestIds.isEmpty() || guest.id in guestIds) && guest.status == GuestStatus.Pending) {
                        if (isReminder) {
                            guest.copy(status = GuestStatus.ReminderSent)
                        } else {
                            guest.copy(
                                inviteChannels = (guest.inviteChannels + channels.filterNot { it.equals("reminder", ignoreCase = true) }).distinct()
                            )
                        }
                    } else if ((guestIds.isEmpty() || guest.id in guestIds) && guest.status == GuestStatus.ReminderSent && isReminder) {
                        guest.copy(status = GuestStatus.ReminderSent)
                    } else if ((guestIds.isEmpty() || guest.id in guestIds) && !isReminder) {
                        guest.copy(
                            inviteChannels = (guest.inviteChannels + channels.filterNot { it.equals("reminder", ignoreCase = true) }).distinct()
                        )
                    } else {
                        guest
                    }
                },
            )
        }
    }

    override fun updateInvitationMessage(userId: String, eventId: String, message: String) {
        mutateEvent(eventId) { event ->
            event.copy(
                invitation = event.invitation.copy(message = message),
            )
        }
    }

    override fun completeEvent(userId: String, eventId: String) {
        mutateEvent(eventId, allowLocked = true) { event ->
            event.copy(
                status = EventStatus.Completed,
                progress = 1f,
                guests = event.guests.map { guest ->
                    if (guest.status == GuestStatus.Accepted) guest.copy(status = GuestStatus.FeedbackSent) else guest
                },
            )
        }
    }

    override fun attachVenue(userId: String, eventId: String, venue: VenueLocation) {
        mutateEvent(eventId) { event -> event.copy(location = venue) }
    }

    override fun addBudgetItem(userId: String, eventId: String, item: BudgetItem) {
        mutateEvent(eventId) { event -> event.copy(budgetItems = event.budgetItems + item) }
    }

    override fun updateBudgetItem(userId: String, eventId: String, item: BudgetItem) {
        mutateEvent(eventId) { event ->
            event.copy(budgetItems = event.budgetItems.map { if (it.id == item.id) item else it })
        }
    }

    override fun deleteBudgetItem(userId: String, eventId: String, itemId: String) {
        mutateEvent(eventId) { event -> event.copy(budgetItems = event.budgetItems.filterNot { it.id == itemId }) }
    }

    override fun addScheduleItem(userId: String, eventId: String, item: ScheduleItem) {
        mutateEvent(eventId) { event -> event.copy(schedule = event.schedule + item) }
    }

    override fun updateScheduleItem(userId: String, eventId: String, item: ScheduleItem) {
        mutateEvent(eventId) { event ->
            event.copy(schedule = event.schedule.map { if (it.id == item.id) item else it })
        }
    }

    override fun deleteScheduleItem(userId: String, eventId: String, itemId: String) {
        mutateEvent(eventId) { event -> event.copy(schedule = event.schedule.filterNot { it.id == itemId }) }
    }

    override fun createVendor(userId: String, vendor: Vendor): String {
        val vendorId = vendor.id.ifBlank { UUID.randomUUID().toString() }
        _state.update { current -> current.copy(vendors = current.vendors + vendor.copy(id = vendorId)) }
        return vendorId
    }

    override fun updateVendor(userId: String, vendor: Vendor) {
        _state.update { current -> current.copy(vendors = current.vendors.map { if (it.id == vendor.id) vendor else it }) }
    }

    override fun deleteVendor(userId: String, vendorId: String) {
        _state.update { current -> current.copy(vendors = current.vendors.filterNot { it.id == vendorId }) }
    }

    override fun toggleVendor(userId: String, eventId: String, vendorId: String) {
        mutateEvent(eventId) { event ->
            val nextVendors = if (vendorId in event.vendors) event.vendors - vendorId else event.vendors + vendorId
            event.copy(vendors = nextVendors)
        }
    }

    override fun saveVendorDraft(userId: String, vendor: Vendor) = Unit

    override fun commitVendorChanges(userId: String, vendor: Vendor) {
        updateVendor(userId, vendor)
    }

    override fun discardVendorDraft(userId: String, vendorId: String) = Unit

    override fun markNotificationRead(userId: String, notificationId: String) {
        _state.update { current ->
            current.copy(notifications = current.notifications.map { if (it.id == notificationId) it.copy(read = true) else it })
        }
    }

    override fun runSync() {
        _state.update { current ->
            current.copy(
                syncOverview = current.syncOverview.copy(
                    lastSyncAt = "Just now",
                    pendingActions = emptyList(),
                    conflicts = current.syncOverview.conflicts.map { it.copy(resolved = true) },
                ),
            )
        }
    }

    override fun clearUserData(userId: String) {
        _state.value = initialState()
    }

    private fun isEventLocked(eventId: String): Boolean =
        _state.value.events.firstOrNull { it.id == eventId }?.status in setOf(
            EventStatus.Completed,
            EventStatus.Cancelled,
        )

    private fun mutateEvent(
        eventId: String,
        allowLocked: Boolean = false,
        transform: (Event) -> Event,
    ) {
        _state.update { current ->
            current.copy(
                events = current.events.map { event ->
                    if (event.id != eventId) {
                        event
                    } else if (!allowLocked && event.status in setOf(EventStatus.Completed, EventStatus.Cancelled)) {
                        event
                    } else {
                        transform(event)
                    }
                }
            )
        }
    }

    private fun initialState(): AppState {
        return AppState(
            currentUser = User.GUEST,
            events = emptyList(),
            vendors = emptyList(),
            venueSuggestions = emptyList(),
            notifications = emptyList(),
            syncOverview = SyncOverview(
                deviceId = "device-local",
                lastSyncAt = "Never",
                pendingActions = emptyList(),
                conflicts = emptyList(),
            ),
        )
    }
}
