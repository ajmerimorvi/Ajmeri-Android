package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.model.ProfileRow
import com.example.core.model.UserRole
import com.example.feature.auth.ParsedRecoveryLink
import com.example.feature.auth.PasswordValidationError
import com.example.feature.auth.ProfileVerificationResult
import com.example.feature.auth.evaluateProfileRow
import com.example.feature.auth.isTransientNetworkError
import com.example.feature.auth.parsePasswordRecoveryUrl
import com.example.feature.auth.validateChangePassword
import com.example.feature.auth.validateNewPassword
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class Step1AuthLogicTest {

    @Test
    fun evaluateProfileRowRejectsMissingInactiveOrUnknownRole() {
        assertTrue(evaluateProfileRow(null) is ProfileVerificationResult.Invalid)
        assertTrue(
            evaluateProfileRow(
                ProfileRow(id = "u1", role = "member", isActive = false),
            ) is ProfileVerificationResult.Invalid,
        )
        assertTrue(
            evaluateProfileRow(
                ProfileRow(id = "u1", role = "moderator", isActive = true),
            ) is ProfileVerificationResult.Invalid,
        )
        assertTrue(
            evaluateProfileRow(
                ProfileRow(id = "u1", role = null, isActive = true),
            ) is ProfileVerificationResult.Invalid,
        )
    }

    @Test
    fun evaluateProfileRowAcceptsActiveMemberAndAdmin() {
        val memberResult = evaluateProfileRow(
            ProfileRow(id = "u1", role = "member", fullName = "Ali", memberId = "M-1", isActive = true),
        )
        assertTrue(memberResult is ProfileVerificationResult.Valid)
        val member = (memberResult as ProfileVerificationResult.Valid).profile
        assertEquals(UserRole.MEMBER, member.role)
        assertEquals("M-1", member.memberId)

        val adminResult = evaluateProfileRow(
            ProfileRow(id = "u2", role = "super_admin", isActive = null),
        )
        assertTrue(adminResult is ProfileVerificationResult.Valid)
        assertEquals(UserRole.SUPER_ADMIN, (adminResult as ProfileVerificationResult.Valid).profile.role)
    }

    @Test
    fun transientNetworkErrorsAreIdentified() {
        assertTrue(isTransientNetworkError(IOException("offline")))
        assertTrue(isTransientNetworkError(SocketTimeoutException("timeout")))
        assertTrue(isTransientNetworkError(UnknownHostException("no dns")))
        assertTrue(isTransientNetworkError(RuntimeException("wrapped", IOException("boom"))))
        assertFalse(isTransientNetworkError(IllegalStateException("invalid role")))
    }

    @Test
    fun passwordValidationEnforcesLength10To128AndMatch() {
        assertEquals(PasswordValidationError.LENGTH_OUT_OF_RANGE, validateNewPassword("123456789", "123456789"))
        assertEquals(PasswordValidationError.LENGTH_OUT_OF_RANGE, validateNewPassword("a".repeat(129), "a".repeat(129)))
        assertEquals(PasswordValidationError.MISMATCH, validateNewPassword("abcdefghij", "abcdefghik"))
        assertNull(validateNewPassword("a".repeat(10), "a".repeat(10)))
        assertNull(validateNewPassword("a".repeat(128), "a".repeat(128)))

        assertEquals(
            PasswordValidationError.CURRENT_REQUIRED,
            validateChangePassword("", "abcdefghij", "abcdefghij"),
        )
        assertNull(validateChangePassword("old", "abcdefghij", "abcdefghij"))
    }

    @Test
    fun parsesSupabaseRecoveryLinksSafely() {
        val implicit = parsePasswordRecoveryUrl(
            "ajmericommunity://auth-callback#access_token=tok1&refresh_token=ref1&type=recovery",
        )
        assertEquals(ParsedRecoveryLink.TokenPair("tok1", "ref1"), implicit)

        val pkce = parsePasswordRecoveryUrl(
            "ajmericommunity://auth-callback?code=pkce123&type=recovery",
        )
        assertEquals(ParsedRecoveryLink.PkceCode("pkce123"), pkce)

        assertNull(parsePasswordRecoveryUrl("ajmericommunity://auth-callback#access_token=tok1&refresh_token=ref1&type=signup"))
        assertNull(parsePasswordRecoveryUrl("ajmericommunity://wrong-host?code=abc&type=recovery"))
        assertNull(parsePasswordRecoveryUrl("not a url"))
    }

    @Test
    fun newStringsArePresentInBothGujaratiAndEnglish() {
        listOf(GujaratiStrings, EnglishStrings).forEach { strings ->
            assertNotNull(strings.sessionEndedBannerMessage.takeIf { it.isNotBlank() })
            assertNotNull(strings.errorLoginGeneric.takeIf { it.isNotBlank() })
            assertNotNull(strings.memberForgotPasswordHint.takeIf { it.isNotBlank() })
            assertNotNull(strings.forgotPasswordNeutralSuccess.takeIf { it.isNotBlank() })
            assertNotNull(strings.setNewPasswordTitle.takeIf { it.isNotBlank() })
            assertNotNull(strings.moreMenuChangePassword.takeIf { it.isNotBlank() })
            assertNotNull(strings.changePasswordSuccess.takeIf { it.isNotBlank() })
            assertNotNull(strings.recoveryLinkInvalidError.takeIf { it.isNotBlank() })
        }
    }
}
