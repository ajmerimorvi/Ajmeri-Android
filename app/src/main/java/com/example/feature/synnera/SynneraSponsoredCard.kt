package com.example.feature.synnera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.delay

/**
 * Shared sponsored placement card used at the top of the Directory tab ("directory_banner")
 * and inline inside the Business list ("business_sponsored").
 */
@Composable
fun SynneraSponsoredCard(
    placement: SynneraPlacement,
    fallbackPlacementKey: String,
    currentLanguage: AppLanguage,
    onImpression: () -> Unit,
    onActionTap: (ResolvedSynneraDestination) -> Unit,
    onOpenBrandHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val creativeKey = placement.creativeKey(fallbackPlacementKey)

    // Record impression once per displayed creative, 500 ms after appearing on screen.
    LaunchedEffect(creativeKey, currentLanguage) {
        delay(500L)
        onImpression()
    }

    val imageUrl = placement.safeHttpsImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    val resolvedDestination = remember(placement.destinationType, placement.destinationValue) {
        resolveSynneraDestination(placement.destinationType, placement.destinationValue)
    }

    val buttonLabel = remember(placement.ctaLabel, resolvedDestination, strings) {
        val explicit = placement.ctaLabel?.trim()?.takeIf { it.isNotEmpty() }
        when {
            explicit != null -> explicit
            resolvedDestination is ResolvedSynneraDestination.BrandHub -> strings.synneraLearnMore
            resolvedDestination !is ResolvedSynneraDestination.None -> strings.synneraLearnMore
            else -> null
        }
    }

    val triggerAction = {
        onActionTap(resolvedDestination)
        executeSynneraDestination(
            context = context,
            destination = resolvedDestination,
            onOpenBrandHub = onOpenBrandHub,
        )
        Unit
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("synnera_sponsored_card_$fallbackPlacementKey"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (imageUrl != null && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = placement.imageAlt?.trim()?.takeIf { it.isNotEmpty() }
                        ?: placement.cleanTitle
                        ?: strings.synneraSponsoredLabel,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .testTag("synnera_sponsored_image_$fallbackPlacementKey"),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // "Sponsored" pill label
                Surface(
                    shape = CircleShape,
                    color = colorScheme.tertiaryContainer,
                    contentColor = colorScheme.onTertiaryContainer,
                    modifier = Modifier.testTag("synnera_sponsored_badge_$fallbackPlacementKey"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = strings.synneraSponsoredLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }

                placement.cleanTitle?.let { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                placement.cleanBody?.let { body ->
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (buttonLabel != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = triggerAction,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("synnera_sponsored_cta_$fallbackPlacementKey"),
                    ) {
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
