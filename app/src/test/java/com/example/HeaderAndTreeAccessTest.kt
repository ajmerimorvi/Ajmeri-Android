package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.ui.HeaderProfileAction
import com.example.core.ui.headerProfileTapAction
import com.example.core.ui.shouldShowFamilyTreeEntryPoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeaderAndTreeAccessTest {

    @Test
    fun visitorProfileTapOpensLogin() {
        assertEquals(HeaderProfileAction.OPEN_LOGIN, headerProfileTapAction(isSignedIn = false))
    }

    @Test
    fun signedInProfileTapOpensMenu() {
        assertEquals(HeaderProfileAction.OPEN_MENU, headerProfileTapAction(isSignedIn = true))
    }

    @Test
    fun familyTreeEntryPointsHiddenForVisitors() {
        assertFalse(shouldShowFamilyTreeEntryPoints(isGuest = true))
    }

    @Test
    fun familyTreeEntryPointsShownForSignedInUsers() {
        assertTrue(shouldShowFamilyTreeEntryPoints(isGuest = false))
    }

    @Test
    fun headerProfileStringsExistInGujaratiAndEnglish() {
        val gu = GujaratiStrings
        val en = EnglishStrings

        assertTrue(gu.headerProfileCd.isNotBlank())
        assertTrue(en.headerProfileCd.isNotBlank())
        assertTrue(gu.headerProfileMyProfile.isNotBlank())
        assertTrue(en.headerProfileMyProfile.isNotBlank())
        assertTrue(gu.headerProfileLoginCd.isNotBlank())
        assertTrue(en.headerProfileLoginCd.isNotBlank())

        // Reused logout confirmation & cancel strings
        assertTrue(gu.moreMenuLogout.isNotBlank())
        assertTrue(en.moreMenuLogout.isNotBlank())
        assertTrue(gu.logoutConfirmTitle.isNotBlank())
        assertTrue(en.logoutConfirmTitle.isNotBlank())
        assertTrue(gu.logoutConfirmMessage.isNotBlank())
        assertTrue(en.logoutConfirmMessage.isNotBlank())
        assertTrue(gu.logoutConfirmAction.isNotBlank())
        assertTrue(en.logoutConfirmAction.isNotBlank())
        assertTrue(gu.businessReportCancel.isNotBlank())
        assertTrue(en.businessReportCancel.isNotBlank())
    }
}
