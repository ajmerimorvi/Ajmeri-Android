package com.example.feature.more

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.directory.dialIndianMobile
import com.example.feature.directory.openWhatsAppIndianMobile
import java.util.Locale

@Composable
internal fun TrustTrusteesTab(
    state: TrustTrusteesState,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current

    when {
        state.isLoading && state.items.isEmpty() -> {
            TrustLoadingView(modifier = modifier)
        }

        state.errorMessage != null && state.items.isEmpty() -> {
            Box(
                modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                CleanErrorBox(
                    title = strings.trustErrorTitle,
                    message = state.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("trust_trustees_error"),
                )
            }
        }

        state.items.isEmpty() -> {
            MoreStatusView(
                icon = Icons.Outlined.Groups,
                title = strings.trustTrusteesEmptyTitle,
                message = strings.trustTrusteesEmptyMessage,
                actionLabel = null,
                onAction = null,
                modifier = modifier,
            )
        }

        else -> {
            LazyColumn(
                modifier = modifier
                    .navigationBarsPadding()
                    .testTag("trust_trustees_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    items = state.items,
                    key = { index, model -> model.item.stableKey ?: "trustee_$index" },
                ) { index, model ->
                    TrusteeCard(
                        model = model,
                        currentLanguage = currentLanguage,
                        modifier = Modifier.testTag("trust_trustee_card_$index"),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrusteeCard(
    model: TrusteeDisplayModel,
    currentLanguage: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val item = model.item

    val name = item.displayName(currentLanguage)
    val role = item.displayRole(currentLanguage)
    val term = item.displayTerm(currentLanguage, strings.trustTrusteePresent)
    val phoneDigits = item.sanitizedPhoneDigits
    val formattedPhone = item.formattedPhone
    val photoUrl = model.resolvedPhotoUrl
    var imageFailed by remember(photoUrl) { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Skip photo completely if photo_path is empty or fails to load
                if (photoUrl != null && !imageFailed) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(photoUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true },
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                    )

                    if (role != null) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                        ) {
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }

                    if (term != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${strings.trustTrusteeTermLabel}: $term",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (formattedPhone != null) {
                        Text(
                            text = formattedPhone,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (phoneDigits != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = { dialIndianMobile(context, phoneDigits) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("trustee_call_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileCall)
                    }

                    Button(
                        onClick = { openWhatsAppIndianMobile(context, phoneDigits) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("trustee_whatsapp_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.profileWhatsApp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrustReportsTab(
    state: TrustReportsState,
    currentLanguage: AppLanguage,
    onRetry: () -> Unit,
    onOpenReport: (TrustReportItem, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    when {
        state.isLoading && state.items.isEmpty() -> {
            TrustLoadingView(modifier = modifier)
        }

        state.errorMessage != null && state.items.isEmpty() -> {
            Box(
                modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                CleanErrorBox(
                    title = strings.trustErrorTitle,
                    message = state.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.testTag("trust_reports_error"),
                )
            }
        }

        state.items.isEmpty() -> {
            MoreStatusView(
                icon = Icons.Outlined.Description,
                title = strings.trustReportsEmptyTitle,
                message = strings.trustReportsEmptyMessage,
                actionLabel = null,
                onAction = null,
                modifier = modifier,
            )
        }

        else -> {
            // Preserve descending financial_year ordering from query while grouping by financial_year
            val groupedReports = remember(state.items) {
                val map = LinkedHashMap<String, MutableList<TrustReportItem>>()
                state.items.forEach { report ->
                    val key = report.cleanFinancialYear ?: "—"
                    map.getOrPut(key) { mutableListOf() }.add(report)
                }
                map.entries.map { it.key to it.value.toList() }
            }

            LazyColumn(
                modifier = modifier
                    .navigationBarsPadding()
                    .testTag("trust_reports_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.openErrorMessage != null) {
                    item(key = "trust_reports_open_error") {
                        TrustErrorBanner(message = state.openErrorMessage, onRetry = null)
                    }
                }

                groupedReports.forEach { (fy, reports) ->
                    item(key = "fy_header_$fy") {
                        Text(
                            text = if (fy == "—") {
                                strings.trustTabReports
                            } else {
                                String.format(Locale.getDefault(), strings.trustReportsFinancialYearFormat, fy)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        )
                    }

                    itemsIndexed(
                        items = reports,
                        key = { index, report -> report.stableKey ?: "report_${fy}_$index" },
                    ) { index, report ->
                        val reportKey = report.stableKey ?: report.cleanFilePath
                        val isOpening = reportKey != null && state.openingReportKey == reportKey
                        TrustReportCard(
                            report = report,
                            currentLanguage = currentLanguage,
                            isOpening = isOpening,
                            enabled = state.openingReportKey == null && report.cleanFilePath != null,
                            onClick = {
                                onOpenReport(report) { signedUrl ->
                                    openSignedDocumentUrl(context, signedUrl)
                                }
                            },
                            modifier = Modifier.testTag("trust_report_card_${fy}_$index"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustReportCard(
    report: TrustReportItem,
    currentLanguage: AppLanguage,
    isOpening: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val title = report.displayTitle(currentLanguage)
    val reportType = report.cleanReportType

    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorScheme.primaryContainer.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )

                if (reportType != null) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = reportType,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                if (isOpening) {
                    Text(
                        text = strings.trustReportsOpening,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.primary,
                    )
                }
            }

            if (isOpening) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colorScheme.primary,
                )
            } else if (report.cleanFilePath != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun openSignedDocumentUrl(context: Context, url: String) {
    val trimmed = url.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
    runCatching { context.startActivity(intent) }
}
