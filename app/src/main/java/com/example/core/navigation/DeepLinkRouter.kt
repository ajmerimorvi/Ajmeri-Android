package com.example.core.navigation

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Validated incoming deep links supported by Ajmeri Community Android (PWA V1.10.2 parity).
 */
sealed interface AppDeepLink {
    data class Family(val familyId: String) : AppDeepLink
    data class Business(val businessId: String) : AppDeepLink
    data class V3Event(val eventId: String) : AppDeepLink
    data class Recovery(val rawUrl: String) : AppDeepLink

    /**
     * Reserved for Step 8 (Chat): `/?chat=announcements|general` (optional `&message=<uuid>`).
     * Parsed and safely ignored until Step 8 wires the Chat tab.
     */
    data class ChatReserved(val channel: String, val messageId: String?) : AppDeepLink
}

object DeepLinkRouter {

    /** Strict 36-char UUID format check matching Step 2 security spec. */
    val UUID_REGEX = Regex("^[0-9a-fA-F-]{36}$")

    private val ALLOWED_CHAT_CHANNELS = setOf("announcements", "general")
    private const val RECOVERY_SCHEME = "ajmericommunity"
    private const val RECOVERY_HOST = "auth-callback"

    fun isValidUuid(candidate: String?): Boolean {
        val trimmed = candidate?.trim() ?: return false
        return UUID_REGEX.matches(trimmed)
    }

    /**
     * Pure JVM parser for incoming ACTION_VIEW URLs.
     *
     * Handles:
     * - `ajmericommunity://auth-callback?...` / `#...` (Supabase recovery)
     * - `https://<expectedHost>/...?type=recovery` or `#...type=recovery...` / `access_token=` / `code=`
     * - `https://<expectedHost>/?family=<uuid>`
     * - `https://<expectedHost>/?business=<uuid>`
     * - `https://<expectedHost>/?v3event=<uuid>`
     * - `https://<expectedHost>/?chat=announcements|general` (`&message=<uuid>`)
     */
    fun parse(
        rawUrl: String?,
        expectedHost: String,
    ): AppDeepLink? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()

        // Custom scheme recovery callback
        if (scheme == RECOVERY_SCHEME && host == RECOVERY_HOST) {
            return AppDeepLink.Recovery(trimmed)
        }

        // Only accept HTTPS links for the configured PWA host
        val normalizedExpectedHost = expectedHost.trim().lowercase()
        if (scheme != "https" || normalizedExpectedHost.isEmpty() || host != normalizedExpectedHost) {
            return null
        }

        val queryParams = parseQueryParams(uri.rawQuery)
        val fragmentParams = parseQueryParams(uri.rawFragment)

        // Supabase password recovery redirect landing on the PWA origin
        val typeParam = queryParams["type"] ?: fragmentParams["type"]
        val hasRecoveryToken =
            typeParam.equals("recovery", ignoreCase = true) ||
                fragmentParams.containsKey("access_token") && typeParam.equals("recovery", ignoreCase = true) ||
                (queryParams.containsKey("code") && typeParam.equals("recovery", ignoreCase = true))
        if (hasRecoveryToken) {
            return AppDeepLink.Recovery(trimmed)
        }

        queryParams["family"]?.let { value ->
            return if (isValidUuid(value)) AppDeepLink.Family(value.trim()) else null
        }

        queryParams["business"]?.let { value ->
            return if (isValidUuid(value)) AppDeepLink.Business(value.trim()) else null
        }

        queryParams["v3event"]?.let { value ->
            return if (isValidUuid(value)) AppDeepLink.V3Event(value.trim()) else null
        }

        queryParams["chat"]?.let { channel ->
            val normalizedChannel = channel.trim().lowercase()
            if (normalizedChannel !in ALLOWED_CHAT_CHANNELS) return null
            val rawMessageId = queryParams["message"]?.trim()
            val messageId = when {
                rawMessageId.isNullOrEmpty() -> null
                isValidUuid(rawMessageId) -> rawMessageId
                else -> null
            }
            return AppDeepLink.ChatReserved(
                channel = normalizedChannel,
                messageId = messageId,
            )
        }

        return null
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        rawQuery.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            val rawKey = if (idx >= 0) pair.substring(0, idx) else pair
            val rawValue = if (idx >= 0) pair.substring(idx + 1) else ""
            val key = decodeComponent(rawKey)
            val value = decodeComponent(rawValue)
            if (key.isNotEmpty() && !result.containsKey(key)) {
                result[key] = value
            }
        }
        return result
    }

    private fun decodeComponent(raw: String): String = runCatching {
        URLDecoder.decode(raw, StandardCharsets.UTF_8.name())
    }.getOrDefault(raw)
}
