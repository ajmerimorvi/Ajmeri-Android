package com.example

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.AjmeriDarkColorScheme
import com.example.ui.theme.AjmeriDarkExtendedColors
import com.example.ui.theme.AjmeriExtendedColors
import com.example.ui.theme.AjmeriLightColorScheme
import com.example.ui.theme.AjmeriLightExtendedColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

/**
 * Verifies WCAG 2.1 AA / AAA contrast ratios for both Light and Dark themes
 * across all required foreground/background, chip, border, and semantic pairs.
 */
class ThemeContrastTest {

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = foreground.luminance().toDouble()
        val l2 = background.luminance().toDouble()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrastAtLeast(
        themeName: String,
        pairName: String,
        foreground: Color,
        background: Color,
        minRatio: Double,
    ) {
        val actual = contrastRatio(foreground, background)
        assertTrue(
            "[$themeName] $pairName contrast ratio %.2f:1 is below required %.1f:1".format(
                actual,
                minRatio,
            ),
            actual >= minRatio,
        )
    }

    private fun verifyScheme(
        themeName: String,
        scheme: ColorScheme,
        extended: AjmeriExtendedColors,
    ) {
        // Core body & secondary text (>= 7:1 AAA)
        assertContrastAtLeast(themeName, "onSurface on surface", scheme.onSurface, scheme.surface, 7.0)
        assertContrastAtLeast(themeName, "onSurface on surfaceContainerLowest", scheme.onSurface, scheme.surfaceContainerLowest, 7.0)
        assertContrastAtLeast(themeName, "onSurfaceVariant on surface", scheme.onSurfaceVariant, scheme.surface, 7.0)
        assertContrastAtLeast(themeName, "onSurfaceVariant on surfaceContainerLowest", scheme.onSurfaceVariant, scheme.surfaceContainerLowest, 7.0)

        // Container chip & banner text (>= 7:1 AAA)
        assertContrastAtLeast(themeName, "onPrimaryContainer on primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer, 7.0)
        assertContrastAtLeast(themeName, "onSecondaryContainer on secondaryContainer", scheme.onSecondaryContainer, scheme.secondaryContainer, 7.0)
        assertContrastAtLeast(themeName, "onErrorContainer on errorContainer", scheme.onErrorContainer, scheme.errorContainer, 7.0)

        // Interactive accents & icons on cards (>= 4.5:1 AA)
        assertContrastAtLeast(themeName, "primary on surfaceContainerLowest", scheme.primary, scheme.surfaceContainerLowest, 4.5)
        assertContrastAtLeast(themeName, "error on surfaceContainerLowest", scheme.error, scheme.surfaceContainerLowest, 4.5)
        assertContrastAtLeast(themeName, "outline on surface", scheme.outline, scheme.surface, 4.5)

        // Borders & dividers (>= 3:1 UI component contrast)
        assertContrastAtLeast(themeName, "outlineVariant on surface", scheme.outlineVariant, scheme.surface, 3.0)
        assertContrastAtLeast(themeName, "outlineVariant on surfaceContainerLowest", scheme.outlineVariant, scheme.surfaceContainerLowest, 3.0)

        // Financial credit & debit semantics on white/dark cards (>= 7:1)
        assertContrastAtLeast(themeName, "credit on surfaceContainerLowest", extended.credit, scheme.surfaceContainerLowest, 7.0)
        assertContrastAtLeast(themeName, "debit on surfaceContainerLowest", extended.debit, scheme.surfaceContainerLowest, 7.0)
        assertContrastAtLeast(themeName, "onCreditContainer on creditContainer", extended.onCreditContainer, extended.creditContainer, 7.0)
    }

    @Test
    fun lightColorSchemeMeetsWcagContrastTargets() {
        verifyScheme("Light", AjmeriLightColorScheme, AjmeriLightExtendedColors)
    }

    @Test
    fun darkColorSchemeMeetsWcagContrastTargets() {
        verifyScheme("Dark", AjmeriDarkColorScheme, AjmeriDarkExtendedColors)
    }
}
