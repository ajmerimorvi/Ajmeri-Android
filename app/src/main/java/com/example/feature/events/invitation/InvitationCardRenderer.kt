package com.example.feature.events.invitation

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.graphics.fonts.FontStyle as PlatformFontStyle
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class InvitationTypefaces(
    val regular: Typeface,
    val medium: Typeface,
    val semiBold: Typeface,
    val bold: Typeface,
)

private fun loadCardTypefaces(context: Context, language: AppLanguage): InvitationTypefaces {
    fun buildWeighted(latinRes: Int, guRes: Int, weight: Int): Typeface {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val built = runCatching {
                val res = context.resources
                val guFont = PlatformFont.Builder(res, guRes)
                    .setWeight(weight)
                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                    .build()
                val latinFont = PlatformFont.Builder(res, latinRes)
                    .setWeight(weight)
                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                    .build()
                val primaryFamily = if (language == AppLanguage.GUJARATI) {
                    PlatformFontFamily.Builder(guFont).build()
                } else {
                    PlatformFontFamily.Builder(latinFont).build()
                }
                val fallbackFamily = if (language == AppLanguage.GUJARATI) {
                    PlatformFontFamily.Builder(latinFont).build()
                } else {
                    PlatformFontFamily.Builder(guFont).build()
                }
                Typeface.CustomFallbackBuilder(primaryFamily)
                    .addCustomFallback(fallbackFamily)
                    .setStyle(PlatformFontStyle(weight, PlatformFontStyle.FONT_SLANT_UPRIGHT))
                    .setSystemFallback("sans-serif")
                    .build()
            }.getOrNull()
            if (built != null) return built
        }
        // API 24-28: prioritize bundled Noto Sans Gujarati directly so Gujarati glyphs never break.
        return ResourcesCompat.getFont(context, guRes)
            ?: ResourcesCompat.getFont(context, latinRes)
            ?: Typeface.DEFAULT
    }

    return InvitationTypefaces(
        regular = buildWeighted(R.font.plus_jakarta_sans_regular, R.font.noto_sans_gujarati_regular, 400),
        medium = buildWeighted(R.font.plus_jakarta_sans_medium, R.font.noto_sans_gujarati_medium, 500),
        semiBold = buildWeighted(R.font.plus_jakarta_sans_semibold, R.font.noto_sans_gujarati_semibold, 600),
        bold = buildWeighted(R.font.plus_jakarta_sans_bold, R.font.noto_sans_gujarati_bold, 700),
    )
}

/**
 * Renders [InvitationCardData] onto an exact 1080 x 1350 ARGB_8888 Bitmap using a
 * 540 x 675 logical canvas scaled at 2x, shaped via Android StaticLayout + bundled
 * Noto Sans Gujarati so Gujarati conjuncts and matras stay crisp and unbroken.
 */
fun renderInvitationCardBitmap(
    context: Context,
    data: InvitationCardData,
): Bitmap {
    val bitmap = Bitmap.createBitmap(
        INVITATION_OUTPUT_WIDTH_PX,
        INVITATION_OUTPUT_HEIGHT_PX,
        Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(bitmap)
    canvas.scale(INVITATION_RENDER_SCALE.toFloat(), INVITATION_RENDER_SCALE.toFloat())

    val w = INVITATION_LOGICAL_WIDTH.toFloat()
    val h = INVITATION_LOGICAL_HEIGHT.toFloat()
    val template = data.template
    val typefaces = loadCardTypefaces(context, data.cardLanguage)

    // 1. Background gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, w, h,
            template.bgTopArgb,
            template.bgBottomArgb,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, w, h, bgPaint)

    // 2. Template-specific decorative pattern & inner frame
    when (template) {
        InvitationTemplate.ISLAMIC_GREEN_GOLD -> drawIslamicGreenArtwork(canvas, w, h, template)
        InvitationTemplate.MADINA_MAROON_CREAM -> drawMadinaMaroonArtwork(canvas, w, h, template)
        InvitationTemplate.ARABESQUE_NAVY_GOLD -> drawArabesqueNavyArtwork(canvas, w, h, template)
        InvitationTemplate.MASJID_IVORY_TEAL -> drawMasjidIvoryArtwork(canvas, w, h, template)
    }

    // 3. Content vertical flow inside safe padded frame
    val padX = 58f
    val maxWidth = (w - padX * 2f).toInt()
    val primaryColor = template.primaryTextArgb
    val secondaryColor = template.secondaryTextArgb
    val accentColor = template.accentArgb

    var y = when (template) {
        InvitationTemplate.MASJID_IVORY_TEAL -> 156f
        InvitationTemplate.MADINA_MAROON_CREAM -> 132f
        else -> 138f
    }

    // Small crescent / ornamental crest mark above greeting
    drawTopCrest(canvas, w / 2f, y - 28f, accentColor, template == InvitationTemplate.MASJID_IVORY_TEAL)

    // Greeting ("Assalamu Alaikum...")
    y = drawCenteredText(
        canvas = canvas,
        text = data.greeting,
        centerX = w / 2f,
        topY = y,
        width = maxWidth,
        textSizeSp = 15.5f,
        color = accentColor,
        typeface = typefaces.semiBold,
        maxLines = 2,
        lineSpacingMult = 1.28f,
    )
    y += 14f

    // Category pill (if present)
    data.categoryLabel?.takeIf { it.isNotBlank() }?.let { catLabel ->
        y = drawCategoryPill(
            canvas = canvas,
            label = catLabel,
            centerX = w / 2f,
            topY = y,
            textColor = if (template.isLightInner) template.accentArgb else template.bgTopArgb,
            bgColor = if (template.isLightInner) withAlpha(template.accentArgb, 0x22) else template.accentArgb,
            borderColor = template.accentArgb,
            typeface = typefaces.semiBold,
        )
        y += 18f
    }

    // Event Title (prominent, crisp)
    val titleMaxWidth = (w - padX * 2f - 8f).toInt()
    y = drawCenteredText(
        canvas = canvas,
        text = data.title,
        centerX = w / 2f,
        topY = y,
        width = titleMaxWidth,
        textSizeSp = if (data.title.length > 42) 23f else 27f,
        color = primaryColor,
        typeface = typefaces.bold,
        maxLines = 3,
        lineSpacingMult = 1.26f,
    )
    y += 16f

    // Ornamental divider
    drawOrnamentalDivider(canvas, w / 2f, y, 168f, accentColor)
    y += 22f

    // Date & Time
    data.dateTimeLine?.takeIf { it.isNotBlank() }?.let { dateLine ->
        val dateHeader = when (data.cardLanguage) {
            AppLanguage.GUJARATI -> "તારીખ અને સમય"
            AppLanguage.ENGLISH -> "DATE & TIME"
        }
        y = drawCenteredText(
            canvas = canvas,
            text = dateHeader,
            centerX = w / 2f,
            topY = y,
            width = maxWidth,
            textSizeSp = 10.5f,
            color = accentColor,
            typeface = typefaces.semiBold,
            maxLines = 1,
            letterSpacing = 0.14f,
        )
        y += 4f
        y = drawCenteredText(
            canvas = canvas,
            text = dateLine,
            centerX = w / 2f,
            topY = y,
            width = maxWidth,
            textSizeSp = 16f,
            color = primaryColor,
            typeface = typefaces.semiBold,
            maxLines = 2,
            lineSpacingMult = 1.28f,
        )
        y += 4f
    }

    // Optional Approximate Hijri date line
    data.hijriDateLine?.takeIf { it.isNotBlank() }?.let { hijri ->
        y = drawCenteredText(
            canvas = canvas,
            text = hijri,
            centerX = w / 2f,
            topY = y,
            width = maxWidth,
            textSizeSp = 13f,
            color = secondaryColor,
            typeface = typefaces.medium,
            maxLines = 1,
        )
        y += 10f
    } ?: run {
        y += 8f
    }

    // Venue & Address
    val venue = data.venue?.takeIf { it.isNotBlank() }
    val address = data.address?.takeIf { it.isNotBlank() }
    if (venue != null || address != null) {
        y += 6f
        val venueHeader = when (data.cardLanguage) {
            AppLanguage.GUJARATI -> "સ્થળ"
            AppLanguage.ENGLISH -> "VENUE"
        }
        y = drawCenteredText(
            canvas = canvas,
            text = venueHeader,
            centerX = w / 2f,
            topY = y,
            width = maxWidth,
            textSizeSp = 10.5f,
            color = accentColor,
            typeface = typefaces.semiBold,
            maxLines = 1,
            letterSpacing = 0.14f,
        )
        y += 4f
        if (venue != null) {
            y = drawCenteredText(
                canvas = canvas,
                text = venue,
                centerX = w / 2f,
                topY = y,
                width = maxWidth,
                textSizeSp = 15.5f,
                color = primaryColor,
                typeface = typefaces.semiBold,
                maxLines = 2,
                lineSpacingMult = 1.26f,
            )
            y += 3f
        }
        if (address != null && (venue == null || !address.equals(venue, ignoreCase = true))) {
            y = drawCenteredText(
                canvas = canvas,
                text = address,
                centerX = w / 2f,
                topY = y,
                width = (w - padX * 2f - 12f).toInt(),
                textSizeSp = 12.5f,
                color = secondaryColor,
                typeface = typefaces.regular,
                maxLines = 2,
                lineSpacingMult = 1.3f,
            )
        }
    }

    // Bottom anchor zone: Host name + footer ("Shared via Ajmeri Community App")
    val footerBottomY = h - 42f
    val footerTopY = footerBottomY - 22f

    val hostName = data.hostName?.takeIf { it.isNotBlank() }
    if (hostName != null) {
        val hostLabel = when (data.cardLanguage) {
            AppLanguage.GUJARATI -> if (data.isSolemn) "શોકાતુર પરિવાર / નિમંત્રક" else "આમંત્રક"
            AppLanguage.ENGLISH -> if (data.isSolemn) "WITH PRAYERS FROM" else "HOSTED BY"
        }
        val hostBlockTop = (maxOf(y + 18f, footerTopY - 78f)).coerceAtMost(footerTopY - 62f)
        drawThinRule(canvas, w / 2f, hostBlockTop - 10f, 110f, template.accentSoftArgb)
        val afterLabelY = drawCenteredText(
            canvas = canvas,
            text = hostLabel,
            centerX = w / 2f,
            topY = hostBlockTop,
            width = maxWidth,
            textSizeSp = 10.5f,
            color = accentColor,
            typeface = typefaces.semiBold,
            maxLines = 1,
            letterSpacing = 0.12f,
        )
        drawCenteredText(
            canvas = canvas,
            text = hostName,
            centerX = w / 2f,
            topY = afterLabelY + 4f,
            width = maxWidth,
            textSizeSp = 16.5f,
            color = primaryColor,
            typeface = typefaces.bold,
            maxLines = 2,
            lineSpacingMult = 1.2f,
        )
    }

    // Subtle divider + required footer
    drawThinRule(canvas, w / 2f, footerTopY - 8f, 220f, template.accentSoftArgb)
    drawCenteredText(
        canvas = canvas,
        text = data.footer,
        centerX = w / 2f,
        topY = footerTopY,
        width = (w - 80f).toInt(),
        textSizeSp = 11f,
        color = withAlpha(secondaryColor, 0xCC),
        typeface = typefaces.medium,
        maxLines = 1,
        letterSpacing = 0.04f,
    )

    return bitmap
}

private fun drawIslamicGreenArtwork(canvas: Canvas, w: Float, h: Float, t: InvitationTemplate) {
    // Subtle corner geometric glow
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(t.accentArgb, 0x16)
    }
    canvas.drawCircle(w / 2f, 120f, 190f, glow)

    // Double golden border frame
    val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        color = t.accentArgb
    }
    val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = withAlpha(t.accentArgb, 0x99)
    }
    canvas.drawRoundRect(RectF(20f, 20f, w - 20f, h - 20f), 18f, 18f, outer)
    canvas.drawRoundRect(RectF(30f, 30f, w - 30f, h - 30f), 12f, 12f, inner)

    // Top pointed Islamic arch crown
    val archPath = Path().apply {
        moveTo(86f, 126f)
        lineTo(86f, 94f)
        quadTo(86f, 52f, w / 2f, 38f)
        quadTo(w - 86f, 52f, w - 86f, 94f)
        lineTo(w - 86f, 126f)
    }
    canvas.drawPath(archPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = withAlpha(t.accentArgb, 0xB8)
    })

    // 8-point geometric stars in corners
    drawEightPointStar(canvas, 44f, 44f, 9f, t.accentArgb)
    drawEightPointStar(canvas, w - 44f, 44f, 9f, t.accentArgb)
    drawEightPointStar(canvas, 44f, h - 44f, 9f, t.accentArgb)
    drawEightPointStar(canvas, w - 44f, h - 44f, 9f, t.accentArgb)
}

private fun drawMadinaMaroonArtwork(canvas: Canvas, w: Float, h: Float, t: InvitationTemplate) {
    // Rich maroon outer frame holding warm cream parchment card
    val cardRect = RectF(28f, 28f, w - 28f, h - 28f)
    canvas.drawRoundRect(cardRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = t.innerSurfaceArgb
    })
    canvas.drawRoundRect(cardRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.6f
        color = t.accentArgb
    })
    canvas.drawRoundRect(RectF(39f, 39f, w - 39f, h - 39f), 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f
        color = withAlpha(t.accentArgb, 0xAA)
    })

    // Maroon arched crest banner at top of cream card
    val bannerPath = Path().apply {
        moveTo(150f, 39f)
        lineTo(w - 150f, 39f)
        lineTo(w - 150f, 64f)
        quadTo(w / 2f, 98f, 150f, 64f)
        close()
    }
    canvas.drawPath(bannerPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = t.bgTopArgb
    })
    canvas.drawPath(bannerPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = t.accentArgb
    })

    drawEightPointStar(canvas, w / 2f, 58f, 8f, t.accentArgb)
    drawEightPointStar(canvas, 54f, 54f, 7f, t.accentArgb)
    drawEightPointStar(canvas, w - 54f, 54f, 7f, t.accentArgb)
    drawEightPointStar(canvas, 54f, h - 54f, 7f, t.accentArgb)
    drawEightPointStar(canvas, w - 54f, h - 54f, 7f, t.accentArgb)
}

private fun drawArabesqueNavyArtwork(canvas: Canvas, w: Float, h: Float, t: InvitationTemplate) {
    // Subtle diamond lattice watermark across background
    val latticePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        color = withAlpha(t.accentArgb, 0x16)
    }
    val step = 54f
    var cx = 0f
    while (cx <= w + step) {
        canvas.drawLine(cx, 0f, cx - h * 0.5f, h, latticePaint)
        canvas.drawLine(cx, 0f, cx + h * 0.5f, h, latticePaint)
        cx += step
    }

    // Inner darker panel for high contrast readability
    canvas.drawRoundRect(
        RectF(34f, 34f, w - 34f, h - 34f),
        16f,
        16f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(t.innerSurfaceArgb, 0xD9) },
    )
    canvas.drawRoundRect(
        RectF(24f, 24f, w - 24f, h - 24f),
        20f,
        20f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = t.accentArgb
        },
    )
    canvas.drawRoundRect(
        RectF(34f, 34f, w - 34f, h - 34f),
        16f,
        16f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = withAlpha(t.accentArgb, 0x99)
        },
    )

    // Delicate double side diamonds at mid-height
    drawDiamond(canvas, 34f, h / 2f, 8f, t.accentArgb)
    drawDiamond(canvas, w - 34f, h / 2f, 8f, t.accentArgb)
    drawEightPointStar(canvas, 50f, 50f, 8f, t.accentArgb)
    drawEightPointStar(canvas, w - 50f, 50f, 8f, t.accentArgb)
    drawEightPointStar(canvas, 50f, h - 50f, 8f, t.accentArgb)
    drawEightPointStar(canvas, w - 50f, h - 50f, 8f, t.accentArgb)
}

private fun drawMasjidIvoryArtwork(canvas: Canvas, w: Float, h: Float, t: InvitationTemplate) {
    // Serene Masjid dome silhouette header in deep teal
    val domeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(t.accentArgb, 0x16)
    }
    val domeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = withAlpha(t.accentArgb, 0x66)
    }

    // Outer teal frame
    canvas.drawRoundRect(
        RectF(22f, 22f, w - 22f, h - 22f),
        18f,
        18f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = t.accentArgb
        },
    )
    canvas.drawRoundRect(
        RectF(32f, 32f, w - 32f, h - 32f),
        12f,
        12f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = withAlpha(t.accentArgb, 0x7A)
        },
    )

    // Top arched dome motif
    val domePath = Path().apply {
        moveTo(185f, 114f)
        lineTo(185f, 94f)
        quadTo(185f, 58f, w / 2f, 44f)
        quadTo(w - 185f, 58f, w - 185f, 94f)
        lineTo(w - 185f, 114f)
        close()
    }
    canvas.drawPath(domePath, domeFill)
    canvas.drawPath(domePath, domeStroke)

    // Minimal twin minaret lines flanking the dome
    val minaretPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(t.accentArgb, 0x26)
    }
    canvas.drawRoundRect(RectF(158f, 66f, 170f, 114f), 4f, 4f, minaretPaint)
    canvas.drawRoundRect(RectF(w - 170f, 66f, w - 158f, 114f), 4f, 4f, minaretPaint)
    canvas.drawLine(140f, 114f, w - 140f, 114f, domeStroke)

    // Calm corner dots
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = t.accentArgb }
    canvas.drawCircle(46f, 46f, 3f, dotPaint)
    canvas.drawCircle(w - 46f, 46f, 3f, dotPaint)
    canvas.drawCircle(46f, h - 46f, 3f, dotPaint)
    canvas.drawCircle(w - 46f, h - 46f, 3f, dotPaint)
}

private fun drawTopCrest(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    color: Int,
    quietStyle: Boolean,
) {
    if (quietStyle) {
        drawDiamond(canvas, cx, cy, 5.5f, color)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = withAlpha(color, 0x88)
            strokeWidth = 1.1f
        }
        canvas.drawLine(cx - 46f, cy, cx - 14f, cy, line)
        canvas.drawLine(cx + 14f, cy, cx + 46f, cy, line)
    } else {
        drawEightPointStar(canvas, cx, cy, 9f, color)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = withAlpha(color, 0x99)
            strokeWidth = 1.2f
        }
        canvas.drawLine(cx - 56f, cy, cx - 18f, cy, line)
        canvas.drawLine(cx + 18f, cy, cx + 56f, cy, line)
    }
}

private fun drawOrnamentalDivider(
    canvas: Canvas,
    cx: Float,
    y: Float,
    totalWidth: Float,
    color: Int,
) {
    val half = totalWidth / 2f
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = withAlpha(color, 0xAA)
        strokeWidth = 1.2f
    }
    canvas.drawLine(cx - half, y, cx - 12f, y, line)
    canvas.drawLine(cx + 12f, y, cx + half, y, line)
    drawDiamond(canvas, cx, y, 5f, color)
}

private fun drawThinRule(canvas: Canvas, cx: Float, y: Float, totalWidth: Float, color: Int) {
    val half = totalWidth / 2f
    canvas.drawLine(
        cx - half, y, cx + half, y,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 1f
        },
    )
}

private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
    val path = Path().apply {
        moveTo(cx, cy - radius)
        lineTo(cx + radius, cy)
        lineTo(cx, cy + radius)
        lineTo(cx - radius, cy)
        close()
    }
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
}

private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
    val path = Path()
    val innerRadius = radius * 0.48f
    for (i in 0 until 16) {
        val r = if (i % 2 == 0) radius else innerRadius
        val angle = (i * PI / 8.0) - (PI / 2.0)
        val px = cx + (cos(angle) * r).toFloat()
        val py = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
}

private fun drawCategoryPill(
    canvas: Canvas,
    label: String,
    centerX: Float,
    topY: Float,
    textColor: Int,
    bgColor: Int,
    borderColor: Int,
    typeface: Typeface,
): Float {
    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = textColor
        this.textSize = 12.5f
        this.typeface = typeface
    }
    val textWidth = tp.measureText(label)
    val pillPadH = 16f
    val pillHeight = 28f
    val rect = RectF(
        centerX - (textWidth / 2f) - pillPadH,
        topY,
        centerX + (textWidth / 2f) + pillPadH,
        topY + pillHeight,
    )
    canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
    })
    canvas.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = borderColor
    })
    val fm = tp.fontMetrics
    val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
    canvas.drawText(label, centerX - textWidth / 2f, baseline, tp)
    return rect.bottom
}

private fun drawCenteredText(
    canvas: Canvas,
    text: String,
    centerX: Float,
    topY: Float,
    width: Int,
    textSizeSp: Float,
    color: Int,
    typeface: Typeface,
    maxLines: Int,
    lineSpacingMult: Float = 1.2f,
    letterSpacing: Float = 0f,
): Float {
    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSizeSp
        this.typeface = typeface
        this.letterSpacing = letterSpacing
    }
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, width.coerceAtLeast(10))
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setIncludePad(true)
        .setLineSpacing(0f, lineSpacingMult)
        .setEllipsize(TextUtils.TruncateAt.END)
        .setMaxLines(maxLines)
        .build()

    canvas.save()
    canvas.translate(centerX - width / 2f, topY)
    layout.draw(canvas)
    canvas.restore()
    return topY + layout.height
}

private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or ((alpha and 0xFF) shl 24)

suspend fun writeInvitationPngToCache(
    context: Context,
    bitmap: Bitmap,
    eventId: String?,
): File = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    // Keep cache tidy
    dir.listFiles()
        ?.filter { it.name.startsWith("ajmeri_invitation_") }
        ?.sortedByDescending { it.lastModified() }
        ?.drop(4)
        ?.forEach { it.delete() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val safeId = eventId?.replace(Regex("[^a-zA-Z0-9_-]"), "")?.take(10).orEmpty()
    val name = if (safeId.isNotEmpty()) {
        "ajmeri_invitation_${safeId}_$stamp.png"
    } else {
        "ajmeri_invitation_$stamp.png"
    }
    val outFile = File(dir, name)
    FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        fos.flush()
    }
    outFile
}

fun shareInvitationPng(
    context: Context,
    file: File,
    caption: String,
    chooserTitle: String,
) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

/**
 * Saves the rendered PNG to Pictures/Ajmeri Community via MediaStore (API 29+, zero permissions).
 * Returns Result.success with display name when saved.
 */
suspend fun saveInvitationPngToMediaStore(
    context: Context,
    bitmap: Bitmap,
    displayName: String = "Ajmeri_Invitation_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png",
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Ajmeri Community")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create MediaStore entry.")
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IllegalStateException("PNG encoding failed.")
                }
                stream.flush()
            } ?: throw IllegalStateException("Could not open output stream.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
        displayName
    }
}

suspend fun writeInvitationPngToUri(
    context: Context,
    bitmap: Bitmap,
    targetUri: Uri,
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openOutputStream(targetUri)?.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IllegalStateException("PNG encoding failed.")
            }
            stream.flush()
        } ?: throw IllegalStateException("Could not open output stream.")
        Unit
    }
}
