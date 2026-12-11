package com.example.feature.synnera

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.ui.theme.LocalAjmeriExtendedColors
import kotlin.math.max
import kotlin.math.min

internal fun wcagContrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

internal fun accessibleOnAccentColor(background: Color): Color {
    val contrastWithWhite = wcagContrastRatio(Color.White, background)
    val contrastWithBlack = wcagContrastRatio(Color.Black, background)
    return if (contrastWithBlack > contrastWithWhite) Color.Black else Color.White
}

internal fun accessibleAccentOnSurface(
    accent: Color,
    surface: Color,
    fallback: Color,
    minContrast: Float = 3.5f,
): Color = if (wcagContrastRatio(accent, surface) >= minContrast) accent else fallback

private data class SynneraAccentPalette(
    val brandPrimary: Color,
    val brandGold: Color,
    val onBrandPrimary: Color,
    val taglineOnBrandPrimary: Color,
    val sectionAccentBar: Color,
    val accentForSurface: Color,
    val chipContainer: Color,
    val chipContent: Color,
)

@Composable
private fun rememberSynneraAccentPalette(brand: SynneraBrandInfo?): SynneraAccentPalette {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalAjmeriExtendedColors.current.isDark

    val fallbackPrimary = remember(colorScheme.primary) {
        parseSynneraHexColor(SynneraBrandInfo.DEFAULT_PRIMARY_HEX, colorScheme.primary)
    }
    val fallbackGold = remember(colorScheme.tertiary) {
        parseSynneraHexColor(SynneraBrandInfo.DEFAULT_GOLD_HEX, colorScheme.tertiary)
    }
    val brandPrimary = remember(brand?.primaryColor, fallbackPrimary) {
        parseSynneraHexColor(brand?.primaryColor, fallbackPrimary)
    }
    val brandGold = remember(brand?.goldColor, fallbackGold) {
        parseSynneraHexColor(brand?.goldColor, fallbackGold)
    }
    val onBrandPrimary = remember(brandPrimary) {
        accessibleOnAccentColor(brandPrimary)
    }
    val taglineOnBrandPrimary = remember(brandGold, brandPrimary, onBrandPrimary) {
        accessibleAccentOnSurface(
            accent = brandGold,
            surface = brandPrimary,
            fallback = onBrandPrimary,
            minContrast = 3.5f,
        )
    }
    val preferredSurfaceAccent = if (isDark) brandGold else brandPrimary
    val accentForSurface = remember(preferredSurfaceAccent, colorScheme.surfaceContainerLow, colorScheme.primary) {
        accessibleAccentOnSurface(
            accent = preferredSurfaceAccent,
            surface = colorScheme.surfaceContainerLow,
            fallback = colorScheme.primary,
            minContrast = 3.5f,
        )
    }
    val chipContent = remember(preferredSurfaceAccent, colorScheme.surfaceContainerLow, colorScheme.primary) {
        accessibleAccentOnSurface(
            accent = preferredSurfaceAccent,
            surface = colorScheme.surfaceContainerLow,
            fallback = colorScheme.primary,
            minContrast = 4.0f,
        )
    }
    val chipContainer = chipContent.copy(alpha = if (isDark) 0.18f else 0.12f)
    val sectionAccentBar = remember(brandGold, colorScheme.background, colorScheme.primary) {
        accessibleAccentOnSurface(
            accent = brandGold,
            surface = colorScheme.background,
            fallback = colorScheme.primary,
            minContrast = 2.0f,
        )
    }

    return SynneraAccentPalette(
        brandPrimary = brandPrimary,
        brandGold = brandGold,
        onBrandPrimary = onBrandPrimary,
        taglineOnBrandPrimary = taglineOnBrandPrimary,
        sectionAccentBar = sectionAccentBar,
        accentForSurface = accentForSurface,
        chipContainer = chipContainer,
        chipContent = chipContent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynneraBrandHubScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SynneraBrandHubViewModel = viewModel(),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val accent = rememberSynneraAccentPalette(uiState.hub?.brand)

    LaunchedEffect(currentLanguage) {
        viewModel.ensureLoaded(currentLanguage)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_synnera_brand_hub"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.hub?.brand?.resolvedName ?: "Synnera",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("brand_hub_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refresh(currentLanguage) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading && uiState.hub == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("brand_hub_loading"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = accent.accentForSurface)
                            Text(
                                text = strings.synneraBrandHubLoading,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                uiState.isUnavailable || uiState.hub == null -> {
                    BrandHubUnavailableView(
                        message = strings.synneraBrandHubUnavailable,
                        backLabel = strings.profileBackCd,
                        accent = accent,
                        onBackClick = onBackClick,
                    )
                }

                else -> {
                    val hub = uiState.hub!!
                    BrandHubLoadedContent(
                        hub = hub,
                        accent = accent,
                        currentLanguage = currentLanguage,
                        onOfferTap = { offer, dest ->
                            viewModel.recordOfferTap(
                                offer = offer,
                                language = currentLanguage,
                                resolvedDestination = dest,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHubUnavailableView(
    message: String,
    backLabel: String,
    accent: SynneraAccentPalette,
    onBackClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag("brand_hub_unavailable"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(accent.chipContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = accent.chipContent,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(
                onClick = onBackClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("brand_hub_unavailable_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(backLabel)
            }
        }
    }
}

@Composable
private fun BrandHubLoadedContent(
    hub: SynneraBrandHubResponse,
    accent: SynneraAccentPalette,
    currentLanguage: AppLanguage,
    onOfferTap: (SynneraOfferItem, ResolvedSynneraDestination) -> Unit,
) {
    val sections = remember(hub.sections) {
        hub.sections.orEmpty().filter { it.isEnabled }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Brand Hero Header
            BrandHubHeaderCard(
                brand = hub.brand,
                accent = accent,
            )

            // Render enabled sections in exact returned order
            sections.forEach { section ->
                when (section.normalizedType) {
                    "about" -> BrandHubAboutSection(section = section, accent = accent)
                    "products" -> BrandHubProductsSection(section = section, accent = accent)
                    "designs" -> BrandHubDesignsSection(section = section, accent = accent)
                    "offers" -> BrandHubOffersSection(
                        section = section,
                        accent = accent,
                        onOfferTap = onOfferTap,
                    )
                    "education" -> BrandHubEducationSection(section = section, accent = accent)
                    "brochures" -> BrandHubBrochuresSection(section = section, accent = accent)
                    "contact" -> BrandHubContactSection(section = section, accent = accent)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BrandHubHeaderCard(
    brand: SynneraBrandInfo?,
    accent: SynneraAccentPalette,
) {
    val title = brand?.resolvedName ?: "Synnera"
    val tagline = brand?.resolvedTagline ?: SynneraBrandInfo.DEFAULT_TAGLINE
    val legalName = brand?.legalName?.trim()?.takeIf { it.isNotEmpty() && !it.equals(title, ignoreCase = true) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_header"),
        shape = RoundedCornerShape(24.dp),
        color = accent.brandPrimary,
        border = BorderStroke(1.5.dp, accent.brandGold.copy(alpha = 0.65f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.brandPrimary,
                            accent.brandPrimary.copy(alpha = 0.86f),
                        ),
                    ),
                )
                .padding(horizontal = 22.dp, vertical = 24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accent.brandGold),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent.onBrandPrimary,
                )
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.taglineOnBrandPrimary,
                )
                if (legalName != null) {
                    Text(
                        text = legalName,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.onBrandPrimary.copy(alpha = 0.82f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHubSectionHeader(
    title: String?,
    accent: SynneraAccentPalette,
) {
    if (title.isNullOrBlank()) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 20.dp)
                .clip(CircleShape)
                .background(accent.sectionAccentBar),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun BrandHubAboutSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
) {
    val title = section.resolvedTitle
    val body = section.resolvedBody
    if (title == null && body == null) return
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_about"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandHubSectionHeader(title = title, accent = accent)
        if (body != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.padding(18.dp),
                )
            }
        }
    }
}

@Composable
private fun BrandHubProductsSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
) {
    val items = remember(section) {
        section.resolvedItemObjects().map { it.toProductItem() }
    }
    if (items.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_products"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = section.resolvedTitle, accent = accent)
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { product ->
                    BrandHubProductCard(
                        product = product,
                        accent = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BrandHubProductCard(
    product: SynneraProductItem,
    accent: SynneraAccentPalette,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageUrl = product.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    val destination = remember(product.productUrl) {
        resolveSynneraDestination("website", product.productUrl)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (imageUrl != null && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                product.category?.let { category ->
                    Surface(
                        shape = CircleShape,
                        color = accent.chipContainer,
                        contentColor = accent.chipContent,
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                product.name?.let { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                product.description?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (destination !is ResolvedSynneraDestination.None) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            executeSynneraDestination(
                                context = context,
                                destination = destination,
                                onOpenBrandHub = {},
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.brandPrimary,
                            contentColor = accent.onBrandPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                    ) {
                        Text(
                            text = strings.synneraDetails,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHubDesignsSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
) {
    val items = remember(section) {
        section.resolvedItemObjects().map { it.toDesignItem() }
    }
    if (items.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_designs"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = section.resolvedTitle, accent = accent)
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { design ->
                    BrandHubDesignCard(
                        design = design,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BrandHubDesignCard(
    design: SynneraDesignItem,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageUrl = design.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (imageUrl != null && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = design.title ?: design.caption,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                )
            }

            if (design.title != null || design.caption != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    design.title?.let { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    design.caption?.let { caption ->
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHubOffersSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
    onOfferTap: (SynneraOfferItem, ResolvedSynneraDestination) -> Unit,
) {
    val items = remember(section) {
        section.resolvedItemObjects().map { it.toOfferItem() }
    }
    if (items.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_offers"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = section.resolvedTitle, accent = accent)
        items.forEach { offer ->
            BrandHubOfferCard(
                offer = offer,
                accent = accent,
                onOfferTap = onOfferTap,
            )
        }
    }
}

@Composable
private fun BrandHubOfferCard(
    offer: SynneraOfferItem,
    accent: SynneraAccentPalette,
    onOfferTap: (SynneraOfferItem, ResolvedSynneraDestination) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageUrl = offer.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    val destination = remember(offer.destinationType, offer.destinationValue) {
        resolveSynneraDestination(offer.destinationType, offer.destinationValue)
    }

    val ctaLabel = offer.ctaLabel?.trim()?.takeIf { it.isNotEmpty() }
        ?: if (destination !is ResolvedSynneraDestination.None) strings.synneraLearnMore else null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, accent.brandGold.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (imageUrl != null && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = offer.title,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                offer.title?.let { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                }

                offer.body?.let { body ->
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                if (ctaLabel != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = {
                            onOfferTap(offer, destination)
                            executeSynneraDestination(
                                context = context,
                                destination = destination,
                                onOpenBrandHub = {},
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.brandPrimary,
                            contentColor = accent.onBrandPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelLarge,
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

@Composable
private fun BrandHubEducationSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
) {
    val items = remember(section) {
        section.resolvedItemObjects().map { it.toEducationItem() }
            .filter { it.title != null || it.body != null }
    }
    if (items.isEmpty()) return
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_education"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = section.resolvedTitle, accent = accent)
        items.forEach { item ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.title?.let { title ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = accent.accentForSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                    item.body?.let { body ->
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHubBrochuresSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
) {
    val items = remember(section) {
        section.resolvedItemObjects().map { it.toBrochureItem() }
            .filter { it.title != null || it.description != null }
    }
    if (items.isEmpty()) return

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_brochures"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = section.resolvedTitle, accent = accent)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { index, brochure ->
                    val destination = remember(brochure.fileUrl) {
                        resolveSynneraDestination("brochure", brochure.fileUrl)
                    }
                    val canOpen = destination !is ResolvedSynneraDestination.None

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (canOpen) {
                                    Modifier.clickable(role = Role.Button) {
                                        executeSynneraDestination(
                                            context = context,
                                            destination = destination,
                                            onOpenBrandHub = {},
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.chipContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (canOpen) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description,
                                contentDescription = null,
                                tint = accent.chipContent,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            brochure.title?.let { title ->
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            brochure.description?.let { desc ->
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (canOpen) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = strings.synneraOpenBrochureCd,
                                tint = accent.accentForSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrandHubContactSection(
    section: SynneraBrandHubSection,
    accent: SynneraAccentPalette,
) {
    val contact = remember(section) { section.resolvedContact() }
    val websiteDest = remember(contact.website) {
        resolveSynneraDestination("website", contact.website)
    }
    val whatsappDest = remember(contact.whatsapp) {
        resolveSynneraDestination("whatsapp", contact.whatsapp)
    }
    val phoneDest = remember(contact.phone) {
        resolveSynneraDestination("phone", contact.phone)
    }

    val hasWebsite = websiteDest !is ResolvedSynneraDestination.None
    val hasWhatsApp = whatsappDest !is ResolvedSynneraDestination.None
    val hasPhone = phoneDest !is ResolvedSynneraDestination.None
    val note = contact.note

    if (!hasWebsite && !hasWhatsApp && !hasPhone && note == null) return

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_contact"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = section.resolvedTitle, accent = accent)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (note != null) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                if (hasWebsite || hasWhatsApp || hasPhone) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (hasWebsite) {
                            Button(
                                onClick = {
                                    executeSynneraDestination(context, websiteDest) {}
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.brandPrimary,
                                    contentColor = accent.onBrandPrimary,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("brand_hub_contact_website"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.synneraContactWebsite)
                            }
                        }

                        if (hasWhatsApp) {
                            FilledTonalButton(
                                onClick = {
                                    executeSynneraDestination(context, whatsappDest) {}
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("brand_hub_contact_whatsapp"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.synneraContactWhatsApp)
                            }
                        }

                        if (hasPhone) {
                            OutlinedButton(
                                onClick = {
                                    executeSynneraDestination(context, phoneDest) {}
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("brand_hub_contact_phone"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Call,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.synneraContactCall)
                            }
                        }
                    }
                }
            }
        }
    }
}
