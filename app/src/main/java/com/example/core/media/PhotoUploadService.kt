package com.example.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.config.formatCleanSupabaseError
import com.example.core.i18n.AppStrings
import com.example.feature.admin.AdminPersonRepository
import com.example.feature.admin.SuperAdminRepository
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class PhotoUploadErrorKind {
    ADMIN_ONLY,
    SIGN_IN_REQUIRED,
    INVALID_TYPE,
    TOO_LARGE,
    UNAVAILABLE,
    UPLOAD_FAILED,
}

class PhotoUploadException(
    val kind: PhotoUploadErrorKind,
    val cleanServerMessage: String? = null,
) : Exception(cleanServerMessage ?: kind.name)

@Serializable
data class ImageKitAuthPayload(
    @SerialName("token")
    val token: String? = null,
    @SerialName("expire")
    val expire: JsonPrimitive? = null,
    @SerialName("signature")
    val signature: String? = null,
    @SerialName("publicKey")
    val publicKey: String? = null,
)

data class ValidatedImageKitAuth(
    val token: String,
    val expire: String,
    val signature: String,
    val publicKey: String,
)

@Serializable
data class ImageKitUploadResponse(
    @SerialName("url")
    val url: String? = null,
    @SerialName("message")
    val message: String? = null,
)

private val ALLOWED_PHOTO_MIME_TYPES = setOf(
    "image/jpeg",
    "image/jpg",
    "image/png",
    "image/webp",
)

const val PHOTO_MAX_LONGEST_SIDE_PX = 1600
const val PHOTO_JPEG_QUALITY = 85
const val PHOTO_MAX_BYTES = 5L * 1024L * 1024L
const val IMAGEKIT_FAMILY_FOLDER = "ajmeri/families"
const val IMAGEKIT_PERSON_FOLDER = "ajmeri/persons"
const val IMAGEKIT_BUSINESS_LOGOS_FOLDER = "ajmeri/business/logos"
const val IMAGEKIT_BUSINESS_PHOTOS_FOLDER = "ajmeri/business/photos"
const val IMAGEKIT_EVENTS_FOLDER = "ajmeri/events"
const val IMAGEKIT_TRUST_QR_FOLDER = "ajmeri/trust/qr"
const val IMAGEKIT_TRUST_TRUSTEES_FOLDER = "ajmeri/trust/trustees"
const val IMAGEKIT_SYNNERA_ADS_FOLDER = "ajmeri/ads"
const val IMAGEKIT_CHAT_MEDIA_FOLDER = "ajmeri/chat-media"
const val IMAGEKIT_CHAT_VOICE_FOLDER = "ajmeri/chat-voice"
const val CHAT_VOICE_MAX_BYTES = 1L * 1024L * 1024L
private const val IMAGEKIT_UPLOAD_ENDPOINT = "https://upload.imagekit.io/api/v1/files/upload"
private const val IMAGEKIT_AUTH_FUNCTION = "imagekit-auth"
private const val DEFAULT_FAMILY_PHOTO_VISIBILITY = "members"

fun isAllowedPhotoMimeType(mimeType: String?): Boolean {
    val normalized = mimeType?.trim()?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim()
    return normalized != null && normalized in ALLOWED_PHOTO_MIME_TYPES
}

fun computeScaledDimensions(
    width: Int,
    height: Int,
    maxLongestSide: Int = PHOTO_MAX_LONGEST_SIDE_PX,
): Pair<Int, Int> {
    if (width <= 0 || height <= 0) return 0 to 0
    val longest = max(width, height)
    if (longest <= maxLongestSide) return width to height
    val scale = maxLongestSide.toDouble() / longest.toDouble()
    val targetW = (width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (height * scale).roundToInt().coerceAtLeast(1)
    return targetW to targetH
}

fun parseImageKitAuth(rawJson: String): ValidatedImageKitAuth? {
    val parsed = runCatching {
        SupabaseClientProvider.appJson.decodeFromString<ImageKitAuthPayload>(rawJson)
    }.getOrNull() ?: return null

    val token = parsed.token?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val expire = parsed.expire?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val signature = parsed.signature?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val publicKey = parsed.publicKey?.trim()?.takeIf { it.isNotEmpty() } ?: return null

    return ValidatedImageKitAuth(
        token = token,
        expire = expire,
        signature = signature,
        publicKey = publicKey,
    )
}

fun extractImageKitHttpsUrl(rawJson: String): String? {
    val parsed = runCatching {
        SupabaseClientProvider.appJson.decodeFromString<ImageKitUploadResponse>(rawJson)
    }.getOrNull() ?: return null

    val url = parsed.url?.trim() ?: return null
    return url.takeIf(::isValidHttpsPhotoUrl)
}

/**
 * Validates that [rawUrl] is a well-formed HTTPS URL before persisting it via RPCs such as
 * `set_my_person_photo`. Accepts `https://` URLs with a valid host; rejects empty strings,
 * `http://` URLs, and arbitrary non-URL text.
 */
fun isValidHttpsPhotoUrl(rawUrl: String?): Boolean {
    val trimmed = rawUrl?.trim() ?: return false
    if (trimmed.isEmpty()) return false
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    if (trimmed.any { it.isWhitespace() }) return false
    return runCatching {
        val uri = java.net.URI(trimmed)
        val host = uri.host
        uri.scheme.equals("https", ignoreCase = true) &&
            !host.isNullOrBlank() &&
            host.contains('.') &&
            !host.startsWith('.') &&
            !host.endsWith('.')
    }.getOrDefault(false)
}

fun isNonAdminUploadError(statusCode: Int?, rawErrorText: String?): Boolean {
    if (statusCode == 401 || statusCode == 403) return true
    val text = rawErrorText?.lowercase(Locale.ROOT) ?: return false
    return text.contains("only admin") ||
        text.contains("admins only") ||
        text.contains("admin required") ||
        text.contains("forbidden") ||
        text.contains("not authorized") ||
        text.contains("unauthorized") ||
        text.contains("insufficient privilege") ||
        text.contains("permission denied") ||
        text.contains("42501")
}

fun formatPhotoUploadError(error: Throwable, strings: AppStrings): String {
    if (error is PhotoUploadException) {
        return when (error.kind) {
            PhotoUploadErrorKind.ADMIN_ONLY -> strings.photoErrAdminOnly
            PhotoUploadErrorKind.SIGN_IN_REQUIRED -> strings.photoErrSignInRequired
            PhotoUploadErrorKind.INVALID_TYPE -> strings.photoErrInvalidType
            PhotoUploadErrorKind.TOO_LARGE -> strings.photoErrTooLarge
            PhotoUploadErrorKind.UNAVAILABLE -> strings.photoErrUnavailable
            PhotoUploadErrorKind.UPLOAD_FAILED -> error.cleanServerMessage ?: strings.photoErrUploadFailed
        }
    }
    val clean = formatCleanSupabaseError(error)
    if (isNonAdminUploadError(statusCode = null, rawErrorText = clean)) {
        return strings.photoErrAdminOnly
    }
    return clean
}

class PhotoUploadService(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
    private val superAdminRepository: SuperAdminRepository = SuperAdminRepository(clientProvider),
    private val personRepository: AdminPersonRepository = AdminPersonRepository(clientProvider),
) {

    suspend fun uploadFamilyPhoto(
        context: Context,
        familyId: String,
        imageUri: Uri,
    ): Result<String> = runIoCatching {
        val uploadedUrl = uploadImageToImageKit(
            context = context,
            imageUri = imageUri,
            folder = IMAGEKIT_FAMILY_FOLDER,
            filePrefix = "family_${sanitizeFileSegment(familyId)}",
        )
        applyFamilyPhotoRpc(familyId = familyId, photoUrl = uploadedUrl)
        uploadedUrl
    }

    suspend fun removeFamilyPhoto(
        familyId: String,
    ): Result<Unit> = runIoCatching {
        applyFamilyPhotoRpc(familyId = familyId, photoUrl = null)
    }

    suspend fun uploadPersonPhoto(
        context: Context,
        personId: String,
        imageUri: Uri,
    ): Result<String> = runIoCatching {
        val uploadedUrl = uploadImageToImageKit(
            context = context,
            imageUri = imageUri,
            folder = IMAGEKIT_PERSON_FOLDER,
            filePrefix = "person_${sanitizeFileSegment(personId)}",
        )
        applyPersonPhotoRpc(personId = personId, photoUrl = uploadedUrl)
        uploadedUrl
    }

    suspend fun removePersonPhoto(
        personId: String,
    ): Result<Unit> = runIoCatching {
        applyPersonPhotoRpc(personId = personId, photoUrl = null)
    }

    /**
     * Reusable image upload helper for any active signed-in member.
     * Validates MIME type (JPEG/PNG/WebP), compresses to <=1600px JPEG 85 (<=5 MB),
     * calls imagekit-auth, uploads to ImageKit under [folder], and returns only the https URL.
     * Does NOT call any family or person RPC.
     */
    suspend fun uploadImageToFolder(
        context: Context,
        uri: Uri,
        folder: String,
    ): Result<String> = runIoCatching {
        val cleanFolder = folder.trim().trim('/')
        val prefixSegment = sanitizeFileSegment(cleanFolder.substringAfterLast('/', "media"))
        uploadImageToImageKit(
            context = context,
            imageUri = uri,
            folder = cleanFolder,
            filePrefix = prefixSegment,
        )
    }

    /**
     * Reusable audio upload helper for Community Chat voice notes.
     * Validates max size (<=1 MB), fetches `imagekit-auth`, uploads to ImageKit under [folder],
     * and returns only the https CDN URL.
     */
    suspend fun uploadAudioToFolder(
        audioFile: File,
        folder: String = IMAGEKIT_CHAT_VOICE_FOLDER,
        mimeType: String = "audio/mp4",
        maxBytes: Long = CHAT_VOICE_MAX_BYTES,
    ): Result<String> = runIoCatching {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
        val accessToken = clientProvider().auth.currentAccessTokenOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw PhotoUploadException(PhotoUploadErrorKind.SIGN_IN_REQUIRED)

        if (!audioFile.exists() || audioFile.length() <= 0L) {
            throw PhotoUploadException(PhotoUploadErrorKind.UPLOAD_FAILED)
        }
        if (audioFile.length() > maxBytes) {
            throw PhotoUploadException(PhotoUploadErrorKind.TOO_LARGE)
        }

        val cleanFolder = folder.trim().trim('/')
        val ext = when {
            mimeType.contains("mp3", ignoreCase = true) || mimeType.contains("mpeg", ignoreCase = true) -> "mp3"
            mimeType.contains("webm", ignoreCase = true) -> "webm"
            mimeType.contains("ogg", ignoreCase = true) -> "ogg"
            else -> "m4a"
        }
        val fileName = "voice_${System.currentTimeMillis()}.$ext"
        val audioBytes = audioFile.readBytes()

        HttpClient(OkHttp).use { httpClient ->
            val auth = fetchImageKitAuth(httpClient = httpClient, accessToken = accessToken)
            postToImageKit(
                httpClient = httpClient,
                fileBytes = audioBytes,
                contentType = mimeType,
                fileName = fileName,
                folder = cleanFolder,
                auth = auth,
            )
        }
    }

    private suspend fun uploadImageToImageKit(
        context: Context,
        imageUri: Uri,
        folder: String,
        filePrefix: String,
    ): String {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
        val accessToken = clientProvider().auth.currentAccessTokenOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw PhotoUploadException(PhotoUploadErrorKind.SIGN_IN_REQUIRED)

        var cacheFile: File? = null
        try {
            cacheFile = prepareCompressedJpegFile(context = context, imageUri = imageUri)
            val jpegBytes = cacheFile.readBytes()
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.jpg"

            HttpClient(OkHttp).use { httpClient ->
                val auth = fetchImageKitAuth(httpClient = httpClient, accessToken = accessToken)
                return postToImageKit(
                    httpClient = httpClient,
                    fileBytes = jpegBytes,
                    contentType = ContentType.Image.JPEG.toString(),
                    fileName = fileName,
                    folder = folder,
                    auth = auth,
                )
            }
        } finally {
            runCatching { cacheFile?.delete() }
        }
    }

    private fun prepareCompressedJpegFile(
        context: Context,
        imageUri: Uri,
    ): File {
        val resolver = context.contentResolver
        val resolverMime = resolver.getType(imageUri)
        if (resolverMime != null && !isAllowedPhotoMimeType(resolverMime)) {
            throw PhotoUploadException(PhotoUploadErrorKind.INVALID_TYPE)
        }

        // Pass 1: inspect bounds & actual image MIME type without loading pixels into RAM
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: throw PhotoUploadException(PhotoUploadErrorKind.INVALID_TYPE)

        if (!isAllowedPhotoMimeType(boundsOptions.outMimeType) ||
            boundsOptions.outWidth <= 0 ||
            boundsOptions.outHeight <= 0
        ) {
            throw PhotoUploadException(PhotoUploadErrorKind.INVALID_TYPE)
        }

        // Read EXIF orientation when available (API 24+ supports InputStream)
        val exifOrientation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                resolver.openInputStream(imageUri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
        } else {
            ExifInterface.ORIENTATION_NORMAL
        }

        // Pass 2: decode with power-of-two subsampling to prevent OOM
        val sampleSize = computeInSampleSize(
            width = boundsOptions.outWidth,
            height = boundsOptions.outHeight,
            maxLongestSide = PHOTO_MAX_LONGEST_SIDE_PX,
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw PhotoUploadException(PhotoUploadErrorKind.INVALID_TYPE)

        var oriented = decoded
        var scaled: Bitmap? = null
        val tempFile = File.createTempFile("ajmeri_photo_", ".jpg", context.cacheDir)
        try {
            oriented = applyExifOrientation(decoded, exifOrientation)
            val (targetW, targetH) = computeScaledDimensions(
                width = oriented.width,
                height = oriented.height,
                maxLongestSide = PHOTO_MAX_LONGEST_SIDE_PX,
            )
            val finalBitmap = if (targetW > 0 && targetH > 0 &&
                (targetW != oriented.width || targetH != oriented.height)
            ) {
                Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also { scaled = it }
            } else {
                oriented
            }

            FileOutputStream(tempFile).use { output ->
                val compressed = finalBitmap.compress(Bitmap.CompressFormat.JPEG, PHOTO_JPEG_QUALITY, output)
                if (!compressed) {
                    throw PhotoUploadException(PhotoUploadErrorKind.UPLOAD_FAILED)
                }
            }

            if (tempFile.length() > PHOTO_MAX_BYTES) {
                runCatching { tempFile.delete() }
                throw PhotoUploadException(PhotoUploadErrorKind.TOO_LARGE)
            }
            return tempFile
        } catch (t: Throwable) {
            runCatching { tempFile.delete() }
            throw t
        } finally {
            scaled?.let { if (it !== oriented) it.recycle() }
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()
        }
    }

    private suspend fun fetchImageKitAuth(
        httpClient: HttpClient,
        accessToken: String,
    ): ValidatedImageKitAuth {
        val url = "${SupabaseConfig.supabaseUrl.trimEnd('/')}/functions/v1/$IMAGEKIT_AUTH_FUNCTION"
        val response = try {
            httpClient.get(url) {
                header("apikey", SupabaseConfig.supabaseAnonKey)
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            throw PhotoUploadException(PhotoUploadErrorKind.UNAVAILABLE)
        }

        val bodyText = runCatching { response.bodyAsText() }.getOrDefault("")
        val statusCode = response.status.value
        if (!response.status.isSuccess()) {
            if (statusCode == 401 || statusCode == 403) {
                throw PhotoUploadException(PhotoUploadErrorKind.SIGN_IN_REQUIRED)
            }
            throw PhotoUploadException(PhotoUploadErrorKind.UNAVAILABLE)
        }

        return parseImageKitAuth(bodyText)
            ?: throw PhotoUploadException(PhotoUploadErrorKind.UNAVAILABLE)
    }

    private suspend fun postToImageKit(
        httpClient: HttpClient,
        fileBytes: ByteArray,
        contentType: String,
        fileName: String,
        folder: String,
        auth: ValidatedImageKitAuth,
    ): String {
        val response = try {
            httpClient.submitFormWithBinaryData(
                url = IMAGEKIT_UPLOAD_ENDPOINT,
                formData = formData {
                    append(
                        key = "file",
                        value = fileBytes,
                        headers = Headers.build {
                            append(HttpHeaders.ContentType, contentType)
                            append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                        },
                    )
                    append("fileName", fileName)
                    append("publicKey", auth.publicKey)
                    append("signature", auth.signature)
                    append("expire", auth.expire)
                    append("token", auth.token)
                    append("folder", folder)
                },
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            throw PhotoUploadException(PhotoUploadErrorKind.UPLOAD_FAILED)
        }

        val bodyText = runCatching { response.bodyAsText() }.getOrDefault("")
        if (!response.status.isSuccess()) {
            val safeMessage = extractSafeJsonMessage(bodyText)
            throw PhotoUploadException(
                kind = PhotoUploadErrorKind.UPLOAD_FAILED,
                cleanServerMessage = safeMessage,
            )
        }

        return extractImageKitHttpsUrl(bodyText)
            ?: throw PhotoUploadException(PhotoUploadErrorKind.UPLOAD_FAILED)
    }

    private suspend fun applyFamilyPhotoRpc(
        familyId: String,
        photoUrl: String?,
    ) {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
        val currentPhotoVisibility = superAdminRepository.listFieldVisibility(familyId)
            .getOrNull()
            ?.firstOrNull { it.fieldKey.equals("photo", ignoreCase = true) }
            ?.visibility
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_FAMILY_PHOTO_VISIBILITY

        val params = buildJsonObject {
            putIdValue("p_family_id", familyId)
            if (photoUrl == null) {
                put("p_photo_url", JsonNull)
            } else {
                put("p_photo_url", photoUrl)
            }
            put("p_photo_visibility", currentPhotoVisibility)
        }
        clientProvider().postgrest.rpc("set_family_photo", params)
    }

    private suspend fun applyPersonPhotoRpc(
        personId: String,
        photoUrl: String?,
    ) {
        val data = buildJsonObject {
            if (photoUrl == null) {
                put("photo_url", JsonNull)
            } else {
                put("photo_url", photoUrl)
            }
        }
        personRepository.updatePerson(personId = personId, data = data).getOrThrow()
    }

    private suspend inline fun <T> runIoCatching(crossinline block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun JsonObjectBuilder.putIdValue(key: String, rawId: String) {
        val trimmed = rawId.trim()
        val asLong = trimmed.toLongOrNull()
        if (asLong != null) put(key, asLong) else put(key, trimmed)
    }
}

private fun computeInSampleSize(width: Int, height: Int, maxLongestSide: Int): Int {
    var sampleSize = 1
    var halfW = width / 2
    var halfH = height / 2
    while (max(halfW / sampleSize, halfH / sampleSize) >= maxLongestSide) {
        sampleSize *= 2
    }
    return sampleSize.coerceAtLeast(1)
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.preScale(-1f, 1f)
        }
        else -> return bitmap
    }
    return runCatching {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
}

private fun sanitizeFileSegment(raw: String): String =
    raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifEmpty { "item" }

private fun extractSafeJsonMessage(rawBody: String): String? {
    val obj = runCatching {
        SupabaseClientProvider.appJson.parseToJsonElement(rawBody) as? JsonObject
    }.getOrNull() ?: return null
    val msg = (obj["message"] as? JsonPrimitive)?.contentOrNull
        ?: (obj["error"] as? JsonPrimitive)?.contentOrNull
        ?: return null
    val clean = msg.trim()
    if (clean.isEmpty()) return null
    // Never surface any secret-bearing message
    val lower = clean.lowercase(Locale.ROOT)
    if (lower.contains("token") || lower.contains("signature") || lower.contains("publickey") || lower.contains("authorization")) {
        return null
    }
    return clean.take(240)
}
