package com.example.feature.auth

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.config.formatCleanSupabaseError
import com.example.core.model.ProfileRow
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseNotConfiguredException : IllegalStateException("Supabase placeholders are not configured.")

class ProfileRoleVerificationException(message: String) : IllegalStateException(message)

class LoginOriginNotAllowedException : IllegalStateException("Origin not allowed.")

internal fun isOriginNotAllowedError(statusCode: Int, text: String?): Boolean =
    statusCode == 403 && text?.contains("Origin not allowed", ignoreCase = true) == true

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
     * and then fetches the authoritative role strictly from the `profiles` table.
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
            throw rest
        }

        val responseBody = response.bodyAsText()
        val payload = runCatching {
            SupabaseClientProvider.appJson.decodeFromString<LoginWithIdentifierResponse>(responseBody)
        }.getOrNull()

        if (!response.status.isSuccess()) {
            if (isOriginNotAllowedError(response.status.value, responseBody)) {
                throw LoginOriginNotAllowedException()
            }
            val serverMessage = payload?.error ?: payload?.message
            throw IllegalStateException(serverMessage ?: "Login failed (${response.status.value})")
        }

        val accessToken = payload?.accessToken?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(payload?.error ?: payload?.message ?: "Missing access token.")
        val refreshToken = payload.refreshToken?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Missing refresh token.")

        supabase.auth.importAuthToken(
            accessToken = accessToken,
            refreshToken = refreshToken,
            retrieveUser = true,
        )

        val userId = supabase.auth.currentUserOrNull()?.id
            ?: throw ProfileRoleVerificationException("Authenticated user ID could not be resolved.")

        fetchVerifiedOwnProfile(supabase = supabase, userId = userId)
    }

    /**
     * Signs in an admin via Supabase Auth email + password and then fetches
     * the authoritative role strictly from the `profiles` table.
     */
    suspend fun signInAdmin(email: String, password: String): Result<UserProfile> = runCatching {
        ensureConfigured()
        val supabase = clientProvider()

        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }

        val userId = supabase.auth.currentUserOrNull()?.id
            ?: throw ProfileRoleVerificationException("Authenticated user ID could not be resolved.")

        fetchVerifiedOwnProfile(supabase = supabase, userId = userId)
    }

    /**
     * Restores an existing Supabase session if present, always re-fetching the user's own
     * row from `profiles` to verify the authoritative role.
     */
    suspend fun restoreSession(): UserProfile? {
        if (!SupabaseConfig.isConfigured) return null

        return runCatching {
            val supabase = clientProvider()
            supabase.auth.awaitInitialization()
            val userId = supabase.auth.currentUserOrNull()?.id ?: return null
            fetchVerifiedOwnProfile(supabase = supabase, userId = userId)
        }.getOrNull()
    }

    suspend fun signOut() {
        if (!SupabaseConfig.isConfigured) return
        runCatching {
            clientProvider().auth.signOut()
        }
    }

    /**
     * Reads ONLY the signed-in user's own row from the `profiles` table (`id = auth.uid()`).
     * Never trusts roles from tokens, Edge Function payloads, or client state.
     * Fails closed by signing out if the profile row or role is missing/invalid.
     */
    private suspend fun fetchVerifiedOwnProfile(
        supabase: SupabaseClient,
        userId: String,
    ): UserProfile {
        val row = runCatching {
            supabase.from(TABLE_PROFILES)
                .select {
                    filter {
                        eq("id", userId)
                    }
                }
                .decodeSingleOrNull<ProfileRow>()
        }.getOrElse { error ->
            runCatching { supabase.auth.signOut() }
            throw ProfileRoleVerificationException(formatCleanSupabaseError(error))
        }

        val verifiedRole = UserRole.fromDatabaseValue(row?.role)
        if (row == null || verifiedRole == null) {
            runCatching { supabase.auth.signOut() }
            throw ProfileRoleVerificationException("Missing or invalid role in profiles table.")
        }

        return UserProfile(
            id = row.id,
            role = verifiedRole,
            fullName = row.fullName,
            memberId = row.memberId,
        )
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    companion object {
        private const val EDGE_FUNCTION_LOGIN_IDENTIFIER = "login-with-identifier"
        private const val TABLE_PROFILES = "profiles"
    }
}
