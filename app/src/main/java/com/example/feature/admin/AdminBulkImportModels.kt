package com.example.feature.admin

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.util.Locale

enum class BulkImportErrorCode {
    MISSING_HEAD_NAME,
    INVALID_MAP_URL,
    INVALID_MOBILE,
}

data class BulkImportRowPreview(
    val rowNumber: Int,
    val fields: Map<String, String>,
    val mobileNumbers: List<String> = emptyList(),
    val errors: List<BulkImportErrorCode> = emptyList(),
    val duplicateWarning: Boolean = false,
) {
    val isValid: Boolean get() = errors.isEmpty()

    val displayHeadName: String
        get() = fields["head_name_gu"]?.takeIf { it.isNotBlank() }
            ?: fields["head_name_en"]?.takeIf { it.isNotBlank() }
            ?: "—"

    val displayLocation: String?
        get() = listOfNotNull(
            fields["area_gu"]?.takeIf { it.isNotBlank() } ?: fields["area_en"]?.takeIf { it.isNotBlank() },
            fields["village_city_gu"]?.takeIf { it.isNotBlank() } ?: fields["village_city_en"]?.takeIf { it.isNotBlank() },
        ).takeIf { it.isNotEmpty() }?.joinToString(", ")

    fun toRpcRowJson(): JsonObject = buildJsonObject {
        fields.forEach { (key, value) ->
            val trimmed = value.trim()
            if (trimmed.isNotEmpty()) put(key, trimmed)
        }
        val cleanedMobiles = mobileNumbers.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanedMobiles.isNotEmpty()) {
            put(
                "mobile_numbers",
                buildJsonArray {
                    cleanedMobiles.forEach { num ->
                        add(buildJsonObject { put("mobile_number", num) })
                    }
                },
            )
        }
    }
}

data class BulkImportResultSummary(
    val createdCount: Int = 0,
    val skippedCount: Int = 0,
    val duplicateCount: Int = 0,
    val failedCount: Int = 0,
    val messages: List<String> = emptyList(),
)

/**
 * Pure RFC-4180 CSV parser handling quoted fields, escaped double-quotes (`""`),
 * UTF-8 BOM, and LF / CRLF / CR line endings.
 */
fun parseCsvRows(rawCsv: String): List<List<String>> {
    val text = rawCsv.removePrefix("\uFEFF")
    if (text.isBlank()) return emptyList()

    val rows = mutableListOf<List<String>>()
    var currentRow = mutableListOf<String>()
    val currentField = StringBuilder()
    var inQuotes = false
    var i = 0

    while (i < text.length) {
        val ch = text[i]
        if (inQuotes) {
            if (ch == '"') {
                if (i + 1 < text.length && text[i + 1] == '"') {
                    currentField.append('"')
                    i += 2
                    continue
                } else {
                    inQuotes = false
                }
            } else {
                currentField.append(ch)
            }
        } else {
            when (ch) {
                '"' -> inQuotes = true
                ',' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                }
                '\r' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                    if (currentRow.any { it.isNotEmpty() }) {
                        rows.add(currentRow)
                    }
                    currentRow = mutableListOf()
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                }
                '\n' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.setLength(0)
                    if (currentRow.any { it.isNotEmpty() }) {
                        rows.add(currentRow)
                    }
                    currentRow = mutableListOf()
                }
                else -> currentField.append(ch)
            }
        }
        i++
    }

    currentRow.add(currentField.toString().trim())
    if (currentRow.any { it.isNotEmpty() }) {
        rows.add(currentRow)
    }

    return rows
}

private val HEADER_ALIASES: Map<String, String> = mapOf(
    "head_name_gu" to "head_name_gu",
    "headnamegu" to "head_name_gu",
    "head_name_en" to "head_name_en",
    "headnameen" to "head_name_en",
    "head_name" to "head_name_en",
    "name" to "head_name_en",
    "father_name_gu" to "father_name_gu",
    "father_name_en" to "father_name_en",
    "father_name" to "father_name_en",
    "sub_caste_gu" to "sub_caste_gu",
    "sub_caste_en" to "sub_caste_en",
    "sub_caste" to "sub_caste_en",
    "subcaste" to "sub_caste_en",
    "village_city_gu" to "village_city_gu",
    "village_city_en" to "village_city_en",
    "village_city" to "village_city_en",
    "village" to "village_city_en",
    "city" to "village_city_en",
    "area_gu" to "area_gu",
    "area_en" to "area_en",
    "area" to "area_en",
    "address_gu" to "address_gu",
    "address_en" to "address_en",
    "address" to "address_en",
    "home_map_url" to "home_map_url",
    "map_url" to "home_map_url",
    "mobile" to "mobile_number",
    "mobile_number" to "mobile_number",
    "mobile_numbers" to "mobile_number",
    "phone" to "mobile_number",
)

fun normalizeCsvHeader(raw: String): String {
    val cleaned = raw.trim()
        .lowercase(Locale.US)
        .replace(Regex("[\\s\\-/]+"), "_")
        .trim('_')
    return HEADER_ALIASES[cleaned] ?: cleaned
}

private val SUPPORTED_SCALAR_KEYS = setOf(
    "head_name_gu",
    "head_name_en",
    "father_name_gu",
    "father_name_en",
    "sub_caste_gu",
    "sub_caste_en",
    "village_city_gu",
    "village_city_en",
    "area_gu",
    "area_en",
    "address_gu",
    "address_en",
    "home_map_url",
)

fun parseAndValidateBulkImportCsv(rawCsv: String): List<BulkImportRowPreview> {
    val matrix = parseCsvRows(rawCsv)
    if (matrix.size < 2) return emptyList()

    val headers = matrix.first().map(::normalizeCsvHeader)
    val draftRows = matrix.drop(1).mapIndexed { idx, cells ->
        val fields = linkedMapOf<String, String>()
        val mobiles = mutableListOf<String>()

        headers.forEachIndexed { colIndex, key ->
            val value = cells.getOrNull(colIndex)?.trim().orEmpty()
            if (value.isEmpty()) return@forEachIndexed
            when {
                key == "mobile_number" -> {
                    value.split(';', '|')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .forEach(mobiles::add)
                }
                key in SUPPORTED_SCALAR_KEYS -> {
                    fields[key] = value
                }
            }
        }

        val errors = mutableListOf<BulkImportErrorCode>()
        val hasHead = !fields["head_name_gu"].isNullOrBlank() || !fields["head_name_en"].isNullOrBlank()
        if (!hasHead) errors += BulkImportErrorCode.MISSING_HEAD_NAME

        val mapUrl = fields["home_map_url"].orEmpty()
        if (mapUrl.isNotEmpty() && !isValidOptionalHttpsUrl(mapUrl)) {
            errors += BulkImportErrorCode.INVALID_MAP_URL
        }

        val hasBadMobile = mobiles.any { num ->
            val digits = num.count { it.isDigit() }
            num.length > ADMIN_MAX_MOBILE_LEN || digits < 7
        }
        if (hasBadMobile) errors += BulkImportErrorCode.INVALID_MOBILE

        BulkImportRowPreview(
            rowNumber = idx + 2, // 1-based including header row
            fields = fields,
            mobileNumbers = mobiles,
            errors = errors,
        )
    }

    // Detect intra-file possible duplicates (same normalized head + village OR same mobile digits)
    val nameVillageCounts = mutableMapOf<String, Int>()
    val mobileCounts = mutableMapOf<String, Int>()
    draftRows.forEach { row ->
        val head = (row.fields["head_name_gu"] ?: row.fields["head_name_en"]).orEmpty()
            .trim().lowercase(Locale.US)
        val village = (row.fields["village_city_gu"] ?: row.fields["village_city_en"]).orEmpty()
            .trim().lowercase(Locale.US)
        if (head.isNotEmpty()) {
            val key = "$head|$village"
            nameVillageCounts[key] = (nameVillageCounts[key] ?: 0) + 1
        }
        row.mobileNumbers.forEach { num ->
            val digits = num.filter { it.isDigit() }
            if (digits.length >= 7) {
                mobileCounts[digits] = (mobileCounts[digits] ?: 0) + 1
            }
        }
    }

    return draftRows.map { row ->
        val head = (row.fields["head_name_gu"] ?: row.fields["head_name_en"]).orEmpty()
            .trim().lowercase(Locale.US)
        val village = (row.fields["village_city_gu"] ?: row.fields["village_city_en"]).orEmpty()
            .trim().lowercase(Locale.US)
        val dupName = head.isNotEmpty() && (nameVillageCounts["$head|$village"] ?: 0) > 1
        val dupMobile = row.mobileNumbers.any { num ->
            val digits = num.filter { it.isDigit() }
            digits.length >= 7 && (mobileCounts[digits] ?: 0) > 1
        }
        row.copy(duplicateWarning = dupName || dupMobile)
    }
}

fun buildBulkCreateRowsPayload(rows: List<BulkImportRowPreview>): JsonArray = buildJsonArray {
    rows.filter { it.isValid }.forEach { add(it.toRpcRowJson()) }
}

private fun JsonObject.firstInt(vararg keys: String): Int? =
    keys.firstNotNullOfOrNull { key ->
        val elem = this[key]
        when (elem) {
            is JsonPrimitive -> elem.intOrNull ?: elem.contentOrNull?.trim()?.toIntOrNull()
            is JsonArray -> elem.size
            else -> null
        }
    }

fun parseBulkCreateResult(element: JsonElement): BulkImportResultSummary {
    val obj = when (element) {
        is JsonObject -> element
        is JsonArray -> element.firstOrNull() as? JsonObject
        else -> null
    } ?: return BulkImportResultSummary()

    val messages = mutableListOf<String>()
    val errorsElem = obj["errors"] ?: obj["failed_rows"]
    if (errorsElem is JsonArray) {
        errorsElem.forEach { item ->
            when (item) {
                is JsonPrimitive -> item.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let(messages::add)
                is JsonObject -> {
                    val rowIdx = (item["row"] ?: item["index"] ?: item["row_number"])
                        ?.let { (it as? JsonPrimitive)?.contentOrNull }
                    val msg = (item["error"] ?: item["message"] ?: item["reason"])
                        ?.let { (it as? JsonPrimitive)?.contentOrNull }
                    val line = listOfNotNull(
                        rowIdx?.let { "Row $it" },
                        msg,
                    ).joinToString(": ").trim()
                    if (line.isNotEmpty()) messages += line
                }
                else -> Unit
            }
        }
    }

    val created = obj.firstInt("created_count", "created", "inserted_count", "inserted") ?: 0
    val skipped = obj.firstInt("skipped_count", "skipped") ?: 0
    val duplicates = obj.firstInt("duplicate_count", "duplicates") ?: 0
    val failed = obj.firstInt("failed_count", "failed", "error_count") ?: messages.size

    return BulkImportResultSummary(
        createdCount = created,
        skippedCount = skipped,
        duplicateCount = duplicates,
        failedCount = failed,
        messages = messages,
    )
}
