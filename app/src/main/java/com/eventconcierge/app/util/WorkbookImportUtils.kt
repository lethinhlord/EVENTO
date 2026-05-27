package com.eventconcierge.app.util

import android.content.Context
import android.net.Uri
import com.eventconcierge.app.data.BudgetItem
import com.eventconcierge.app.data.BudgetStatus
import com.eventconcierge.app.data.EventDraft
import com.eventconcierge.app.data.Guest
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.ScheduleItem
import com.eventconcierge.app.data.ScheduleStatus
import com.eventconcierge.app.data.SubTask
import com.eventconcierge.app.data.Vendor
import com.eventconcierge.app.data.VendorCategory
import com.eventconcierge.app.data.VendorStatus
import com.eventconcierge.app.data.VenueLocation
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

private const val XLSX_MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

data class EventWorkbookImport(
    val draft: EventDraft,
    val invitationMessage: String,
    val guests: List<Guest>,
    val budgetItems: List<BudgetItem>,
    val vendors: List<Vendor>,
    val tasks: List<ScheduleItem>,
)

fun workbookTemplateMimeType(): String = XLSX_MIME_TYPE

fun copyAssetToUri(context: Context, assetPath: String, uri: Uri): Boolean =
    runCatching {
        context.assets.open(assetPath).use { input ->
            context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                input.copyTo(output)
            } ?: error("Unable to open destination output stream.")
        }
    }.isSuccess

fun readWorkbookSheetsFromUri(context: Context, uri: Uri): Result<Map<String, List<List<String>>>> =
    runCatching {
        val workbookBytes = context.contentResolver.openInputStream(uri)?.use(InputStream::readBytes)
            ?: error("Unable to read workbook.")
        val sharedStrings = extractSharedStrings(workbookBytes)
        val sheetTargets = extractWorkbookSheetTargets(workbookBytes)
        if (sheetTargets.isEmpty()) error("No worksheets found in workbook.")
        sheetTargets.associate { sheet ->
            val xml = extractZipEntry(workbookBytes, sheet.targetPath)
                ?: error("Missing worksheet: ${sheet.name}")
            sheet.name to parseWorksheetRows(xml, sharedStrings)
        }
    }

fun parseEventWorkbook(sheets: Map<String, List<List<String>>>): Result<EventWorkbookImport> = runCatching {
    val eventSheet = requireSheet(sheets, "Event")
    val guestsSheet = sheets["Guests"].orEmpty()
    val budgetSheet = sheets["Budget"].orEmpty()
    val vendorsSheet = sheets["Vendors"].orEmpty()
    val tasksSheet = sheets["Tasks"].orEmpty()

    val eventFields = eventSheet
        .filter { row -> row.getOrElse(0) { "" }.isNotBlank() }
        .associate { row ->
            normalizeHeader(row.getOrElse(0) { "" }) to row.getOrElse(1) { "" }.trim()
        }

    val title = field(eventFields, "eventtitle")
    if (title.isBlank()) error("Event title is required in the Event sheet.")

    val eventType = field(eventFields, "eventtype")
    val description = field(eventFields, "eventdescription")
    val notes = field(eventFields, "internalnote")
    val budgetGoal = parseWorkbookAmount(field(eventFields, "estimatedbudget", "estimatebudget", "budgetgoal")) ?: 0.0
    val invitationMessage = field(eventFields, "invitation")
    val dateLabel = field(eventFields, "date").ifBlank { "24 Apr 2026" }
    val startTime = field(eventFields, "starttime")
    val endTime = field(eventFields, "endtime")
    val timeLabel = listOf(startTime, endTime).filter { it.isNotBlank() }.joinToString(" - ").ifBlank { "09:00 - 17:00" }
    val venueName = field(eventFields, "venuename", "venue")
    val venueAddress = field(eventFields, "venueaddress", "address")
    val latitude = parseWorkbookCoordinate(field(eventFields, "latitude", "lat"))
    val longitude = parseWorkbookCoordinate(field(eventFields, "longitude", "lng", "lon"))
    val venue = if (venueName.isBlank() && venueAddress.isBlank() && latitude == null && longitude == null) {
        null
    } else {
        val lat = latitude ?: 0.0
        val lng = longitude ?: 0.0
        VenueLocation(
            placeId = "imported-${UUID.randomUUID()}",
            name = venueName.ifBlank { venueAddress.ifBlank { "Imported venue" } },
            address = venueAddress.ifBlank { "" },
            latitude = lat,
            longitude = lng,
            googleMapsUrl = if (latitude != null && longitude != null) {
                "https://www.google.com/maps?q=$lat,$lng"
            } else {
                ""
            },
        )
    }

    val guests = parseWorkbookGuests(guestsSheet)
    val budgetItems = parseWorkbookBudgetItems(budgetSheet)
    val vendors = parseWorkbookVendors(vendorsSheet)
    val tasks = parseWorkbookTasks(tasksSheet)

    EventWorkbookImport(
        draft = EventDraft(
            title = title,
            type = eventType,
            dateLabel = dateLabel,
            timeLabel = timeLabel,
            description = description,
            notes = notes,
            budgetGoal = budgetGoal,
            location = venue,
            coverUri = null,
        ),
        invitationMessage = invitationMessage,
        guests = guests,
        budgetItems = budgetItems,
        vendors = vendors,
        tasks = tasks,
    )
}

fun parseGuestWorkbook(sheets: Map<String, List<List<String>>>): Result<List<Guest>> = runCatching {
    parseWorkbookGuests(requireSheet(sheets, "Guests"))
}

private data class WorkbookSheetTarget(
    val name: String,
    val targetPath: String,
)

private fun requireSheet(sheets: Map<String, List<List<String>>>, name: String): List<List<String>> =
    sheets.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
        ?: error("Missing sheet: $name")

private fun field(values: Map<String, String>, vararg aliases: String): String =
    aliases.firstNotNullOfOrNull { alias -> values[normalizeHeader(alias)]?.takeIf { it.isNotBlank() } }.orEmpty()

private fun parseWorkbookGuests(rows: List<List<String>>): List<Guest> {
    if (rows.isEmpty()) return emptyList()
    val aliases = mapOf(
        "name" to setOf("fullname", "full_name", "name"),
        "email" to setOf("email", "emailaddress"),
        "phone" to setOf("phone", "phonenumber", "mobile"),
        "status" to setOf("status", "responsestatus", "gueststatus", "rsvp"),
    )
    val headerMap = resolveCsvHeaderMap(rows.first(), aliases)
    val dataRows = if (headerMap != null) rows.drop(1) else rows
    return dataRows.mapNotNull { row ->
        val name = normalizePersonName(row.valueAt(headerMap?.get("name") ?: 0))
        if (name.isBlank()) return@mapNotNull null
        Guest(
            id = UUID.randomUUID().toString(),
            name = name,
            email = row.valueAt(headerMap?.get("email") ?: 1).trim().lowercase(Locale.ENGLISH),
            phone = normalizePhoneNumber(row.valueAt(headerMap?.get("phone") ?: 2)),
            zaloId = null,
            status = workbookGuestStatus(row.valueAt(headerMap?.get("status") ?: 3)),
            inviteChannels = emptyList(),
            category = "Guest",
        )
    }
}

private fun parseWorkbookBudgetItems(rows: List<List<String>>): List<BudgetItem> {
    if (rows.isEmpty()) return emptyList()
    val aliases = mapOf(
        "title" to setOf("expensetitle", "title", "budgettitle"),
        "category" to setOf("category", "expensecategory"),
        "amount" to setOf("amount", "totalbudget", "estimatebudget", "estimatedamount"),
        "date" to setOf("paymentdate", "date"),
        "status" to setOf("status", "paymentstatus"),
        "note" to setOf("internalnote", "note"),
    )
    val headerMap = resolveCsvHeaderMap(rows.first(), aliases)
    val dataRows = if (headerMap != null) rows.drop(1) else rows
    return dataRows.mapNotNull { row ->
        val title = row.valueAt(headerMap?.get("title") ?: 0)
        if (title.isBlank()) return@mapNotNull null
        BudgetItem(
            id = UUID.randomUUID().toString(),
            title = title,
            category = row.valueAt(headerMap?.get("category") ?: 1),
            amount = parseWorkbookAmount(row.valueAt(headerMap?.get("amount") ?: 2)) ?: 0.0,
            date = row.valueAt(headerMap?.get("date") ?: 3),
            status = workbookBudgetStatus(row.valueAt(headerMap?.get("status") ?: 4)),
            note = row.valueAt(headerMap?.get("note") ?: 5),
        )
    }
}

private fun parseWorkbookVendors(rows: List<List<String>>): List<Vendor> {
    if (rows.isEmpty()) return emptyList()
    val aliases = mapOf(
        "name" to setOf("vendorname", "name"),
        "description" to setOf("description"),
        "contact" to setOf("contactperson", "contact"),
        "address" to setOf("address"),
        "email" to setOf("email"),
        "phone" to setOf("phonenumber", "phone"),
        "website" to setOf("website", "websiteurl"),
        "amount" to setOf("priceestimate", "estimatedamount", "amount"),
        "type" to setOf("type", "category"),
    )
    val headerMap = resolveCsvHeaderMap(rows.first(), aliases)
    val dataRows = if (headerMap != null) rows.drop(1) else rows
    return dataRows.mapNotNull { row ->
        val name = row.valueAt(headerMap?.get("name") ?: 0)
        if (name.isBlank()) return@mapNotNull null
        Vendor(
            id = UUID.randomUUID().toString(),
            name = name,
            category = workbookVendorCategory(row.valueAt(headerMap?.get("type") ?: 8)),
            description = row.valueAt(headerMap?.get("description") ?: 1),
            priceEstimate = row.valueAt(headerMap?.get("amount") ?: 7),
            address = row.valueAt(headerMap?.get("address") ?: 3),
            contact = row.valueAt(headerMap?.get("contact") ?: 2),
            imageLabel = "",
            note = "",
            phone = normalizePhoneNumber(row.valueAt(headerMap?.get("phone") ?: 5)),
            email = row.valueAt(headerMap?.get("email") ?: 4).trim().lowercase(Locale.ENGLISH),
            websiteUrl = row.valueAt(headerMap?.get("website") ?: 6),
            estimatedAmount = parseWorkbookAmount(row.valueAt(headerMap?.get("amount") ?: 7)) ?: 0.0,
            paymentStatus = VendorStatus.Pending,
        )
    }
}

private fun parseWorkbookCoordinate(raw: String): Double? {
    val cleaned = raw.trim().replace(',', '.')
    return cleaned.toDoubleOrNull()
}

private fun parseWorkbookAmount(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null

    val compact = trimmed
        .replace("₫", "", ignoreCase = true)
        .replace("$", "", ignoreCase = false)
        .replace("VND", "", ignoreCase = true)
        .replace("USD", "", ignoreCase = true)
        .replace("\\s".toRegex(), "")

    if (compact.isBlank()) return null

    val hasComma = compact.contains(',')
    val hasDot = compact.contains('.')
    val decimalSeparator = when {
        hasComma && hasDot -> if (compact.lastIndexOf(',') > compact.lastIndexOf('.')) ',' else '.'
        hasComma -> if (compact.substringAfterLast(',').length <= 2) ',' else null
        hasDot -> if (compact.substringAfterLast('.').length <= 2) '.' else null
        else -> null
    }

    val normalized = buildString(compact.length) {
        compact.forEach { char ->
            when {
                char.isDigit() || (char == '-' && isEmpty()) -> append(char)
                decimalSeparator != null && char == decimalSeparator -> append('.')
                else -> Unit
            }
        }
    }

    return normalized.toDoubleOrNull()
}

private fun parseWorkbookTasks(rows: List<List<String>>): List<ScheduleItem> {
    if (rows.isEmpty()) return emptyList()
    val aliases = mapOf(
        "title" to setOf("tasktitle", "title"),
        "category" to setOf("category"),
        "dueDate" to setOf("duedate", "date"),
        "time" to setOf("time"),
        "note" to setOf("note", "description"),
        "status" to setOf("taskstatus", "status"),
        "assigneeType" to setOf("assigneetype"),
        "personName" to setOf("personname", "owner"),
        "vendorName" to setOf("selectvendor", "vendorname"),
        "subtask" to setOf("subtask"),
        "subtaskStatus" to setOf("subtaskstatus"),
    )
    val headerMap = resolveCsvHeaderMap(rows.first(), aliases)
    val dataRows = if (headerMap != null) rows.drop(1) else rows
    return dataRows.mapNotNull { row ->
        val title = row.valueAt(headerMap?.get("title") ?: 0)
        if (title.isBlank()) return@mapNotNull null
        val assigneeType = row.valueAt(headerMap?.get("assigneeType") ?: 6)
        val personName = normalizePersonName(row.valueAt(headerMap?.get("personName") ?: 7))
        val vendorName = row.valueAt(headerMap?.get("vendorName") ?: 8)
        val subtaskTitle = row.valueAt(headerMap?.get("subtask") ?: 9)
        ScheduleItem(
            id = UUID.randomUUID().toString(),
            time = row.valueAt(headerMap?.get("time") ?: 3),
            title = title,
            description = row.valueAt(headerMap?.get("note") ?: 4),
            owner = if (assigneeType.equals("vendor", true)) vendorName else personName,
            status = workbookScheduleStatus(row.valueAt(headerMap?.get("status") ?: 5)),
            category = row.valueAt(headerMap?.get("category") ?: 1),
            dueDate = row.valueAt(headerMap?.get("dueDate") ?: 2),
            note = row.valueAt(headerMap?.get("note") ?: 4),
            responsibleParty = if (assigneeType.equals("vendor", true)) "Vendor" else "Person",
            vendorId = vendorName.takeIf { it.isNotBlank() },
            subtasks = subtaskTitle.takeIf { it.isNotBlank() }?.let {
                listOf(
                    SubTask(
                        id = UUID.randomUUID().toString(),
                        title = it,
                        isCompleted = row.valueAt(headerMap?.get("subtaskStatus") ?: 10).equals("completed", true),
                    )
                )
            }.orEmpty(),
        )
    }
}

private fun extractWorkbookSheetTargets(workbookBytes: ByteArray): List<WorkbookSheetTarget> {
    val workbookXml = extractZipEntry(workbookBytes, "xl/workbook.xml") ?: return emptyList()
    val relsXml = extractZipEntry(workbookBytes, "xl/_rels/workbook.xml.rels") ?: return emptyList()
    val relations = parseWorkbookRelations(relsXml)
    val parser = newWorkbookParser(workbookXml)
    val targets = mutableListOf<WorkbookSheetTarget>()

    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType == XmlPullParser.START_TAG && parser.name == "sheet") {
            val name = parser.getAttributeValue(null, "name").orEmpty()
            val relationId = parser.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                ?: parser.getAttributeValue(null, "r:id")
            val rawTarget = relationId?.let(relations::get).orEmpty()
            if (name.isNotBlank() && rawTarget.isNotBlank()) {
                targets += WorkbookSheetTarget(name, normalizeWorksheetTarget(rawTarget))
            }
        }
        parser.next()
    }
    return targets
}

private fun parseWorkbookRelations(xml: String): Map<String, String> {
    val parser = newWorkbookParser(xml)
    val relations = mutableMapOf<String, String>()
    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType == XmlPullParser.START_TAG && parser.name == "Relationship") {
            val id = parser.getAttributeValue(null, "Id").orEmpty()
            val target = parser.getAttributeValue(null, "Target").orEmpty()
            if (id.isNotBlank() && target.isNotBlank()) {
                relations[id] = target
            }
        }
        parser.next()
    }
    return relations
}

private fun normalizeWorksheetTarget(target: String): String =
    if (target.startsWith("xl/")) target else "xl/${target.removePrefix("/")}"

private fun extractSharedStrings(workbookBytes: ByteArray): List<String> {
    val sharedStringsXml = extractZipEntry(workbookBytes, "xl/sharedStrings.xml") ?: return emptyList()
    val parser = newWorkbookParser(sharedStringsXml)
    val strings = mutableListOf<String>()
    var insideText = false
    val value = StringBuilder()

    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> if (parser.name == "t") {
                insideText = true
                value.clear()
            }
            XmlPullParser.TEXT -> if (insideText) value.append(parser.text.orEmpty())
            XmlPullParser.END_TAG -> if (parser.name == "t" && insideText) {
                strings += value.toString()
                insideText = false
            }
        }
        parser.next()
    }
    return strings
}

private fun extractZipEntry(workbookBytes: ByteArray, targetName: String): String? {
    val zip = ZipInputStream(ByteArrayInputStream(workbookBytes))
    zip.use { stream ->
        var entry: ZipEntry? = stream.nextEntry
        while (entry != null) {
            if (entry.name == targetName) {
                return stream.readBytes().toString(Charsets.UTF_8)
            }
            stream.closeEntry()
            entry = stream.nextEntry
        }
    }
    return null
}

private fun parseWorksheetRows(worksheetXml: String, sharedStrings: List<String>): List<List<String>> {
    val parser = newWorkbookParser(worksheetXml)
    val rows = mutableListOf<List<String>>()
    val currentRow = linkedMapOf<Int, String>()
    var currentCellType: String? = null
    var currentCellRef: String? = null
    var currentValueTag: String? = null
    val currentValue = StringBuilder()

    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> when (parser.name) {
                "row" -> currentRow.clear()
                "c" -> {
                    currentCellType = parser.getAttributeValue(null, "t")
                    currentCellRef = parser.getAttributeValue(null, "r")
                    currentValueTag = null
                    currentValue.clear()
                }
                "v", "t" -> {
                    currentValueTag = parser.name
                    currentValue.clear()
                }
            }

            XmlPullParser.TEXT -> if (currentValueTag != null) {
                currentValue.append(parser.text.orEmpty())
            }

            XmlPullParser.END_TAG -> when (parser.name) {
                "v", "t" -> currentValueTag = null
                "c" -> {
                    val columnIndex = currentCellRef?.let(::columnIndexFromCellRef) ?: currentRow.size
                    val rawValue = currentValue.toString()
                    val resolvedValue = when (currentCellType) {
                        "s" -> rawValue.toIntOrNull()?.let(sharedStrings::getOrNull).orEmpty()
                        "inlineStr" -> rawValue
                        else -> rawValue
                    }
                    currentRow[columnIndex] = resolvedValue
                    currentCellType = null
                    currentCellRef = null
                    currentValueTag = null
                    currentValue.clear()
                }
                "row" -> {
                    if (currentRow.isNotEmpty()) {
                        val lastIndex = currentRow.keys.maxOrNull() ?: -1
                        rows += (0..lastIndex).map { index -> currentRow[index].orEmpty() }
                    }
                    currentRow.clear()
                }
            }
        }
        parser.next()
    }

    return rows.filterNot { row -> row.all { it.isBlank() } }
}

private fun newWorkbookParser(xml: String): XmlPullParser =
    XmlPullParserFactory.newInstance().newPullParser().apply {
        setInput(xml.reader())
    }

private fun columnIndexFromCellRef(cellRef: String): Int {
    val letters = cellRef.takeWhile { it.isLetter() }
    var index = 0
    letters.forEach { char ->
        index = index * 26 + (char.uppercaseChar() - 'A' + 1)
    }
    return (index - 1).coerceAtLeast(0)
}

private fun normalizeHeader(value: String): String =
    value.trim().lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9]"), "")

private fun workbookGuestStatus(raw: String): GuestStatus = when (raw.trim().lowercase(Locale.ENGLISH)) {
    "accepted" -> GuestStatus.Accepted
    "denied", "declined" -> GuestStatus.Denied
    "reminder sent", "remindersent" -> GuestStatus.ReminderSent
    "feedback sent", "feedbacksent" -> GuestStatus.FeedbackSent
    "feedback submitted", "feedbacksubmitted" -> GuestStatus.FeedbackSubmitted
    else -> GuestStatus.Pending
}

private fun workbookBudgetStatus(raw: String): BudgetStatus =
    if (raw.trim().equals("paid", true)) BudgetStatus.Paid else BudgetStatus.Pending

private fun workbookVendorCategory(raw: String): VendorCategory =
    VendorCategory.entries.firstOrNull {
        it.label.equals(raw.trim(), true) || it.name.equals(raw.trim(), true)
    } ?: VendorCategory.Other

private fun workbookScheduleStatus(raw: String): ScheduleStatus = when (raw.trim().lowercase(Locale.ENGLISH)) {
    "ready" -> ScheduleStatus.Ready
    "live" -> ScheduleStatus.Live
    "done", "completed" -> ScheduleStatus.Done
    else -> ScheduleStatus.Pending
}

private fun normalizePersonName(value: String): String =
    value.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .joinToString(" ") { token ->
            token.lowercase(Locale.ENGLISH).replaceFirstChar { char -> char.titlecase(Locale.ENGLISH) }
        }

private fun normalizePhoneNumber(value: String): String = buildString {
    value.forEachIndexed { index, char ->
        if (char.isDigit()) append(char)
        if (char == '+' && index == 0) append(char)
    }
}

private fun List<String>.valueAt(index: Int): String = getOrElse(index) { "" }.trim()
