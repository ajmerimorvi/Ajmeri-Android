package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Collapses its vertical footprint smoothly in lockstep with a Material 3 TopAppBar's
 * [collapsedFraction] (0f = fully visible, 1f = fully scrolled away).
 */
@Composable
fun CollapsibleScrollAwayBox(
    collapsedFraction: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val fraction = collapsedFraction().coerceIn(0f, 1f)
                val visibleHeight = (placeable.height * (1f - fraction)).roundToInt().coerceAtLeast(0)
                layout(placeable.width, visibleHeight) {
                    if (visibleHeight > 0) {
                        val yOffset = -(placeable.height - visibleHeight)
                        placeable.placeRelative(0, yOffset)
                    }
                }
            },
    ) {
        content()
    }
}

/**
 * Compact search input designed for a 52 dp pinned search row while remaining accessible
 * and unclipped at large system font scales (1.3x+).
 */
@Composable
fun CompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    onClear: () -> Unit,
    onSearch: () -> Unit,
    testTag: String,
    clearButtonTestTag: String,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .heightIn(min = 42.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) {
                colorScheme.primary
            } else {
                colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .testTag(testTag),
                )
            }

            if (value.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClear)
                        .semantics { contentDescription = clearContentDescription }
                        .testTag(clearButtonTestTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Visually 40 dp rounded icon button wrapped in a guaranteed 48 dp touch target with optional
 * active highlight and count/dot badge.
 */
@Composable
fun CompactHeaderActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    badgeCount: Int = 0,
    showActiveDot: Boolean = false,
    badgeTestTag: String? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val highlighted = isActive || badgeCount > 0 || showActiveDot

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        BadgedBox(
            badge = {
                when {
                    badgeCount > 0 -> {
                        Badge(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                            modifier = if (badgeTestTag != null) Modifier.testTag(badgeTestTag) else Modifier,
                        ) {
                            Text(badgeCount.toString())
                        }
                    }
                    showActiveDot -> {
                        Badge(
                            containerColor = colorScheme.primary,
                            modifier = if (badgeTestTag != null) Modifier.testTag(badgeTestTag) else Modifier,
                        )
                    }
                }
            },
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (highlighted) {
                    colorScheme.primaryContainer
                } else {
                    colorScheme.surfaceContainerLow
                },
                contentColor = if (highlighted) {
                    colorScheme.onPrimaryContainer
                } else {
                    colorScheme.onSurface
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (highlighted) {
                        colorScheme.primary.copy(alpha = 0.4f)
                    } else {
                        colorScheme.outlineVariant.copy(alpha = 0.7f)
                    },
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Slim active-filter summary bar (32 dp nominal height, wrapContent-safe at large font scales)
 * shown only when one or more filters are active.
 */
@Composable
fun ActiveFiltersSummaryRow(
    summaryText: String,
    clearLabel: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    rowTestTag: String = "active_filters_summary_row",
    clearTestTag: String = "active_filters_clear_button",
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .padding(horizontal = 16.dp)
            .testTag(rowTestTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = summaryText,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onClear,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 32.dp)
                .testTag(clearTestTag),
        ) {
            Text(
                text = clearLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

/**
 * Compact 40 dp scrollable tab row for Trust and Admin sub-tabs, supporting optional badges
 * and scaling cleanly without clipping at large font sizes.
 */
data class CompactTabSpec(
    val title: String,
    val testTag: String,
    val badgeCount: Int = 0,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactScrollableTabRow(
    tabs: List<CompactTabSpec>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val safeIndex = selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))

    PrimaryScrollableTabRow(
        selectedTabIndex = safeIndex,
        edgePadding = 12.dp,
        containerColor = colorScheme.background,
        contentColor = colorScheme.primary,
        modifier = modifier,
    ) {
        tabs.forEachIndexed { index, spec ->
            val selected = index == safeIndex
            Tab(
                selected = selected,
                onClick = { onSelectIndex(index) },
                selectedContentColor = colorScheme.primary,
                unselectedContentColor = colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag(spec.testTag),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (spec.badgeCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                        ) {
                            Text(
                                text = if (spec.badgeCount > 99) "99+" else spec.badgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
