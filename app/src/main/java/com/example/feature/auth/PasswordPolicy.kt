package com.example.feature.auth

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

const val MIN_PASSWORD_LENGTH = 10
const val MAX_PASSWORD_LENGTH = 128
const val AUTH_CALLBACK_SCHEME = "ajmericommunity"
const val AUTH_CALLBACK_HOST = "auth-callback"
const val AUTH_CALLBACK_URI = "$AUTH_CALLBACK_SCHEME://$AUTH_CALLBACK_HOST"

enum class PasswordValidationError {
    CURRENT_REQUIRED,
    LENGTH_OUT_OF_RANGE,
    MISMATCH,
}

fun validateNewPassword(
    newPassword: String,
    confirmPassword: String,
): PasswordValidationError? {
    if (newPassword.length !in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) {
        return PasswordValidationError.LENGTH_OUT_OF_RANGE
    }
    if (newPassword != confirmPassword) {
        return PasswordValidationError.MISMATCH
    }
    return null
}

fun validateChangePassword(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
): PasswordValidationError? {
    if (currentPassword.isEmpty()) {
        return PasswordValidationError.CURRENT_REQUIRED
    }
    return validateNewPassword(newPassword, confirmPassword)
}

sealed interface ParsedRecoveryLink {
    data class TokenPair(
        val accessToken: String,
        val refreshToken: String,
    ) : ParsedRecoveryLink

    data class PkceCode(
        val code: String,
    ) : ParsedRecoveryLink
}

/**
 * Parses a Supabase password-recovery callback URL (query string and/or fragment).
 * Supports both implicit flow (`#access_token=...&refresh_token=...&type=recovery`)
 * and PKCE flow (`?code=...&type=recovery`).
 * Returns null for any non-recovery or malformed URL.
 */
fun parsePasswordRecoveryUrl(rawUrl: String?): ParsedRecoveryLink? {
    val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != AUTH_CALLBACK_SCHEME && scheme != "https" && scheme != "http") {
        return null
    }
    if (scheme == AUTH_CALLBACK_SCHEME && !uri.host.equals(AUTH_CALLBACK_HOST, ignoreCase = true)) {
        return null
    }

    val queryParams = parseQueryParams(uri.rawQuery)
    val fragmentParams = parseQueryParams(uri.rawFragment)
    val merged = HashMap<String, String>(queryParams.size + fragmentParams.size)
    merged.putAll(queryParams)
    merged.putAll(fragmentParams)

    val type = merged["type"]?.lowercase()
    val accessToken = merged["access_token"]?.takeIf { it.isNotBlank() }
    val refreshToken = merged["refresh_token"]?.takeIf { it.isNotBlank() }
    if (type == "recovery" && accessToken != null && refreshToken != null) {
        return ParsedRecoveryLink.TokenPair(
            accessToken = accessToken,
            refreshToken = refreshToken,
        )
    }

    val code = merged["code"]?.takeIf { it.isNotBlank() }
    if (code != null && (type == null || type == "recovery")) {
        return ParsedRecoveryLink.PkceCode(code = code)
    }

    return null
}

private fun parseQueryParams(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, String>()
    raw.split('&').forEach { pair ->
        if (pair.isBlank()) return@forEach
        val eqIdx = pair.indexOf('=')
        if (eqIdx <= 0) return@forEach
        val key = decodeUrlComponent(pair.substring(0, eqIdx))
        val value = decodeUrlComponent(pair.substring(eqIdx + 1))
        if (key.isNotEmpty()) {
            result[key] = value
        }
    }
    return result
}

private fun decodeUrlComponent(raw: String): String =
    runCatching { URLDecoder.decode(raw, StandardCharsets.UTF_8.name()) }.getOrDefault(raw)
