package com.eventconcierge.app.util

import android.content.Context
import android.net.Uri

data class CsvImportError(
    val lineNumber: Int,
    val message: String,
)

data class CsvImportResult<T>(
    val items: List<T>,
    val errors: List<CsvImportError>,
)

fun readTextFromUri(context: Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }.getOrNull()

fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean =
    runCatching {
        context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
            writer.write(content)
        }
    }.isSuccess

fun buildCsv(rows: List<List<String>>): String =
    rows.joinToString(separator = "\n") { row ->
        row.joinToString(separator = ",") { value -> escapeCsvCell(value) }
    }

fun parseCsv(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var index = 0

    while (index < text.length) {
        val char = text[index]
        when {
            char == '"' && inQuotes && index + 1 < text.length && text[index + 1] == '"' -> {
                cell.append('"')
                index += 1
            }

            char == '"' -> inQuotes = !inQuotes

            char == ',' && !inQuotes -> {
                row += cell.toString()
                cell.clear()
            }

            char == '\n' && !inQuotes -> {
                row += cell.toString()
                rows += row.toList()
                row.clear()
                cell.clear()
            }

            char != '\r' -> cell.append(char)
        }
        index += 1
    }

    if (cell.isNotEmpty() || row.isNotEmpty()) {
        row += cell.toString()
        rows += row.toList()
    }

    return rows.filterNot { parsedRow -> parsedRow.size == 1 && parsedRow.first().isBlank() }
}

fun defaultCsvFileName(prefix: String): String =
    "$prefix-${System.currentTimeMillis()}.csv"

fun normalizeCsvHeader(value: String): String =
    value.trim().lowercase().replace(Regex("[^a-z0-9]"), "")

fun resolveCsvHeaderMap(
    headerRow: List<String>,
    aliases: Map<String, Set<String>>,
): Map<String, Int?>? {
    val normalizedHeaders = headerRow.map(::normalizeCsvHeader)
    val knownAliases = aliases.values.flatten().toSet()
    val looksLikeHeader = normalizedHeaders.any { it in knownAliases }
    if (!looksLikeHeader) return null

    return aliases.mapValues { (_, aliasSet) ->
        normalizedHeaders.indexOfFirst { it in aliasSet }.takeIf { it >= 0 }
    }
}

private fun escapeCsvCell(value: String): String {
    val escaped = value.replace("\"", "\"\"")
    return if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
        "\"$escaped\""
    } else {
        escaped
    }
}
