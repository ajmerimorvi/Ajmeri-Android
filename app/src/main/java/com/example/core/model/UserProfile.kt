package com.example.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class UserRole(val dbValue: String) {
    SUPER_ADMIN("super_admin"),
    SUB_ADMIN("sub_admin"),
    MEMBER("member"),
    ;

    val isAdmin: Boolean
        get() = this == SUPER_ADMIN || this == SUB_ADMIN

    val isSuperAdmin: Boolean
        get() = this == SUPER_ADMIN

    companion object {
        /**
         * Parses the authoritative role value returned from the `profiles` table.
         * Returns null for missing or unrecognized values so callers fail closed.
         */
        fun fromDatabaseValue(raw: String?): UserRole? {
            val normalized = raw?.trim()?.lowercase() ?: return null
            return entries.firstOrNull { it.dbValue == normalized }
        }
    }
}

@Serializable
data class ProfileRow(
    val id: String,
    val role: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("member_id") val memberId: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
)

data class UserProfile(
    val id: String,
    val role: UserRole,
    val fullName: String? = null,
    val memberId: String? = null,
)
