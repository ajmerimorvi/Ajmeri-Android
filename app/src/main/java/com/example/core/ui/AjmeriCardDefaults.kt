package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared high-contrast card defaults used across all feature screens so every card
 * is clearly defined in both Light and Dark themes without relying on color tint alone:
 * - pure white container ([MaterialTheme.colorScheme.surfaceContainerLowest]) in Light
 * - crisp 1 dp border in [MaterialTheme.colorScheme.outlineVariant] (no faded alpha)
 * - subtle 1 dp elevation
 */
object AjmeriCardDefaults {
    val TonalElevation: Dp = 1.dp

    @Composable
    fun containerColor(): Color = MaterialTheme.colorScheme.surfaceContainerLowest

    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
    ): CardColors = CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = contentColor,
    )

    @Composable
    fun border(color: Color = MaterialTheme.colorScheme.outlineVariant): BorderStroke =
        BorderStroke(1.dp, color)

    @Composable
    fun elevation(): CardElevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
}
