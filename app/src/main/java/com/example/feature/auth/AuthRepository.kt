package com.example.feature.auth

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.model.ProfileRow
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class SupabaseNotConfiguredException : IllegalStateException("Supabase placeholders are not configured.")

class ProfileRoleVerificationException(message: String) : IllegalStateException(message)

class LoginOriginNotAllowedException : IllegalStateException("Origin not allowed.")

class GenericLoginException : IllegalStateException("Invalid credentials or unable to sign in.")

enum class SessionEndReason {
    UNAUTHORIZED_REFRESH_REJECTED,
    PROFILE_MISSING,
    ACCOUNT_INACTIVE,
    ROLE_INVALID,
    SIGNED_OUT_ELSEWHERE,
}

sealed interface ProfileVerificationResult {
    data class Valid(val profile: UserProfile) : ProfileVerificationResult
    data class Invalid(
        val reason: String,
        val endReason: SessionEndReason = SessionEndReason.PROFILE_MISSING,
    ) : ProfileVerificationResult
    data class TransientError(val error: Throwable) : ProfileVerificationResult
}

sealed interface SessionRestoreResult {
    data class Authenticated(val profile: UserProfile) : SessionRestoreResult
    data object NoSession : SessionRestoreResult
    data class Invalid(
        val reason: String,
        val endReason: SessionEndReason,
    ) : SessionRestoreResult
    data class TransientError(val error: Throwable) : SessionRestoreResult
}

internal fun isOriginNotAllowedError(statusCode: Int, text: String?): Boolean =
    statusCode == 403 && text?.contains("Origin not allowed", ignoreCase = true) == true

internal fun evaluateProfileRow(row: ProfileRow?): ProfileVerificationResult {
    if (row == null) {
        return ProfileVerificationResult.Invalid(
            reason = "Missing profile.",
            endReason = SessionEndReason.PROFILE_MISSING,
        )
    }
    if (row.isActive == false) {
        return ProfileVerificationResult.Invalid(
            reason = "Account is inactive.",
            endReason = SessionEndReason.ACCOUNT_INACTIVE,
        )
    }
    val verifiedRole = UserRole.fromDatabaseValue(row.role)
        ?: return ProfileVerificationResult.Invalid(
            reason = "Missing or invalid role.",
            endReason = SessionEndReason.ROLE_INVALID,
        )
    return ProfileVerificationResult.Valid(
        UserProfile(
            id = row.id,
            role = verifiedRole,
            fullName = row.fullName,
            memberId = row.memberId,
        ),
    )
}

internal fun isTransientNetworkError(error: Throwable): Boolean {
    var cursor: Throwable? = error
    var depth = 0
    while (cursor != null && depth < 6) {
        when (cursor) {
            is HttpRequestException,
            is IOException,
            is SocketTimeoutException,
            is UnknownHostException,
            -> return true

            is RestException -> {
                val code = cursor.statusCode
                if (code == 408 || code == 429 || code in 500..599) {
                    return true
                }
            }
        }
        cursor = cursor.cause
        depth++
    }
    return false
}

internal fun isUnauthorizedError(error: Throwable): Boolean {
    var cursor: Throwable? = error
    var depth = 0
    while (cursor != null && depth < 6) {
        if (cursor is RestException && cursor.statusCode == 401) return true
        cursor = cursor.cause
        depth++
    }
    return false
}

/**
 * Returns true only for a definite auth rejection from the refresh endpoint
 * (HTTP 400/401/403 or invalid/revoked refresh token messages).
 * Network errors, timeouts, 408, 429, and 5xx always return false.
 */
internal fun isDefiniteAuthRejection(error: Throwable): Boolean {
    if (isTransientNetworkError(error)) return false
    var cursor: Throwable? = error
    var depth = 0
    while (cursor != null && depth < 6) {
        if (cursor is RestException) {
            val code = cursor.statusCode
            if (code == 400 || code == 401 || code == 403) return true
        }
        val msg = cursor.message.orEmpty()
        if (msg.contains("invalid_grant", ignoreCase = true) ||
            msg.contains("invalid refresh token", ignoreCase = true) ||
            msg.contains("refresh_token_not_found", ignoreCase = true) ||
            msg.contains("refresh token not found", ignoreCase = true) ||
            msg.contains("token has been revoked", ignoreCase = true) ||
            msg.contains("revoked", ignoreCase = true) ||
            msg.contains("session_not_found", ignoreCase = true) ||
            msg.contains("bad_jwt", ignoreCase = true)
        ) {
            return true
        }
        cursor = cursor.cause
        depth++
    }
    return false
}

/**
 * Pure Kotlin URL-safe Base64 decoder (works on Android API 24+ and JVM unit tests).
 */
private fun decodeBase64UrlToString(encoded: String): String? {
    val clean = encoded.replace('-', '+').replace('_', '/')
    val padded = clean + "=".repeat((4 - clean.length % 4) % 4)
    val table = IntArray(128) { -1 }
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    for (i in alphabet.indices) table[alphabet[i].code] = i
    val out = ByteArray((padded.length * 3) / 4)
    var outIndex = 0
    var i = 0
    while (i + 3 < padded.length) {
        val c0 = padded[i].code
        val c1 = padded[i + 1].code
        val c2 = padded[i + 2].code
        val c3 = padded[i + 3].code
        val b0 = if (c0 < 128) table[c0] else -1
        val b1 = if (c1 < 128) table[c1] else -1
        val b2 = if (c2 < 128 && padded[i + 2] != '=') table[c2] else -2
        val b3 = if (c3 < 128 && padded[i + 3] != '=') table[c3] else -2
        if (b0 < 0 || b1 < 0 || b2 == -1 || b3 == -1) return null
        val n = (b0 shl 18) or (b1 shl 12) or ((if (b2 >= 0) b2 else 0) shl 6) or (if (b3 >= 0) b3 else 0)
        out[outIndex++] = ((n shr 16) and 0xFF).toByte()
        if (b2 >= 0) out[outIndex++] = ((n shr 8) and 0xFF).toByte()
        if (b3 >= 0) out[outIndex++] = (n and 0xFF).toByte()
        i += 4
    }
    return String(out, 0, outIndex, Charsets.UTF_8)
}

internal fun decodeJwtExpiryEpochMs(accessToken: String?): Long? {
    val parts = accessToken?.trim()?.split('.') ?: return null
    if (parts.size < 2) return null
    val payloadJson = decodeBase64UrlToString(parts[1]) ?: return null
    return runCatching {
        val expSec = SupabaseClientProvider.appJson.parseToJsonElement(payloadJson)
            .jsonObject["exp"]?.jsonPrimitive?.longOrNull
        expSec?.times(1_000L)
    }.getOrNull()
}

internal fun isAccessTokenExpiringSoon(
    expiresAtEpochMs: Long?,
    nowEpochMs: Long,
    thresholdMs: Long = TOKEN_EXPIRY_REFRESH_THRESHOLD_MS,
): Boolean = expiresAtEpochMs != null && (expiresAtEpochMs - nowEpochMs) <= thresholdMs

internal const val TOKEN_EXPIRY_REFRESH_THRESHOLD_MS = 60_000L
internal const val MISSING_PROFILE_RETRY_DELAY_MS = 2_000L

internal data class SessionTokenSnapshot(
    val accessToken: String?,
    val refreshToken: String?,
)

/**
 * Serializes explicit session refresh attempts with [mutex].
 * - Re-reads the current session inside the lock.
 * - If [failedSnapshot] was supplied (401 retry path) and either accessToken or refreshToken
 *   has already changed, returns false without refreshing so the caller simply retries.
 * - Only calls [performRefresh] when the token is expired or within the expiry threshold.
 * Returns true if [performRefresh] was invoked, false otherwise.
 */
internal suspend fun refreshSessionIfNeededSerialized(
    mutex: Mutex,
    failedSnapshot: SessionTokenSnapshot?,
    readCurrentSession: () -> SessionTokenSnapshot?,
    isExpiringSoon: (accessToken: String?) -> Boolean,
    performRefresh: suspend () -> Unit,
): Boolean = mutex.withLock {
    val current = readCurrentSession() ?: return@withLock false
    if (failedSnapshot != null &&
        (current.accessToken != failedSnapshot.accessToken ||
            current.refreshToken != failedSnapshot.refreshToken)
    ) {
        return@withLock false
    }
    if (!isExpiringSoon(current.accessToken)) {
        return@withLock false
    }
    performRefresh()
    true
}

/**
 * Pure, unit-testable profile verification flow implementing:
 * - Single refresh-and-retry on HTTP 401 (passing the failed request's token snapshot)
 * - Fallback to `profiles` table when `get_my_profile` returns null/empty/undecodable or non-transiently fails
 * - One 2-second delayed full retry when both RPC and `profiles` return no row
 * - Immediate `Invalid` for inactive accounts or invalid roles
 */
internal suspend fun executeVerifyProfileWithRetry(
    callRpc: suspend () -> ProfileRow?,
    readProfilesTable: suspend () -> ProfileRow?,
    refreshSession: suspend () -> Result<Unit>,
    delayMs: suspend (Long) -> Unit = { delay(it) },
): ProfileVerificationResult = executeVerifyProfileWithRetry(
    callRpc = callRpc,
    readProfilesTable = readProfilesTable,
    captureTokenSnapshot = { null },
    refreshSessionWithSnapshot = { _ -> refreshSession() },
    delayMs = delayMs,
)

internal suspend fun executeVerifyProfileWithRetry(
    callRpc: suspend () -> ProfileRow?,
    readProfilesTable: suspend () -> ProfileRow?,
    captureTokenSnapshot: () -> SessionTokenSnapshot?,
    refreshSessionWithSnapshot: suspend (SessionTokenSnapshot?) -> Result<Unit>,
    delayMs: suspend (Long) -> Unit = { delay(it) },
): ProfileVerificationResult {
    var refreshAttempted = false

    suspend fun tryRefreshForUnauthorized(failedSnapshot: SessionTokenSnapshot?): ProfileVerificationResult? {
        if (refreshAttempted) {
            return ProfileVerificationResult.Invalid(
                reason = "Session unauthorized.",
                endReason = SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED,
            )
        }
        refreshAttempted = true
        val refreshResult = try {
            refreshSessionWithSnapshot(failedSnapshot)
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            Result.failure(error)
        }
        val err = refreshResult.exceptionOrNull() ?: return null
        return if (isDefiniteAuthRejection(err)) {
            ProfileVerificationResult.Invalid(
                reason = "Session unauthorized.",
                endReason = SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED,
            )
        } else {
            ProfileVerificationResult.TransientError(err)
        }
    }

    for (attempt in 0..1) {
        // 1. Primary path: RPC `get_my_profile` (retry once after 401 refresh)
        var rpcRow: ProfileRow? = null
        var rpcAttemptedFallback = false
        var rpcRetryCount = 0
        while (true) {
            val snapshotBeforeRpc = captureTokenSnapshot()
            try {
                rpcRow = callRpc()
                break
            } catch (ce: CancellationException) {
                throw ce
            } catch (error: Throwable) {
                if (isUnauthorizedError(error) && rpcRetryCount == 0) {
                    rpcRetryCount++
                    val refreshFailure = tryRefreshForUnauthorized(snapshotBeforeRpc)
                    if (refreshFailure != null) return refreshFailure
                    continue
                }
                if (isTransientNetworkError(error)) {
                    return ProfileVerificationResult.TransientError(error)
                }
                if (isUnauthorizedError(error)) {
                    return ProfileVerificationResult.Invalid(
                        reason = "Session unauthorized.",
                        endReason = SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED,
                    )
                }
                rpcAttemptedFallback = true
                break
            }
        }

        if (!rpcAttemptedFallback && rpcRow != null) {
            return evaluateProfileRow(rpcRow)
        }

        // 2. Fallback path: direct `profiles` table read (when RPC returned null/empty/undecodable or non-transient error)
        var tableRow: ProfileRow? = null
        var tableRetryCount = 0
        while (true) {
            val snapshotBeforeTable = captureTokenSnapshot()
            try {
                tableRow = readProfilesTable()
                break
            } catch (ce: CancellationException) {
                throw ce
            } catch (error: Throwable) {
                if (isUnauthorizedError(error) && tableRetryCount == 0) {
                    tableRetryCount++
                    val refreshFailure = tryRefreshForUnauthorized(snapshotBeforeTable)
                    if (refreshFailure != null) return refreshFailure
                    continue
                }
                if (isTransientNetworkError(error)) {
                    return ProfileVerificationResult.TransientError(error)
                }
                if (isUnauthorizedError(error)) {
                    return ProfileVerificationResult.Invalid(
                        reason = "Session unauthorized.",
                        endReason = SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED,
                    )
                }
                return ProfileVerificationResult.TransientError(error)
            }
        }

        if (tableRow != null) {
            return evaluateProfileRow(tableRow)
        }

        // Both RPC and `profiles` returned no row: wait 2 seconds once and repeat the whole check.
        if (attempt == 0) {
            delayMs(MISSING_PROFILE_RETRY_DELAY_MS)
        }
    }

    return ProfileVerificationResult.Invalid(
        reason = "Missing profile.",
        endReason = SessionEndReason.PROFILE_MISSING,
    )
}

internal fun shouldFallbackToProfilesTable(error: Throwable): Boolean {
    if (isTransientNetworkError(error)) return false
    if (error is RestException && error.statusCode == 401) return false
    return true
}

@Serializable
private data class LoginWithIdentifierResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    val error: String? = null,
    val message: String? = null,
)

open class AuthRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val refreshMutex = Mutex()

    /**
     * Signs in a member using mobile number or Member ID + password via the
     * `login-with-identifier` Edge Function, imports the returned tokens,
     * and verifies the authoritative profile via `get_my_profile` (with `profiles` fallback).
     * Never exposes whether an account exists.
     */
    suspend fun signInMember(identifier: String, password: String): Result<UserProfile> = runCatching {
        ensureConfigured()
        val supabase = clientProvider()

        val response = try {
            supabase.functions.invoke(
                function = EDGE_FUNCTION_LOGIN_IDENTIFIER,
                body = buildJsonObject {
                    put("identifier", identifier.trim())
                    put("password", password)
                },
                headers = Headers.build {
                    append(HttpHeaders.Origin, SupabaseConfig.LOGIN_ALLOWED_ORIGIN)
                },
            )
        } catch (rest: RestException) {
            val detail = listOfNotNull(rest.description, rest.error, rest.message).joinToString(" ")
            if (isOriginNotAllowedError(rest.statusCode, detail)) {
                throw LoginOriginNotAllowedException()
            }
            throw GenericLoginException()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            throw GenericLoginException()
        }

        val responseBody = response.bodyAsText()
        if (!response.status.isSuccess()) {
            if (isOriginNotAllowedError(response.status.value, responseBody)) {
                throw LoginOriginNotAllowedException()
            }
            throw GenericLoginException()
        }

        val payload = runCatching {
            SupabaseClientProvider.appJson.decodeFromString<LoginWithIdentifierResponse>(responseBody)
        }.getOrNull()

        val accessToken = payload?.accessToken?.takeIf { it.isNotBlank() }
            ?: throw GenericLoginException()
        val refreshToken = payload.refreshToken?.takeIf { it.isNotBlank() }
            ?: throw GenericLoginException()

        supabase.auth.importAuthToken(
            accessToken = accessToken,
            refreshToken = refreshToken,
            retrieveUser = true,
        )

        val userId = supabase.auth.currentUserOrNull()?.id ?: run {
            signOutLocally(supabase)
            throw GenericLoginException()
        }

        when (val result = verifyProfile(supabase = supabase, userId = userId)) {
            is ProfileVerificationResult.Valid -> result.profile
            is ProfileVerificationResult.Invalid -> {
                signOutLocally(supabase)
                throw ProfileRoleVerificationException(result.reason)
            }
            is ProfileVerificationResult.TransientError -> {
                signOutLocally(supabase)
                throw GenericLoginException()
            }
        }
    }

    /**
     * Signs in an admin via Supabase Auth email + password and verifies the
     * authoritative profile via `get_my_profile` (with `profiles` fallback).
     * Never exposes whether an account exists.
     */
    suspend fun signInAdmin(email: String, password: String): Result<UserProfile> = runCatching {
        ensureConfigured()
        val supabase = clientProvider()

        try {
            supabase.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            throw GenericLoginException()
        }

        val userId = supabase.auth.currentUserOrNull()?.id ?: run {
            signOutLocally(supabase)
            throw GenericLoginException()
        }

        when (val result = verifyProfile(supabase = supabase, userId = userId)) {
            is ProfileVerificationResult.Valid -> result.profile
            is ProfileVerificationResult.Invalid -> {
                signOutLocally(supabase)
                throw ProfileRoleVerificationException(result.reason)
            }
            is ProfileVerificationResult.TransientError -> {
                signOutLocally(supabase)
                throw GenericLoginException()
            }
        }
    }

    /**
     * Restores an existing Supabase session if present, preserving transient errors
     * so the UI can enter Reconnecting state instead of showing Login.
     */
    open suspend fun restoreSessionResult(): SessionRestoreResult {
        if (!SupabaseConfig.isConfigured) return SessionRestoreResult.NoSession

        return try {
            val supabase = clientProvider()
            supabase.auth.awaitInitialization()
            val userId = supabase.auth.currentUserOrNull()?.id ?: return SessionRestoreResult.NoSession

            val refreshOutcome = refreshSessionIfExpiringSoonInternal(supabase)
            if (refreshOutcome != null) {
                return if (isDefiniteAuthRejection(refreshOutcome)) {
                    signOutLocally(supabase)
                    SessionRestoreResult.Invalid(
                        reason = "Session unauthorized.",
                        endReason = SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED,
                    )
                } else {
                    SessionRestoreResult.TransientError(refreshOutcome)
                }
            }

            when (val result = verifyProfile(supabase = supabase, userId = userId)) {
                is ProfileVerificationResult.Valid -> SessionRestoreResult.Authenticated(result.profile)
                is ProfileVerificationResult.Invalid -> {
                    signOutLocally(supabase)
                    SessionRestoreResult.Invalid(result.reason, result.endReason)
                }
                is ProfileVerificationResult.TransientError -> SessionRestoreResult.TransientError(result.error)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            SessionRestoreResult.TransientError(error)
        }
    }

    /**
     * Legacy helper returning the restored profile or null.
     */
    open suspend fun restoreSession(): UserProfile? =
        (restoreSessionResult() as? SessionRestoreResult.Authenticated)?.profile

    /**
     * Refreshes the current session if the access token is expired or within [thresholdMs] of expiry.
     * Returns null on success / no refresh needed, or the failure Throwable if refresh failed.
     */
    open suspend fun refreshSessionIfExpiringSoon(
        thresholdMs: Long = TOKEN_EXPIRY_REFRESH_THRESHOLD_MS,
    ): Result<Unit> {
        if (!SupabaseConfig.isConfigured) return Result.success(Unit)
        return try {
            val supabase = clientProvider()
            val error = refreshSessionIfExpiringSoonInternal(supabase, thresholdMs)
            if (error == null) Result.success(Unit) else Result.failure(error)
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }

    open fun observeSessionStatus(): Flow<SessionStatus>? {
        if (!SupabaseConfig.isConfigured) return null
        return runCatching { clientProvider().auth.sessionStatus }.getOrNull()
    }

    private fun currentTokenSnapshot(supabase: SupabaseClient): SessionTokenSnapshot? {
        val session = supabase.auth.currentSessionOrNull() ?: return null
        return SessionTokenSnapshot(
            accessToken = session.accessToken,
            refreshToken = session.refreshToken,
        )
    }

    private suspend fun refreshSessionIfExpiringSoonInternal(
        supabase: SupabaseClient,
        thresholdMs: Long = TOKEN_EXPIRY_REFRESH_THRESHOLD_MS,
        failedSnapshot: SessionTokenSnapshot? = null,
    ): Throwable? = try {
        refreshSessionIfNeededSerialized(
            mutex = refreshMutex,
            failedSnapshot = failedSnapshot,
            readCurrentSession = { currentTokenSnapshot(supabase) },
            isExpiringSoon = { accessToken ->
                val jwtExpMs = decodeJwtExpiryEpochMs(accessToken)
                isAccessTokenExpiringSoon(jwtExpMs, System.currentTimeMillis(), thresholdMs)
            },
            performRefresh = {
                supabase.auth.refreshCurrentSession()
            },
        )
        null
    } catch (ce: CancellationException) {
        throw ce
    } catch (error: Throwable) {
        error
    }

    /**
     * Re-verifies the currently active session against `get_my_profile` (with `profiles` fallback).
     * Network/transient errors return [ProfileVerificationResult.TransientError] and MUST NOT sign out.
     */
    open suspend fun verifyActiveSession(): ProfileVerificationResult {
        if (!SupabaseConfig.isConfigured) {
            return ProfileVerificationResult.TransientError(SupabaseNotConfiguredException())
        }
        return try {
            val supabase = clientProvider()
            val userId = supabase.auth.currentUserOrNull()?.id
                ?: return ProfileVerificationResult.Invalid(
                    reason = "Session missing.",
                    endReason = SessionEndReason.SIGNED_OUT_ELSEWHERE,
                )
            verifyProfile(supabase = supabase, userId = userId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            ProfileVerificationResult.TransientError(error)
        }
    }

    /**
     * Sends a Supabase password-reset email redirecting to the configured PWA origin.
     * Callers always display the same neutral success message regardless of backend result.
     */
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(SupabaseNotConfiguredException())
        }
        return try {
            val supabase = clientProvider()
            supabase.auth.resetPasswordForEmail(
                email = email.trim(),
                redirectUrl = SupabaseConfig.LOGIN_ALLOWED_ORIGIN,
            )
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Return success so the caller never reveals whether an account exists.
            Result.success(Unit)
        }
    }

    /**
     * Establishes a recovery session from a parsed Supabase password-recovery link.
     */
    suspend fun establishRecoverySession(parsed: ParsedRecoveryLink): Result<Unit> = runCatching {
        ensureConfigured()
        val supabase = clientProvider()
        supabase.auth.awaitInitialization()
        when (parsed) {
            is ParsedRecoveryLink.TokenPair -> {
                supabase.auth.importAuthToken(
                    accessToken = parsed.accessToken,
                    refreshToken = parsed.refreshToken,
                    retrieveUser = true,
                )
            }
            is ParsedRecoveryLink.PkceCode -> {
                supabase.auth.exchangeCodeForSession(code = parsed.code)
            }
        }
    }

    /**
     * Updates the signed-in user's password after recovery verification.
     */
    suspend fun updateRecoveredPassword(newPassword: String): Result<Unit> = runCatching {
        ensureConfigured()
        val supabase = clientProvider()
        supabase.auth.updateUser {
            password = newPassword
        }
    }

    /**
     * Changes the password for any signed-in role:
     * 1. Verifies the current password via re-authentication without mutating active session on failure.
     * 2. Calls `supabase.auth.updateUser { password = newPassword }`.
     * Returns only generic errors.
     */
    suspend fun changePassword(
        userProfile: UserProfile,
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(SupabaseNotConfiguredException())
        }
        return try {
            val supabase = clientProvider()
            val verified = verifyCurrentPassword(
                supabase = supabase,
                userProfile = userProfile,
                currentPassword = currentPassword,
            )
            if (!verified) {
                return Result.failure(IllegalStateException("Password verification failed."))
            }
            supabase.auth.updateUser {
                password = newPassword
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            Result.failure(IllegalStateException("Password update failed."))
        }
    }

    open suspend fun signOutLocally() {
        if (!SupabaseConfig.isConfigured) return
        runCatching {
            signOutLocally(clientProvider())
        }
    }

    open suspend fun signOut() {
        if (!SupabaseConfig.isConfigured) return
        runCatching {
            clientProvider().auth.signOut(SignOutScope.LOCAL)
        }
    }

    private suspend fun signOutLocally(supabase: SupabaseClient) {
        runCatching {
            supabase.auth.signOut(SignOutScope.LOCAL)
        }
    }

    /**
     * Verifies the user's own profile via RPC `get_my_profile` first, refreshing once on 401,
     * falling back to `profiles` when RPC returns null/empty/undecodable or fails non-transitionally,
     * and retrying the whole check once after 2 seconds if both return no row.
     */
    private suspend fun verifyProfile(
        supabase: SupabaseClient,
        userId: String,
    ): ProfileVerificationResult = executeVerifyProfileWithRetry(
        callRpc = {
            val element = supabase.postgrest
                .rpc(RPC_GET_MY_PROFILE)
                .decodeAs<JsonElement>()
            decodeProfileRowFromJson(element)
        },
        readProfilesTable = {
            supabase.from(TABLE_PROFILES)
                .select {
                    filter {
                        eq("id", userId)
                    }
                }
                .decodeSingleOrNull<ProfileRow>()
        },
        captureTokenSnapshot = { currentTokenSnapshot(supabase) },
        refreshSessionWithSnapshot = { failedSnapshot ->
            val err = refreshSessionIfExpiringSoonInternal(
                supabase = supabase,
                thresholdMs = TOKEN_EXPIRY_REFRESH_THRESHOLD_MS,
                failedSnapshot = failedSnapshot,
            )
            if (err == null) Result.success(Unit) else Result.failure(err)
        },
    )

    private fun decodeProfileRowFromJson(element: JsonElement): ProfileRow? {
        val json = SupabaseClientProvider.appJson
        return when (element) {
            is JsonNull -> null
            is JsonObject -> runCatching {
                json.decodeFromJsonElement<ProfileRow>(element)
            }.getOrNull()
            is JsonArray -> {
                val first = element.firstOrNull() as? JsonObject ?: return null
                runCatching {
                    json.decodeFromJsonElement<ProfileRow>(first)
                }.getOrNull()
            }
            else -> null
        }
    }

    private suspend fun verifyCurrentPassword(
        supabase: SupabaseClient,
        userProfile: UserProfile,
        currentPassword: String,
    ): Boolean {
        val memberId = userProfile.memberId?.trim()?.takeIf { it.isNotEmpty() }
        if (memberId != null && userProfile.role == UserRole.MEMBER) {
            val response = try {
                supabase.functions.invoke(
                    function = EDGE_FUNCTION_LOGIN_IDENTIFIER,
                    body = buildJsonObject {
                        put("identifier", memberId)
                        put("password", currentPassword)
                    },
                    headers = Headers.build {
                        append(HttpHeaders.Origin, SupabaseConfig.LOGIN_ALLOWED_ORIGIN)
                    },
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                return false
            }
            if (!response.status.isSuccess()) return false
            val payload = runCatching {
                SupabaseClientProvider.appJson.decodeFromString<LoginWithIdentifierResponse>(response.bodyAsText())
            }.getOrNull()
            return !payload?.accessToken.isNullOrBlank()
        }

        val email = supabase.auth.currentUserOrNull()?.email?.trim()?.takeIf { it.isNotEmpty() }
            ?: return false

        val tokenUrl = "${SupabaseConfig.supabaseUrl.trimEnd('/')}/auth/v1/token?grant_type=password"
        return HttpClient(OkHttp).use { httpClient ->
            try {
                val response = httpClient.post(tokenUrl) {
                    header("apikey", SupabaseConfig.supabaseAnonKey)
                    contentType(ContentType.Application.Json)
                    setBody(
                        buildJsonObject {
                            put("email", email)
                            put("password", currentPassword)
                        }.toString(),
                    )
                }
                response.status.isSuccess()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    companion object {
        private const val EDGE_FUNCTION_LOGIN_IDENTIFIER = "login-with-identifier"
        private const val RPC_GET_MY_PROFILE = "get_my_profile"
        private const val TABLE_PROFILES = "profiles"
    }
}
