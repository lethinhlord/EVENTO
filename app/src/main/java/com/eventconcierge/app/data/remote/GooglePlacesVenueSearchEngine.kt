package com.eventconcierge.app.data.remote

import android.content.Context
import com.eventconcierge.app.BuildConfig
import com.eventconcierge.app.data.VenueLocation
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

// Module Địa điểm/Bản đồ: gọi Google Places SDK trực tiếp trên Android khi MAPS_API_KEY được cấu hình.
class GooglePlacesVenueSearchEngine(
    context: Context,
) {
    // API key lấy từ BuildConfig, được nạp từ local.properties/app-secrets.properties để tránh lộ khóa trên Git.
    private val apiKey: String = BuildConfig.MAPS_API_KEY
    private val placesClient: PlacesClient? =
        if (apiKey.isBlank()) {
            null
        } else {
            if (!Places.isInitialized()) {
                Places.initialize(context.applicationContext, apiKey)
            }
            Places.createClient(context.applicationContext)
        }

    val isConfigured: Boolean
        get() = placesClient != null

    // Tìm gợi ý địa điểm ở Việt Nam, sau đó fetch chi tiết để có lat/lng và Google Maps URL.
    suspend fun search(query: String): Result<List<VenueLocation>> {
        val client = placesClient
            ?: return Result.failure(IllegalStateException("Missing MAPS_API_KEY in local.properties"))

        if (query.isBlank()) {
            return Result.success(emptyList())
        }

        val sessionToken = AutocompleteSessionToken.newInstance()
        val predictionsRequest = FindAutocompletePredictionsRequest.builder()
            .setSessionToken(sessionToken)
            .setQuery(query)
            .setCountries(listOf("VN"))
            .build()

        val predictions = awaitPredictions(client, predictionsRequest)
        val topPredictions = predictions.take(8)
        val venues = coroutineScope {
            topPredictions
                .map { prediction ->
                    async {
                        fetchVenueById(client, prediction.placeId, sessionToken)
                    }
                }
                .awaitAll()
                .filterNotNull()
        }

        return Result.success(venues)
    }

    // Bọc callback FindAutocompletePredictionsRequest thành coroutine để ViewModel gọi tuần tự được.
    private suspend fun awaitPredictions(
        client: PlacesClient,
        request: FindAutocompletePredictionsRequest,
    ): List<com.google.android.libraries.places.api.model.AutocompletePrediction> =
        suspendCancellableCoroutine { continuation ->
        client.findAutocompletePredictions(request)
            .addOnSuccessListener { response ->
                continuation.resume(response.autocompletePredictions)
            }
            .addOnFailureListener {
                continuation.resume(emptyList())
            }
    }

    // Lấy chi tiết từng placeId để lưu chính xác ID, tên, địa chỉ, tọa độ vào EventVenue.
    private suspend fun fetchVenueById(
        client: PlacesClient,
        placeId: String,
        sessionToken: AutocompleteSessionToken,
    ): VenueLocation? = suspendCancellableCoroutine { continuation ->
        val request = FetchPlaceRequest.builder(
            placeId,
            listOf(
                Place.Field.ID,
                Place.Field.NAME,
                Place.Field.ADDRESS,
                Place.Field.LAT_LNG,
            ),
        )
            .setSessionToken(sessionToken)
            .build()

        client.fetchPlace(request)
            .addOnSuccessListener { response ->
                val place = response.place
                val latLng = place.latLng
                if (latLng == null) {
                    continuation.resume(null)
                } else {
                    continuation.resume(
                        VenueLocation(
                            placeId = place.id ?: placeId,
                            name = place.name ?: "Unnamed venue",
                            address = place.address ?: "Unknown address",
                            latitude = latLng.latitude,
                            longitude = latLng.longitude,
                            googleMapsUrl = "https://www.google.com/maps/search/?api=1&query=${latLng.latitude},${latLng.longitude}",
                        )
                    )
                }
            }
            .addOnFailureListener {
                continuation.resume(null)
            }
    }
}
