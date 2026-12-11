package com.example.feature.tree

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import com.example.core.preferences.AppLanguage
import kotlin.math.min

data class TreeCanvasPalette(
    val background: Int,
    val cardBg: Int,
    val cardBorder: Int,
    val rootCardBg: Int,
    val rootBorder: Int,
    val focusedCardBg: Int,
    val focusedBorder: Int,
    val avatarBg: Int,
    val avatarText: Int,
    val rootAvatarBg: Int,
    val rootAvatarText: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val rootPrimaryText: Int,
    val rootSecondaryText: Int,
    val focusedPrimaryText: Int,
    val focusedSecondaryText: Int,
    val edgeColor: Int,
    val spouseEdgeColor: Int,
    val meBadgeBg: Int,
    val meBadgeText: Int,
    val shadowColor: Int,
) {
    companion object {
        fun fromColorScheme(cs: ColorScheme): TreeCanvasPalette = TreeCanvasPalette(
            background = cs.background.toArgb(),
            cardBg = cs.surfaceContainerLow.toArgb(),
            cardBorder = cs.outlineVariant.toArgb(),
            rootCardBg = cs.primaryContainer.toArgb(),
            rootBorder = cs.primary.toArgb(),
            focusedCardBg = cs.secondaryContainer.toArgb(),
            focusedBorder = cs.secondary.toArgb(),
            avatarBg = cs.primaryContainer.toArgb(),
            avatarText = cs.onPrimaryContainer.toArgb(),
            rootAvatarBg = cs.primary.toArgb(),
            rootAvatarText = cs.onPrimary.toArgb(),
            primaryText = cs.onSurface.toArgb(),
            secondaryText = cs.onSurfaceVariant.toArgb(),
            rootPrimaryText = cs.onPrimaryContainer.toArgb(),
            rootSecondaryText = cs.onPrimaryContainer.copy(alpha = 0.78f).toArgb(),
            focusedPrimaryText = cs.onSecondaryContainer.toArgb(),
            focusedSecondaryText = cs.onSecondaryContainer.copy(alpha = 0.78f).toArgb(),
            edgeColor = cs.outline.toArgb(),
            spouseEdgeColor = cs.primary.toArgb(),
            meBadgeBg = cs.tertiary.toArgb(),
            meBadgeText = cs.onTertiary.toArgb(),
            shadowColor = cs.scrim.copy(alpha = 0.14f).toArgb(),
        )

        fun forPdfPrint(): TreeCanvasPalette = TreeCanvasPalette(
            background = Color.WHITE,
            cardBg = Color.rgb(248, 250, 252),
            cardBorder = Color.rgb(203, 213, 225),
            rootCardBg = Color.rgb(224, 242, 254),
            rootBorder = Color.rgb(3, 105, 161),
            focusedCardBg = Color.rgb(240, 253, 244),
            focusedBorder = Color.rgb(21, 128, 61),
            avatarBg = Color.rgb(226, 232, 240),
            avatarText = Color.rgb(15, 23, 42),
            rootAvatarBg = Color.rgb(3, 105, 161),
            rootAvatarText = Color.WHITE,
            primaryText = Color.rgb(15, 23, 42),
            secondaryText = Color.rgb(71, 85, 105),
            rootPrimaryText = Color.rgb(15, 23, 42),
            rootSecondaryText = Color.rgb(51, 65, 85),
            focusedPrimaryText = Color.rgb(15, 23, 42),
            focusedSecondaryText = Color.rgb(51, 65, 85),
            edgeColor = Color.rgb(100, 116, 139),
            spouseEdgeColor = Color.rgb(3, 105, 161),
            meBadgeBg = Color.rgb(180, 83, 9),
            meBadgeText = Color.WHITE,
            shadowColor = Color.argb(18, 0, 0, 0),
        )
    }
}

/**
 * Shared renderer for drawing a laid-out [FamilyTreeLayout] onto any Android [Canvas]
 * (both Compose Canvas via `nativeCanvas` and `PdfDocument` pages).
 */
fun drawFamilyTreeOnNativeCanvas(
    canvas: Canvas,
    layout: FamilyTreeLayout,
    language: AppLanguage,
    palette: TreeCanvasPalette,
    meLabel: String,
    myPersonId: String?,
    focusedNodeId: String?,
    avatarBitmaps: Map<String, Bitmap>,
) {
    // 1. Parent-to-child orthogonal elbow connectors
    val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.edgeColor
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        pathEffect = CornerPathEffect(10f)
    }
    val anchorDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.edgeColor
        style = Paint.Style.FILL
    }
    val edgePath = Path()
    for (conn in layout.parentChildConnectors) {
        edgePath.reset()
        edgePath.moveTo(conn.parentAnchor.x, conn.parentAnchor.y)
        if (conn.isHorizontalFlow) {
            edgePath.lineTo(conn.busCoord, conn.parentAnchor.y)
            edgePath.lineTo(conn.busCoord, conn.childAnchor.y)
            edgePath.lineTo(conn.childAnchor.x, conn.childAnchor.y)
        } else {
            edgePath.lineTo(conn.parentAnchor.x, conn.busCoord)
            edgePath.lineTo(conn.childAnchor.x, conn.busCoord)
            edgePath.lineTo(conn.childAnchor.x, conn.childAnchor.y)
        }
        canvas.drawPath(edgePath, edgePaint)
        canvas.drawCircle(conn.childAnchor.x, conn.childAnchor.y, 3.2f, anchorDotPaint)
    }

    // 2. Spouse double-line connectors
    val spousePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.spouseEdgeColor
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
    }
    val spouseMidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.spouseEdgeColor
        style = Paint.Style.FILL
    }
    val doubleOffset = 2.6f
    for (spouse in layout.spouseConnectors) {
        if (spouse.isHorizontalLink) {
            canvas.drawLine(
                spouse.start.x,
                spouse.start.y - doubleOffset,
                spouse.end.x,
                spouse.end.y - doubleOffset,
                spousePaint,
            )
            canvas.drawLine(
                spouse.start.x,
                spouse.start.y + doubleOffset,
                spouse.end.x,
                spouse.end.y + doubleOffset,
                spousePaint,
            )
        } else {
            canvas.drawLine(
                spouse.start.x - doubleOffset,
                spouse.start.y,
                spouse.end.x - doubleOffset,
                spouse.end.y,
                spousePaint,
            )
            canvas.drawLine(
                spouse.start.x + doubleOffset,
                spouse.start.y,
                spouse.end.x + doubleOffset,
                spouse.end.y,
                spousePaint,
            )
        }
        canvas.drawCircle(spouse.mid.x, spouse.mid.y, 3.5f, spouseMidPaint)
    }

    // 3. Person cards
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.shadowColor
        style = Paint.Style.FILL
    }
    val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    val avatarFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    val avatarTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 16.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val nameTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.primaryText
        textSize = 13.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val yearsTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.secondaryText
        textSize = 11f
    }
    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.meBadgeBg
        style = Paint.Style.FILL
    }
    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.meBadgeText
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val cornerRadius = 16f
    val cardRectF = RectF()
    val shadowRectF = RectF()
    val clipPath = Path()
    val avatarDst = RectF()
    val avatarSrc = Rect()
    val badgeRect = RectF()

    val cleanMyId = myPersonId?.trim()?.takeIf { it.isNotEmpty() }

    for (placed in layout.nodes) {
        val r = placed.rect
        val isRoot = placed.isRoot
        val isFocused = !focusedNodeId.isNullOrBlank() && placed.id == focusedNodeId
        val isMe = cleanMyId != null && placed.id == cleanMyId

        // Soft shadow
        shadowRectF.set(r.left + 1.5f, r.top + 3f, r.right + 1.5f, r.bottom + 3f)
        canvas.drawRoundRect(shadowRectF, cornerRadius, cornerRadius, shadowPaint)

        // Card fill & border
        cardRectF.set(r.left, r.top, r.right, r.bottom)
        cardFillPaint.color = when {
            isRoot -> palette.rootCardBg
            isFocused -> palette.focusedCardBg
            else -> palette.cardBg
        }
        canvas.drawRoundRect(cardRectF, cornerRadius, cornerRadius, cardFillPaint)

        cardStrokePaint.color = when {
            isRoot -> palette.rootBorder
            isFocused -> palette.focusedBorder
            else -> palette.cardBorder
        }
        cardStrokePaint.strokeWidth = when {
            isRoot -> 2.6f
            isFocused -> 2.4f
            else -> 1.2f
        }
        canvas.drawRoundRect(cardRectF, cornerRadius, cornerRadius, cardStrokePaint)

        // Avatar circle
        val avatarRadius = 21f
        val avatarCx = r.left + 12f + avatarRadius
        val avatarCy = r.centerY
        val bmp = avatarBitmaps[placed.id]
        if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
            avatarDst.set(
                avatarCx - avatarRadius,
                avatarCy - avatarRadius,
                avatarCx + avatarRadius,
                avatarCy + avatarRadius,
            )
            // Center-crop square from source bitmap
            val side = min(bmp.width, bmp.height)
            val sx = (bmp.width - side) / 2
            val sy = (bmp.height - side) / 2
            avatarSrc.set(sx, sy, sx + side, sy + side)

            clipPath.reset()
            clipPath.addCircle(avatarCx, avatarCy, avatarRadius, Path.Direction.CW)
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(bmp, avatarSrc, avatarDst, bitmapPaint)
            canvas.restore()
        } else {
            avatarFillPaint.color = if (isRoot) palette.rootAvatarBg else palette.avatarBg
            canvas.drawCircle(avatarCx, avatarCy, avatarRadius, avatarFillPaint)
            avatarTextPaint.color = if (isRoot) palette.rootAvatarText else palette.avatarText
            val initial = placed.node.avatarInitial(language)
            val fm = avatarTextPaint.fontMetrics
            val baseline = avatarCy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(initial, avatarCx, baseline, avatarTextPaint)
        }

        // Name + years (ensure container-matched contrast on root and focused cards)
        nameTextPaint.color = when {
            isRoot -> palette.rootPrimaryText
            isFocused -> palette.focusedPrimaryText
            else -> palette.primaryText
        }
        yearsTextPaint.color = when {
            isRoot -> palette.rootSecondaryText
            isFocused -> palette.focusedSecondaryText
            else -> palette.secondaryText
        }
        val textLeft = r.left + 62f
        val textRightPadding = if (isMe) 42f else 10f
        val availableTextWidth = (r.right - textLeft - textRightPadding).toInt().coerceAtLeast(44)
        val displayName = placed.node.displayName(language)

        val nameLayout = StaticLayout.Builder
            .obtain(displayName, 0, displayName.length, nameTextPaint, availableTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()

        val years = placed.node.yearsLabel
        val yearsHeight = if (years != null) 16f else 0f
        val totalTextHeight = nameLayout.height + yearsHeight
        val textStartY = r.centerY - totalTextHeight / 2f

        canvas.save()
        canvas.translate(textLeft, textStartY)
        nameLayout.draw(canvas)
        canvas.restore()

        if (years != null) {
            val yearsY = textStartY + nameLayout.height + 13f
            val maxYearsWidth = (r.right - textLeft - 10f).coerceAtLeast(40f)
            val clippedYears = TextUtils.ellipsize(
                years,
                TextPaint(yearsTextPaint),
                maxYearsWidth,
                TextUtils.TruncateAt.END,
            ).toString()
            canvas.drawText(clippedYears, textLeft, yearsY, yearsTextPaint)
        }

        // "Me" badge in top-right corner
        if (isMe) {
            val labelWidth = badgeTextPaint.measureText(meLabel)
            val pillW = (labelWidth + 14f).coerceAtLeast(28f)
            val pillH = 18f
            badgeRect.set(
                r.right - pillW - 7f,
                r.top + 7f,
                r.right - 7f,
                r.top + 7f + pillH,
            )
            canvas.drawRoundRect(badgeRect, pillH / 2f, pillH / 2f, badgeBgPaint)
            val fm = badgeTextPaint.fontMetrics
            val badgeBaseline = badgeRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(meLabel, badgeRect.centerX(), badgeBaseline, badgeTextPaint)
        }
    }
}
