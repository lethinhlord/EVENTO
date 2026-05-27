package com.eventconcierge.app.data.local

import com.eventconcierge.app.data.BudgetItem
import com.eventconcierge.app.data.Event
import com.eventconcierge.app.data.EventStatus
import com.eventconcierge.app.data.FeedbackMetric
import com.eventconcierge.app.data.Invitation
import com.eventconcierge.app.data.ScheduleItem
import com.eventconcierge.app.data.ScheduleStatus
import com.eventconcierge.app.data.SubTask
import com.eventconcierge.app.data.VenueLocation
import com.eventconcierge.app.data.BudgetStatus
import com.eventconcierge.app.data.local.entity.EventEntity
import com.eventconcierge.app.data.remote.BudgetItemDto
import com.eventconcierge.app.data.remote.EventResponseDto
import com.eventconcierge.app.data.remote.FeedbackMetricDto
import com.eventconcierge.app.data.remote.ScheduleItemDto
import org.json.JSONArray
import org.json.JSONObject

fun Event.toEntity(
    userId: String,
    updatedAtEpochMillis: Long = System.currentTimeMillis(),
    version: Int = 1,
    deleted: Boolean = false,
): EventEntity = EventEntity(
    id = id,
    userId = userId,
    title = title,
    type = type,
    status = status.label,
    dateLabel = dateLabel,
    timeLabel = timeLabel,
    description = description,
    notes = notes,
    venuePlaceId = location?.placeId,
    venueName = location?.name,
    venueAddress = location?.address,
    venueLatitude = location?.latitude,
    venueLongitude = location?.longitude,
    venueMapsUrl = location?.googleMapsUrl,
    vendorIdsCsv = vendors.joinToString(","),
    scheduleItemsJson = schedule.toScheduleItemsJson(),
    budgetItemsJson = budgetItems.toBudgetItemsJson(),
    feedbackMetricsJson = feedbackMetrics.toFeedbackMetricsJson(),
    budgetGoal = budgetGoal,
    progress = progress,
    coverUri = coverUri,
    updatedAt = updatedAtEpochMillis,
    version = version,
    deleted = deleted,
)

fun Event.applyPersistedEntity(entity: EventEntity): Event = copy(
    title = entity.title,
    type = entity.type,
    status = entity.status.toEventStatus(),
    dateLabel = entity.dateLabel,
    timeLabel = entity.timeLabel,
    description = entity.description,
    notes = entity.notes,
    location = entity.toVenueLocation() ?: location,
    vendors = entity.vendorIdsCsv.toVendorIds(),
    schedule = entity.scheduleItemsJson.toScheduleItems().ifEmpty { schedule },
    budgetItems = entity.budgetItemsJson.toBudgetItems().ifEmpty { budgetItems },
    feedbackMetrics = entity.feedbackMetricsJson.toFeedbackMetrics().ifEmpty { feedbackMetrics },
    budgetGoal = entity.budgetGoal,
    progress = entity.progress,
    coverUri = entity.coverUri,
)

fun EventEntity.toEvent(fallbackEvent: Event? = null): Event {
    val baseEvent = fallbackEvent ?: Event(
        id = id,
        title = title,
        type = type,
        status = status.toEventStatus(),
        dateLabel = dateLabel,
        timeLabel = timeLabel,
        description = description,
        notes = notes,
        location = toVenueLocation(),
        guests = emptyList(),
        vendors = vendorIdsCsv.toVendorIds(),
        schedule = scheduleItemsJson.toScheduleItems(),
        budgetItems = budgetItemsJson.toBudgetItems(),
        feedbackMetrics = feedbackMetricsJson.toFeedbackMetrics(),
        invitation = Invitation(
            id = "invitation-$id",
            eventId = id,
            guestId = "",
            sentChannels = emptyList(),
            inviteImageLabel = "",
            message = "",
        ),
        progress = progress,
        budgetGoal = budgetGoal,
    )

    return baseEvent.applyPersistedEntity(this)
}

fun EventEntity.toVenueLocation(): VenueLocation? {
    val name = venueName ?: return null
    val address = venueAddress ?: return null
    val latitude = venueLatitude ?: return null
    val longitude = venueLongitude ?: return null

    return VenueLocation(
        placeId = venuePlaceId ?: id,
        name = name,
        address = address,
        latitude = latitude,
        longitude = longitude,
        googleMapsUrl = venueMapsUrl ?: "https://maps.google.com/?q=$latitude,$longitude",
    )
}

private fun String.toEventStatus(): EventStatus =
    EventStatus.entries.firstOrNull { it.label == this } ?: EventStatus.Draft

fun EventResponseDto.toEntity(version: Int = 1): EventEntity = EventEntity(
    id = id,
    userId = "system",
    title = title,
    type = type,
    status = status,
    dateLabel = dateLabel,
    timeLabel = timeLabel,
    description = description,
    notes = notes,
    venuePlaceId = location?.placeId,
    venueName = location?.name,
    venueAddress = location?.address,
    venueLatitude = location?.latitude,
    venueLongitude = location?.longitude,
    venueMapsUrl = location?.googleMapsUrl,
    vendorIdsCsv = vendorIds.joinToString(","),
    scheduleItemsJson = scheduleItems.toScheduleItemsDtoJson(),
    budgetItemsJson = budgetItems.toBudgetItemsDtoJson(),
    feedbackMetricsJson = feedbackMetrics.toFeedbackMetricsDtoJson(),
    progress = progress,
    coverUri = null,
    budgetGoal = budgetGoal,
    updatedAt = updatedAt,
    version = version,
    deleted = false,
)

private fun String.toVendorIds(): List<String> =
    split(",").map { it.trim() }.filter { it.isNotEmpty() }

private fun List<ScheduleItem>.toScheduleItemsJson(): String = JSONArray(
    map { item ->
        JSONObject()
            .put("id", item.id)
            .put("time", item.time)
            .put("title", item.title)
            .put("description", item.description)
            .put("owner", item.owner)
            .put("status", item.status.label)
            .put("category", item.category)
            .put("dueDate", item.dueDate)
            .put("note", item.note)
            .put("responsibleParty", item.responsibleParty)
            .put("vendorId", item.vendorId)
            .put("isCritical", item.isCritical)
            .put("subtasks", JSONArray(item.subtasks.map { sub ->
                JSONObject()
                    .put("id", sub.id)
                    .put("title", sub.title)
                    .put("isCompleted", sub.isCompleted)
            }))
    }
).toString()

private fun List<BudgetItem>.toBudgetItemsJson(): String = JSONArray(
    map { item ->
        JSONObject()
            .put("id", item.id)
            .put("title", item.title)
            .put("category", item.category)
            .put("amount", item.amount)
            .put("date", item.date)
            .put("status", item.status.name)
            .put("note", item.note)
    }
).toString()

private fun List<FeedbackMetric>.toFeedbackMetricsJson(): String = JSONArray(
    map { item ->
        JSONObject()
            .put("questionId", item.questionId)
            .put("label", item.label)
            .put("average", item.average)
    }
).toString()

private fun List<ScheduleItemDto>.toScheduleItemsDtoJson(): String = map {
    ScheduleItem(
        id = it.id,
        time = it.time,
        title = it.title,
        description = it.description,
        owner = it.owner,
        status = it.status.toScheduleStatus(),
        category = it.category,
        dueDate = it.dueDate,
        note = it.note,
        responsibleParty = it.responsibleParty,
        vendorId = it.vendorId,
        isCritical = it.isCritical,
        subtasks = it.subtasks.map { sub ->
            SubTask(
                id = sub.id,
                title = sub.title,
                isCompleted = sub.isCompleted
            )
        }
    )
}.toScheduleItemsJson()

private fun List<BudgetItemDto>.toBudgetItemsDtoJson(): String = map {
    BudgetItem(
        id = it.id,
        title = it.title,
        category = it.category,
        amount = it.amount,
        date = it.date,
        status = runCatching { BudgetStatus.valueOf(it.status) }.getOrDefault(BudgetStatus.Pending),
        note = it.note,
    )
}.toBudgetItemsJson()

private fun List<FeedbackMetricDto>.toFeedbackMetricsDtoJson(): String = map {
    FeedbackMetric(
        questionId = it.questionId,
        label = it.label,
        average = it.average,
    )
}.toFeedbackMetricsJson()

private fun String.toScheduleItems(): List<ScheduleItem> =
    runCatching {
        if (isBlank()) return emptyList()
        val array = JSONArray(this)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    ScheduleItem(
                        id = item.optString("id"),
                        time = item.optString("time"),
                        title = item.optString("title"),
                        description = item.optString("description"),
                        owner = item.optString("owner"),
                        status = item.optString("status").toScheduleStatus(),
                        category = item.optString("category", "Other"),
                        dueDate = item.optString("dueDate").takeIf { it.isNotBlank() },
                        note = item.optString("note", ""),
                        responsibleParty = item.optString("responsibleParty", "Internal Staff"),
                        vendorId = item.optString("vendorId").takeIf { it.isNotBlank() },
                        isCritical = item.optBoolean("isCritical", false),
                        subtasks = item.optJSONArray("subtasks")?.let { subArray ->
                            buildList {
                                for (i in 0 until subArray.length()) {
                                    val sub = subArray.getJSONObject(i)
                                    add(
                                        SubTask(
                                            id = sub.optString("id"),
                                            title = sub.optString("title"),
                                            isCompleted = sub.optBoolean("isCompleted")
                                        )
                                    )
                                }
                            }
                        } ?: emptyList()
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

private fun String.toBudgetItems(): List<BudgetItem> =
    runCatching {
        if (isBlank()) return emptyList()
        val array = JSONArray(this)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    BudgetItem(
                        id = item.optString("id"),
                        title = item.optString("title"),
                        category = item.optString("category"),
                        amount = item.optDouble("amount", 0.0),
                        date = item.optString("date"),
                        status = runCatching { BudgetStatus.valueOf(item.optString("status")) }.getOrDefault(BudgetStatus.Pending),
                        note = item.optString("note", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

private fun String.toFeedbackMetrics(): List<FeedbackMetric> =
    runCatching {
        if (isBlank()) return emptyList()
        val array = JSONArray(this)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                add(
                    FeedbackMetric(
                        questionId = item.optString("questionId"),
                        label = item.optString("label"),
                        average = item.optDouble("average", 0.0),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

private fun String.toScheduleStatus(): ScheduleStatus =
    ScheduleStatus.entries.firstOrNull { it.label == this } ?: ScheduleStatus.Pending
