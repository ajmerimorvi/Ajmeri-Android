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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
import com.example.core.i18n.CompactLanguageToggleButton
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.AjmeriCardDefaults
import com.example.core.ui.FullScreenImageViewer
import com.example.core.ui.HeaderProfileButton
import com.example.ui.theme.LocalAjmeriExtendedColors
import kotlinx.coroutines.launch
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
    val onBrandGold: Color,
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
    val onBrandGold = remember(brandGold) {
        accessibleOnAccentColor(brandGold)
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
        onBrandGold = onBrandGold,
        taglineOnBrandPrimary = taglineOnBrandPrimary,
        sectionAccentBar = sectionAccentBar,
        accentForSurface = accentForSurface,
        chipContainer = colorScheme.secondaryContainer,
        chipContent = colorScheme.onSecondaryContainer,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynneraBrandHubScreen(
    currentLanguage: AppLanguage,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    isSignedIn: Boolean = false,
    onSelectLanguage: ((AppLanguage) -> Unit)? = null,
    onOpenLogin: () -> Unit = {},
    onOpenMyProfile: () -> Unit = {},
    onSignOut: () -> Unit = {},
    viewModel: SynneraBrandHubViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val accent = rememberSynneraAccentPalette(uiState.hub?.brand)
    var selectedProduct by remember { mutableStateOf<SynneraProductItem?>(null) }

    LaunchedEffect(currentLanguage) {
        selectedProduct = null
        viewModel.ensureLoaded(currentLanguage)
    }

    val activeProduct = selectedProduct
    if (activeProduct != null) {
        SynneraProductDetailScreen(
            product = activeProduct,
            accent = accent,
            onBackClick = { selectedProduct = null },
            modifier = modifier,
        )
        return
    }

    BackHandler(enabled = showBackButton, onBack = onBackClick)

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
                    if (showBackButton) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("brand_hub_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.profileBackCd,
                            )
                        }
                    }
                },
                actions = {
                    if (!showBackButton && onSelectLanguage != null) {
                        CompactLanguageToggleButton(
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                        )
                    }
                    if (!showBackButton) {
                        HeaderProfileButton(
                            isSignedIn = isSignedIn,
                            onOpenLogin = onOpenLogin,
                            onOpenMyProfile = onOpenMyProfile,
                            onSignOut = onSignOut,
                            testTag = "synnera_profile_button",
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
                        onProductClick = { selectedProduct = it },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SynneraProductDetailScreen(
    product: SynneraProductItem,
    accent: SynneraAccentPalette,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageUrl = product.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }
    var viewerUrl by remember(imageUrl) { mutableStateOf<String?>(null) }

    val websiteDestination = remember(product.safeProductUrl) {
        resolveSynneraDestination("website", product.safeProductUrl)
    }

    viewerUrl?.let { url ->
        FullScreenImageViewer(
            imageUrl = url,
            title = product.name,
            onDismiss = { viewerUrl = null },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_synnera_product_detail"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = product.name ?: strings.synneraSectionProducts,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("synnera_product_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.synneraProductAllProducts,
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (imageUrl != null && !imageFailed) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(role = Role.Image) { viewerUrl = imageUrl }
                            .testTag("synnera_product_detail_image"),
                        shape = RoundedCornerShape(22.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = product.name ?: strings.synneraSectionProducts,
                            contentScale = ContentScale.Fit,
                            onError = { imageFailed = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                        )
                    }
                }

                product.category?.let { category ->
                    Surface(
                        shape = CircleShape,
                        color = accent.chipContainer,
                        contentColor = accent.chipContent,
                        modifier = Modifier.testTag("synnera_product_detail_category"),
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }

                product.name?.let { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.onBackground,
                        modifier = Modifier.testTag("synnera_product_detail_name"),
                    )
                }

                product.description?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("synnera_product_detail_description"),
                    )
                }

                if (product.features.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("synnera_product_detail_features"),
                        shape = RoundedCornerShape(18.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = strings.synneraProductFeaturesTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface,
                            )
                            product.features.forEach { feature ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = accent.accentForSurface,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp),
                                    )
                                    Text(
                                        text = feature,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (websiteDestination !is ResolvedSynneraDestination.None) {
                        Button(
                            onClick = {
                                executeSynneraDestination(
                                    context = context,
                                    destination = websiteDestination,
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
                                .height(48.dp)
                                .testTag("synnera_product_detail_website_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.synneraProductMoreOnWebsite)
                        }
                    }

                    OutlinedButton(
                        onClick = onBackClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("synnera_product_detail_all_products_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.synneraProductAllProducts)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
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
    hub: SynneraMergedBrandHub,
    accent: SynneraAccentPalette,
    onProductClick: (SynneraProductItem) -> Unit,
    onOfferTap: (SynneraOfferItem, ResolvedSynneraDestination) -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var productsOffsetY by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // Canonical section order: hero, about, products, education, designs, offers, brochures, contact
            hub.sectionOrder.forEach { sectionKind ->
                when (sectionKind) {
                    SynneraHubSectionKind.HERO -> {
                        BrandHubHeroCard(
                            hero = hub.hero,
                            accent = accent,
                            onCtaClick = {
                                if (hub.products.isNotEmpty() && productsOffsetY > 0) {
                                    scope.launch { scrollState.animateScrollTo(productsOffsetY) }
                                } else {
                                    val websiteDest = resolveSynneraDestination("website", hub.contact.website)
                                    executeSynneraDestination(context, websiteDest) {}
                                }
                            },
                        )
                    }

                    SynneraHubSectionKind.ABOUT -> {
                        hub.about?.let { about ->
                            BrandHubAboutSection(
                                about = about,
                                fallbackTitle = strings.synneraSectionAbout,
                                accent = accent,
                            )
                        }
                    }

                    SynneraHubSectionKind.PRODUCTS -> {
                        BrandHubProductsSection(
                            title = hub.productsTitle ?: strings.synneraSectionProducts,
                            products = hub.products,
                            accent = accent,
                            onProductClick = onProductClick,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                productsOffsetY = coords.positionInParent().y.toInt()
                            },
                        )
                    }

                    SynneraHubSectionKind.EDUCATION -> {
                        hub.education?.let { education ->
                            BrandHubEducationSection(
                                title = education.title ?: strings.synneraSectionEducation,
                                education = education,
                                accent = accent,
                            )
                        }
                    }

                    SynneraHubSectionKind.DESIGNS -> {
                        BrandHubDesignsSection(
                            title = hub.designsTitle ?: strings.synneraSectionDesigns,
                            designs = hub.designs,
                            accent = accent,
                        )
                    }

                    SynneraHubSectionKind.OFFERS -> {
                        BrandHubOffersSection(
                            title = hub.offersTitle ?: strings.synneraSectionOffers,
                            offers = hub.offers,
                            accent = accent,
                            onOfferTap = onOfferTap,
                        )
                    }

                    SynneraHubSectionKind.BROCHURES -> {
                        BrandHubBrochuresSection(
                            title = hub.brochuresTitle ?: strings.synneraSectionBrochures,
                            brochures = hub.brochures,
                            accent = accent,
                        )
                    }

                    SynneraHubSectionKind.CONTACT -> {
                        BrandHubContactSection(
                            title = hub.contact.title ?: strings.synneraSectionContact,
                            contact = hub.contact,
                            accent = accent,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BrandHubHeroCard(
    hero: SynneraHeroContent,
    accent: SynneraAccentPalette,
    onCtaClick: () -> Unit,
) {
    val context = LocalContext.current
    val heroImageUrl = hero.heroImageUrl
    var imageFailed by remember(heroImageUrl) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_header"),
        shape = RoundedCornerShape(24.dp),
        color = accent.brandPrimary,
        border = BorderStroke(1.5.dp, accent.brandGold),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (heroImageUrl != null && !imageFailed) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(heroImageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = hero.headline,
                    contentScale = ContentScale.Crop,
                    onError = { imageFailed = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(topStart = 23.dp, topEnd = 23.dp))
                        .testTag("brand_hub_hero_image"),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.brandPrimary)
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accent.brandGold),
                )
                Text(
                    text = hero.headline,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent.onBrandPrimary,
                    modifier = Modifier.testTag("brand_hub_hero_headline"),
                )
                Text(
                    text = hero.subheadline,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent.taglineOnBrandPrimary,
                )
                if (!hero.body.isNullOrBlank()) {
                    Text(
                        text = hero.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent.onBrandPrimary.copy(alpha = 0.90f),
                    )
                }
                if (!hero.legalName.isNullOrBlank()) {
                    Text(
                        text = hero.legalName,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.onBrandPrimary.copy(alpha = 0.78f),
                    )
                }
                if (!hero.ctaPrimary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onCtaClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.brandGold,
                            contentColor = accent.onBrandGold,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("brand_hub_hero_cta"),
                    ) {
                        Text(
                            text = hero.ctaPrimary,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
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
    about: SynneraAboutContent,
    fallbackTitle: String,
    accent: SynneraAccentPalette,
) {
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageUrl = about.imageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_about"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandHubSectionHeader(title = about.title ?: fallbackTitle, accent = accent)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (imageUrl != null && !imageFailed) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = about.title ?: fallbackTitle,
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                    )
                }
                if (!about.body.isNullOrBlank()) {
                    Text(
                        text = about.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHubProductsSection(
    title: String,
    products: List<SynneraProductItem>,
    accent: SynneraAccentPalette,
    onProductClick: (SynneraProductItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (products.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_products"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = title, accent = accent)
        products.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { product ->
                    BrandHubProductCard(
                        product = product,
                        accent = accent,
                        onClick = { onProductClick(product) },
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val imageUrl = product.safeImageUrl
    var imageFailed by remember(imageUrl) { mutableStateOf(false) }

    Card(
        onClick = onClick,
        modifier = modifier.testTag("brand_hub_product_card_${product.slug ?: product.id ?: "item"}"),
        shape = RoundedCornerShape(18.dp),
        colors = AjmeriCardDefaults.colors(),
        border = AjmeriCardDefaults.border(),
        elevation = AjmeriCardDefaults.elevation(),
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

                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.brandPrimary,
                        contentColor = accent.onBrandPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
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

@Composable
private fun BrandHubEducationSection(
    title: String,
    education: SynneraEducationContent,
    accent: SynneraAccentPalette,
) {
    if (!education.hasContent) return
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_education"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = title, accent = accent)

        // Website Manufacturing steps
        if (education.manufacturingSteps.isNotEmpty() || !education.manufacturingBody.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PrecisionManufacturing,
                            contentDescription = null,
                            tint = accent.accentForSurface,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = education.manufacturingTitle ?: strings.synneraEducationManufacturingFallback,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                        )
                    }
                    education.manufacturingBody?.let { body ->
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    education.manufacturingSteps.forEachIndexed { index, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.brandPrimary,
                                contentColor = accent.onBrandPrimary,
                                modifier = Modifier.size(26.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                step.title?.let { stepTitle ->
                                    Text(
                                        text = stepTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colorScheme.onSurface,
                                    )
                                }
                                step.body?.let { stepText ->
                                    Text(
                                        text = stepText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Website Capabilities items
        if (education.capabilitiesItems.isNotEmpty() || !education.capabilitiesBody.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = null,
                            tint = accent.accentForSurface,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = education.capabilitiesTitle ?: strings.synneraEducationCapabilitiesFallback,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                        )
                    }
                    education.capabilitiesBody?.let { body ->
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                    education.capabilitiesItems.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = accent.accentForSurface,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Database education items fallback (shown when website has no manufacturing/capabilities)
        education.dbItems.forEach { item ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.title?.let { itemTitle ->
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
                                text = itemTitle,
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
private fun BrandHubDesignsSection(
    title: String,
    designs: List<SynneraDesignItem>,
    accent: SynneraAccentPalette,
) {
    if (designs.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_designs"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = title, accent = accent)
        designs.chunked(2).forEach { rowItems ->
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
        colors = AjmeriCardDefaults.colors(),
        border = AjmeriCardDefaults.border(),
        elevation = AjmeriCardDefaults.elevation(),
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
    title: String,
    offers: List<SynneraOfferItem>,
    accent: SynneraAccentPalette,
    onOfferTap: (SynneraOfferItem, ResolvedSynneraDestination) -> Unit,
) {
    if (offers.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_offers"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = title, accent = accent)
        offers.forEach { offer ->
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
        colors = AjmeriCardDefaults.colors(),
        border = AjmeriCardDefaults.border(),
        elevation = AjmeriCardDefaults.elevation(),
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
private fun BrandHubBrochuresSection(
    title: String,
    brochures: List<SynneraBrochureItem>,
    accent: SynneraAccentPalette,
) {
    if (brochures.isEmpty()) return

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_hub_section_brochures"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BrandHubSectionHeader(title = title, accent = accent)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                brochures.forEachIndexed { index, brochure ->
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
                            brochure.title?.let { brochureTitle ->
                                Text(
                                    text = brochureTitle,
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

                    if (index < brochures.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant,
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
    title: String,
    contact: SynneraContactInfo,
    accent: SynneraAccentPalette,
) {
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
        BrandHubSectionHeader(title = title, accent = accent)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
