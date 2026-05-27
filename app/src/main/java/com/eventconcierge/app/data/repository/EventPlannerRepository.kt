package com.eventconcierge.app.data.repository

import com.eventconcierge.app.data.AppState
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventDraft
import com.eventconcierge.app.data.BudgetItem
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.ScheduleItem
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.VenueLocation
import kotlinx.coroutines.flow.StateFlow

interface EventPlannerRepository {
    val state: StateFlow<AppState>

    fun setUserId(userId: String)

    fun createEvent(userId: String, draft: EventDraft): String

    fun updateEvent(userId: String, eventId: String, draft: EventDraft)

    fun deleteEvent(userId: String, eventId: String)

    fun createGuest(userId: String, eventId: String, guest: Guest): String

    fun updateGuest(userId: String, eventId: String, guest: Guest)

    fun deleteGuest(userId: String, eventId: String, guestId: String)

    fun updateGuestStatus(userId: String, eventId: String, guestId: String, status: GuestStatus)

    fun sendInvites(
        userId: String,
        eventId: String,
        guestIds: Set<String> = emptySet(),
        channels: List<String> = emptyList(),
    )

    fun updateInvitationMessage(userId: String, eventId: String, message: String)

    fun completeEvent(userId: String, eventId: String)

    fun attachVenue(userId: String, eventId: String, venue: VenueLocation)

    fun addBudgetItem(userId: String, eventId: String, item: BudgetItem)

    fun updateBudgetItem(userId: String, eventId: String, item: BudgetItem)

    fun deleteBudgetItem(userId: String, eventId: String, itemId: String)

    fun addScheduleItem(userId: String, eventId: String, item: ScheduleItem)

    fun updateScheduleItem(userId: String, eventId: String, item: ScheduleItem)

    fun deleteScheduleItem(userId: String, eventId: String, itemId: String)

    fun createVendor(userId: String, vendor: Vendor): String

    fun updateVendor(userId: String, vendor: Vendor)

    fun deleteVendor(userId: String, vendorId: String)

    fun toggleVendor(userId: String, eventId: String, vendorId: String)

    fun saveVendorDraft(userId: String, vendor: Vendor)

    fun commitVendorChanges(userId: String, vendor: Vendor)

    fun discardVendorDraft(userId: String, vendorId: String)

    fun markNotificationRead(userId: String, notificationId: String)

    fun runSync()

    fun clearUserData(userId: String)

    fun eventById(eventId: String?): Event? = state.value.events.firstOrNull { it.id == eventId }

    fun vendorById(vendorId: String?): Vendor? = state.value.vendors.firstOrNull { it.id == vendorId }
}
