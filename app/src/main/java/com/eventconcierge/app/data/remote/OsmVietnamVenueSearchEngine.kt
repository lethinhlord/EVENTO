package com.eventconcierge.app.data.remote

import com.eventconcierge.app.data.VenueLocation
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

// Module Địa điểm/Bản đồ: fallback gọi OpenStreetMap Nominatim cho địa điểm tại Việt Nam.
class OsmVietnamVenueSearchEngine(
    private val client: OkHttpClient = OkHttpClient(),
) {
    // Tìm địa điểm qua Nominatim; kết quả trả về cùng model VenueLocation để ViewModel merge được với Google/Mapbox/local.
    suspend fun search(query: String): Result<List<VenueLocation>> = runCatching {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank()) return@runCatching emptyList()

        val encodedQuery = URLEncoder.encode(trimmedQuery, StandardCharsets.UTF_8.toString())
        val request = Request.Builder()
            .url(
                "https://nominatim.openstreetmap.org/search" +
                    "?format=jsonv2" +
                    "&addressdetails=1" +
                    "&countrycodes=vn" +
                    "&limit=12" +
                    "&q=$encodedQuery"
            )
            .header("User-Agent", "EventoVenueSearch/1.0")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use emptyList()
            parseResults(JSONArray(response.body?.string().orEmpty()))
        }
    }

    // Parse JSON Nominatim, ưu tiên tên POI/đường và dựng lại Google Maps URL từ lat/lng.
    private fun parseResults(results: JSONArray): List<VenueLocation> =
        buildList {
            for (index in 0 until results.length()) {
                val item = results.optJSONObject(index) ?: continue
                val lat = item.optString("lat").toDoubleOrNull() ?: continue
                val lng = item.optString("lon").toDoubleOrNull() ?: continue
                val address = item.optJSONObject("address")
                val primaryName = listOf(
                    address?.optString("amenity").orEmpty(),
                    address?.optString("building").orEmpty(),
                    address?.optString("office").orEmpty(),
                    address?.optString("tourism").orEmpty(),
                    address?.optString("shop").orEmpty(),
                    address?.optString("road").orEmpty(),
                    item.optString("name"),
                    item.optString("display_name").substringBefore(',').trim(),
                ).firstOrNull { it.isNotBlank() }.orEmpty()

                val streetLine = buildString {
                    val houseNumber = address?.optString("house_number").orEmpty()
                    val road = address?.optString("road").orEmpty()
                    if (houseNumber.isNotBlank()) append(houseNumber)
                    if (houseNumber.isNotBlank() && road.isNotBlank()) append(' ')
                    if (road.isNotBlank()) append(road)
                }

                val fullAddress = listOf(
                    streetLine,
                    address?.optString("suburb").orEmpty(),
                    address?.optString("city_district").orEmpty(),
                    address?.optString("city").orEmpty(),
                    address?.optString("state").orEmpty(),
                ).filter { it.isNotBlank() }.distinct().joinToString(", ")
                    .ifBlank { item.optString("display_name") }

                add(
                    VenueLocation(
                        placeId = item.optString("place_id"),
                        name = primaryName.ifBlank { fullAddress.substringBefore(',').trim() },
                        address = fullAddress,
                        latitude = lat,
                        longitude = lng,
                        googleMapsUrl = "https://www.google.com/maps?q=$lat,$lng",
                    )
                )
            }
        }
}
