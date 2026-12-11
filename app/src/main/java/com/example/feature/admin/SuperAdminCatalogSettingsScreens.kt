package com.example.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

// =============================================================================
// 4. SUB-CASTE NAMES
// =============================================================================

data class SuperAdminSubCastesUiState(
    val items: List<SubCasteValueRow> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isRenaming: Boolean = false,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
) {
    val filteredItems: List<SubCasteValueRow>
        get() {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            if (q.isEmpty()) return items
            return items.filter { row ->
                row.subCasteGu.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                    row.subCasteEn.orEmpty().lowercase(Locale.getDefault()).contains(q)
            }
        }
}

class SuperAdminSubCastesViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminSubCastesUiState())
    val uiState: StateFlow<SuperAdminSubCastesUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadValues(refresh = false)
        }
    }

    fun updateSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun loadValues(refresh: Boolean = false) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !refresh && it.items.isEmpty(),
                    isRefreshing = refresh,
                    errorMessage = null,
                )
            }
            val result = repository.listSubCasteValues()
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            items = list,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = formatSuperAdminError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun renameSubCaste(
        fromGu: String,
        fromEn: String,
        toGu: String,
        toEn: String,
        updatedBannerFormat: String,
        onFinished: (errorMessage: String?) -> Unit,
    ) {
        if (_uiState.value.isRenaming) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRenaming = true, errorMessage = null, bannerMessage = null) }
            repository.renameSubCaste(
                fromGu = fromGu,
                fromEn = fromEn,
                toGu = toGu,
                toEn = toEn,
            ).fold(
                onSuccess = { updatedCount ->
                    _uiState.update {
                        it.copy(
                            isRenaming = false,
                            bannerMessage = String.format(Locale.getDefault(), updatedBannerFormat, updatedCount),
                        )
                    }
                    onFinished(null)
                    loadValues(refresh = true)
                },
                onFailure = { error ->
                    val msg = formatSuperAdminError(error)
                    _uiState.update { it.copy(isRenaming = false) }
                    onFinished(msg)
                },
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminSubCastesScreen(
    onBackClick: () -> Unit,
    onDirectoryDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminSubCastesViewModel = viewModel(key = "super_admin_sub_castes_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var editingRow by remember { mutableStateOf<SubCasteValueRow?>(null) }
    var newGu by remember { mutableStateOf("") }
    var newEn by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }
    var confirmRename by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    if (editingRow != null && !confirmRename) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isRenaming) editingRow = null },
            title = { Text(strings.saSubCastesRenameTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newGu,
                        onValueChange = { newGu = it; dialogError = null },
                        label = { Text(strings.saSubCastesNewGuLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_sub_caste_new_gu"),
                    )
                    OutlinedTextField(
                        value = newEn,
                        onValueChange = { newEn = it; dialogError = null },
                        label = { Text(strings.saSubCastesNewEnLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_sub_caste_new_en"),
                    )
                    dialogError?.let { err ->
                        CleanErrorBox(message = err)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newGu.trim().isEmpty() || newEn.trim().isEmpty()) {
                            dialogError = strings.saSubCastesBothRequired
                        } else {
                            dialogError = null
                            confirmRename = true
                        }
                    },
                    modifier = Modifier.testTag("sa_sub_caste_next"),
                ) {
                    Text(strings.saSubCastesRenameAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRow = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    if (editingRow != null && confirmRename) {
        val row = editingRow!!
        AlertDialog(
            onDismissRequest = { if (!uiState.isRenaming) confirmRename = false },
            title = { Text(strings.saSubCastesConfirmTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        String.format(
                            Locale.getDefault(),
                            strings.saSubCastesConfirmFormat,
                            row.families ?: 0,
                        ),
                    )
                    dialogError?.let { CleanErrorBox(message = it) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameSubCaste(
                            fromGu = row.subCasteGu.orEmpty(),
                            fromEn = row.subCasteEn.orEmpty(),
                            toGu = newGu,
                            toEn = newEn,
                            updatedBannerFormat = strings.saSubCastesUpdatedBannerFormat,
                        ) { err ->
                            if (err != null) {
                                dialogError = err
                            } else {
                                confirmRename = false
                                editingRow = null
                                onDirectoryDataChanged()
                            }
                        }
                    },
                    enabled = !uiState.isRenaming,
                    modifier = Modifier.testTag("sa_sub_caste_confirm_submit"),
                ) {
                    if (uiState.isRenaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onPrimary,
                        )
                    } else {
                        Text(strings.saSubCastesRenameAction)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmRename = false },
                    enabled = !uiState.isRenaming,
                ) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_sub_castes"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminTileSubCastes,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sa_sub_castes_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadValues(refresh = true) },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.adminDashboardRefreshCd,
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
                    .fillMaxSize(),
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text(strings.saSubCastesSearchHint) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearch("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("sa_sub_castes_search"),
                )

                uiState.bannerMessage?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = viewModel::clearBanner) {
                                Text(strings.accountDialogOk)
                            }
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { viewModel.loadValues(refresh = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val rows = uiState.filteredItems
                    when {
                        uiState.isLoading && uiState.items.isEmpty() -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colorScheme.primary)
                            }
                        }

                        uiState.errorMessage != null && uiState.items.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                CleanErrorBox(
                                    title = strings.adminTileSubCastes,
                                    message = uiState.errorMessage!!,
                                    onRetry = { viewModel.loadValues(refresh = false) },
                                )
                            }
                        }

                        rows.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.saSubCastesEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (uiState.errorMessage != null) {
                                    item(key = "inline_error") {
                                        CleanErrorBox(
                                            message = uiState.errorMessage!!,
                                            onRetry = { viewModel.loadValues(refresh = true) },
                                        )
                                    }
                                }

                                items(
                                    items = rows,
                                    key = { "${it.subCasteGu}_${it.subCasteEn}" },
                                ) { row ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        color = colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = row.subCasteGu?.takeIf { it.isNotBlank() } ?: "—",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = row.subCasteEn?.takeIf { it.isNotBlank() } ?: "—",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = String.format(
                                                        Locale.getDefault(),
                                                        strings.saSubCastesFamilyCountFormat,
                                                        row.families ?: 0,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.primary,
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    editingRow = row
                                                    newGu = row.subCasteGu.orEmpty()
                                                    newEn = row.subCasteEn.orEmpty()
                                                    dialogError = null
                                                    confirmRename = false
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DriveFileRenameOutline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text(strings.saSubCastesRenameAction)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 5. SEARCH WORDS (SYNONYMS)
// =============================================================================

data class SuperAdminSearchWordsUiState(
    val synonyms: List<SearchSynonymRow> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isAdding: Boolean = false,
    val deletingId: String? = null,
    val errorMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class SuperAdminSearchWordsViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminSearchWordsUiState())
    val uiState: StateFlow<SuperAdminSearchWordsUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadSynonyms(refresh = false)
        }
    }

    fun loadSynonyms(refresh: Boolean = false) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !refresh && it.synonyms.isEmpty(),
                    isRefreshing = refresh,
                    errorMessage = null,
                )
            }
            val result = repository.listSearchSynonyms()
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            synonyms = list,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = formatSuperAdminError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun addSynonym(
        termA: String,
        termB: String,
        onFinished: (errorMessage: String?) -> Unit,
    ) {
        if (_uiState.value.isAdding) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdding = true, errorMessage = null) }
            repository.addSearchSynonym(termA = termA, termB = termB).fold(
                onSuccess = {
                    _uiState.update { it.copy(isAdding = false) }
                    onFinished(null)
                    loadSynonyms(refresh = true)
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isAdding = false) }
                    onFinished(formatSuperAdminError(error))
                },
            )
        }
    }

    fun deleteSynonym(id: String) {
        if (_uiState.value.deletingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingId = id, errorMessage = null) }
            repository.deleteSearchSynonym(id).fold(
                onSuccess = {
                    _uiState.update { cur ->
                        cur.copy(
                            deletingId = null,
                            synonyms = cur.synonyms.filterNot { it.id == id },
                        )
                    }
                    loadSynonyms(refresh = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            deletingId = null,
                            errorMessage = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminSearchWordsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminSearchWordsViewModel = viewModel(key = "super_admin_search_words_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    var termA by remember { mutableStateOf("") }
    var termB by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<SearchSynonymRow?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(strings.saSynonymsDeleteTitle) },
            text = { Text(strings.saSynonymsDeleteMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        pendingDelete = null
                        if (!id.isNullOrBlank()) viewModel.deleteSynonym(id)
                    },
                    modifier = Modifier.testTag("sa_synonym_delete_confirm"),
                ) {
                    Text(strings.officerActionDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.businessReportCancel)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_search_words"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminTileSearchWords,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sa_synonyms_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadSynonyms(refresh = true) },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.adminDashboardRefreshCd,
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
                    .fillMaxSize(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = termA,
                                onValueChange = { termA = it; formError = null },
                                label = { Text(strings.saSynonymsTermALabel) },
                                singleLine = true,
                                enabled = !uiState.isAdding,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sa_synonym_term_a"),
                            )
                            OutlinedTextField(
                                value = termB,
                                onValueChange = { termB = it; formError = null },
                                label = { Text(strings.saSynonymsTermBLabel) },
                                singleLine = true,
                                enabled = !uiState.isAdding,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sa_synonym_term_b"),
                            )
                        }

                        formError?.let { err ->
                            CleanErrorBox(message = err)
                        }

                        Button(
                            onClick = {
                                val a = termA.trim()
                                val b = termB.trim()
                                when {
                                    a.isEmpty() || b.isEmpty() -> {
                                        formError = strings.saSynonymsErrRequired
                                        return@Button
                                    }
                                    a.equals(b, ignoreCase = true) -> {
                                        formError = strings.saSynonymsErrSame
                                        return@Button
                                    }
                                }
                                viewModel.addSynonym(a, b) { err ->
                                    if (err != null) {
                                        formError = err
                                    } else {
                                        termA = ""
                                        termB = ""
                                        formError = null
                                    }
                                }
                            },
                            enabled = !uiState.isAdding,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("sa_synonym_add_button"),
                        ) {
                            if (uiState.isAdding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colorScheme.onPrimary,
                                )
                            } else {
                                Text(strings.saSynonymsAddButton)
                            }
                        }
                    }
                }

                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { viewModel.loadSynonyms(refresh = true) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when {
                        uiState.isLoading && uiState.synonyms.isEmpty() -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colorScheme.primary)
                            }
                        }

                        uiState.errorMessage != null && uiState.synonyms.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                CleanErrorBox(
                                    title = strings.adminTileSearchWords,
                                    message = uiState.errorMessage!!,
                                    onRetry = { viewModel.loadSynonyms(refresh = false) },
                                )
                            }
                        }

                        uiState.synonyms.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.saSynonymsEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (uiState.errorMessage != null) {
                                    item(key = "inline_error") {
                                        CleanErrorBox(
                                            message = uiState.errorMessage!!,
                                            onRetry = { viewModel.loadSynonyms(refresh = true) },
                                        )
                                    }
                                }

                                items(
                                    items = uiState.synonyms,
                                    key = { it.id ?: "${it.termA}_${it.termB}" },
                                ) { row ->
                                    val isDeleting = !row.id.isNullOrBlank() && uiState.deletingId == row.id
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "${row.termA.orEmpty()} = ${row.termB.orEmpty()}",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (!row.id.isNullOrBlank()) {
                                                if (isDeleting) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(20.dp),
                                                        strokeWidth = 2.dp,
                                                    )
                                                } else {
                                                    IconButton(
                                                        onClick = { pendingDelete = row },
                                                        modifier = Modifier.testTag("sa_synonym_delete_${row.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = strings.officerActionDelete,
                                                            tint = colorScheme.error,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// 6. GLOBAL SETTINGS
// =============================================================================

data class SuperAdminGlobalSettingsUiState(
    val settings: GlobalSettingsModel = GlobalSettingsModel(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val bannerMessage: String? = null,
    val hasLoaded: Boolean = false,
)

class SuperAdminGlobalSettingsViewModel(
    private val repository: SuperAdminRepository = SuperAdminRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuperAdminGlobalSettingsUiState())
    val uiState: StateFlow<SuperAdminGlobalSettingsUiState> = _uiState.asStateFlow()

    private var requestSeq = 0L

    fun ensureLoaded() {
        if (!_uiState.value.hasLoaded && !_uiState.value.isLoading) {
            loadSettings(refresh = false)
        }
    }

    fun loadSettings(refresh: Boolean = false) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !refresh && !it.hasLoaded,
                    isRefreshing = refresh,
                    errorMessage = null,
                )
            }
            val result = repository.getGlobalSettings()
            if (seq != requestSeq) return@launch
            result.fold(
                onSuccess = { model ->
                    _uiState.update {
                        it.copy(
                            settings = model,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            hasLoaded = true,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = formatSuperAdminError(error),
                            hasLoaded = true,
                        )
                    }
                },
            )
        }
    }

    fun setFieldPublic(fieldKey: String, isPublic: Boolean) {
        _uiState.update { cur ->
            val updated = cur.settings.fieldVisibility.toMutableMap().apply {
                put(fieldKey, if (isPublic) "public" else "members")
            }
            cur.copy(
                settings = cur.settings.copy(fieldVisibility = updated),
                bannerMessage = null,
            )
        }
    }

    fun setAllowProposals(allow: Boolean) {
        _uiState.update { cur ->
            cur.copy(
                settings = cur.settings.copy(memberRelationshipProposals = allow),
                bannerMessage = null,
            )
        }
    }

    fun saveSettings(savedBanner: String) {
        if (_uiState.value.isSaving) return
        val currentSettings = _uiState.value.settings
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, bannerMessage = null) }
            repository.saveGlobalSettings(currentSettings).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            settings = currentSettings.copy(rawObject = currentSettings.toMergedJsonObject()),
                            bannerMessage = savedBanner,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = formatSuperAdminError(error),
                        )
                    }
                },
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminGlobalSettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminGlobalSettingsViewModel = viewModel(key = "super_admin_global_settings_vm"),
) {
    BackHandler(onBack = onBackClick)

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        viewModel.ensureLoaded()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_super_admin_settings"),
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.adminTileSettings,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("sa_settings_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.profileBackCd,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadSettings(refresh = true) },
                        enabled = !uiState.isLoading && !uiState.isRefreshing,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.adminDashboardRefreshCd,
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
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.loadSettings(refresh = true) },
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
            ) {
                when {
                    uiState.isLoading && !uiState.hasLoaded -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    uiState.errorMessage != null && !uiState.hasLoaded -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            CleanErrorBox(
                                title = strings.adminTileSettings,
                                message = uiState.errorMessage!!,
                                onRetry = { viewModel.loadSettings(refresh = false) },
                            )
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .navigationBarsPadding(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            uiState.bannerMessage?.let { banner ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sa_settings_banner"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = banner,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onPrimaryContainer,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = viewModel::clearBanner) {
                                            Text(strings.accountDialogOk)
                                        }
                                    }
                                }
                            }

                            uiState.errorMessage?.let { err ->
                                CleanErrorBox(
                                    message = err,
                                    onRetry = { viewModel.loadSettings(refresh = true) },
                                )
                            }

                            Text(
                                text = strings.saSettingsFieldSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onBackground,
                            )
                            Text(
                                text = strings.saSettingsPublicHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    GLOBAL_SETTINGS_FIELD_KEYS.forEachIndexed { idx, key ->
                                        val isPublic = uiState.settings.fieldVisibility[key] != "members"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = globalSettingsFieldLabel(key, strings),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (isPublic) strings.saVisibilityPublic else strings.saVisibilityMembers,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isPublic) colorScheme.primary else colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Switch(
                                                checked = isPublic,
                                                onCheckedChange = { viewModel.setFieldPublic(key, it) },
                                                enabled = !uiState.isSaving,
                                                modifier = Modifier.testTag("sa_setting_field_$key"),
                                            )
                                        }
                                        if (idx < GLOBAL_SETTINGS_FIELD_KEYS.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                color = colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = strings.saSettingsAllowProposals,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = uiState.settings.memberRelationshipProposals,
                                        onCheckedChange = viewModel::setAllowProposals,
                                        enabled = !uiState.isSaving,
                                        modifier = Modifier.testTag("sa_setting_allow_proposals"),
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.saveSettings(strings.saSettingsSavedBanner) },
                                enabled = !uiState.isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sa_settings_save_button"),
                            ) {
                                if (uiState.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = colorScheme.onPrimary,
                                    )
                                } else {
                                    Text(strings.saSettingsSaveButton)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}
