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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class SupabaseNotConfiguredException : IllegalStateException("Supabase placeholders are not configured.")

class ProfileRoleVerificationException(message: String) : IllegalStateException(message)

class LoginOriginNotAllowedException : IllegalStateException("Origin not allowed.")

class GenericLoginException : IllegalStateException("Invalid credentials or unable to sign in.")

sealed interface ProfileVerificationResult {
    data class Valid(val profile: UserProfile) : ProfileVerificationResult
    data class Invalid(val reason: String) : ProfileVerificationResult
    data class TransientError(val error: Throwable) : ProfileVerificationResult
}

internal fun isOriginNotAllowedError(statusCode: Int, text: String?): Boolean =
    statusCode == 403 && text?.contains("Origin not allowed", ignoreCase = true) == true

internal fun evaluateProfileRow(row: ProfileRow?): ProfileVerificationResult {
    if (row == null) {
        return ProfileVerificationResult.Invalid("Missing profile.")
    }
    if (row.isActive == false) {
        return ProfileVerificationResult.Invalid("Account is inactive.")
    }
    val verifiedRole = UserRole.fromDatabaseValue(row.role)
        ?: return ProfileVerificationResult.Invalid("Missing or invalid role.")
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

class AuthRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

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
     * Restores an existing Supabase session if present, verifying via `get_my_profile`
     * (falling back to `profiles`). Signs out locally only when the profile is definitively invalid.
     */
    suspend fun restoreSession(): UserProfile? {
        if (!SupabaseConfig.isConfigured) return null

        return try {
            val supabase = clientProvider()
            supabase.auth.awaitInitialization()
            val userId = supabase.auth.currentUserOrNull()?.id ?: return null
            when (val result = verifyProfile(supabase = supabase, userId = userId)) {
                is ProfileVerificationResult.Valid -> result.profile
                is ProfileVerificationResult.Invalid -> {
                    signOutLocally(supabase)
                    null
                }
                is ProfileVerificationResult.TransientError -> null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Re-verifies the currently active session against `get_my_profile` (with `profiles` fallback).
     * Network/transient errors return [ProfileVerificationResult.TransientError] and MUST NOT sign out.
     */
    suspend fun verifyActiveSession(): ProfileVerificationResult {
        if (!SupabaseConfig.isConfigured) {
            return ProfileVerificationResult.TransientError(SupabaseNotConfiguredException())
        }
        return try {
            val supabase = clientProvider()
            val userId = supabase.auth.currentUserOrNull()?.id
                ?: return ProfileVerificationResult.Invalid("Session missing.")
            verifyProfile(supabase = supabase, userId = userId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            if (isTransientNetworkError(error)) {
                ProfileVerificationResult.TransientError(error)
            } else {
                ProfileVerificationResult.TransientError(error)
            }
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

    suspend fun signOutLocally() {
        if (!SupabaseConfig.isConfigured) return
        runCatching {
            signOutLocally(clientProvider())
        }
    }

    suspend fun signOut() {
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
     * Verifies the user's own profile via RPC `get_my_profile` first, falling back to reading
     * the user's own row from `profiles` if the RPC is unavailable or fails non-transitionally.
     */
    private suspend fun verifyProfile(
        supabase: SupabaseClient,
        userId: String,
    ): ProfileVerificationResult {
        // 1. Primary path: RPC `get_my_profile`
        val rpcAttempt = try {
            val element = supabase.postgrest
                .rpc(RPC_GET_MY_PROFILE)
                .decodeAs<JsonElement>()
            decodeProfileRowFromJson(element) to null
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            if (isTransientNetworkError(error)) {
                return ProfileVerificationResult.TransientError(error)
            }
            if (error is RestException && error.statusCode == 401) {
                return ProfileVerificationResult.Invalid("Session unauthorized.")
            }
            if (!shouldFallbackToProfilesTable(error)) {
                return ProfileVerificationResult.Invalid("Profile check failed.")
            }
            null to error
        }

        if (rpcAttempt.second == null) {
            return evaluateProfileRow(rpcAttempt.first)
        }

        // 2. Fallback path: direct `profiles` table read (`id = auth.uid()`)
        val row = try {
            supabase.from(TABLE_PROFILES)
                .select {
                    filter {
                        eq("id", userId)
                    }
                }
                .decodeSingleOrNull<ProfileRow>()
        } catch (ce: CancellationException) {
            throw ce
        } catch (error: Throwable) {
            if (isTransientNetworkError(error)) {
                return ProfileVerificationResult.TransientError(error)
            }
            if (error is RestException && error.statusCode == 401) {
                return ProfileVerificationResult.Invalid("Session unauthorized.")
            }
            return ProfileVerificationResult.TransientError(error)
        }

        return evaluateProfileRow(row)
    }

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
