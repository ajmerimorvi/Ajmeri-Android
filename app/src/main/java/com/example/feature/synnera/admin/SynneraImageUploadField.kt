package com.example.feature.synnera.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.LocalAppStrings
import com.example.core.media.IMAGEKIT_SYNNERA_ADS_FOLDER
import com.example.core.media.PhotoUploadService
import com.example.core.media.formatPhotoUploadError
import com.example.core.media.isValidHttpsPhotoUrl
import kotlinx.coroutines.launch

/**
 * Reusable Synnera Admin image upload + URL fallback field.
 * Uploads to ImageKit folder `ajmeri/ads` via `PhotoUploadService.uploadImageToFolder`,
 * while keeping the URL text field so admins can also paste an `https://` URL directly.
 */
@Composable
internal fun SynneraImageUploadField(
    label: String,
    imageUrl: String,
    onImageUrlChange: (String) -> Unit,
    isFormBusy: Boolean,
    isUploading: Boolean,
    onUploadingChange: (Boolean) -> Unit,
    urlInputTestTag: String,
    uploadTestTagPrefix: String,
    modifier: Modifier = Modifier,
    folder: String = IMAGEKIT_SYNNERA_ADS_FOLDER,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoUploadService = remember { PhotoUploadService() }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri == null || isFormBusy || isUploading) return@rememberLauncherForActivityResult
        uploadError = null
        onUploadingChange(true)
        scope.launch {
            photoUploadService.uploadImageToFolder(
                context = context,
                uri = uri,
                folder = folder,
            ).fold(
                onSuccess = { uploadedUrl ->
                    onUploadingChange(false)
                    uploadError = null
                    onImageUrlChange(uploadedUrl)
                },
                onFailure = { err ->
                    onUploadingChange(false)
                    uploadError = formatPhotoUploadError(err, strings)
                },
            )
        }
    }

    val previewUrl = imageUrl.trim().takeIf { isValidHttpsPhotoUrl(it) }
    val controlsDisabled = isFormBusy || isUploading

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
            )

            if (previewUrl != null) {
                AsyncImage(
                    model = previewUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorScheme.surface)
                        .testTag("${uploadTestTagPrefix}_preview"),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = {
                        pickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !controlsDisabled,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${uploadTestTagPrefix}_upload_button"),
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.photoUploadingLabel)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.synneraUploadImageButton)
                    }
                }

                if (imageUrl.isNotBlank()) {
                    TextButton(
                        onClick = {
                            uploadError = null
                            onImageUrlChange("")
                        },
                        enabled = !controlsDisabled,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${uploadTestTagPrefix}_remove_button"),
                    ) {
                        Text(
                            text = strings.businessFormRemoveMedia,
                            color = colorScheme.error,
                        )
                    }
                }
            }

            uploadError?.let { errText ->
                Text(
                    text = errText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error,
                    modifier = Modifier.testTag("${uploadTestTagPrefix}_error"),
                )
            }

            OutlinedTextField(
                value = imageUrl,
                onValueChange = {
                    uploadError = null
                    onImageUrlChange(it)
                },
                label = { Text(strings.synneraPasteImageUrlHint) },
                singleLine = true,
                enabled = !controlsDisabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(urlInputTestTag),
            )
        }
    }
}
