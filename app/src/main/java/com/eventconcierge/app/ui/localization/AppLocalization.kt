package com.eventconcierge.app.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf
import com.eventconcierge.app.data.EventStatus
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.ScheduleStatus
import com.eventconcierge.app.data.VendorCategory
import java.text.NumberFormat
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.roundToLong

enum class AppLanguage {
    English,
    Vietnamese,
}

enum class CurrencyUnit {
    USD,
    VND,
}

data class AppLocaleContext(
    val language: AppLanguage,
    val currencyUnit: CurrencyUnit = if (language == AppLanguage.English) CurrencyUnit.USD else CurrencyUnit.VND,
) {
    private val exchangeRate = 25_000.0

    fun t(en: String, vi: String): String = when (language) {
        AppLanguage.English -> clean(en)
        AppLanguage.Vietnamese -> clean(vi.ifBlank { en })
    }

    fun clean(value: String): String = repairMojibake(value)

    fun eventStatus(status: EventStatus): String = when (status) {
        EventStatus.Draft -> t("Draft", "Bản nháp")
        EventStatus.Upcoming -> t("Upcoming", "Sắp diễn ra")
        EventStatus.Ongoing -> t("Ongoing", "Đang diễn ra")
        EventStatus.Completed -> t("Completed", "Hoàn tất")
        EventStatus.Cancelled -> t("Cancelled", "Đã hủy")
    }

    fun guestStatus(status: GuestStatus): String = when (status) {
        GuestStatus.Pending -> t("Pending", "Chờ phản hồi")
        GuestStatus.Accepted -> t("Accepted", "Đã nhận lời")
        GuestStatus.Denied -> t("Denied", "Từ chối")
        GuestStatus.Maybe -> t("Maybe", "Có thể")
        GuestStatus.ReminderSent -> t("Reminder Sent", "Đã nhắc lại")
        GuestStatus.CheckedIn -> t("Checked-in", "Đã check-in")
        GuestStatus.FeedbackSent -> t("Feedback Sent", "Đã gửi khảo sát")
        GuestStatus.FeedbackSubmitted -> t("Feedback Submitted", "Đã phản hồi")
    }

    fun vendorCategory(category: VendorCategory): String = when (category) {
        VendorCategory.Venue -> t("Venue / Location", "Địa điểm")
        VendorCategory.Catering -> t("Catering", "Ẩm thực")
        VendorCategory.Decor -> t("Decoration", "Trang trí")
        VendorCategory.PhotoVideo -> t("Photo / Video", "Ảnh / Video")
        VendorCategory.SoundLighting -> t("Sound / Lighting", "Âm thanh / Ánh sáng")
        VendorCategory.Entertainment -> t("Entertainment", "Giải trí")
        VendorCategory.Other -> t("Other Services", "Dịch vụ khác")
    }

    fun scheduleStatus(status: ScheduleStatus): String = when (status) {
        ScheduleStatus.Pending -> t("Pending", "Chờ xử lý")
        ScheduleStatus.Ready -> t("Ready", "Sẵn sàng")
        ScheduleStatus.Live -> t("Live", "Đang diễn ra")
        ScheduleStatus.Done -> t("Done", "Hoàn thành")
    }

    fun eventType(type: String): String = when (type.lowercase(Locale.ROOT)) {
        "academic conference" -> t("Academic Conference", "Hội nghị học thuật")
        "academic workshop" -> t("Academic Workshop", "Workshop học thuật")
        "conference" -> t("Conference", "Hội nghị")
        "corporate" -> t("Corporate", "Doanh nghiệp")
        "curriculum showcase" -> t("Curriculum Showcase", "Trình diễn chương trình học")
        "education fair" -> t("Education Fair", "Ngày hội giáo dục")
        "festival" -> t("Festival", "Lễ hội")
        "fundraiser" -> t("Fundraiser", "Gây quỹ")
        "graduation" -> t("Graduation", "Lễ tốt nghiệp")
        "lecture" -> t("Lecture", "Buổi thuyết trình")
        "networking" -> t("Networking", "Kết nối")
        "open class" -> t("Open Class", "Lớp học mở")
        "open day" -> t("Open Day", "Ngày hội trải nghiệm")
        "orientation" -> t("Orientation", "Định hướng")
        "product launch" -> t("Product Launch", "Ra mắt sản phẩm")
        "seminar" -> t("Seminar", "Hội thảo")
        "student showcase" -> t("Student Showcase", "Triển lãm sinh viên")
        "study tour" -> t("Study Tour", "Chuyến tham quan học tập")
        "training" -> t("Training", "Đào tạo")
        "university fair" -> t("University Fair", "Ngày hội đại học")
        "workshop" -> t("Workshop", "Workshop")
        "wedding" -> t("Wedding", "Tiệc cưới")
        "anniversary" -> t("Anniversary", "Kỷ niệm")
        "birthday" -> t("Birthday", "Sinh nhật")
        else -> type
    }

    fun genderLabel(gender: String): String = when (gender.lowercase(Locale.ROOT)) {
        "female" -> t("Female", "Nữ")
        "male" -> t("Male", "Nam")
        "nonbinary", "non-binary" -> t("Non-binary", "Phi nhị nguyên")
        else -> gender
    }

    fun currencyCode(): String = when (language) {
        AppLanguage.English -> if (currencyUnit == CurrencyUnit.USD) "USD" else "VND"
        AppLanguage.Vietnamese -> if (currencyUnit == CurrencyUnit.VND) "VND" else "USD"
    }

    fun moneyInputPrefix(): String = if (currencyUnit == CurrencyUnit.USD) "$ " else "₫ "

    fun parseMoneyInput(raw: String): Double? {
        val cleaned = raw.trim().replace(Regex("[^0-9,.-]"), "")
        if (cleaned.isBlank()) return null

        return if (currencyUnit == CurrencyUnit.USD) {
            cleaned.replace(",", "").toDoubleOrNull()
        } else {
            cleaned
                .replace(".", "")
                .replace(",", "")
                .toDoubleOrNull()
                ?.div(exchangeRate)
        }
    }

    fun formatMoneyUsd(amountUsd: Double): String {
        return if (currencyUnit == CurrencyUnit.USD) {
            NumberFormat.getCurrencyInstance(Locale.US).format(amountUsd)
        } else {
            val formatter = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
            formatter.maximumFractionDigits = 0
            formatter.format((amountUsd * exchangeRate).roundToLong())
        }
    }

    fun formatPriceEstimate(raw: String): String {
        return when {
            raw.isBlank() -> raw
            language == AppLanguage.Vietnamese && raw.contains("$") -> {
                val usdValues = parseUsdValues(raw)
                if (usdValues.isEmpty()) raw else usdValues.joinToString(" - ") { formatMoneyUsd(it) }
            }

            language == AppLanguage.English && raw.contains("VND", ignoreCase = true) -> {
                val vndValues = parseVndValues(raw)
                if (vndValues.isEmpty()) raw else vndValues.joinToString(" - ") { formatMoneyUsd(it / exchangeRate) }
            }

            else -> raw
        }
    }

    private fun parseUsdValues(raw: String): List<Double> {
        val regex = Regex("""\$?\s*([0-9]+(?:\.[0-9]+)?)\s*(k)?""", RegexOption.IGNORE_CASE)
        return regex.findAll(raw).mapNotNull { match ->
            val base = match.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
            val isK = match.groupValues[2].equals("k", ignoreCase = true)
            if (isK) base * 1000 else base
        }.toList()
    }

    private fun parseVndValues(raw: String): List<Double> {
        val regex = Regex("""([0-9][0-9\.\,]*)\s*VND""", RegexOption.IGNORE_CASE)
        val matched = regex.findAll(raw).mapNotNull { match ->
            match.groupValues[1]
                .replace(".", "")
                .replace(",", "")
                .toDoubleOrNull()
        }.toList()
        if (matched.isNotEmpty()) return matched

        return raw.split("-").mapNotNull { part ->
            part.replace(".", "").replace(",", "").filter { it.isDigit() }.toDoubleOrNull()
        }
    }

    private fun repairMojibake(value: String): String {
        if (value.isBlank()) return value
        if (!looksMojibake(value)) return value

        var current = value
        repeat(3) {
            val repaired = runCatching {
                String(current.toByteArray(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8)
            }.getOrDefault(current)
            if (repaired == current || !looksMojibake(repaired)) {
                current = repaired
                return current
            }
            current = repaired
        }
        return current
    }

    private fun looksMojibake(value: String): Boolean {
        val markers = listOf("Ã", "Â", "Ä", "Æ", "á»", "áº", "â€¢", "â€“", "â€”", "â€œ", "â€", "Ä‘", "Æ°", "Táº", "Há»", "NgĂ", "khĂ", "Ä")
        return markers.any { marker -> value.contains(marker) }
    }
}

val LocalAppLocale = staticCompositionLocalOf { AppLocaleContext(AppLanguage.English, CurrencyUnit.USD) }


