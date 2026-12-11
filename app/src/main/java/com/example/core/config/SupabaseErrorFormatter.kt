package com.example.core.config

import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.IOException

private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
private val BEARER_OR_JWT_REGEX = Regex(
    """(?:Bearer\s+\S+|eyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{4,})""",
    RegexOption.IGNORE_CASE,
)
private val SENSITIVE_KV_REGEX = Regex(
    """(?i)\b(?:apikey|api_key|authorization|access_token|refresh_token|anon_key|secret|token|signature|publickey|public_key)\s*[:=]\s*\S+""",
)
private val METADATA_CUTOFF_REGEX = Regex(
    """(?im)^(?:URL|Headers|Http Method|Request|Response Headers)\s*:.*$""",
)
private val INLINE_METADATA_CUTOFF_REGEX = Regex(
    """(?i)\s*(?:\bURL\s*:|\bHeaders\s*:|\bHttp Method\s*:).*$""",
)

/**
 * Formats any Supabase/network/serialization error into a clean, safe display string.
 *
 * - Extracts only PostgREST `message`, `code`, `details`, and `hint` when available.
 * - Never includes raw exception dumps, request URLs, headers, tokens, or API keys.
 */
fun formatCleanSupabaseError(throwable: Throwable): String {
    if (throwable is SupabaseNotConfiguredException) {
        return "App backend configuration is missing."
    }

    if (throwable is PostgrestRestException) {
        val rawFirstLine = extractBeforeMetadata(throwable.message)
        val parsedJson = tryParseEmbeddedJson(throwable.error)
            ?: tryParseEmbeddedJson(throwable.description)
            ?: tryParseEmbeddedJson(rawFirstLine)
        val message = sanitizeText(
            parsedJson?.stringField("message")
                ?: throwable.error.takeIf { it.isNotBlank() }
                ?: throwable.description
                ?: rawFirstLine,
        )
        val code = sanitizeText(throwable.code ?: parsedJson?.stringField("code"))
        val rawDetails = when (val d = throwable.details) {
            null, is JsonNull -> null
            is JsonPrimitive -> d.contentOrNull
            else -> d.toString()
        }
        val details = sanitizeText(rawDetails ?: parsedJson?.stringField("details"))
        val hint = sanitizeText(throwable.hint ?: parsedJson?.stringField("hint"))
        return assembleParts(message = message, code = code, details = details, hint = hint)
            ?: DEFAULT_ERROR_MESSAGE
    }

    if (throwable is RestException) {
        val rawFirstLine = extractBeforeMetadata(throwable.message)
        val parsedJson = tryParseEmbeddedJson(throwable.description)
            ?: tryParseEmbeddedJson(rawFirstLine)
            ?: tryParseEmbeddedJson(throwable.error)
        val message = sanitizeText(
            parsedJson?.stringField("message")
                ?: parsedJson?.stringField("error_description")
                ?: parsedJson?.stringField("msg")
                ?: throwable.error.takeIf { it.isNotBlank() }
                ?: throwable.description
                ?: rawFirstLine,
        )
        val code = sanitizeText(
            parsedJson?.stringField("code")
                ?: parsedJson?.stringField("error_code"),
        )
        val details = sanitizeText(parsedJson?.stringField("details"))
        val hint = sanitizeText(parsedJson?.stringField("hint"))
        return assembleParts(message = message, code = code, details = details, hint = hint)
            ?: DEFAULT_ERROR_MESSAGE
    }

    // Check if an underlying cause is a RestException / PostgrestRestException
    val restCause = generateSequence(throwable.cause) { it.cause }
        .take(5)
        .firstOrNull { it is RestException }
    if (restCause != null) {
        return formatCleanSupabaseError(restCause)
    }

    if (throwable is SerializationException) {
        return "Unable to read server response data."
    }

    if (throwable is HttpRequestException || throwable is IOException) {
        return "Network error. Please check your internet connection and try again."
    }

    val rawFirstLine = extractBeforeMetadata(throwable.message)
    val parsedJson = tryParseEmbeddedJson(rawFirstLine)
    if (parsedJson != null) {
        val assembled = assembleParts(
            message = sanitizeText(
                parsedJson.stringField("message")
                    ?: parsedJson.stringField("error_description")
                    ?: parsedJson.stringField("msg"),
            ),
            code = sanitizeText(parsedJson.stringField("code")),
            details = sanitizeText(parsedJson.stringField("details")),
            hint = sanitizeText(parsedJson.stringField("hint")),
        )
        if (assembled != null) return assembled
    }

    return sanitizeText(rawFirstLine) ?: DEFAULT_ERROR_MESSAGE
}

private fun assembleParts(
    message: String?,
    code: String?,
    details: String?,
    hint: String?,
): String? {
    val lines = buildList {
        if (!message.isNullOrBlank()) add(message)
        if (!code.isNullOrBlank()) add("Code: $code")
        if (!details.isNullOrBlank() && !details.equals(message, ignoreCase = true)) {
            add("Details: $details")
        }
        if (!hint.isNullOrBlank()) add("Hint: $hint")
    }
    return lines.takeIf { it.isNotEmpty() }?.joinToString("\n")
}

private fun extractBeforeMetadata(raw: String?): String? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val keptLines = text.lineSequence()
        .map { it.trim() }
        .takeWhile { line ->
            !line.startsWith("URL:", ignoreCase = true) &&
                !line.startsWith("Headers:", ignoreCase = true) &&
                !line.startsWith("Http Method:", ignoreCase = true) &&
                !line.startsWith("Request:", ignoreCase = true)
        }
        .filter { it.isNotEmpty() }
        .toList()
    return keptLines.joinToString("\n").takeIf { it.isNotBlank() }
}

private fun tryParseEmbeddedJson(raw: String?): JsonObject? {
    val text = raw?.trim() ?: return null
    val start = text.indexOf('{')
    val end = text.lastIndexOf('}')
    if (start < 0 || end <= start) return null
    val candidate = text.substring(start, end + 1)
    return runCatching {
        SupabaseClientProvider.appJson.parseToJsonElement(candidate) as? JsonObject
    }.getOrNull()
}

private fun JsonObject.stringField(key: String): String? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    val value = primitive.contentOrNull?.trim() ?: return null
    return value.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}

private fun sanitizeText(raw: String?): String? {
    val input = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (input.equals("null", ignoreCase = true)) return null

    var cleaned = input
        .replace(METADATA_CUTOFF_REGEX, "")
        .replace(INLINE_METADATA_CUTOFF_REGEX, "")
        .replace(URL_REGEX, "")
        .replace(BEARER_OR_JWT_REGEX, "")
        .replace(SENSITIVE_KV_REGEX, "")
        .lines()
        .map { it.trim() }
        .filter { line ->
            line.isNotEmpty() &&
                !line.startsWith("at ") &&
                !line.contains("Authorization", ignoreCase = true) &&
                !line.contains("apikey", ignoreCase = true) &&
                !line.contains("x-client-info", ignoreCase = true)
        }
        .joinToString("\n")
        .trim()

    // Strip leading exception class prefixes like "java.lang.IllegalStateException: "
    cleaned = cleaned.replace(Regex("""^(?:[a-zA-Z0-9_]+\.)+[A-Za-z0-9_$]+Exception:\s*"""), "")
    cleaned = cleaned.trim()

    if (cleaned.isEmpty() || cleaned == "{}" || cleaned == "[]") return null
    return cleaned.take(360)
}

private const val DEFAULT_ERROR_MESSAGE = "Something went wrong. Please try again."
