package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.feature.admin.AccountArchiveKind
import com.example.feature.admin.AccountLifecycleAction
import com.example.feature.admin.AdminDashboardStat
import com.example.feature.admin.ArchiveBinTab
import com.example.feature.admin.SUB_ADMIN_MIN_PASSWORD_LENGTH
import com.example.feature.admin.buildAccountLifecycleBody
import com.example.feature.admin.buildAdminResetPasswordBody
import com.example.feature.admin.filterAdminDashboardStats
import com.example.feature.admin.formatDashboardStatLabel
import com.example.feature.admin.inferArchiveKind
import com.example.feature.admin.isValidAccountPassword
import com.example.feature.admin.parseAdminDashboardSummary
import com.example.feature.admin.parseArchivedAccountList
import com.example.feature.admin.parseEdgeFunctionError
import com.example.feature.admin.parseGeneratedPasswordResponse
import com.example.feature.admin.parsePasswordResetMembers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step6AAdminTest {

    // --- Item 1: Dashboard summary total_persons ---

    @Test
    fun dashboardSummary_totalPersonsIncludedForSuperAdminOnly() {
        val json = Json.parseToJsonElement(
            """
            {
              "total_families": 120,
              "total_persons": 485,
              "pending_corrections": 3
            }
            """.trimIndent(),
        )
        val summary = parseAdminDashboardSummary(json)
        val superAdminStats = filterAdminDashboardStats(summary.stats, isSuperAdmin = true)
        val subAdminStats = filterAdminDashboardStats(summary.stats, isSuperAdmin = false)

        assertTrue(superAdminStats.any { it.key == "total_persons" && it.formattedValue == "485" })
        assertFalse(subAdminStats.any { it.key == "total_persons" })
        assertTrue(subAdminStats.any { it.key == "total_families" })
        assertEquals(3, summary.pendingCorrectionsBadge)
    }

    @Test
    fun dashboardStatLabel_totalPersonsLocalizedInBothLanguages() {
        assertEquals("Total persons", formatDashboardStatLabel("total_persons", EnglishStrings))
        assertEquals("કુલ વ્યક્તિઓ", formatDashboardStatLabel("total_persons", GujaratiStrings))
        assertEquals(
            AdminDashboardStat("total_families", "Total Families", "10", 10.0).label,
            formatDashboardStatLabel("total_families", EnglishStrings),
        )
    }

    // --- Item 2: Archive / Recycle bin 4th tab (admin-account-lifecycle) ---

    @Test
    fun archiveBinTab_includesAccountsAsFourthTab() {
        val tabs = ArchiveBinTab.entries
        assertEquals(4, tabs.size)
        assertEquals(ArchiveBinTab.ACCOUNTS, tabs.last())
    }

    @Test
    fun buildAccountLifecycleBody_matchesContractForAllFourActions() {
        val listBody = buildAccountLifecycleBody(AccountLifecycleAction.LIST)
        assertEquals("list", listBody["action"]?.jsonPrimitive?.contentOrNull)
        assertNull(listBody["profile_id"])
        assertNull(listBody["archive_id"])

        val archiveBody = buildAccountLifecycleBody(
            action = AccountLifecycleAction.ARCHIVE,
            profileId = " prof-123 ",
        )
        assertEquals("archive", archiveBody["action"]?.jsonPrimitive?.contentOrNull)
        assertEquals("prof-123", archiveBody["profile_id"]?.jsonPrimitive?.contentOrNull)
        assertNull(archiveBody["archive_id"])

        val restoreBody = buildAccountLifecycleBody(
            action = AccountLifecycleAction.RESTORE,
            archiveId = "arch-456",
        )
        assertEquals("restore", restoreBody["action"]?.jsonPrimitive?.contentOrNull)
        assertEquals("arch-456", restoreBody["archive_id"]?.jsonPrimitive?.contentOrNull)
        assertNull(restoreBody["profile_id"])

        val purgeBody = buildAccountLifecycleBody(
            action = AccountLifecycleAction.PURGE,
            archiveId = "arch-789",
        )
        assertEquals("purge", purgeBody["action"]?.jsonPrimitive?.contentOrNull)
        assertEquals("arch-789", purgeBody["archive_id"]?.jsonPrimitive?.contentOrNull)
        assertNull(purgeBody["profile_id"])
    }

    @Test
    fun parseEdgeFunctionError_extractsMessageAndCode() {
        val info = parseEdgeFunctionError(
            statusCode = 403,
            rawBody = """{"error":"Outside your assigned scope","code":"OUT_OF_SCOPE"}""",
        )
        assertEquals("Outside your assigned scope", info.message)
        assertEquals("OUT_OF_SCOPE", info.code)
        assertEquals("Outside your assigned scope [OUT_OF_SCOPE]", info.toDisplayString())

        val nested = parseEdgeFunctionError(
            statusCode = 409,
            rawBody = """{"message":"Archive already restored","error_code":"ALREADY_RESTORED"}""",
        )
        assertEquals("Archive already restored [ALREADY_RESTORED]", nested.toDisplayString())
    }

    @Test
    fun parseArchivedAccountList_handlesMemberAndSubAdminKinds() {
        val payload = Json.parseToJsonElement(
            """
            {
              "archives": [
                {
                  "archive_id": "a1",
                  "profile_id": "p1",
                  "display_name": "Imran Ajmeri",
                  "login_identifier": "imran101",
                  "archive_type": "member_account",
                  "archived_at": "2026-12-01T10:00:00Z"
                },
                {
                  "id": "a2",
                  "profile_id": "p2",
                  "full_name": "Salim Bhai",
                  "target_role": "sub_admin",
                  "saved_assignments_count": 3,
                  "status": "archived"
                }
              ]
            }
            """.trimIndent(),
        )
        val parsed = parseArchivedAccountList(payload)
        assertEquals(2, parsed.size)
        assertEquals(AccountArchiveKind.MEMBER_ACCOUNT, parsed[0].kind)
        assertTrue(parsed[0].canRestoreOrPurge)
        assertEquals(AccountArchiveKind.SUB_ADMIN_ROLE, parsed[1].kind)
        assertEquals(3, parsed[1].savedAssignmentsCount)
        assertEquals(AccountArchiveKind.SUB_ADMIN_ROLE, inferArchiveKind("sub-admin-role"))
    }

    @Test
    fun archiveConfirmMessages_includeRequiredExplanationsInBothLanguages() {
        // Member archive disables login and keeps directory data
        assertTrue(EnglishStrings.archiveAccountsConfirmArchiveMemberMessage.contains("disables login", ignoreCase = true))
        assertTrue(EnglishStrings.archiveAccountsConfirmArchiveMemberMessage.contains("directory data", ignoreCase = true))
        assertTrue(GujaratiStrings.archiveAccountsConfirmArchiveMemberMessage.isNotBlank())

        // Sub-Admin role removal keeps normal member and saves assignments
        assertTrue(EnglishStrings.archiveAccountsConfirmRemoveSubAdminMessage.contains("normal member", ignoreCase = true))
        assertTrue(EnglishStrings.archiveAccountsConfirmRemoveSubAdminMessage.contains("assignments", ignoreCase = true))
        assertTrue(GujaratiStrings.archiveAccountsConfirmRemoveSubAdminMessage.isNotBlank())

        // Permanent delete of member archive removes only login and profile
        assertTrue(EnglishStrings.archiveAccountsConfirmPurgeMemberMessage.contains("login and profile", ignoreCase = true))
        assertTrue(GujaratiStrings.archiveAccountsConfirmPurgeMemberMessage.isNotBlank())

        // Permanent delete of Sub-Admin role archive only closes archive record
        assertTrue(EnglishStrings.archiveAccountsConfirmPurgeSubAdminMessage.contains("only closes the archive record", ignoreCase = true))
        assertTrue(GujaratiStrings.archiveAccountsConfirmPurgeSubAdminMessage.isNotBlank())
    }

    // --- Item 3: Sub-Admin password management ---

    @Test
    fun passwordReset_enforcesMinTenCharactersAndBuildsProperPayload() {
        assertEquals(10, SUB_ADMIN_MIN_PASSWORD_LENGTH)
        assertFalse(isValidAccountPassword("123456789"))
        assertTrue(isValidAccountPassword("1234567890"))

        val manual = buildAdminResetPasswordBody(
            profileId = "member-1",
            manualPassword = "StrongPassword1!",
            generateByServer = false,
        )
        assertEquals("member-1", manual["profile_id"]?.jsonPrimitive?.contentOrNull)
        assertEquals("StrongPassword1!", manual["password"]?.jsonPrimitive?.contentOrNull)
        assertNull(manual["generate"])

        val generated = buildAdminResetPasswordBody(
            profileId = "member-2",
            manualPassword = null,
            generateByServer = true,
        )
        assertEquals("member-2", generated["profile_id"]?.jsonPrimitive?.contentOrNull)
        assertEquals(true, generated["generate"]?.jsonPrimitive?.booleanOrNull)
        assertNull(generated["password"])
    }

    @Test
    fun parseGeneratedPasswordResponse_supportsKnownKeys() {
        assertEquals("GenPass!1234", parseGeneratedPasswordResponse("""{"password":"GenPass!1234"}"""))
        assertEquals("TempPass!5678", parseGeneratedPasswordResponse("""{"temporary_password":"TempPass!5678"}"""))
        assertEquals("NewPass!9999", parseGeneratedPasswordResponse("""{"generated_password":"NewPass!9999"}"""))
        assertNull(parseGeneratedPasswordResponse("""{"ok":true}"""))
    }

    @Test
    fun parsePasswordResetMembers_andSearchFilter() {
        val elem = Json.parseToJsonElement(
            """
            [
              {
                "profile_id": "u1",
                "display_name": "Farooq Ajmeri",
                "login_identifier": "farooq_01",
                "member_code": "M102",
                "village_city": "Ahmedabad"
              },
              {
                "id": "u2",
                "full_name": "Yusuf Sheikh",
                "login_identifier": "yusuf_02",
                "area": "Juhapura"
              }
            ]
            """.trimIndent(),
        )
        val members = parsePasswordResetMembers(elem)
        assertEquals(2, members.size)
        assertNotNull(members.firstOrNull { it.matchesQuery("M102") })
        assertTrue(members[0].matchesQuery("ahmedabad"))
        assertFalse(members[0].matchesQuery("Juhapura"))
        assertTrue(members[1].matchesQuery("yusuf"))
    }
}
