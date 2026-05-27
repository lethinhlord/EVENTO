package com.eventconcierge.app.ui.components
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale

@Composable
fun MockupAssetImage(
    baseName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFF5DDD5),
                        Color(0xFFEAB9B4),
                        Color(0xFFF8F1EC),
                    )
                )
            )
        )
    },
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) { fallback() }
}

fun mockupVendorAssetName(vendorName: String, categoryName: String): String {
    val normalizedName = vendorName.lowercase()
    val normalizedCategory = categoryName.lowercase()
    return when {
        "artisan platter" in normalizedName -> "vendor_artisan_platter"
        "sonic bloom" in normalizedName -> "vendor_sonic_bloom"
        "velvet rose" in normalizedName -> "vendor_velvet_rose"
        "cater" in normalizedCategory || "food" in normalizedCategory -> "vendor_generic_catering"
        "decor" in normalizedCategory || "floral" in normalizedCategory -> "vendor_generic_decor"
        "photo" in normalizedCategory || "video" in normalizedCategory || "sound" in normalizedCategory || "light" in normalizedCategory -> "vendor_generic_photo"
        "venue" in normalizedCategory || "location" in normalizedCategory -> "vendor_generic_venue"
        else -> "vendor_list_hero"
    }
}

fun mockupEventAssetName(eventType: String): String {
    val normalizedType = eventType.lowercase()
    return when {
        "wedding" in normalizedType -> "category_weddings"
        "corporate" in normalizedType || "conference" in normalizedType || "gala" in normalizedType -> "category_corporate"
        "birthday" in normalizedType -> "category_birthdays"
        "concert" in normalizedType || "music" in normalizedType -> "category_concerts"
        "dining" in normalizedType || "dinner" in normalizedType || "gourmet" in normalizedType -> "category_dining"
        else -> "home_featured_event"
    }
}
