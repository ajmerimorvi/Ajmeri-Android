package com.example.feature.tree

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.isValidHttpsPhotoUrl
import com.example.core.preferences.AppLanguage
import com.example.core.ui.CleanErrorBox

sealed interface FamilyTreePickerDialogState {
    data object Closed : FamilyTreePickerDialogState
    data class Loading(val familyId: String) : FamilyTreePickerDialogState
    data class Error(val familyId: String, val message: String) : FamilyTreePickerDialogState
    data class Empty(val familyId: String) : FamilyTreePickerDialogState
    data class Picking(val familyId: String, val people: List<FamilyPersonOption>) : FamilyTreePickerDialogState
}

@Composable
fun FamilyPeoplePickerDialog(
    state: FamilyTreePickerDialogState,
    currentLanguage: AppLanguage,
    onSelectPerson: (FamilyPersonOption) -> Unit,
    onRetry: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is FamilyTreePickerDialogState.Closed) return

    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .testTag("family_tree_picker_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountTree,
                        contentDescription = null,
                        tint = colorScheme.primary,
                    )
                    Text(
                        text = strings.familyTreePickerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface,
                    )
                }

                when (state) {
                    FamilyTreePickerDialogState.Closed -> Unit

                    is FamilyTreePickerDialogState.Loading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                                .testTag("family_tree_picker_loading"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.primary,
                            )
                            Text(
                                text = strings.familyTreeLoadingPeople,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is FamilyTreePickerDialogState.Error -> {
                        CleanErrorBox(
                            message = state.message,
                            onRetry = { onRetry(state.familyId) },
                            modifier = Modifier.testTag("family_tree_picker_error"),
                        )
                    }

                    is FamilyTreePickerDialogState.Empty -> {
                        Text(
                            text = strings.familyTreeEmptyPeopleMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(vertical = 10.dp)
                                .testTag("family_tree_picker_empty"),
                        )
                    }

                    is FamilyTreePickerDialogState.Picking -> {
                        Text(
                            text = strings.familyTreePickerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .testTag("family_tree_picker_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(
                                items = state.people,
                                key = { _, person -> person.id },
                            ) { index, person ->
                                val name = person.displayName(currentLanguage)
                                val safePhoto = person.photoUrl?.trim()?.takeIf { isValidHttpsPhotoUrl(it) }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(role = Role.Button) { onSelectPerson(person) }
                                        .testTag("family_tree_picker_item_$index"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(42.dp),
                                            shape = CircleShape,
                                            color = colorScheme.primaryContainer,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (safePhoto != null) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(safePhoto)
                                                            .crossfade(true)
                                                            .build(),
                                                        contentDescription = name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape),
                                                    )
                                                } else {
                                                    Text(
                                                        text = person.initial(currentLanguage),
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        color = colorScheme.onPrimaryContainer,
                                                    )
                                                }
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                person.personCode?.takeIf { it.isNotBlank() }?.let { code ->
                                                    Text(
                                                        text = code,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (person.isHead) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = colorScheme.primaryContainer,
                                                        modifier = Modifier.testTag("family_tree_head_badge_$index"),
                                                    ) {
                                                        Text(
                                                            text = strings.familyTreeMarkerHead,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                                if (person.isDeceased) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = colorScheme.surfaceContainerHighest,
                                                        modifier = Modifier.testTag("family_tree_deceased_badge_$index"),
                                                    ) {
                                                        Text(
                                                            text = strings.familyTreeMarkerDeceased,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("family_tree_picker_close"),
                    ) {
                        Text(strings.accountDialogOk)
                    }
                }
            }
        }
    }
}
