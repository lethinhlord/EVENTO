package com.eventconcierge.app.data.remote

import com.eventconcierge.app.BuildConfig
import com.eventconcierge.app.data.VenueLocation
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.Normalizer

// Module Địa điểm/Bản đồ: fallback tìm địa điểm bằng Mapbox Geocoding và seed địa điểm Việt Nam.
// Nếu thiếu MAPBOX_ACCESS_TOKEN, engine vẫn trả dữ liệu seed/offline để màn hình chọn địa điểm không bị rỗng.
class MapboxVenueSearchEngine(
    private val client: OkHttpClient = OkHttpClient(),
) {
    private val accessToken: String = BuildConfig.MAPBOX_ACCESS_TOKEN
    private val localFallbackVenues = listOf(
        LocalVenueSeed(
            aliases = listOf("ptit", "ptit ha noi", "ptit hanoi", "posts and telecommunications institute of technology", "hoc vien cong nghe buu chinh vien thong"),
            venue = VenueLocation(
                placeId = "local_ptit_hn",
                name = "PTIT Hanoi",
                address = "Km10 Nguyen Trai, Ha Dong, Hanoi",
                latitude = 20.98162,
                longitude = 105.78790,
                googleMapsUrl = "https://www.google.com/maps?q=20.98162,105.78790",
            ),
        ),
        LocalVenueSeed(
            aliases = listOf("ptit saigon", "ptit hcm", "ptit ho chi minh city"),
            venue = VenueLocation(
                placeId = "local_ptit_hcm",
                name = "PTIT Ho Chi Minh City",
                address = "11 Nguyen Dinh Chieu, District 1, Ho Chi Minh City",
                latitude = 10.79227,
                longitude = 106.69053,
                googleMapsUrl = "https://www.google.com/maps?q=10.79227,106.69053",
            ),
        ),
        LocalVenueSeed(
            aliases = listOf("hcmut", "bach khoa", "ho chi minh city university of technology"),
            venue = VenueLocation(
                placeId = "local_hcmut",
                name = "Ho Chi Minh City University of Technology",
                address = "268 Ly Thuong Kiet, District 10, Ho Chi Minh City",
                latitude = 10.77335,
                longitude = 106.66081,
                googleMapsUrl = "https://www.google.com/maps?q=10.77335,106.66081",
            ),
        ),
        LocalVenueSeed(
            aliases = listOf("ussh", "social sciences and humanities", "khoa hoc xa hoi va nhan van"),
            venue = VenueLocation(
                placeId = "local_ussh",
                name = "University of Social Sciences and Humanities",
                address = "10-12 Dinh Tien Hoang, District 1, Ho Chi Minh City",
                latitude = 10.78756,
                longitude = 106.70241,
                googleMapsUrl = "https://www.google.com/maps?q=10.78756,106.70241",
            ),
        ),
        LocalVenueSeed(
            aliases = listOf("ueh", "university of economics ho chi minh city"),
            venue = VenueLocation(
                placeId = "local_ueh",
                name = "UEH Nguyen Van Linh Campus",
                address = "279 Nguyen Tri Phuong, District 10, Ho Chi Minh City",
                latitude = 10.76217,
                longitude = 106.66789,
                googleMapsUrl = "https://www.google.com/maps?q=10.76217,106.66789",
            ),
        ),
        LocalVenueSeed(
            aliases = listOf("phenikaa", "phenikaa university"),
            venue = VenueLocation(
                placeId = "local_phenikaa",
                name = "Phenikaa University",
                address = "Yen Nghia, Ha Dong, Hanoi",
                latitude = 20.96388,
                longitude = 105.74618,
                googleMapsUrl = "https://www.google.com/maps?q=20.96388,105.74618",
            ),
        ),
        LocalVenueSeed(
            aliases = listOf("fpt", "fpt university", "fpt hoa lac"),
            venue = VenueLocation(
                placeId = "local_fpt_hl",
                name = "FPT University Hoa Lac",
                address = "Hoa Lac Hi-Tech Park, Thach That, Hanoi",
                latitude = 21.01243,
                longitude = 105.52592,
                googleMapsUrl = "https://www.google.com/maps?q=21.01243,105.52592",
            ),
        ),
    )

    val isConfigured: Boolean
        get() = accessToken.isNotBlank()

    // Tìm địa điểm theo query, ưu tiên local fallback rồi merge với kết quả Mapbox khi có token.
    suspend fun search(
        query: String,
        userLatitude: Double? = null,
        userLongitude: Double? = null,
    ): Result<List<VenueLocation>> = runCatching {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank()) return@runCatching emptyList()
        val localMatches = localFallback(trimmedQuery, userLatitude, userLongitude)
        if (!isConfigured) return@runCatching localMatches

        val encodedQuery = URLEncoder.encode(trimmedQuery, StandardCharsets.UTF_8.toString())
        val proximityQuery = if (userLatitude != null && userLongitude != null) {
            "&proximity=$userLongitude,$userLatitude"
        } else {
            ""
        }
        val vietnamBounds = "&bbox=102.14441,8.17966,109.46912,23.39243"
        val request = Request.Builder()
            .url(
                "https://api.mapbox.com/geocoding/v5/mapbox.places/$encodedQuery.json" +
                    "?autocomplete=true&fuzzyMatch=true&limit=25&country=vn&types=poi,address,place,locality,neighborhood,district,region" +
                    vietnamBounds +
                    proximityQuery +
                    "&language=vi,en&access_token=$accessToken"
            )
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use localMatches
            val body = response.body?.string().orEmpty()
            mergeVenueResults(
                local = localMatches,
                remote = parseFeatures(JSONObject(body).optJSONArray("features")),
                userLatitude = userLatitude,
                userLongitude = userLongitude,
            )
        }
    }

    // Match địa điểm seed theo alias/tên/địa chỉ đã chuẩn hóa tiếng Việt không dấu.
    private fun localFallback(
        query: String,
        userLatitude: Double?,
        userLongitude: Double?,
    ): List<VenueLocation> {
        val normalizedQuery = normalize(query)
        val tokens = normalizedQuery.split(" ").filter { it.isNotBlank() }
        if (normalizedQuery.isBlank()) return emptyList()
        return localFallbackVenues
            .filter { seed ->
                val aliasMatches = seed.aliases.any { alias ->
                    val normalizedAlias = normalize(alias)
                    normalizedAlias.startsWith(normalizedQuery) ||
                        tokens.all { token -> normalizedAlias.split(" ").any { word -> word.startsWith(token) } }
                }
                val nameWords = normalize(seed.venue.name).split(" ")
                val addressWords = normalize(seed.venue.address).split(" ")
                aliasMatches ||
                    nameWords.any { word -> word.startsWith(normalizedQuery) } ||
                    addressWords.any { word -> word.startsWith(normalizedQuery) } ||
                    tokens.all { token ->
                        nameWords.any { word -> word.startsWith(token) } ||
                            addressWords.any { word -> word.startsWith(token) }
                    }
            }
            .map { it.venue }
            .let { venues -> sortByDistance(venues, userLatitude, userLongitude) }
    }

    // Gộp local và remote, loại trùng theo tên/địa chỉ/tọa độ để danh sách gợi ý không bị lặp.
    private fun mergeVenueResults(
        local: List<VenueLocation>,
        remote: List<VenueLocation>,
        userLatitude: Double?,
        userLongitude: Double?,
    ): List<VenueLocation> = sortByDistance(
        (local + remote).distinctBy { venue ->
            val normalizedName = normalize(venue.name)
            val normalizedAddress = normalize(venue.address)
            val primaryLabel = when {
                normalizedAddress.isBlank() -> normalizedName
                normalizedName.isBlank() -> normalizedAddress
                normalizedAddress.contains(normalizedName) -> normalizedAddress
                normalizedName.contains(normalizedAddress) -> normalizedName
                else -> "$normalizedName#$normalizedAddress"
            }
            listOf(
                primaryLabel,
                "%.3f".format(venue.latitude),
                "%.3f".format(venue.longitude),
            ).joinToString("#")
        },
        userLatitude,
        userLongitude,
    )

    // Chuẩn hóa tiếng Việt có dấu và sửa lỗi encoding trước khi so khớp query địa điểm.
    private fun normalize(value: String): String =
        Normalizer.normalize(repairText(value), Normalizer.Form.NFD)
            .replace("đ", "d")
            .replace("Đ", "D")
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    // Một số nguồn dữ liệu cũ bị mojibake; hàm này thử decode lại để tên/địa chỉ hiển thị đúng hơn.
    private fun repairText(value: String): String {
        var current = value.trim()
        if (current.isBlank()) return ""
        repeat(3) {
            if (!current.containsSuspectEncoding()) return current
            current = try {
                current.toByteArray(Charsets.ISO_8859_1).toString(Charsets.UTF_8)
            } catch (_: Exception) {
                return current
            }
        }
        return current
    }

    private fun String.containsSuspectEncoding(): Boolean =
        contains('Ã') || contains('Ä') || contains('Â') || contains('�')

    // Khi có vị trí người dùng, sắp xếp địa điểm gần nhất lên trước.
    private fun sortByDistance(
        venues: List<VenueLocation>,
        userLatitude: Double?,
        userLongitude: Double?,
    ): List<VenueLocation> {
        if (userLatitude == null || userLongitude == null) return venues
        return venues.sortedBy { venue ->
            distanceInKm(
                startLat = userLatitude,
                startLng = userLongitude,
                endLat = venue.latitude,
                endLng = venue.longitude,
            )
        }
    }

    // Haversine distance phục vụ bộ lọc "Gần nhất" trong màn hình chọn địa điểm.
    private fun distanceInKm(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(endLat - startLat)
        val dLng = Math.toRadians(endLng - startLng)
        val originLat = Math.toRadians(startLat)
        val destinationLat = Math.toRadians(endLat)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.sin(dLng / 2) * kotlin.math.sin(dLng / 2) *
            kotlin.math.cos(originLat) * kotlin.math.cos(destinationLat)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return earthRadiusKm * c
    }

    // Parse JSON Mapbox Geocoding thành VenueLocation thống nhất với Google Places/backend.
    private fun parseFeatures(features: JSONArray?): List<VenueLocation> {
        if (features == null) return emptyList()
        return buildList {
            for (index in 0 until features.length()) {
                val feature = features.optJSONObject(index) ?: continue
                val center = feature.optJSONArray("center") ?: continue
                val lng = center.optDouble(0)
                val lat = center.optDouble(1)
                val placeName = repairText(
                    feature.optString("place_name_vi")
                        .takeIf { it.isNotBlank() }
                        ?: feature.optString("place_name")
                )
                val displayName = repairText(
                    feature.optString("text_vi")
                        .takeIf { it.isNotBlank() }
                        ?: feature.optString("text")
                )
                add(
                    VenueLocation(
                        placeId = feature.optString("id"),
                        name = displayName.ifBlank { placeName },
                        address = placeName,
                        latitude = lat,
                        longitude = lng,
                        googleMapsUrl = "https://www.google.com/maps?q=$lat,$lng",
                    )
                )
            }
        }
    }

    private data class LocalVenueSeed(
        val aliases: List<String>,
        val venue: VenueLocation,
    )
}
