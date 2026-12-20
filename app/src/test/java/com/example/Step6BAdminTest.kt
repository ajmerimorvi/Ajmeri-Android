package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.admin.BulkImportErrorCode
import com.example.feature.admin.PersonFormData
import com.example.feature.admin.buildBulkCreateRowsPayload
import com.example.feature.admin.normalizeCsvHeader
import com.example.feature.admin.parseAndValidateBulkImportCsv
import com.example.feature.admin.parseBulkCreateResult
import com.example.feature.admin.parseCsvRows
import com.example.feature.tree.FamilyPersonOption
import com.example.feature.tree.FamilyTreeOpenResult
import com.example.feature.tree.parseFamilyPeoplePhase5
import com.example.feature.tree.resolveFamilyTreeOpenResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Step6BAdminTest {

    @Test
    fun `resolveFamilyTreeOpenResult handles empty single and multiple sorted with heads first`() {
        assertEquals(FamilyTreeOpenResult.Empty, resolveFamilyTreeOpenResult(emptyList()))
        assertEquals(
            FamilyTreeOpenResult.Empty,
            resolveFamilyTreeOpenResult(listOf(FamilyPersonOption(id = "   "))),
        )

        val single = FamilyPersonOption(id = "p-1", fullNameEn = "Amina")
        assertEquals(
            FamilyTreeOpenResult.Single("p-1"),
            resolveFamilyTreeOpenResult(listOf(single)),
        )

        val child = FamilyPersonOption(id = "p-child", fullNameEn = "Bilal", isHead = false, isDeceased = false)
        val deceasedOther = FamilyPersonOption(id = "p-dec", fullNameEn = "Harun", isHead = false, isDeceased = true)
        val head = FamilyPersonOption(id = "p-head", fullNameEn = "Yusuf", isHead = true, isDeceased = false)
        val result = resolveFamilyTreeOpenResult(listOf(deceasedOther, child, head))

        assertTrue(result is FamilyTreeOpenResult.Multiple)
        val orderedIds = (result as FamilyTreeOpenResult.Multiple).people.map { it.id }
        assertEquals(listOf("p-head", "p-child", "p-dec"), orderedIds)
    }

    @Test
    fun `parseFamilyPeoplePhase5 parses head and deceased markers from booleans strings and status`() {
        val raw = """
            {
              "people": [
                {
                  "person_id": "p-1",
                  "person_code": "PR-001",
                  "full_name_gu": "યુસુફભાઈ",
                  "full_name_en": "Yusufbhai",
                  "is_head": "true",
                  "status": "active"
                },
                {
                  "id": "p-2",
                  "first_name_en": "Karim",
                  "last_name_en": "Ajmeri",
                  "link_type": "member",
                  "status": "deceased"
                },
                {
                  "person_id": "p-3",
                  "full_name_en": "Salma",
                  "is_family_head": false,
                  "deceased": 1
                },
                {
                  "full_name_en": "Missing ID ignored"
                }
              ]
            }
        """.trimIndent()

        val parsed = parseFamilyPeoplePhase5(Json.parseToJsonElement(raw))
        assertEquals(3, parsed.size)

        assertEquals("p-1", parsed[0].id)
        assertEquals("PR-001", parsed[0].personCode)
        assertTrue(parsed[0].isHead)
        assertFalse(parsed[0].isDeceased)
        assertEquals("યુસુફભાઈ", parsed[0].displayName(AppLanguage.GUJARATI))
        assertEquals("Yusufbhai", parsed[0].displayName(AppLanguage.ENGLISH))

        assertEquals("p-2", parsed[1].id)
        assertFalse(parsed[1].isHead)
        assertTrue(parsed[1].isDeceased)
        assertEquals("Karim Ajmeri", parsed[1].displayName(AppLanguage.ENGLISH))

        assertEquals("p-3", parsed[2].id)
        assertFalse(parsed[2].isHead)
        assertTrue(parsed[2].isDeceased)
    }

    @Test
    fun `family tree empty message matches exact English wording and has Gujarati translation`() {
        assertEquals(
            "No visible people are linked to this family yet. Add the head as a person first.",
            EnglishStrings.familyTreeEmptyPeopleMessage,
        )
        assertTrue(GujaratiStrings.familyTreeEmptyPeopleMessage.isNotBlank())
    }

    @Test
    fun `parseCsvRows handles BOM CRLF LF quoted commas escaped quotes and blank trailing rows`() {
        val csv = "\uFEFFhead_name_en,address_en,mobile\r\n" +
            "\"Yusuf, Jr.\",\"12 \"\"Main\"\" Street, Surat\",9876543210\n" +
            "Amina,Bharuch,9999999999\r\n" +
            "   ,  ,  \n"

        val rows = parseCsvRows(csv)
        assertEquals(3, rows.size)
        assertEquals(listOf("head_name_en", "address_en", "mobile"), rows[0])
        assertEquals(listOf("Yusuf, Jr.", "12 \"Main\" Street, Surat", "9876543210"), rows[1])
        assertEquals(listOf("Amina", "Bharuch", "9999999999"), rows[2])
    }

    @Test
    fun `normalizeCsvHeader maps aliases accurately`() {
        assertEquals("head_name_en", normalizeCsvHeader("Head Name"))
        assertEquals("head_name_gu", normalizeCsvHeader("head-name-gu"))
        assertEquals("village_city_en", normalizeCsvHeader("Village"))
        assertEquals("sub_caste_en", normalizeCsvHeader("Sub Caste"))
        assertEquals("home_map_url", normalizeCsvHeader("map url"))
        assertEquals("mobile_number", normalizeCsvHeader("Phone"))
    }

    @Test
    fun `parseAndValidateBulkImportCsv validates bad rows and flags intra-file duplicates`() {
        val csv = """
            name,village,map url,mobile
            Yusuf Ajmeri,Surat,https://maps.google.com/?q=1,9876543210;9876543211
            ,Surat,,9876543212
            Karim Ajmeri,Vadodara,http://insecure.example/map,9876543213
            Salma Ajmeri,Anand,,12345
            Yusuf Ajmeri,Surat,,9988776655
            Farida Ajmeri,Rajkot,,9876543210
        """.trimIndent()

        val preview = parseAndValidateBulkImportCsv(csv)
        assertEquals(6, preview.size)

        // Row 2: valid, duplicate with Row 6 (name+village) and Row 7 (mobile)
        assertEquals(2, preview[0].rowNumber)
        assertTrue(preview[0].isValid)
        assertTrue(preview[0].duplicateWarning)
        assertEquals(listOf("9876543210", "9876543211"), preview[0].mobileNumbers)

        // Row 3: missing head name
        assertEquals(3, preview[1].rowNumber)
        assertEquals(listOf(BulkImportErrorCode.MISSING_HEAD_NAME), preview[1].errors)
        assertFalse(preview[1].isValid)

        // Row 4: insecure http map URL
        assertEquals(4, preview[2].rowNumber)
        assertEquals(listOf(BulkImportErrorCode.INVALID_MAP_URL), preview[2].errors)

        // Row 5: short mobile
        assertEquals(5, preview[3].rowNumber)
        assertEquals(listOf(BulkImportErrorCode.INVALID_MOBILE), preview[3].errors)

        // Row 6: duplicate head+village
        assertTrue(preview[4].isValid)
        assertTrue(preview[4].duplicateWarning)

        // Row 7: duplicate mobile
        assertTrue(preview[5].isValid)
        assertTrue(preview[5].duplicateWarning)
    }

    @Test
    fun `buildBulkCreateRowsPayload sends only valid rows and nests mobile_numbers`() {
        val csv = """
            head_name_en,village_city_en,mobile
            Valid Head,Surat,9876543210;9876543211
            ,Surat,9876543212
        """.trimIndent()

        val preview = parseAndValidateBulkImportCsv(csv)
        val payload = buildBulkCreateRowsPayload(preview)
        assertEquals(1, payload.size)

        val rowObj = payload[0].jsonObject
        assertEquals("Valid Head", rowObj["head_name_en"]?.jsonPrimitive?.content)
        assertEquals("Surat", rowObj["village_city_en"]?.jsonPrimitive?.content)
        val mobiles = rowObj["mobile_numbers"]!!.jsonArray
        assertEquals(2, mobiles.size)
        assertEquals("9876543210", mobiles[0].jsonObject["mobile_number"]?.jsonPrimitive?.content)
        assertEquals("9876543211", mobiles[1].jsonObject["mobile_number"]?.jsonPrimitive?.content)
    }

    @Test
    fun `parseBulkCreateResult parses counts and mixed error entries`() {
        val raw = """
            {
              "created_count": 4,
              "skipped_count": 1,
              "duplicate_count": 2,
              "failed_count": 2,
              "errors": [
                { "row": 5, "error": "Invalid village" },
                "Generic server warning"
              ]
            }
        """.trimIndent()

        val summary = parseBulkCreateResult(Json.parseToJsonElement(raw))
        assertEquals(4, summary.createdCount)
        assertEquals(1, summary.skippedCount)
        assertEquals(2, summary.duplicateCount)
        assertEquals(2, summary.failedCount)
        assertEquals(listOf("Row 5: Invalid village", "Generic server warning"), summary.messages)
    }

    @Test
    fun `PersonFormData leaves gender null by default and never infers it`() {
        val form = PersonFormData()
        assertNull(form.gender)
    }
}
