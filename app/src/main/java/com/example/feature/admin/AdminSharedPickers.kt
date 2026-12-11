package com.example.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox
import com.example.feature.more.utcDatePickerMillisToIsoDate
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal fun isoDateToUtcMillis(isoDate: String): Long? {
    val trimmed = isoDate.trim()
    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return null
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }
    return runCatching { sdf.parse(trimmed)?.time }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OptionalIsoDateField(
    label: String,
    value: String,
    onValueSelected: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    testTag: String = "date_field",
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = isoDateToUtcMillis(value),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onValueSelected(utcDatePickerMillisToIsoDate(millis))
                        }
                        showPicker = false
                    },
                ) {
                    Text(strings.personDateOk)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(strings.businessReportCancel)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Button) { showPicker = true }
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = value.ifBlank { strings.personDateSelectPlaceholder },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (value.isBlank()) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (value.isNotBlank() && enabled) {
                    IconButton(
                        onClick = { onValueSelected("") },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("${testTag}_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.personDateClearCd,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun <T> SearchablePickerDialog(
    title: String,
    searchHint: String,
    emptyMessage: String,
    onSearch: suspend (String) -> Result<List<T>>,
    itemKey: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    testTagPrefix: String,
    itemContent: @Composable (T) -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<T>>(emptyList()) }
    var reloadNonce by remember { mutableStateOf(0) }

    LaunchedEffect(query, reloadNonce) {
        if (query.isNotEmpty()) delay(250)
        isLoading = true
        errorMessage = null
        onSearch(query).fold(
            onSuccess = { list ->
                items = list
                isLoading = false
            },
            onFailure = { error ->
                errorMessage = formatCleanSupabaseError(error)
                isLoading = false
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 580.dp)
                .testTag("${testTagPrefix}_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("${testTagPrefix}_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.businessReportCancel,
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.directoryClearSearchCd)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_search"),
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }
                    }

                    errorMessage != null -> {
                        CleanErrorBox(
                            message = errorMessage!!,
                            onRetry = { reloadNonce++ },
                            modifier = Modifier.testTag("${testTagPrefix}_error"),
                        )
                    }

                    items.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(items, key = itemKey) { item ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { onSelect(item) }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                ) {
                                    itemContent(item)
                                }
                                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun FamilyPickerDialog(
    repository: AdminPersonRepository,
    currentLanguage: AppLanguage,
    onSelect: (FamilyPickerItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    SearchablePickerDialog(
        title = strings.personPickerFamilyTitle,
        searchHint = strings.personPickerFamilySearchHint,
        emptyMessage = strings.personPickerFamilyEmpty,
        onSearch = { q -> repository.listFamiliesForPicker(search = q) },
        itemKey = { it.id },
        onSelect = onSelect,
        onDismiss = onDismiss,
        testTagPrefix = "picker_family",
    ) { family ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = family.headNameFor(currentLanguage),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                family.familyCode?.takeIf { it.isNotBlank() },
                family.status?.takeIf { it.isNotBlank() },
            ).joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun PersonPickerDialog(
    repository: AdminPersonRepository,
    currentLanguage: AppLanguage,
    onSelect: (ManagedPerson) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    SearchablePickerDialog(
        title = strings.relPersonPickerTitle,
        searchHint = strings.relPersonPickerSearchHint,
        emptyMessage = strings.relPersonPickerEmpty,
        onSearch = { q -> repository.listPersons(search = q) },
        itemKey = { it.id },
        onSelect = onSelect,
        onDismiss = onDismiss,
        testTagPrefix = "picker_person",
    ) { person ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = person.fullNameFor(currentLanguage),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                person.personCode?.takeIf { it.isNotBlank() },
                personGenderDisplay(person.gender, strings),
                personStatusDisplay(person.status, strings),
            ).joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ActiveProfilePickerDialog(
    repository: AdminPersonRepository,
    onSelect: (ActiveProfilePickerItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    SearchablePickerDialog(
        title = strings.personAccountPickerTitle,
        searchHint = strings.personAccountPickerSearchHint,
        emptyMessage = strings.personAccountPickerEmpty,
        onSearch = { q -> repository.listActiveProfilesForLink(search = q) },
        itemKey = { it.id },
        onSelect = onSelect,
        onDismiss = onDismiss,
        testTagPrefix = "picker_profile",
    ) { profile ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = profile.displayName?.takeIf { it.isNotBlank() }
                    ?: profile.loginIdentifier?.takeIf { it.isNotBlank() }
                    ?: profile.id,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                profile.loginIdentifier?.takeIf { it.isNotBlank() },
                profile.memberCode?.takeIf { it.isNotBlank() },
            ).joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun ExistingRelationshipPickerDialog(
    repository: AdminRelationshipRepository,
    currentLanguage: AppLanguage,
    onSelect: (RelationshipListItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    SearchablePickerDialog(
        title = strings.relAddExistingPickerTitle,
        searchHint = strings.relListSearchPlaceholder,
        emptyMessage = strings.relListEmptyTitle,
        onSearch = { q ->
            repository.listRelationshipsDetailed(
                search = q,
                limit = AdminRelationshipRepository.RELATIONSHIPS_PAGE_SIZE,
                offset = 0,
                status = "approved",
            )
        },
        itemKey = { it.id },
        onSelect = onSelect,
        onDismiss = onDismiss,
        testTagPrefix = "picker_existing_rel",
    ) { rel ->
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = rel.pairDisplay(currentLanguage),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                RelationshipTypeOption.fromRaw(rel.relationshipType).label(strings),
                listOfNotNull(rel.personACode, rel.personBCode)
                    .filter { it.isNotBlank() }
                    .joinToString(" / ")
                    .takeIf { it.isNotBlank() },
            ).joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}
