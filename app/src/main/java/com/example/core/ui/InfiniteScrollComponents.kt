package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Reusable automatic pagination trigger for any [LazyListState].
 *
 * Fires [onLoadMore] automatically when:
 * - [enabled] is true (`hasMore && !isLoadingInitial && !isLoadingMore`), AND
 * - the last visible item is within [buffer] items of the end OR all items currently fit on screen.
 *
 * When [hasError] is true (a load-more error is currently visible), automatic retries are paused
 * so failures never loop. A retry runs only when the user taps Retry or scrolls up away from the
 * bottom zone and scrolls back down again.
 */
@Composable
fun LoadMoreOnScroll(
    listState: LazyListState,
    enabled: Boolean,
    onLoadMore: () -> Unit,
    buffer: Int = 6,
    hasError: Boolean = false,
) {
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHasError by rememberUpdatedState(hasError)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val currentBuffer by rememberUpdatedState(buffer.coerceAtLeast(1))

    LaunchedEffect(listState) {
        var scrolledAwayDuringError = false

        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            val lastVisibleIndex = visibleItems.lastOrNull()?.index ?: -1
            val nearBottom = totalItems > 0 && (
                visibleItems.size >= totalItems ||
                    lastVisibleIndex >= totalItems - 1 - currentBuffer
                )
            Triple(nearBottom, currentEnabled, currentHasError)
        }
            .distinctUntilChanged()
            .collect { (nearBottom, isEnabled, isError) ->
                if (!isError) {
                    scrolledAwayDuringError = false
                    if (nearBottom && isEnabled) {
                        currentOnLoadMore()
                    }
                } else {
                    if (!nearBottom) {
                        scrolledAwayDuringError = true
                    } else if (scrolledAwayDuringError && isEnabled) {
                        scrolledAwayDuringError = false
                        currentOnLoadMore()
                    }
                }
            }
    }
}

/**
 * Shared footer for paginated lists:
 * - While the next page is loading: a centered 32 dp spinner in a 56 dp-high box.
 * - If loading the next page failed: a slim error row with clean error text and a Retry button.
 * - Otherwise (including when no more pages remain): renders nothing.
 */
@Composable
fun PaginationFooter(
    isLoadingMore: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loadingTestTag: String = "pagination_loading_footer",
    errorTestTag: String = "pagination_error_footer",
    retryTestTag: String = "pagination_retry_button",
) {
    val colorScheme = MaterialTheme.colorScheme
    val strings = LocalAppStrings.current

    when {
        isLoadingMore -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(vertical = 12.dp)
                    .testTag(loadingTestTag),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    strokeWidth = 3.dp,
                )
            }
        }

        !errorMessage.isNullOrBlank() -> {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag(errorTestTag),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.errorContainer,
                contentColor = colorScheme.onErrorContainer,
                border = BorderStroke(1.dp, colorScheme.error),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onErrorContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colorScheme.error,
                            contentColor = colorScheme.onError,
                        ),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag(retryTestTag),
                    ) {
                        Text(
                            text = strings.directoryRetry,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
