package com.example.feature.tree

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private const val UTF8_BOM = "\uFEFF"
const val MAX_PDF_PAGE_SIDE_PX = 4000f

data class PdfPageGeometry(
    val pageWidth: Int,
    val pageHeight: Int,
    val drawScale: Float,
    val headerHeight: Float,
    val footerHeight: Float,
)

/**
 * Computes the PDF page dimensions matching the full tree layout plus header & footer,
 * proportionally scaled down if either side exceeds [maxSidePx] (4000 px).
 */
fun computePdfPageGeometry(
    worldWidth: Float,
    worldHeight: Float,
    headerHeight: Float = 88f,
    footerHeight: Float = 44f,
    maxSidePx: Float = MAX_PDF_PAGE_SIDE_PX,
): PdfPageGeometry {
    val contentW = max(worldWidth, 640f)
    val contentH = max(worldHeight, 240f) + headerHeight + footerHeight
    val scale = if (contentW > maxSidePx || contentH > maxSidePx) {
        min(maxSidePx / contentW, maxSidePx / contentH)
    } else {
        1f
    }
    val pageW = ceil(contentW * scale).toInt().coerceIn(1, maxSidePx.toInt())
    val pageH = ceil(contentH * scale).toInt().coerceIn(1, maxSidePx.toInt())
    return PdfPageGeometry(
        pageWidth = pageW,
        pageHeight = pageH,
        drawScale = scale,
        headerHeight = headerHeight,
        footerHeight = footerHeight,
    )
}

/**
 * RFC 4180 CSV field escaping.
 */
fun csvEscape(value: String): String {
    val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    if (!needsQuotes) return value
    return buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            if (ch == '"') append("\"\"") else append(ch)
        }
        append('"')
    }
}

/**
 * Builds a UTF-8 + BOM CSV spreadsheet for the current [OrganizedFamilyTree].
 */
fun buildTreeCsvString(
    tree: OrganizedFamilyTree,
    language: AppLanguage,
): String {
    val headers = listOf(
        "Generation",
        "Name (Gujarati)",
        "Name (English)",
        "Gender",
        "Born",
        "Died",
        "Status",
        "Father",
        "Mother",
        "Other parent",
        "Spouse",
        "Children",
        "Family",
    )
    return buildString {
        append(UTF8_BOM)
        append(headers.joinToString(",") { csvEscape(it) })
        append("\r\n")

        for (section in tree.sections) {
            val gen = section.normalizedDepth
            for (node in section.nodes) {
                val id = node.id?.trim()?.takeIf { it.isNotEmpty() }
                val parentNodes = if (id != null) {
                    tree.parentsOf[id].orEmpty().mapNotNull { tree.nodesById[it] }
                } else {
                    emptyList()
                }
                val fathers = parentNodes
                    .filter { it.gender?.trim()?.equals("male", ignoreCase = true) == true }
                    .map { it.displayName(language) }
                    .distinct()
                    .joinToString("; ")
                val mothers = parentNodes
                    .filter { it.gender?.trim()?.equals("female", ignoreCase = true) == true }
                    .map { it.displayName(language) }
                    .distinct()
                    .joinToString("; ")
                val otherParents = parentNodes
                    .filter {
                        val g = it.gender?.trim()
                        !g.equals("male", ignoreCase = true) && !g.equals("female", ignoreCase = true)
                    }
                    .map { it.displayName(language) }
                    .distinct()
                    .joinToString("; ")

                val spouses = if (id != null) {
                    tree.spousesOf[id].orEmpty()
                        .mapNotNull { tree.nodesById[it]?.displayName(language) }
                        .distinct()
                        .joinToString("; ")
                } else {
                    ""
                }

                val children = if (id != null) {
                    tree.childrenOf[id].orEmpty()
                        .mapNotNull { tree.nodesById[it]?.displayName(language) }
                        .distinct()
                        .joinToString("; ")
                } else {
                    ""
                }

                val isDeceased = node.isDeceased == true || node.deathYearText != null
                val status = if (isDeceased) "Deceased" else "Living / not recorded"
                val familyNames = extractFamilyAssociationNames(node.familyAssociations, language)
                    .joinToString("; ")

                val rowValues = listOf(
                    gen.toString(),
                    node.name?.trim().orEmpty(),
                    node.nameEn?.trim().orEmpty(),
                    node.gender?.trim().orEmpty(),
                    node.birthYearText.orEmpty(),
                    node.deathYearText.orEmpty(),
                    status,
                    fathers,
                    mothers,
                    otherParents,
                    spouses,
                    children,
                    familyNames,
                )
                append(rowValues.joinToString(",") { csvEscape(it) })
                append("\r\n")
            }
        }
    }
}

/**
 * Builds a UTF-8 + BOM CSV from arbitrary JSON object rows returned by
 * `export_community_tree_phase5`, preserving every key as a column header.
 */
fun buildCommunityCsvString(rows: List<JsonObject>): String {
    val columns = LinkedHashSet<String>()
    for (row in rows) {
        columns.addAll(row.keys)
    }
    val orderedCols = columns.toList()
    return buildString {
        append(UTF8_BOM)
        append(orderedCols.joinToString(",") { csvEscape(it) })
        append("\r\n")
        for (row in rows) {
            val line = orderedCols.joinToString(",") { key ->
                val raw = jsonElementToCsvText(row[key])
                csvEscape(raw)
            }
            append(line)
            append("\r\n")
        }
    }
}

private fun jsonElementToCsvText(element: JsonElement?): String = when (element) {
    null, is JsonNull -> ""
    is JsonPrimitive -> element.content
    is JsonArray -> element.mapNotNull { item ->
        val txt = jsonElementToCsvText(item).trim()
        txt.takeIf { it.isNotEmpty() }
    }.joinToString("; ")
    is JsonObject -> element.toString()
}

internal fun extractFamilyAssociationNames(
    element: JsonElement?,
    language: AppLanguage,
): List<String> {
    if (element == null || element is JsonNull) return emptyList()
    return when (element) {
        is JsonPrimitive -> element.content.trim().takeIf { it.isNotEmpty() }?.let(::listOf) ?: emptyList()
        is JsonObject -> extractSingleFamilyAssociation(element, language)?.let(::listOf) ?: emptyList()
        is JsonArray -> element.flatMap { extractFamilyAssociationNames(it, language) }.distinct()
    }
}

private fun extractSingleFamilyAssociation(obj: JsonObject, language: AppLanguage): String? {
    fun str(key: String): String? =
        (obj[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val gu = str("head_name_gu") ?: str("family_name_gu") ?: str("name_gu")
    val en = str("head_name_en") ?: str("family_name_en") ?: str("name_en")
    val preferred = when (language) {
        AppLanguage.GUJARATI -> gu ?: en
        AppLanguage.ENGLISH -> en ?: gu
    }
    val fallback = preferred ?: str("family_name") ?: str("head_name") ?: str("name") ?: str("label")
    val code = str("family_code")
    return when {
        fallback != null && code != null -> "$fallback ($code)"
        fallback != null -> fallback
        code != null -> code
        else -> null
    }
}

/**
 * Renders the full [FamilyTreeLayout] into a single-page PDF saved in app cache (`cache/exports/`).
 */
suspend fun exportTreePdfToCache(
    context: Context,
    layout: FamilyTreeLayout,
    rootName: String,
    rangeLabel: String,
    language: AppLanguage,
    meLabel: String,
    myPersonId: String?,
    titleFormat: String,
    footerText: String,
    avatarBitmaps: Map<String, Bitmap>,
): File = withContext(Dispatchers.IO) {
    val geometry = computePdfPageGeometry(
        worldWidth = layout.worldWidth,
        worldHeight = layout.worldHeight,
    )
    val contentW = max(layout.worldWidth, 640f)
    val contentH = max(layout.worldHeight, 240f) + geometry.headerHeight + geometry.footerHeight

    val document = PdfDocument()
    try {
        val pageInfo = PdfDocument.PageInfo.Builder(
            geometry.pageWidth,
            geometry.pageHeight,
            1,
        ).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)
        canvas.save()
        canvas.scale(geometry.drawScale, geometry.drawScale)

        val dateText = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val titleText = String.format(Locale.getDefault(), titleFormat, rootName)
        val subtitleText = "$dateText  •  $rangeLabel"

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 14f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1.5f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 12f
        }

        // Header
        canvas.drawText(titleText, 36f, 40f, titlePaint)
        canvas.drawText(subtitleText, 36f, 64f, subtitlePaint)
        canvas.drawLine(36f, geometry.headerHeight - 8f, contentW - 36f, geometry.headerHeight - 8f, dividerPaint)

        // Whole tree layout centered horizontally if narrower than minimum width
        val treeOffsetX = max(0f, (contentW - layout.worldWidth) / 2f)
        canvas.save()
        canvas.translate(treeOffsetX, geometry.headerHeight)
        drawFamilyTreeOnNativeCanvas(
            canvas = canvas,
            layout = layout,
            language = language,
            palette = TreeCanvasPalette.forPdfPrint(),
            meLabel = meLabel,
            myPersonId = myPersonId,
            focusedNodeId = null,
            avatarBitmaps = avatarBitmaps,
        )
        canvas.restore()

        // Footer
        val footerTopY = contentH - geometry.footerHeight
        canvas.drawLine(36f, footerTopY + 6f, contentW - 36f, footerTopY + 6f, dividerPaint)
        canvas.drawText(footerText, 36f, footerTopY + 28f, footerPaint)

        canvas.restore()
        document.finishPage(page)

        val outFile = createExportCacheFile(context, prefix = "family_tree", extension = "pdf")
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        outFile
    } finally {
        document.close()
    }
}

suspend fun exportCsvToCache(
    context: Context,
    prefix: String,
    csvContent: String,
): File = withContext(Dispatchers.IO) {
    val outFile = createExportCacheFile(context, prefix = prefix, extension = "csv")
    outFile.writeText(csvContent, Charsets.UTF_8)
    outFile
}

private fun createExportCacheFile(
    context: Context,
    prefix: String,
    extension: String,
): File {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    // Keep cache tidy: remove previous files older than the last few exports
    dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return File(dir, "${prefix}_${stamp}.$extension")
}

fun shareExportedFile(
    context: Context,
    file: File,
    mimeType: String,
    chooserTitle: String,
) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}
