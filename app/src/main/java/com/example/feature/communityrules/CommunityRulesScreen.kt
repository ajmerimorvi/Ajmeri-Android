package com.example.feature.communityrules

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityRulesScreen(
    appLanguage: AppLanguage,
    isSignedIn: Boolean,
    onBackClick: () -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackClick)

    val viewModel: CommunityRulesViewModel = viewModel(
        key = "community_rules_reader_${if (isSignedIn) "signed_in" else "guest"}",
        factory = remember(appLanguage) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CommunityRulesViewModel(initialLanguage = appLanguage) as T
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(isSignedIn) {
        viewModel.load(isSignedIn = isSignedIn, force = true)
    }

    // Use strings matching the in-page toggle without changing the app-wide language.
    val pageStrings = stringsFor(uiState.displayLanguage)
    val colorScheme = MaterialTheme.colorScheme

    CompositionLocalProvider(LocalAppStrings provides pageStrings) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("screen_community_rules"),
            containerColor = colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = pageStrings.communityRulesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pageStrings.communityRulesSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("community_rules_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = pageStrings.profileBackCd,
                            )
                        }
                    },
                    actions = {
                        if (!uiState.isLoading && !uiState.requiresSignIn && uiState.errorMessage == null &&
                            uiState.sections.isNotEmpty()
                        ) {
                            IconButton(
                                onClick = {
                                    shareRulesSummary(
                                        context = context,
                                        title = pageStrings.communityRulesTitle,
                                        subtitle = pageStrings.communityRulesSubtitle,
                                        language = uiState.displayLanguage,
                                        filteredSections = uiState.filteredSections,
                                    )
                                },
                                modifier = Modifier.testTag("community_rules_share"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = pageStrings.communityRulesShareCd,
                                )
                            }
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
                        .navigationBarsPadding(),
                ) {
                    // Header subtitle card & in-page language switch (always accessible)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = pageStrings.communityRulesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )

                        LocalRulesLanguageToggle(
                            selectedLanguage = uiState.displayLanguage,
                            onSelectLanguage = viewModel::selectDisplayLanguage,
                            gujaratiLabel = pageStrings.communityRulesLangGujarati,
                            englishLabel = pageStrings.communityRulesLangEnglish,
                        )
                    }

                    when {
                        uiState.isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("community_rules_loading"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    CircularProgressIndicator(color = colorScheme.primary)
                                    Text(
                                        text = pageStrings.communityRulesLoading,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        uiState.requiresSignIn -> {
                            MembersOnlyNoticeCard(
                                notice = pageStrings.communityRulesMembersOnlyNotice,
                                loginLabel = pageStrings.communityRulesLoginButton,
                                onOpenLogin = onOpenLogin,
                            )
                        }

                        uiState.errorMessage != null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                            ) {
                                CleanErrorBox(
                                    title = pageStrings.communityRulesErrorTitle,
                                    message = uiState.errorMessage!!,
                                    onRetry = { viewModel.load(isSignedIn = isSignedIn, force = true) },
                                    modifier = Modifier.testTag("community_rules_error"),
                                )
                            }
                        }

                        else -> {
                            // Search box limited to selected display language
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = viewModel::onSearchQueryChanged,
                                placeholder = {
                                    Text(
                                        text = pageStrings.communityRulesSearchHint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { viewModel.onSearchQueryChanged("") },
                                            modifier = Modifier.testTag("community_rules_search_clear"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = pageStrings.directoryClearSearchCd,
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .testTag("community_rules_search_input"),
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            val filtered = uiState.filteredSections
                            if (uiState.sections.isEmpty()) {
                                EmptyRulesState(
                                    message = pageStrings.communityRulesEmptyContent,
                                    testTag = "community_rules_empty_content",
                                )
                            } else if (filtered.isEmpty()) {
                                EmptyRulesState(
                                    message = pageStrings.communityRulesEmptySearch,
                                    testTag = "community_rules_empty_search",
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("community_rules_list"),
                                    contentPadding = PaddingValues(
                                        start = 20.dp,
                                        end = 20.dp,
                                        top = 4.dp,
                                        bottom = 28.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(
                                        items = filtered,
                                        key = { it.section.id },
                                    ) { entry ->
                                        val isExpanded = uiState.isSearching ||
                                            entry.section.id in uiState.expandedSectionIds
                                        RuleSectionExpandableCard(
                                            entry = entry,
                                            language = uiState.displayLanguage,
                                            clauseCountFormat = pageStrings.communityRulesClauseCountFormat,
                                            copyCd = pageStrings.communityRulesCopyCd,
                                            isExpanded = isExpanded,
                                            isSearching = uiState.isSearching,
                                            onToggle = { viewModel.toggleSection(entry.section.id) },
                                            onCopyClause = { clause ->
                                                copyPlainText(
                                                    context = context,
                                                    label = pageStrings.communityRulesTitle,
                                                    text = clause.copyTextFor(uiState.displayLanguage),
                                                )
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(pageStrings.communityRulesCopiedMessage)
                                                }
                                            },
                                        )
                                    }

                                    item(key = "disclaimer_footer") {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("community_rules_disclaimer"),
                                            shape = RoundedCornerShape(16.dp),
                                            color = colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                        ) {
                                            Text(
                                                text = pageStrings.communityRulesDisclaimer,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(16.dp),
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

@Composable
private fun LocalRulesLanguageToggle(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    gujaratiLabel: String,
    englishLabel: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        modifier = Modifier.testTag("community_rules_lang_toggle"),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple(AppLanguage.GUJARATI, gujaratiLabel, "community_rules_lang_gu"),
                Triple(AppLanguage.ENGLISH, englishLabel, "community_rules_lang_en"),
            ).forEach { (lang, label, tag) ->
                val selected = lang == selectedLanguage
                Surface(
                    shape = CircleShape,
                    color = if (selected) colorScheme.primary else colorScheme.surfaceContainerLow,
                    contentColor = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onSelectLanguage(lang) }
                        .testTag(tag),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MembersOnlyNoticeCard(
    notice: String,
    loginLabel: String,
    onOpenLogin: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("community_rules_members_only_card"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
            shadowElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = notice,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onOpenLogin,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("community_rules_login_button"),
                ) {
                    Text(text = loginLabel)
                }
            }
        }
    }
}

@Composable
private fun EmptyRulesState(
    message: String,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Gavel,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RuleSectionExpandableCard(
    entry: FilteredRuleSection,
    language: AppLanguage,
    clauseCountFormat: String,
    copyCd: String,
    isExpanded: Boolean,
    isSearching: Boolean,
    onToggle: () -> Unit,
    onCopyClause: (CommunityRuleClause) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val sectionTitle = entry.section.titleFor(language)
    val countValue = if (isSearching) entry.clauses.size else entry.totalPublishedClauseCount
    val countLabel = String.format(Locale.getDefault(), clauseCountFormat, countValue)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("community_rule_section_${entry.section.id}"),
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(enabled = !isSearching, role = Role.Button, onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface,
                    )
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }

                if (!isSearching) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    entry.clauses.forEachIndexed { idx, clause ->
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = colorScheme.outlineVariant,
                        )
                        RuleClauseRow(
                            clause = clause,
                            language = language,
                            copyCd = copyCd,
                            onCopy = { onCopyClause(clause) },
                            isLast = idx == entry.clauses.lastIndex,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleClauseRow(
    clause: CommunityRuleClause,
    language: AppLanguage,
    copyCd: String,
    onCopy: () -> Unit,
    isLast: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 8.dp,
                top = 12.dp,
                bottom = if (isLast) 16.dp else 12.dp,
            )
            .testTag("community_rule_clause_${clause.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = clause.titleFor(language),
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("community_rule_copy_${clause.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = copyCd,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = clause.contentFor(language),
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurface,
            modifier = Modifier.padding(end = 8.dp),
        )
    }
}

private fun copyPlainText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareRulesSummary(
    context: Context,
    title: String,
    subtitle: String,
    language: AppLanguage,
    filteredSections: List<FilteredRuleSection>,
) {
    val body = buildString {
        appendLine(title)
        appendLine(subtitle)
        appendLine()
        filteredSections.forEach { entry ->
            appendLine("## ${entry.section.titleFor(language)}")
            entry.clauses.forEach { clause ->
                appendLine(clause.copyTextFor(language))
                appendLine()
            }
        }
    }.trim()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, title))
}
