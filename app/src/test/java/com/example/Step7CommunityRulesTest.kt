package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.communityrules.CommunityRuleClause
import com.example.feature.communityrules.CommunityRulePermissions
import com.example.feature.communityrules.CommunityRuleSection
import com.example.feature.communityrules.PermissionValidationResult
import com.example.feature.communityrules.RULES_PERMISSION_VALIDATION_ERROR_EN
import com.example.feature.communityrules.NO_PREVIOUS_CONTENT_MESSAGE
import com.example.feature.communityrules.RULE_STATUS_PUBLISHED
import com.example.feature.communityrules.RULE_VISIBILITY_EVERYONE
import com.example.feature.communityrules.RULE_VISIBILITY_MEMBERS
import com.example.feature.communityrules.buildRestoreRevisionPayload
import com.example.feature.communityrules.computeCommunityRuleCapabilities
import com.example.feature.communityrules.defaultNextSortOrder
import com.example.feature.communityrules.filterRuleSectionsByLanguage
import com.example.feature.communityrules.normalizeRuleEntityType
import com.example.feature.communityrules.parseCommunityRuleAuditLog
import com.example.feature.communityrules.parseCommunityRuleRevision
import com.example.feature.communityrules.shouldGateRulebookForSignIn
import com.example.feature.communityrules.validateCommunityRulePermissions
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step7CommunityRulesTest {

    @Test
    fun `members only gate blocks only unsigned visitors when visibility is members`() {
        assertTrue(shouldGateRulebookForSignIn(RULE_VISIBILITY_MEMBERS, isSignedIn = false))
        assertTrue(shouldGateRulebookForSignIn("MEMBERS", isSignedIn = false))
        assertFalse(shouldGateRulebookForSignIn(RULE_VISIBILITY_MEMBERS, isSignedIn = true))
        assertFalse(shouldGateRulebookForSignIn(RULE_VISIBILITY_EVERYONE, isSignedIn = false))
        assertFalse(shouldGateRulebookForSignIn(RULE_VISIBILITY_EVERYONE, isSignedIn = true))
    }

    @Test
    fun `exact required strings match in English and Gujarati`() {
        assertEquals(
            "This rulebook is available to signed-in community members.",
            EnglishStrings.communityRulesMembersOnlyNotice,
        )
        assertEquals(
            "આ નિયમો માત્ર લૉગિન કરેલા સભ્યો માટે ઉપલબ્ધ છે.",
            GujaratiStrings.communityRulesMembersOnlyNotice,
        )
        assertEquals(
            "Sunni Muslim Ajmeri Pinjara Samaj — Constitution & Community Rules",
            EnglishStrings.communityRulesSubtitle,
        )
        assertEquals(
            "અજમેરી પિંજારા સમાજના નિયમો",
            GujaratiStrings.communityRulesSubtitle,
        )
        assertEquals("No matching rules found.", EnglishStrings.communityRulesEmptySearch)
        assertEquals("કોઈ નિયમ મળ્યો નથી.", GujaratiStrings.communityRulesEmptySearch)
        assertEquals("Section saved and published.", EnglishStrings.rulesAdminSectionSaved)
        assertEquals("Clause saved and published immediately.", EnglishStrings.rulesAdminClauseSaved)
        assertEquals(
            RULES_PERMISSION_VALIDATION_ERROR_EN,
            EnglishStrings.rulesPermValidationAccessRequired,
        )
    }

    @Test
    fun `capabilities grant all six content flags to super admin`() {
        val caps = computeCommunityRuleCapabilities(isSuperAdmin = true, permissions = null)
        assertTrue(caps.canAccess)
        assertTrue(caps.canAddSection)
        assertTrue(caps.canEditSection)
        assertTrue(caps.canArchiveSection)
        assertTrue(caps.canAddClause)
        assertTrue(caps.canEditClause)
        assertTrue(caps.canArchiveClause)
        assertTrue(caps.canManageSettings)
        assertTrue(caps.canManagePermissions)
        assertTrue(caps.canViewHistory)
        assertTrue(caps.canRestoreRevision)
    }

    @Test
    fun `capabilities gate all six sub-admin flags behind publish permission`() {
        val withoutPublish = CommunityRulePermissions(
            access = true,
            addSections = true,
            editSections = true,
            deleteSections = true,
            addClauses = true,
            editClauses = true,
            deleteClauses = true,
            publish = false,
            viewHistory = false,
        )
        val capsNoPublish = computeCommunityRuleCapabilities(isSuperAdmin = false, permissions = withoutPublish)
        assertTrue(capsNoPublish.canAccess)
        assertFalse(capsNoPublish.canAddSection)
        assertFalse(capsNoPublish.canEditSection)
        assertFalse(capsNoPublish.canArchiveSection)
        assertFalse(capsNoPublish.canAddClause)
        assertFalse(capsNoPublish.canEditClause)
        assertFalse(capsNoPublish.canArchiveClause)
        assertFalse(capsNoPublish.canViewHistory)
        assertFalse(capsNoPublish.canManageSettings)
        assertFalse(capsNoPublish.canManagePermissions)
        assertFalse(capsNoPublish.canRestoreRevision)

        val addClauseOnly = CommunityRulePermissions(
            access = true,
            addClauses = true,
            publish = true,
            viewHistory = true,
        )
        val capsAddClause = computeCommunityRuleCapabilities(isSuperAdmin = false, permissions = addClauseOnly)
        assertTrue(capsAddClause.canAccess)
        assertFalse(capsAddClause.canAddSection)
        assertFalse(capsAddClause.canEditSection)
        assertFalse(capsAddClause.canArchiveSection)
        assertTrue(capsAddClause.canAddClause)
        assertFalse(capsAddClause.canEditClause)
        assertFalse(capsAddClause.canArchiveClause)
        assertTrue(capsAddClause.canViewHistory)
    }

    @Test
    fun `permission validation requires access when any other switch is enabled`() {
        assertEquals(
            PermissionValidationResult.Valid,
            validateCommunityRulePermissions(CommunityRulePermissions()),
        )
        assertEquals(
            PermissionValidationResult.Valid,
            validateCommunityRulePermissions(CommunityRulePermissions(access = true)),
        )
        assertEquals(
            PermissionValidationResult.Valid,
            validateCommunityRulePermissions(
                CommunityRulePermissions(access = true, addClauses = true, publish = true),
            ),
        )
        assertEquals(
            PermissionValidationResult.AccessRequiredWithOtherPermissions,
            validateCommunityRulePermissions(CommunityRulePermissions(access = false, addClauses = true)),
        )
        assertEquals(
            PermissionValidationResult.AccessRequiredWithOtherPermissions,
            validateCommunityRulePermissions(CommunityRulePermissions(access = false, viewHistory = true)),
        )
        assertEquals(
            PermissionValidationResult.AccessRequiredWithOtherPermissions,
            validateCommunityRulePermissions(CommunityRulePermissions(access = false, reorder = true)),
        )
    }

    @Test
    fun `search filters strictly within the selected display language and hides unmatched sections`() {
        val sec1 = CommunityRuleSection(
            id = "s1",
            titleGu = "લગ્ન નિયમો",
            titleEn = "Marriage Guidelines",
            sortOrder = 10,
        )
        val sec2 = CommunityRuleSection(
            id = "s2",
            titleGu = "શિક્ષણ સહાય",
            titleEn = "Education Support",
            sortOrder = 20,
        )
        val clauses = mapOf(
            "s1" to listOf(
                CommunityRuleClause(
                    id = "c1",
                    sectionId = "s1",
                    titleGu = "મહેરની મર્યાદા",
                    titleEn = "Mahr Cap",
                    contentGu = "મહેર સાદગીથી નક્કી કરવી.",
                    contentEn = "Keep ceremonies simple and dignified.",
                    sortOrder = 10,
                ),
                CommunityRuleClause(
                    id = "c2",
                    sectionId = "s1",
                    titleGu = "સમયપાલન",
                    titleEn = "Punctuality",
                    contentGu = "નિકાહ સમયસર શરૂ થશે.",
                    contentEn = "Ceremony begins on time.",
                    sortOrder = 20,
                ),
            ),
            "s2" to listOf(
                CommunityRuleClause(
                    id = "c3",
                    sectionId = "s2",
                    titleGu = "શિષ્યવૃત્તિ",
                    titleEn = "Scholarship",
                    contentGu = "વિદ્યાર્થીઓને સહાય મળશે.",
                    contentEn = "Annual grants for deserving students.",
                    sortOrder = 10,
                ),
            ),
        )

        // English search matches English clause content only, hiding s2
        val enResult = filterRuleSectionsByLanguage(listOf(sec2, sec1), clauses, "dignified", AppLanguage.ENGLISH)
        assertEquals(1, enResult.size)
        assertEquals("s1", enResult[0].section.id)
        assertEquals(listOf("c1"), enResult[0].clauses.map { it.id })
        assertEquals(2, enResult[0].totalPublishedClauseCount)

        // Searching English term while in Gujarati mode must return NO match
        val guCrossLang = filterRuleSectionsByLanguage(listOf(sec1, sec2), clauses, "dignified", AppLanguage.GUJARATI)
        assertTrue(guCrossLang.isEmpty())

        // Gujarati search matches Gujarati content cleanly
        val guResult = filterRuleSectionsByLanguage(listOf(sec1, sec2), clauses, "શિષ્યવૃત્તિ", AppLanguage.GUJARATI)
        assertEquals(1, guResult.size)
        assertEquals("s2", guResult[0].section.id)
        assertEquals(listOf("c3"), guResult[0].clauses.map { it.id })

        // Copy text includes ONLY the selected language (title + newline + content)
        val c1 = clauses["s1"]!!.first()
        assertEquals("મહેરની મર્યાદા\nમહેર સાદગીથી નક્કી કરવી.", c1.copyTextFor(AppLanguage.GUJARATI))
        assertEquals("Mahr Cap\nKeep ceremonies simple and dignified.", c1.copyTextFor(AppLanguage.ENGLISH))
    }

    @Test
    fun `restore revision payload strips metadata keys and sets updated_by and published status`() {
        val sectionOldData = buildJsonObject {
            put("id", "old-section-id")
            put("created_at", "2025-01-01T00:00:00Z")
            put("created_by", "user-1")
            put("updated_at", "2025-02-01T00:00:00Z")
            put("sort_order", 99)
            put("title_gu", "જૂનું શીર્ષક")
            put("title_en", "Old Title")
            put("status", "archived")
        }

        val sectionPayload = buildRestoreRevisionPayload(sectionOldData, updatedByUserId = "super-admin-42")
        assertEquals(setOf("title_gu", "title_en", "status", "updated_by"), sectionPayload.keys)
        assertNull(sectionPayload["id"])
        assertNull(sectionPayload["created_at"])
        assertNull(sectionPayload["created_by"])
        assertNull(sectionPayload["updated_at"])
        assertNull(sectionPayload["sort_order"])
        assertEquals("જૂનું શીર્ષક", sectionPayload["title_gu"]?.jsonPrimitive?.content)
        assertEquals("Old Title", sectionPayload["title_en"]?.jsonPrimitive?.content)
        assertEquals("super-admin-42", sectionPayload["updated_by"]?.jsonPrimitive?.content)
        assertEquals(RULE_STATUS_PUBLISHED, sectionPayload["status"]?.jsonPrimitive?.content)

        val clauseOldData = buildJsonObject {
            put("id", "old-clause-id")
            put("section_id", "sec-1")
            put("created_at", "2025-01-01T00:00:00Z")
            put("created_by", "user-2")
            put("updated_at", "2025-03-01T00:00:00Z")
            put("updated_by", "old-editor")
            put("sort_order", 25)
            put("title_gu", "જૂનો નિયમ")
            put("title_en", "Old Clause")
            put("content_gu", "જૂની વિગત")
            put("content_en", "Old Content")
            put("status", "archived")
        }

        val clausePayload = buildRestoreRevisionPayload(clauseOldData, updatedByUserId = " super-admin-99 ")
        assertEquals(
            setOf("section_id", "title_gu", "title_en", "content_gu", "content_en", "status", "updated_by"),
            clausePayload.keys,
        )
        assertEquals("sec-1", clausePayload["section_id"]?.jsonPrimitive?.content)
        assertEquals("જૂનો નિયમ", clausePayload["title_gu"]?.jsonPrimitive?.content)
        assertEquals("Old Clause", clausePayload["title_en"]?.jsonPrimitive?.content)
        assertEquals("જૂની વિગત", clausePayload["content_gu"]?.jsonPrimitive?.content)
        assertEquals("Old Content", clausePayload["content_en"]?.jsonPrimitive?.content)
        assertEquals("super-admin-99", clausePayload["updated_by"]?.jsonPrimitive?.content)
        assertEquals(RULE_STATUS_PUBLISHED, clausePayload["status"]?.jsonPrimitive?.content)

        assertEquals("section", normalizeRuleEntityType("community_rule_sections"))
        assertEquals("clause", normalizeRuleEntityType("clause"))
        assertNull(normalizeRuleEntityType("unknown"))
        assertEquals(10, defaultNextSortOrder(0))
        assertEquals(40, defaultNextSortOrder(3))
        assertEquals("This revision has no previous content to restore.", NO_PREVIOUS_CONTENT_MESSAGE)
    }

    @Test
    fun `parseCommunityRuleRevision handles bigint id changed_at and restore eligibility`() {
        val restorable = parseCommunityRuleRevision(
            buildJsonObject {
                put("id", 9007199254740993L)
                put("entity_type", "clause")
                put("entity_id", "clause-uuid-1")
                put("action", "update")
                put("old_data", buildJsonObject { put("title_en", "Previous") })
                put("new_data", buildJsonObject { put("title_en", "Current") })
                put("changed_by", "admin-1")
                put("changed_at", "2026-12-20T05:00:00Z")
            },
        )
        assertEquals(9007199254740993L, restorable.id)
        assertEquals("2026-12-20T05:00:00Z", restorable.changedAt)
        assertEquals("admin-1", restorable.changedBy)
        assertTrue(restorable.canBeRestored)

        val missingId = parseCommunityRuleRevision(
            buildJsonObject {
                put("entity_type", "section")
                put("entity_id", "sec-1")
                put("old_data", buildJsonObject { put("title_en", "Previous") })
            },
        )
        assertEquals(0L, missingId.id)
        assertFalse(missingId.canBeRestored)

        val nullOldData = parseCommunityRuleRevision(
            buildJsonObject {
                put("id", 42L)
                put("entity_type", "section")
                put("entity_id", "sec-1")
                put("old_data", JsonNull)
            },
        )
        assertEquals(42L, nullOldData.id)
        assertNull(nullOldData.oldData)
        assertFalse(nullOldData.canBeRestored)

        val emptyOldData = parseCommunityRuleRevision(
            buildJsonObject {
                put("id", 43L)
                put("entity_type", "clause")
                put("entity_id", "clause-1")
                put("old_data", buildJsonObject {})
            },
        )
        assertFalse(emptyOldData.canBeRestored)
    }

    @Test
    fun `parseCommunityRuleAuditLog handles bigint id jsonb details and detailsSummary`() {
        val log = parseCommunityRuleAuditLog(
            buildJsonObject {
                put("id", 1234567890123L)
                put("action", "section_updated")
                put("entity_type", "section")
                put("entity_id", "sec-uuid-7")
                put(
                    "details",
                    buildJsonObject {
                        put("title_en", "Updated")
                        put("status", "published")
                    },
                )
                put("actor_id", "actor-9")
                put("created_at", "2026-12-20T06:00:00Z")
            },
        )
        assertEquals(1234567890123L, log.id)
        assertEquals("section_updated", log.action)
        assertEquals("actor-9", log.actorId)
        assertEquals("2026-12-20T06:00:00Z", log.createdAt)
        assertEquals("section · sec-uuid-7 — title_en, status", log.detailsSummary())

        val emptyDetailsLog = parseCommunityRuleAuditLog(
            buildJsonObject {
                put("id", "77")
                put("action", "settings_updated")
                put("details", buildJsonObject {})
            },
        )
        assertEquals(77L, emptyDetailsLog.id)
        assertNull(emptyDetailsLog.detailsSummary())
    }
}
