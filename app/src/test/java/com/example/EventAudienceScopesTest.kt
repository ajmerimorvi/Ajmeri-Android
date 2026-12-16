package com.example

import com.example.core.model.UserRole
import com.example.feature.events.EventAudienceScope
import com.example.feature.events.availableAudienceScopes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventAudienceScopesTest {

    @Test
    fun superAdminGetsAllThreeScopesIncludingCommunity() {
        val scopes = availableAudienceScopes(UserRole.SUPER_ADMIN)
        assertEquals(3, scopes.size)
        assertEquals(
            listOf(
                EventAudienceScope.FAMILY,
                EventAudienceScope.SELECTED,
                EventAudienceScope.COMMUNITY,
            ),
            scopes,
        )
        assertTrue(EventAudienceScope.COMMUNITY in scopes)
    }

    @Test
    fun subAdminGetsOnlyFamilyAndSelectedWithoutCommunity() {
        val scopes = availableAudienceScopes(UserRole.SUB_ADMIN)
        assertEquals(2, scopes.size)
        assertEquals(
            listOf(
                EventAudienceScope.FAMILY,
                EventAudienceScope.SELECTED,
            ),
            scopes,
        )
        assertFalse(EventAudienceScope.COMMUNITY in scopes)
    }

    @Test
    fun memberGetsOnlyFamilyAndSelectedWithoutCommunity() {
        val scopes = availableAudienceScopes(UserRole.MEMBER)
        assertEquals(2, scopes.size)
        assertEquals(
            listOf(
                EventAudienceScope.FAMILY,
                EventAudienceScope.SELECTED,
            ),
            scopes,
        )
        assertFalse(EventAudienceScope.COMMUNITY in scopes)
    }
}
