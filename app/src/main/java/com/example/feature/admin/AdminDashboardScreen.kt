package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.CompactLanguageToggleButton
import com.example.core.i18n.LocalAppStrings
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.core.ui.HeaderProfileButton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardUiState(
    val isLoading: Boolean = false,
    val summary: AdminDashboardSummary = AdminDashboardSummary(),
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class AdminDashboardViewModel(
    private val repository: AdminRepository = AdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminDashboardUiState())
    val uiState: StateFlow<AdminDashboardUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadSummary()
        }
    }

    fun loadSummary() {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.getDashboardSummary()
            if (seq != requestSeq) return@launch

            result.fold(
                onSuccess = { summary ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            summary = summary,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = formatCleanSupabaseError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    userRole: UserRole,
    onBackClick: () -> Unit,
    onOpenAddFamily: () -> Unit,
    onOpenCorrections: () -> Unit,
    onOpenArchiveBin: () -> Unit,
    onOpenPersonManagement: () -> Unit,
    onOpenRelationships: () -> Unit,
    onOpenBusinessModeration: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenSubAdminAssignments: () -> Unit,
    onOpenPrivacyRules: () -> Unit,
    onOpenSubCastes: () -> Unit,
    onOpenSearchWords: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSynnera: () -> Unit,
    onOpenCityModerators: () -> Unit,
    onOpenBulkImport: () -> Unit = {},
    hasCommunityRulesAccess: Boolean = false,
    onOpenCommunityRules: () -> Unit = {},
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    currentLanguage: AppLanguage = AppLanguage.GUJARATI,
    onSelectLanguage: ((AppLanguage) -> Unit)? = null,
    onOpenMyProfile: () -> Unit = {},
    onSignOut: () -> Unit = {},
    viewModel: AdminDashboardViewModel = viewModel(),
) {
    BackHandler(enabled = showBackButton, onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_admin_dashboard"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminDashboardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("admin_dashboard_back"),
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
                    IconButton(
                        onClick = viewModel::loadSummary,
                        enabled = !uiState.isLoading,
                        modifier = Modifier.testTag("admin_dashboard_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.adminDashboardRefreshCd,
                        )
                    }
                    if (!showBackButton) {
                        HeaderProfileButton(
                            isSignedIn = true,
                            onOpenLogin = {},
                            onOpenMyProfile = onOpenMyProfile,
                            onSignOut = onSignOut,
                            testTag = "dashboard_profile_button",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground,
                    navigationIconContentColor = colorScheme.onBackground,
                    actionIconContentColor = colorScheme.primary,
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
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Summary metrics section
                Text(
                    text = strings.adminDashboardSummaryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onBackground,
                )

                when {
                    uiState.isLoading && uiState.summary.stats.isEmpty() -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_dashboard_loading"),
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.primary,
                                )
                                Text(
                                    text = strings.trustLoading,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.errorMessage != null -> {
                        CleanErrorBox(
                            title = strings.adminDashboardSummaryTitle,
                            message = uiState.errorMessage!!,
                            onRetry = viewModel::loadSummary,
                            modifier = Modifier.testTag("admin_dashboard_error"),
                        )
                    }

                    uiState.summary.stats.isEmpty() -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = strings.adminDashboardEmptyStats,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }

                    else -> {
                        val visibleStats = filterAdminDashboardStats(
                            stats = uiState.summary.stats,
                            isSuperAdmin = userRole.isSuperAdmin,
                        ).map { stat ->
                            stat.copy(label = formatDashboardStatLabel(stat.key, strings))
                        }
                        if (visibleStats.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = strings.adminDashboardEmptyStats,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            val rows = visibleStats.chunked(2)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rows.forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        pair.forEach { stat ->
                                            AdminStatTileCard(
                                                stat = stat,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Navigation action tiles (strictly: Add family for super_admin, Corrections, Archive and recycle bin)
                Text(
                    text = strings.adminDashboardActionsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onBackground,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (userRole.isSuperAdmin) {
                            AdminActionTileRow(
                                icon = Icons.Outlined.GroupAdd,
                                title = strings.adminTileAddFamily,
                                subtitle = strings.adminTileAddFamilySubtitle,
                                badgeCount = 0,
                                onClick = onOpenAddFamily,
                                testTag = "admin_tile_add_family",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                        }

                        AdminActionTileRow(
                            icon = Icons.AutoMirrored.Outlined.FactCheck,
                            title = strings.adminTileCorrections,
                            subtitle = strings.adminTileCorrectionsSubtitle,
                            badgeCount = uiState.summary.pendingCorrectionsBadge,
                            onClick = onOpenCorrections,
                            testTag = "admin_tile_corrections",
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant,
                        )

                        AdminActionTileRow(
                            icon = Icons.Outlined.Archive,
                            title = strings.adminTileArchiveBin,
                            subtitle = strings.adminTileArchiveBinSubtitle,
                            badgeCount = 0,
                            onClick = onOpenArchiveBin,
                            testTag = "admin_tile_archive_bin",
                        )

                        if (userRole.isAdmin) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )

                            AdminActionTileRow(
                                icon = Icons.Outlined.PeopleOutline,
                                title = strings.adminTilePersonManagement,
                                subtitle = strings.adminTilePersonManagementSubtitle,
                                badgeCount = 0,
                                onClick = onOpenPersonManagement,
                                testTag = "admin_tile_person_management",
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )

                            AdminActionTileRow(
                                icon = Icons.Outlined.Hub,
                                title = strings.adminTileRelationships,
                                subtitle = strings.adminTileRelationshipsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenRelationships,
                                testTag = "admin_tile_relationships",
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )

                            AdminActionTileRow(
                                icon = Icons.Outlined.Storefront,
                                title = strings.adminTileBusinessListings,
                                subtitle = strings.adminTileBusinessListingsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenBusinessModeration,
                                testTag = "admin_tile_business_listings",
                            )
                        }

                        if (userRole.isSuperAdmin || hasCommunityRulesAccess) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )

                            AdminActionTileRow(
                                icon = Icons.Outlined.Gavel,
                                title = strings.adminTileCommunityRules,
                                subtitle = strings.adminTileCommunityRulesSubtitle,
                                badgeCount = 0,
                                onClick = onOpenCommunityRules,
                                testTag = "admin_tile_community_rules",
                            )
                        }
                    }
                }

                if (userRole.isSuperAdmin) {
                    Text(
                        text = strings.adminSuperSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground,
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AdminActionTileRow(
                                icon = Icons.Outlined.ManageAccounts,
                                title = strings.adminTileAccounts,
                                subtitle = strings.adminTileAccountsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenAccounts,
                                testTag = "admin_tile_accounts",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.AdminPanelSettings,
                                title = strings.adminTileAssignments,
                                subtitle = strings.adminTileAssignmentsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenSubAdminAssignments,
                                testTag = "admin_tile_assignments",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.LocationCity,
                                title = strings.adminTileCityModerators,
                                subtitle = strings.adminTileCityModeratorsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenCityModerators,
                                testTag = "admin_tile_city_moderators",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.Policy,
                                title = strings.adminTilePrivacyRules,
                                subtitle = strings.adminTilePrivacyRulesSubtitle,
                                badgeCount = 0,
                                onClick = onOpenPrivacyRules,
                                testTag = "admin_tile_privacy_rules",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.Category,
                                title = strings.adminTileSubCastes,
                                subtitle = strings.adminTileSubCastesSubtitle,
                                badgeCount = 0,
                                onClick = onOpenSubCastes,
                                testTag = "admin_tile_sub_castes",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.Spellcheck,
                                title = strings.adminTileSearchWords,
                                subtitle = strings.adminTileSearchWordsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenSearchWords,
                                testTag = "admin_tile_search_words",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.Settings,
                                title = strings.adminTileSettings,
                                subtitle = strings.adminTileSettingsSubtitle,
                                badgeCount = 0,
                                onClick = onOpenSettings,
                                testTag = "admin_tile_settings",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.AutoAwesome,
                                title = strings.adminTileSynnera,
                                subtitle = strings.adminTileSynneraSubtitle,
                                badgeCount = 0,
                                onClick = onOpenSynnera,
                                testTag = "admin_tile_synnera",
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = colorScheme.outlineVariant,
                            )
                            AdminActionTileRow(
                                icon = Icons.Outlined.UploadFile,
                                title = strings.adminTileBulkImport,
                                subtitle = strings.adminTileBulkImportSubtitle,
                                badgeCount = 0,
                                onClick = onOpenBulkImport,
                                testTag = "admin_tile_bulk_import",
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AdminStatTileCard(
    stat: AdminDashboardStat,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.testTag("admin_stat_${stat.key}"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stat.formattedValue,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stat.label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdminActionTileRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = colorScheme.error,
                contentColor = colorScheme.onError,
                modifier = Modifier.testTag("${testTag}_badge"),
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AdminInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
