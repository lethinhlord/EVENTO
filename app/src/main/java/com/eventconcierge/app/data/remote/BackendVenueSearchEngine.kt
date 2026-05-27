package com.eventconcierge.app.data.remote

import com.eventconcierge.app.data.VenueLocation

// Module Địa điểm/Bản đồ: adapter gọi API NestJS `/venues/search` trước khi dùng fallback local.
class BackendVenueSearchEngine(
    private val api: EventConciergeApi = ApiClientFactory.api,
) {
    // Tìm địa điểm qua backend và map DTO trả về sang model VenueLocation dùng trong UI.
    suspend fun search(query: String): Result<List<VenueLocation>> = runCatching {
        if (query.isBlank()) return@runCatching emptyList()
        api.searchVenues(query).map { dto ->
            VenueLocation(
                placeId = dto.placeId,
                name = dto.name,
                address = dto.formattedAddress,
                latitude = dto.latitude,
                longitude = dto.longitude,
                googleMapsUrl = dto.googleMapsUrl,
            )
        }
    }
}
