package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font as PlatformFont
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.graphics.fonts.FontStyle as PlatformFontStyle
import android.os.Build
import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R

/**
 * Custom [AndroidFont] that pairs a bundled Latin static font weight with the matching
 * bundled Noto Sans Gujarati static weight via [Typeface.CustomFallbackBuilder] on API 29+.
 * On API 24-28 it loads the static Latin weight directly and relies on the system Gujarati fallback.
 */
private class BilingualWeightedFont(
    @FontRes val latinResId: Int,
    @FontRes val gujaratiResId: Int,
    override val weight: FontWeight,
    override val style: FontStyle = FontStyle.Normal,
) : AndroidFont(
    loadingStrategy = FontLoadingStrategy.Blocking,
    typefaceLoader = BilingualFontLoader,
    variationSettings = FontVariation.Settings(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BilingualWeightedFont) return false
        return latinResId == other.latinResId &&
            gujaratiResId == other.gujaratiResId &&
            weight == other.weight &&
            style == other.style
    }

    override fun hashCode(): Int {
        var result = latinResId
        result = 31 * result + gujaratiResId
        result = 31 * result + weight.hashCode()
        result = 31 * result + style.hashCode()
        return result
    }
}

private object BilingualFontLoader : AndroidFont.TypefaceLoader {
    override fun loadBlocking(context: Context, font: AndroidFont): Typeface? {
        val bilingual = font as? BilingualWeightedFont ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return runCatching {
                val res = context.resources
                val latinPlatformFont = PlatformFont.Builder(res, bilingual.latinResId)
                    .setWeight(bilingual.weight.weight)
                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                    .build()
                val gujaratiPlatformFont = PlatformFont.Builder(res, bilingual.gujaratiResId)
                    .setWeight(bilingual.weight.weight)
                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                    .build()
                val latinFamily = PlatformFontFamily.Builder(latinPlatformFont).build()
                val gujaratiFamily = PlatformFontFamily.Builder(gujaratiPlatformFont).build()
                Typeface.CustomFallbackBuilder(latinFamily)
                    .addCustomFallback(gujaratiFamily)
                    .setStyle(PlatformFontStyle(bilingual.weight.weight, PlatformFontStyle.FONT_SLANT_UPRIGHT))
                    .setSystemFallback("sans-serif")
                    .build()
            }.getOrNull() ?: ResourcesCompat.getFont(context, bilingual.latinResId)
        }
        return runCatching {
            ResourcesCompat.getFont(context, bilingual.latinResId)
        }.getOrNull()
    }

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface? =
        loadBlocking(context, font)
}

/**
 * Display/heading font family: Outfit at weights 600 & 700 with Noto Sans Gujarati fallback
 * at matching weights so large Gujarati headings share the exact same crisp visual weight.
 */
val DisplayFontFamily = FontFamily(
    BilingualWeightedFont(
        latinResId = R.font.outfit_semibold,
        gujaratiResId = R.font.noto_sans_gujarati_semibold,
        weight = FontWeight.SemiBold,
    ),
    BilingualWeightedFont(
        latinResId = R.font.outfit_bold,
        gujaratiResId = R.font.noto_sans_gujarati_bold,
        weight = FontWeight.Bold,
    ),
)

/**
 * Primary UI & body font family: Plus Jakarta Sans (400, 500, 600, 700) paired with
 * Noto Sans Gujarati (400, 500, 600, 700) as script fallback across all weights.
 */
val BodyFontFamily = FontFamily(
    BilingualWeightedFont(
        latinResId = R.font.plus_jakarta_sans_regular,
        gujaratiResId = R.font.noto_sans_gujarati_regular,
        weight = FontWeight.Normal,
    ),
    BilingualWeightedFont(
        latinResId = R.font.plus_jakarta_sans_medium,
        gujaratiResId = R.font.noto_sans_gujarati_medium,
        weight = FontWeight.Medium,
    ),
    BilingualWeightedFont(
        latinResId = R.font.plus_jakarta_sans_semibold,
        gujaratiResId = R.font.noto_sans_gujarati_semibold,
        weight = FontWeight.SemiBold,
    ),
    BilingualWeightedFont(
        latinResId = R.font.plus_jakarta_sans_bold,
        gujaratiResId = R.font.noto_sans_gujarati_bold,
        weight = FontWeight.Bold,
    ),
)

val AjmeriTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 66.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 54.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp,
    ),
)
