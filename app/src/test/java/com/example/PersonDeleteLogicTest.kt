package com.example

import com.example.core.preferences.AppLanguage
import com.example.feature.admin.PersonDeleteImpact
import com.example.feature.admin.canConfirmPermanentDelete
import com.example.feature.admin.canConfirmPersonDelete
import com.example.feature.admin.parseDeletedPersonRow
import com.example.feature.admin.parsePersonDeleteImpact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonDeleteLogicTest {

    @Test
    fun canConfirmPersonDelete_respectsCanDeleteAndTrimmedReasonLength() {
        val allowed = PersonDeleteImpact(id = "p-1", canDelete = true)
        val blocked = PersonDeleteImpact(
            id = "p-1",
            ownedActiveBusinessListings = 1,
            blockers = listOf("Person owns an active business listing."),
            canDelete = false,
        )

        // Blocked
        assertFalse(canConfirmPersonDelete(blocked, "Duplicate record"))
        assertFalse(canConfirmPersonDelete(null, "Duplicate record"))

        // Short reason
        assertFalse(canConfirmPersonDelete(allowed, "ab"))
        assertFalse(canConfirmPersonDelete(allowed, "  a "))

        // Whitespace-only reason
        assertFalse(canConfirmPersonDelete(allowed, "   "))
        assertFalse(canConfirmPersonDelete(allowed, "\t\n  "))

        // Valid
        assertTrue(canConfirmPersonDelete(allowed, "abc"))
        assertTrue(canConfirmPersonDelete(allowed, "  abc  "))
        assertTrue(canConfirmPersonDelete(allowed, "Duplicate person entry"))
    }

    @Test
    fun canConfirmPermanentDelete_requiresExactDeleteUppercase() {
        assertFalse(canConfirmPermanentDelete("delete"))
        assertFalse(canConfirmPermanentDelete(" DELETE"))
        assertFalse(canConfirmPermanentDelete("DELETE "))
        assertFalse(canConfirmPermanentDelete(""))
        assertTrue(canConfirmPermanentDelete("DELETE"))
    }

    @Test
    fun parsePersonDeleteImpact_parsesSampleWithBlockersAndUnknownFields() {
        val sampleJson = """
            {
              "id": "11111111-2222-3333-4444-555555555555",
              "person_code": "AJM-P-0042",
              "first_name_gu": "રમેશ",
              "first_name_en": "Ramesh",
              "middle_name_gu": null,
              "middle_name_en": null,
              "last_name_gu": "પટેલ",
              "last_name_en": "Patel",
              "status": "active",
              "approved_family_links": 2,
              "pending_family_links": 1,
              "approved_relationships": 4,
              "mobile_numbers": 3,
              "verified_accounts": 1,
              "owned_business_listings": 2,
              "owned_active_business_listings": 1,
              "blockers": [
                "Person owns 1 active business listing.",
                "Linked to your own account."
              ],
              "can_delete": false,
              "extra_server_field": "ignored"
            }
        """.trimIndent()

        val impact = parsePersonDeleteImpact(sampleJson)
        assertEquals("11111111-2222-3333-4444-555555555555", impact.id)
        assertEquals("AJM-P-0042", impact.personCode)
        assertEquals("Ramesh", impact.firstNameEn)
        assertNull(impact.middleNameEn)
        assertEquals(2, impact.approvedFamilyLinks)
        assertEquals(1, impact.pendingFamilyLinks)
        assertEquals(4, impact.approvedRelationships)
        assertEquals(3, impact.mobileNumbers)
        assertEquals(1, impact.verifiedAccounts)
        assertEquals(2, impact.ownedBusinessListings)
        assertEquals(1, impact.ownedActiveBusinessListings)
        assertEquals(
            listOf(
                "Person owns 1 active business listing.",
                "Linked to your own account.",
            ),
            impact.blockers,
        )
        assertFalse(impact.canDelete)
    }

    @Test
    fun parseDeletedPersonRow_handlesNullFieldsLeniently() {
        val rowJson = """
            {
              "id": "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
              "person_code": null,
              "first_name_gu": null,
              "first_name_en": "Kiran",
              "middle_name_gu": null,
              "middle_name_en": null,
              "last_name_gu": null,
              "last_name_en": null,
              "photo_url": null,
              "status_before_delete": null,
              "deleted_at": "2026-12-15T10:30:00Z",
              "deleted_by": null,
              "deletion_reason": null,
              "unexpected_col": 123
            }
        """.trimIndent()

        val row = parseDeletedPersonRow(rowJson)
        assertEquals("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee", row.id)
        assertNull(row.personCode)
        assertNull(row.firstNameGu)
        assertEquals("Kiran", row.firstNameEn)
        assertNull(row.photoUrl)
        assertNull(row.statusBeforeDelete)
        assertEquals("2026-12-15T10:30:00Z", row.deletedAt)
        assertNull(row.deletedBy)
        assertNull(row.deletionReason)
        assertEquals("Kiran", row.fullNameFor(AppLanguage.ENGLISH))
        assertEquals("Kiran", row.fullNameFor(AppLanguage.GUJARATI))
    }
}
