package com.example.feature.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage
import com.example.feature.communityrules.AdminCommunityRulesScreen
import com.example.feature.communityrules.CommunityRulePermissions
import com.example.feature.communityrules.CommunityRulesRepository
import com.example.feature.directory.FamilyDetails
import com.example.feature.directory.FamilyProfileScreen
import com.example.feature.directory.FamilyProfileState
import com.example.feature.synnera.admin.SynneraAdminScreen
import kotlinx.coroutines.launch
import java.util.Locale

enum class AdminEntryRoute {
    DASHBOARD,
    CORRECTIONS,
    SYNNERA_ADMIN,
    GLOBAL_SETTINGS,
}

private enum class AdminScreenRoute {
    DASHBOARD,
    ADD_FAMILY,
    CORRECTIONS,
    ARCHIVE_BIN,
    CREATED_FAMILY_PROFILE,
    PERSON_LIST,
    PERSON_ADD,
    PERSON_DETAIL,
    RELATIONSHIPS,
    BUSINESS_MODERATION,
    ACCOUNTS,
    SUB_ADMIN_ASSIGNMENTS,
    PRIVACY_RULES,
    SUB_CASTES,
    SEARCH_WORDS,
    GLOBAL_SETTINGS,
    SYNNERA_ADMIN,
    CITY_MODERATORS,
    BULK_IMPORT,
    COMMUNITY_RULES,
}

@Composable
fun AdminFlowScreen(
    userRole: UserRole,
    currentLanguage: AppLanguage,
    onBackToMore: () -> Unit,
    onDirectoryDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    initialRoute: AdminEntryRoute = AdminEntryRoute.DASHBOARD,
    showDashboardBackButton: Boolean = true,
    onSelectLanguage: ((AppLanguage) -> Unit)? = null,
    onOpenMyProfile: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { AdminRepository() }
    val communityRulesRepository = remember { CommunityRulesRepository() }
    val photoUploadService = remember { PhotoUploadService() }
    val dashboardViewModel: AdminDashboardViewModel = viewModel(key = "admin_dashboard_vm")
    var myRulePermissions by remember(userRole) {
        mutableStateOf(
            if (userRole.isSuperAdmin) CommunityRulePermissions.allGranted() else CommunityRulePermissions(),
        )
    }

    LaunchedEffect(userRole) {
        myRulePermissions = if (userRole.isSuperAdmin) {
            CommunityRulePermissions.allGranted()
        } else if (userRole == UserRole.SUB_ADMIN) {
            // Treat any error or missing row as "no access"
            communityRulesRepository.getMyPermissions()
        } else {
            CommunityRulePermissions()
        }
    }

    val resolvedInitial = remember(initialRoute) {
        when (initialRoute) {
            AdminEntryRoute.DASHBOARD -> AdminScreenRoute.DASHBOARD
            AdminEntryRoute.CORRECTIONS -> AdminScreenRoute.CORRECTIONS
            AdminEntryRoute.SYNNERA_ADMIN -> AdminScreenRoute.SYNNERA_ADMIN
            AdminEntryRoute.GLOBAL_SETTINGS -> AdminScreenRoute.GLOBAL_SETTINGS
        }
    }
    var route by rememberSaveable(initialRoute) { mutableStateOf(resolvedInitial) }
    var createFormInstance by rememberSaveable { mutableStateOf(0) }

    // Newly created family profile state (opened right after Add family succeeds)
    var createdFamilyId by rememberSaveable { mutableStateOf<String?>(null) }
    var createdBannerMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var createdProfileState by remember { mutableStateOf<FamilyProfileState>(FamilyProfileState.Closed) }
    var profileActionBusy by remember { mutableStateOf(false) }
    var profileBusyMessage by remember { mutableStateOf<String?>(null) }
    var profileActionError by remember { mutableStateOf<String?>(null) }
    var pendingPhotoFamilyId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingFamilyId by rememberSaveable { mutableStateOf<String?>(null) }
    var suggestingDetails by remember { mutableStateOf<Pair<String, FamilyDetails>?>(null) }
    var visibilityFor by remember { mutableStateOf<Pair<String, FamilyDetails>?>(null) }

    // Phase 10: Person Management & Relationships state
    val personListViewModel: AdminPersonListViewModel = viewModel(key = "admin_person_list_vm")
    var addPersonInstance by rememberSaveable { mutableStateOf(0) }
    var activePerson by remember { mutableStateOf<ManagedPerson?>(null) }
    var activePersonBanner by rememberSaveable { mutableStateOf<String?>(null) }
    var personListBanner by rememberSaveable { mutableStateOf<String?>(null) }

    fun loadCreatedFamilyProfile(familyId: String) {
        scope.launch {
            profileActionError = null
            createdProfileState = FamilyProfileState.Loading(familyId)
            repository.getFamilyDetails(familyId).fold(
                onSuccess = { details ->
                    createdProfileState = FamilyProfileState.Loaded(familyId, details)
                },
                onFailure = { error ->
                    createdProfileState = FamilyProfileState.Error(
                        familyId = familyId,
                        message = formatCleanSupabaseError(error),
                    )
                },
            )
        }
    }

    val createdFamilyPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val fid = pendingPhotoFamilyId
        pendingPhotoFamilyId = null
        if (uri != null && !fid.isNullOrBlank() && userRole.isAdmin && !profileActionBusy) {
            scope.launch {
                profileActionBusy = true
                profileBusyMessage = strings.photoUploadingLabel
                profileActionError = null
                createdBannerMessage = null
                photoUploadService.uploadFamilyPhoto(
                    context = context.applicationContext,
                    familyId = fid,
                    imageUri = uri,
                ).fold(
                    onSuccess = {
                        profileActionBusy = false
                        profileBusyMessage = null
                        createdBannerMessage = strings.photoUpdatedBanner
                        onDirectoryDataChanged()
                        loadCreatedFamilyProfile(fid)
                    },
                    onFailure = { error ->
                        profileActionBusy = false
                        profileBusyMessage = null
                        profileActionError = formatPhotoUploadError(error, strings)
                    },
                )
            }
        }
    }

    LaunchedEffect(route, createdFamilyId) {
        val id = createdFamilyId
        if (route == AdminScreenRoute.CREATED_FAMILY_PROFILE && !id.isNullOrBlank()) {
            if (createdProfileState is FamilyProfileState.Closed) {
                loadCreatedFamilyProfile(id)
            }
        }
    }

    // Overlays on top of created family profile (Edit or Suggest Correction)
    val activeEditId = editingFamilyId
    if (route == AdminScreenRoute.CREATED_FAMILY_PROFILE && !activeEditId.isNullOrBlank()) {
        AdminFamilyFormScreen(
            mode = FamilyFormMode.Edit(activeEditId),
            currentLanguage = currentLanguage,
            onBackClick = { editingFamilyId = null },
            onCreated = { _, _ -> },
            onUpdated = {
                editingFamilyId = null
                createdBannerMessage = strings.adminFamilySaved
                onDirectoryDataChanged()
                loadCreatedFamilyProfile(activeEditId)
            },
            modifier = modifier,
        )
        return
    }

    val activeSuggest = suggestingDetails
    if (route == AdminScreenRoute.CREATED_FAMILY_PROFILE && activeSuggest != null) {
        SuggestCorrectionScreen(
            familyId = activeSuggest.first,
            details = activeSuggest.second,
            onBackClick = { suggestingDetails = null },
            modifier = modifier,
        )
        return
    }

    val activeVisibility = visibilityFor
    if (route == AdminScreenRoute.CREATED_FAMILY_PROFILE && activeVisibility != null) {
        FamilyVisibilityScreen(
            familyId = activeVisibility.first,
            familyTitle = activeVisibility.second.displayHeadName(currentLanguage),
            initialRecordVisibility = activeVisibility.second.recordVisibility,
            onBackClick = { visibilityFor = null },
            onVisibilityChanged = {
                onDirectoryDataChanged()
                loadCreatedFamilyProfile(activeVisibility.first)
            },
            modifier = modifier,
        )
        return
    }

    when (route) {
        AdminScreenRoute.DASHBOARD -> {
            AdminDashboardScreen(
                userRole = userRole,
                onBackClick = onBackToMore,
                onOpenAddFamily = {
                    createFormInstance++
                    route = AdminScreenRoute.ADD_FAMILY
                },
                onOpenCorrections = { route = AdminScreenRoute.CORRECTIONS },
                onOpenArchiveBin = { route = AdminScreenRoute.ARCHIVE_BIN },
                onOpenPersonManagement = { route = AdminScreenRoute.PERSON_LIST },
                onOpenRelationships = { route = AdminScreenRoute.RELATIONSHIPS },
                onOpenBusinessModeration = { route = AdminScreenRoute.BUSINESS_MODERATION },
                onOpenAccounts = { route = AdminScreenRoute.ACCOUNTS },
                onOpenSubAdminAssignments = { route = AdminScreenRoute.SUB_ADMIN_ASSIGNMENTS },
                onOpenPrivacyRules = { route = AdminScreenRoute.PRIVACY_RULES },
                onOpenSubCastes = { route = AdminScreenRoute.SUB_CASTES },
                onOpenSearchWords = { route = AdminScreenRoute.SEARCH_WORDS },
                onOpenSettings = { route = AdminScreenRoute.GLOBAL_SETTINGS },
                onOpenSynnera = {
                    if (userRole.isSuperAdmin) {
                        route = AdminScreenRoute.SYNNERA_ADMIN
                    }
                },
                onOpenCityModerators = {
                    if (userRole.isSuperAdmin) {
                        route = AdminScreenRoute.CITY_MODERATORS
                    }
                },
                onOpenBulkImport = {
                    if (userRole.isSuperAdmin) {
                        route = AdminScreenRoute.BULK_IMPORT
                    }
                },
                hasCommunityRulesAccess = userRole.isSuperAdmin || myRulePermissions.access,
                onOpenCommunityRules = {
                    if (userRole.isSuperAdmin || myRulePermissions.access) {
                        route = AdminScreenRoute.COMMUNITY_RULES
                    }
                },
                viewModel = dashboardViewModel,
                showBackButton = showDashboardBackButton,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onOpenMyProfile = onOpenMyProfile,
                onSignOut = onSignOut,
                modifier = modifier,
            )
        }

        AdminScreenRoute.ADD_FAMILY -> {
            AdminFamilyFormScreen(
                mode = FamilyFormMode.Create,
                currentLanguage = currentLanguage,
                onBackClick = { route = AdminScreenRoute.DASHBOARD },
                onCreated = { familyId, familyCode ->
                    onDirectoryDataChanged()
                    dashboardViewModel.loadSummary()
                    val banner = if (!familyCode.isNullOrBlank()) {
                        String.format(Locale.getDefault(), strings.adminFamilyCreatedFormat, familyCode)
                    } else {
                        String.format(Locale.getDefault(), strings.adminFamilyCreatedFormat, "OK")
                    }
                    if (!familyId.isNullOrBlank()) {
                        createdFamilyId = familyId
                        createdBannerMessage = banner
                        createdProfileState = FamilyProfileState.Closed
                        route = AdminScreenRoute.CREATED_FAMILY_PROFILE
                        loadCreatedFamilyProfile(familyId)
                    } else {
                        route = AdminScreenRoute.DASHBOARD
                    }
                },
                onUpdated = {},
                viewModelKey = "admin_family_create_$createFormInstance",
                modifier = modifier,
            )
        }

        AdminScreenRoute.CREATED_FAMILY_PROFILE -> {
            val id = createdFamilyId
            FamilyProfileScreen(
                profileState = createdProfileState,
                currentLanguage = currentLanguage,
                onBackClick = {
                    createdProfileState = FamilyProfileState.Closed
                    createdBannerMessage = null
                    route = AdminScreenRoute.DASHBOARD
                },
                onRetryClick = {
                    if (!id.isNullOrBlank()) loadCreatedFamilyProfile(id)
                },
                userRole = userRole,
                statusBannerMessage = createdBannerMessage,
                adminActionBusy = profileActionBusy,
                adminBusyMessage = profileBusyMessage,
                adminActionError = profileActionError,
                onEditFamily = { fid -> editingFamilyId = fid },
                onChangePhoto = if (!userRole.isAdmin) {
                    null
                } else {
                    { fid ->
                        pendingPhotoFamilyId = fid
                        createdFamilyPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                },
                onRemovePhoto = if (!userRole.isAdmin) {
                    null
                } else {
                    { fid ->
                        if (profileActionBusy) return@FamilyProfileScreen
                        scope.launch {
                            profileActionBusy = true
                            profileBusyMessage = strings.photoRemovingLabel
                            profileActionError = null
                            createdBannerMessage = null
                            photoUploadService.removeFamilyPhoto(fid).fold(
                                onSuccess = {
                                    profileActionBusy = false
                                    profileBusyMessage = null
                                    createdBannerMessage = strings.photoRemovedBanner
                                    onDirectoryDataChanged()
                                    loadCreatedFamilyProfile(fid)
                                },
                                onFailure = { error ->
                                    profileActionBusy = false
                                    profileBusyMessage = null
                                    profileActionError = formatPhotoUploadError(error, strings)
                                },
                            )
                        }
                    }
                },
                onManageVisibility = { fid, details -> visibilityFor = fid to details },
                onSuggestCorrection = { fid, details -> suggestingDetails = fid to details },
                onArchiveFamily = { fid ->
                    if (profileActionBusy) return@FamilyProfileScreen
                    scope.launch {
                        profileActionBusy = true
                        profileActionError = null
                        repository.archiveFamilyRecord(fid).fold(
                            onSuccess = {
                                profileActionBusy = false
                                createdProfileState = FamilyProfileState.Closed
                                onDirectoryDataChanged()
                                dashboardViewModel.loadSummary()
                                route = AdminScreenRoute.DASHBOARD
                            },
                            onFailure = { error ->
                                profileActionBusy = false
                                profileActionError = formatCleanSupabaseError(error)
                            },
                        )
                    }
                },
                onSoftDeleteFamily = { fid ->
                    if (profileActionBusy) return@FamilyProfileScreen
                    scope.launch {
                        profileActionBusy = true
                        profileActionError = null
                        repository.softDeleteFamilyRecord(fid).fold(
                            onSuccess = {
                                profileActionBusy = false
                                createdProfileState = FamilyProfileState.Closed
                                onDirectoryDataChanged()
                                dashboardViewModel.loadSummary()
                                route = AdminScreenRoute.DASHBOARD
                            },
                            onFailure = { error ->
                                profileActionBusy = false
                                profileActionError = formatCleanSupabaseError(error)
                            },
                        )
                    }
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.CORRECTIONS -> {
            AdminCorrectionsScreen(
                userRole = userRole,
                currentLanguage = currentLanguage,
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    if (initialRoute == AdminEntryRoute.CORRECTIONS) {
                        onBackToMore()
                    } else {
                        route = AdminScreenRoute.DASHBOARD
                    }
                },
                onActionCompleted = { approved ->
                    dashboardViewModel.loadSummary()
                    if (approved) onDirectoryDataChanged()
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.ARCHIVE_BIN -> {
            AdminArchiveBinScreen(
                userRole = userRole,
                currentLanguage = currentLanguage,
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                onDirectoryMutated = {
                    onDirectoryDataChanged()
                    dashboardViewModel.loadSummary()
                    personListViewModel.loadPersons()
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.PERSON_LIST -> {
            AdminPersonListScreen(
                currentLanguage = currentLanguage,
                onBackClick = {
                    personListBanner = null
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                onAddPersonClick = {
                    personListBanner = null
                    addPersonInstance++
                    route = AdminScreenRoute.PERSON_ADD
                },
                onPersonClick = { person ->
                    personListBanner = null
                    activePerson = person
                    activePersonBanner = null
                    route = AdminScreenRoute.PERSON_DETAIL
                },
                bannerMessage = personListBanner,
                onDismissBanner = { personListBanner = null },
                viewModel = personListViewModel,
                modifier = modifier,
            )
        }

        AdminScreenRoute.PERSON_ADD -> {
            AdminAddPersonScreen(
                currentLanguage = currentLanguage,
                onBackClick = { route = AdminScreenRoute.PERSON_LIST },
                onPersonCreated = { created ->
                    personListBanner = null
                    personListViewModel.updateCachedPerson(created)
                    personListViewModel.loadPersons()
                    dashboardViewModel.loadSummary()
                    onDirectoryDataChanged()
                    activePerson = created
                    activePersonBanner = strings.personCreatedBanner
                    route = AdminScreenRoute.PERSON_DETAIL
                },
                viewModelKey = "admin_person_add_$addPersonInstance",
                modifier = modifier,
            )
        }

        AdminScreenRoute.PERSON_DETAIL -> {
            val selectedPerson = activePerson
            if (selectedPerson == null) {
                route = AdminScreenRoute.PERSON_LIST
            } else {
                AdminPersonDetailScreen(
                    person = selectedPerson,
                    initialBanner = activePersonBanner,
                    currentLanguage = currentLanguage,
                    onBackClick = {
                        activePersonBanner = null
                        personListViewModel.loadPersons()
                        route = AdminScreenRoute.PERSON_LIST
                    },
                    onPersonUpdated = { updated ->
                        activePerson = updated
                        personListViewModel.updateCachedPerson(updated)
                        onDirectoryDataChanged()
                    },
                    onPersonDeleted = { deletedName ->
                        activePerson = null
                        activePersonBanner = null
                        personListBanner = String.format(
                            Locale.getDefault(),
                            strings.personMovedToRecycleBinBannerFormat,
                            deletedName,
                        )
                        personListViewModel.removeCachedPerson(selectedPerson.id)
                        personListViewModel.loadPersons()
                        dashboardViewModel.loadSummary()
                        onDirectoryDataChanged()
                        route = AdminScreenRoute.PERSON_LIST
                    },
                    userRole = userRole,
                    modifier = modifier,
                )
            }
        }

        AdminScreenRoute.RELATIONSHIPS -> {
            AdminRelationshipsScreen(
                userRole = userRole,
                currentLanguage = currentLanguage,
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                onDataMutated = {
                    dashboardViewModel.loadSummary()
                    onDirectoryDataChanged()
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.BUSINESS_MODERATION -> {
            AdminBusinessModerationScreen(
                currentLanguage = currentLanguage,
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.ACCOUNTS -> {
            SuperAdminAccountsScreen(
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.SUB_ADMIN_ASSIGNMENTS -> {
            SuperAdminAssignmentsScreen(
                currentLanguage = currentLanguage,
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.PRIVACY_RULES -> {
            SuperAdminPrivacyRulesScreen(
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.SUB_CASTES -> {
            SuperAdminSubCastesScreen(
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                onDirectoryDataChanged = onDirectoryDataChanged,
                modifier = modifier,
            )
        }

        AdminScreenRoute.SEARCH_WORDS -> {
            SuperAdminSearchWordsScreen(
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    route = AdminScreenRoute.DASHBOARD
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.GLOBAL_SETTINGS -> {
            SuperAdminGlobalSettingsScreen(
                onBackClick = {
                    dashboardViewModel.loadSummary()
                    if (initialRoute == AdminEntryRoute.GLOBAL_SETTINGS) {
                        onBackToMore()
                    } else {
                        route = AdminScreenRoute.DASHBOARD
                    }
                },
                modifier = modifier,
            )
        }

        AdminScreenRoute.SYNNERA_ADMIN -> {
            if (userRole.isSuperAdmin) {
                SynneraAdminScreen(
                    currentLanguage = currentLanguage,
                    onBackClick = {
                        dashboardViewModel.loadSummary()
                        if (initialRoute == AdminEntryRoute.SYNNERA_ADMIN) {
                            onBackToMore()
                        } else {
                            route = AdminScreenRoute.DASHBOARD
                        }
                    },
                    modifier = modifier,
                )
            } else {
                route = AdminScreenRoute.DASHBOARD
            }
        }

        AdminScreenRoute.CITY_MODERATORS -> {
            if (userRole.isSuperAdmin) {
                SuperAdminCityModeratorsScreen(
                    onBackClick = {
                        dashboardViewModel.loadSummary()
                        route = AdminScreenRoute.DASHBOARD
                    },
                    modifier = modifier,
                )
            } else {
                route = AdminScreenRoute.DASHBOARD
            }
        }

        AdminScreenRoute.BULK_IMPORT -> {
            if (userRole.isSuperAdmin) {
                AdminBulkImportScreen(
                    onBackClick = {
                        dashboardViewModel.loadSummary()
                        route = AdminScreenRoute.DASHBOARD
                    },
                    onImportCompleted = {
                        dashboardViewModel.loadSummary()
                        onDirectoryDataChanged()
                    },
                    modifier = modifier,
                )
            } else {
                route = AdminScreenRoute.DASHBOARD
            }
        }

        AdminScreenRoute.COMMUNITY_RULES -> {
            val canEnterRulesAdmin = userRole.isSuperAdmin || myRulePermissions.access
            if (canEnterRulesAdmin) {
                AdminCommunityRulesScreen(
                    userRole = userRole,
                    currentLanguage = currentLanguage,
                    initialPermissions = myRulePermissions,
                    onBackClick = {
                        dashboardViewModel.loadSummary()
                        if (userRole == UserRole.SUB_ADMIN) {
                            scope.launch {
                                myRulePermissions = communityRulesRepository.getMyPermissions()
                            }
                        }
                        route = AdminScreenRoute.DASHBOARD
                    },
                    modifier = modifier,
                )
            } else {
                route = AdminScreenRoute.DASHBOARD
            }
        }
    }
}
