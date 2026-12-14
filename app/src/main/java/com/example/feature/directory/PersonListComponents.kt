package com.example.feature.directory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.preferences.AppLanguage
import com.example.core.ui.AjmeriCardDefaults

private fun DirectoryPerson.compactSubtitleLine(language: AppLanguage): String? {
    val subCaste = localizedOrNull(subCasteGu, subCasteEn, language)
    val area = localizedOrNull(areaGu, areaEn, language)
    val village = localizedOrNull(villageCityGu, villageCityEn, language)
    val location = listOfNotNull(area, village).takeIf { it.isNotEmpty() }?.joinToString(", ")
    return listOfNotNull(subCaste, location).takeIf { it.isNotEmpty() }?.joinToString(" - ")
}

@Composable
fun PersonCard(
    person: DirectoryPerson,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val fullName = person.displayFullName(currentLanguage)
    val personCode = person.personCode?.trim()?.takeIf { it.isNotEmpty() }
    val subtitle = person.compactSubtitleLine(currentLanguage)

    Card(
        onClick = onClick,
        enabled = !person.id.isNullOrBlank(),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = AjmeriCardDefaults.colors(),
        border = AjmeriCardDefaults.border(),
        elevation = AjmeriCardDefaults.elevation(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DirectoryAvatar(
                photoUrl = person.safePhotoUrl,
                initial = person.avatarInitial(currentLanguage),
                contentDescription = fullName,
                size = 40.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = fullName,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (personCode != null) {
                        PersonCodeChip(code = personCode)
                    }
                }

                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun PersonCompactListItem(
    person: DirectoryPerson,
    currentLanguage: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val fullName = person.displayFullName(currentLanguage)
    val personCode = person.personCode?.trim()?.takeIf { it.isNotEmpty() }
    val subtitle = person.compactSubtitleLine(currentLanguage)
    val clickableEnabled = !person.id.isNullOrBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colorScheme.surfaceContainerLowest)
            .clickable(enabled = clickableEnabled, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DirectoryAvatar(
                photoUrl = person.safePhotoUrl,
                initial = person.avatarInitial(currentLanguage),
                contentDescription = fullName,
                size = 36.dp,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (personCode != null) {
                PersonCodeChip(code = personCode)
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                thickness = 1.dp,
                color = colorScheme.outlineVariant,
            )
        }
    }
}

@Composable
private fun PersonCodeChip(code: String) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colorScheme.primaryContainer,
        contentColor = colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = code,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
