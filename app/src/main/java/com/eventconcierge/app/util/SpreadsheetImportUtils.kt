package com.eventconcierge.app.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

data class TabularImportSource(
    val text: String,
    val formatLabel: String,
)

fun supportedImportMimeTypes(): Array<String> = arrayOf(
    "text/csv",
    "text/comma-separated-values",
    "application/csv",
    "text/*",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-excel",
    "application/octet-stream",
)

fun readTabularTextFromUri(context: Context, uri: Uri): Result<TabularImportSource> {
    val displayName = readDisplayName(context, uri)?.lowercase(Locale.US).orEmpty()
    val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)
    val isSpreadsheet = displayName.endsWith(".xlsx") || mimeType.contains("spreadsheetml")
    val isLegacyExcel = displayName.endsWith(".xls") || mimeType == "application/vnd.ms-excel"
    return when {
        isSpreadsheet -> {
            val csvText = readXlsxAsCsv(context, uri)
            if (csvText.isNullOrBlank()) {
                Result.failure(IllegalStateException("Couldn't read the selected Excel file. Please use a valid .xlsx workbook."))
            } else {
                Result.success(TabularImportSource(csvText, "Excel (.xlsx)"))
            }
        }

        isLegacyExcel -> Result.failure(
            IllegalStateException("Older .xls files aren't supported yet. Please save the workbook as .xlsx or CSV."),
        )

        else -> {
            val csvText = readTextFromUri(context, uri)
            if (csvText.isNullOrBlank()) {
                Result.failure(IllegalStateException("Couldn't read the selected CSV file."))
            } else {
                Result.success(TabularImportSource(csvText, "CSV"))
            }
        }
    }
}

private fun readDisplayName(context: Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

private fun readXlsxAsCsv(context: Context, uri: Uri): String? =
    runCatching {
        val workbookBytes = context.contentResolver.openInputStream(uri)?.use(InputStream::readBytes) ?: return null
        val sharedStrings = extractSharedStrings(workbookBytes)
        val firstWorksheet = extractFirstWorksheet(workbookBytes) ?: return null
        val rows = parseWorksheetRows(firstWorksheet, sharedStrings)
        if (rows.isEmpty()) null else buildCsv(rows)
    }.getOrNull()

private fun extractSharedStrings(workbookBytes: ByteArray): List<String> {
    val sharedStringsXml = extractZipEntry(workbookBytes, "xl/sharedStrings.xml") ?: return emptyList()
    val parser = newParser(sharedStringsXml)
    val strings = mutableListOf<String>()
    var captureText = false
    val value = StringBuilder()

    while (parser.eventType != XmlPullParser.END_DOCUMENT) {
        when (parser.eventType) {
            XmlPullParser.START_TAG -> if (parser.name == "t") {
                captureText = true
                value.clear()
            }

            XmlPullParser.TEXT -> if (captureText) {
                value.append(parser.text.orEmpty())
            }

            XmlPullParser.END_TAG -> if (parser.name == "t" && captureText) {
                strings += value.toString()
                captureText = false
            }
        }
        parser.next()
    }

    return strings
}

private fun extractFirstWorksheet(workbookBytes: ByteArray): String? {
    val zip = ZipInputStream(ByteArrayInputStream(workbookBytes))
    val worksheets = mutableMapOf<String, String>()
    zip.use { stream ->
        var entry: ZipEntry? = stream.nextEntry
        while (entry != null) {
            val name = entry.name
            if (name.startsWith("xl/worksheets/") && name.endsWith(".xml")) {
                worksheets[name] = stream.readBytes().toString(Charsets.UTF_8)
            }
            stream.closeEntry()
            entry = stream.nextEntry
        }
    }
    return worksheets.entries.sortedBy { it.key }.firstOrNull()?.value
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
    val parser = newParser(worksheetXml)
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
                        "s" -> rawValue.toIntOrNull()?.let { index -> sharedStrings.getOrNull(index) }.orEmpty()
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
    return rows
}

private fun newParser(xml: String): XmlPullParser =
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
