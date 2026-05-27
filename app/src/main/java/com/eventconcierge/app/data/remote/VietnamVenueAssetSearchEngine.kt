package com.eventconcierge.app.data.remote

import android.content.Context
import com.eventconcierge.app.data.VenueLocation
import java.text.Normalizer
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Module Địa điểm/Bản đồ: tìm kiếm địa điểm offline từ asset vn_venues.tsv để demo ổn định và hỗ trợ mạng yếu.
class VietnamVenueAssetSearchEngine(
    context: Context,
) {
    private val appContext = context.applicationContext

    @Volatile
    private var cache: List<CachedVenue>? = null
    @Volatile
    private var prefixIndex: Map<String, List<CachedVenue>>? = null
    @Volatile
    private var lastQuery: String = ""
    @Volatile
    private var lastMatches: List<CachedVenue>? = null

    // Nạp trước cache địa điểm khi app khởi động để giảm độ trễ ở lần tìm kiếm đầu tiên.
    fun warmUp() {
        loadVenues()
    }

    // Tìm địa điểm theo query đã chuẩn hóa, dùng prefix index và ưu tiên kết quả gần vị trí người dùng.
    fun search(
        query: String,
        userLatitude: Double? = null,
        userLongitude: Double? = null,
    ): List<VenueLocation> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isBlank()) return emptyList()
        val tokens = normalizedQuery.split(" ").filter { it.isNotBlank() }
        val source = synchronized(this) {
            val cachedMatches = lastMatches
            when {
                cachedMatches != null && normalizedQuery.startsWith(lastQuery) -> cachedMatches
                else -> seedCandidates(normalizedQuery)
            }
        }
        val matches = source
            .asSequence()
            .filter { cached ->
                cached.normalizedName.startsWith(normalizedQuery) ||
                    cached.searchable.startsWith(normalizedQuery) ||
                    cached.tokens.any { token -> token.startsWith(normalizedQuery) } ||
                    tokens.all { queryToken -> cached.tokens.any { token -> token.startsWith(queryToken) } }
            }
            .sortedWith(
                compareBy<CachedVenue> {
                    when {
                        it.normalizedName.startsWith(normalizedQuery) -> 0
                        it.searchable.startsWith(normalizedQuery) -> 1
                        it.tokens.any { token -> token.startsWith(normalizedQuery) } -> 2
                        else -> 4
                    }
                }.thenBy {
                    if (userLatitude == null || userLongitude == null) {
                        Double.MAX_VALUE
                    } else {
                        distanceInKm(
                            startLat = userLatitude,
                            startLng = userLongitude,
                            endLat = it.venue.latitude,
                            endLng = it.venue.longitude,
                        )
                    }
                }.thenBy { it.venue.name.length }
            )
            .take(25)
            .toList()
        synchronized(this) {
            lastQuery = normalizedQuery
            lastMatches = matches
        }
        return matches
            .map { it.venue }
    }

    // Chọn tập ứng viên nhỏ từ prefix index để tránh quét toàn bộ file TSV ở mỗi ký tự người dùng nhập.
    private fun seedCandidates(normalizedQuery: String): List<CachedVenue> {
        val prefixes = prefixIndex ?: run {
            loadVenues()
            prefixIndex
        }
        val firstToken = normalizedQuery.substringBefore(" ").trim()
        val seedKey = firstToken.take(4).ifBlank { normalizedQuery.take(4) }
        if (seedKey.isBlank()) return loadVenues()
        return prefixes?.get(seedKey)
            ?: prefixes?.get(seedKey.take(3))
            ?: prefixes?.get(seedKey.take(2))
            ?: prefixes?.get(seedKey.take(1))
            ?: loadVenues()
    }

    // Đọc asset vn_venues.tsv, sửa lỗi encoding và dựng cache tìm kiếm dùng chung trong phiên app.
    private fun loadVenues(): List<CachedVenue> {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val loaded = appContext.assets.open("vn_venues.tsv").bufferedReader().useLines { lines ->
                lines
                    .drop(1)
                    .mapNotNull { line ->
                        val parts = line.split('\t')
                        if (parts.size < 6) return@mapNotNull null
                        val repairedName = repairText(parts[1])
                        val repairedAddress = repairText(parts[2])
                        val venue = VenueLocation(
                            placeId = parts[0],
                            name = repairedName,
                            address = repairedAddress,
                            latitude = parts[3].toDoubleOrNull() ?: return@mapNotNull null,
                            longitude = parts[4].toDoubleOrNull() ?: return@mapNotNull null,
                            googleMapsUrl = "https://www.google.com/maps?q=${parts[3]},${parts[4]}",
                        )
                        CachedVenue(
                        venue = venue,
                        normalizedName = normalize(venue.name),
                        searchable = buildSearchable(
                            name = repairedName,
                            address = repairedAddress,
                            legacySearchable = parts[5],
                        ),
                        tokens = tokenize(
                            repairedName,
                            repairedAddress,
                            parts[5],
                        ),
                    )
                }
                    .toList()
            }
            cache = loaded
            prefixIndex = buildPrefixIndex(loaded)
            return loaded
        }
    }

    // Tạo index prefix 1-4 ký tự cho từng token để tìm kiếm nhanh trên mobile.
    private fun buildPrefixIndex(venues: List<CachedVenue>): Map<String, List<CachedVenue>> {
        val index = linkedMapOf<String, MutableList<CachedVenue>>()
        venues.forEach { venue ->
            val keys = linkedSetOf<String>()
            venue.tokens.forEach { token ->
                val cleanToken = token.trim()
                if (cleanToken.isBlank()) return@forEach
                val maxPrefixLength = minOf(4, cleanToken.length)
                for (length in 1..maxPrefixLength) {
                    keys += cleanToken.take(length)
                }
            }
            keys.forEach { key ->
                index.getOrPut(key) { mutableListOf() }.add(venue)
            }
        }
        return index
    }

    // Dựng chuỗi searchable từ tên, địa chỉ và cột legacy để tăng khả năng match dữ liệu cũ.
    private fun buildSearchable(name: String, address: String, legacySearchable: String): String =
        listOf(
            normalize(name),
            normalize(address),
            normalize(legacySearchable),
        ).filter { it.isNotBlank() }.distinct().joinToString(" ")

    // Token hóa dữ liệu địa điểm phục vụ tìm theo từng từ trong tên/địa chỉ.
    private fun tokenize(name: String, address: String, legacySearchable: String): List<String> =
        buildSearchable(name, address, legacySearchable)
            .split(" ")
            .filter { it.isNotBlank() }
            .distinct()

    // Chuẩn hóa tiếng Việt: bỏ dấu, sửa đ/Đ và loại ký tự đặc biệt để so khớp query nhất quán.
    private fun normalize(value: String): String =
        Normalizer.normalize(repairText(value), Normalizer.Form.NFD)
            .replace("đ", "d")
            .replace("Đ", "D")
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ENGLISH)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    // Sửa mojibake từ file dữ liệu cũ nếu gặp chuỗi nghi ngờ sai mã hóa.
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

    // Haversine distance phục vụ sắp xếp địa điểm gần nhất.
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
        val a = sin(dLat / 2) * sin(dLat / 2) +
            sin(dLng / 2) * sin(dLng / 2) *
            cos(originLat) * cos(destinationLat)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    private data class CachedVenue(
        val venue: VenueLocation,
        val normalizedName: String,
        val searchable: String,
        val tokens: List<String>,
    )
}
