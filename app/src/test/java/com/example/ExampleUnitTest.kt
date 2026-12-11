package com.example

import com.example.core.config.SupabaseClientProvider
import com.example.feature.more.TrustAidSummary
import com.example.feature.more.TrustEducationStats
import com.example.feature.more.buildUpiPayUri
import com.example.feature.more.isValidOptionalAidPhone
import com.example.feature.more.isValidOptionalPan
import com.example.feature.more.isValidUtr
import com.example.feature.more.normalizePan
import com.example.feature.more.normalizeUtr
import org.junit.Assert.*
import org.junit.Test

/**
 * Local JVM unit tests for app utilities and Phase 8 Trust Donate / Student Aid helpers.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun buildUpiPayUri_omitsAmountWhenBlank_andEncodesValues() {
    val uriWithoutAmount = buildUpiPayUri("trust@sbi", "Ajmeri Trust", "")
    assertEquals(
      "upi://pay?pa=trust%40sbi&pn=Ajmeri%20Trust&cu=INR&tn=Education%20Fund%20donation",
      uriWithoutAmount,
    )

    val uriWithAmount = buildUpiPayUri("trust@sbi", "Ajmeri Trust", "2500")
    assertEquals(
      "upi://pay?pa=trust%40sbi&pn=Ajmeri%20Trust&cu=INR&tn=Education%20Fund%20donation&am=2500",
      uriWithAmount,
    )
  }

  @Test
  fun utrAndPanValidators_normalizeSpacesAndCase() {
    assertEquals("UTR1234567890", normalizeUtr(" utr 1234 567890 "))
    assertTrue(isValidUtr(" utr 12345678 "))
    assertFalse(isValidUtr("short"))
    assertFalse(isValidUtr("BAD-CHAR-1234"))

    assertEquals("ABCDE1234F", normalizePan(" abcde 1234 f "))
    assertTrue(isValidOptionalPan(""))
    assertTrue(isValidOptionalPan(" abcde 1234 f "))
    assertFalse(isValidOptionalPan("12345ABCDE"))
  }

  @Test
  fun aidPhoneValidator_acceptsOptionalAndValidPhoneNumbers() {
    assertTrue(isValidOptionalAidPhone(""))
    assertTrue(isValidOptionalAidPhone("+91 98765-43210"))
    assertFalse(isValidOptionalAidPhone("12345"))
    assertFalse(isValidOptionalAidPhone("phone-abc"))
  }

  @Test
  fun phase8Models_ignoreUnknownKeys_andDecodeStringNumbers() {
    val statsJson = """
      {
        "fund_id": 42,
        "code": "education",
        "name_en": "Education Fund",
        "annual_target": "500000.00",
        "raised": "125000.5",
        "aid_disbursed": null,
        "students_supported": "14",
        "donors_count": 32,
        "unexpected_extra_column": true
      }
    """.trimIndent()
    val stats = SupabaseClientProvider.appJson.decodeFromString<TrustEducationStats>(statsJson)
    assertEquals("42", stats.fundId)
    assertEquals(500000.0, stats.annualTarget ?: 0.0, 0.01)
    assertEquals(125000.5, stats.raised ?: 0.0, 0.01)
    assertEquals(14, stats.studentsSupportedCount)
    assertEquals(32, stats.donorsCountValue)

    val summaryJson = """
      {
        "financial_year": "2025-26",
        "applications_received": "19",
        "students_helped": 11,
        "total_disbursed": "240000",
        "future_col": "ignored"
      }
    """.trimIndent()
    val summary = SupabaseClientProvider.appJson.decodeFromString<TrustAidSummary>(summaryJson)
    assertEquals("2025-26", summary.cleanFinancialYear)
    assertEquals(19, summary.applicationsReceivedCount)
    assertEquals(11, summary.studentsHelpedCount)
    assertEquals(240000.0, summary.totalDisbursedValue, 0.01)
  }

  @Test
  fun adminDashboardSummary_parsesDynamicNumericKeys_andCorrectionsBadgeFallback() {
    val json1 = SupabaseClientProvider.appJson.parseToJsonElement(
      """
      {
        "total_families": 142,
        "pending_corrections": 7,
        "scoped_pending_corrections": 3,
        "ignored_label": "super_admin",
        "is_active": true
      }
      """.trimIndent(),
    )
    val summary1 = com.example.feature.admin.parseAdminDashboardSummary(json1)
    assertEquals(3, summary1.stats.size)
    assertEquals("Total Families", summary1.stats[0].label)
    assertEquals("142", summary1.stats[0].formattedValue)
    assertEquals(7, summary1.pendingCorrectionsBadge)

    val json2 = SupabaseClientProvider.appJson.parseToJsonElement(
      """{"scoped_pending_corrections": 4, "archived_count": 9}""",
    )
    val summary2 = com.example.feature.admin.parseAdminDashboardSummary(json2)
    assertEquals(4, summary2.pendingCorrectionsBadge)
  }

  @Test
  fun familyPayloads_createOmitsEmpty_andUpdateIncludesFullFieldsAndLists() {
    val fields = com.example.feature.admin.FamilyFormFields(
      headNameEn = "  Ahmed Bhai  ",
      villageCityEn = "Morbi",
      mobiles = listOf(
        com.example.feature.admin.EditableMobileRow("m1", " 9876543210 ", " Home "),
        com.example.feature.admin.EditableMobileRow("m2", "   ", "Unused"),
      ),
    )

    val createPayload = com.example.feature.admin.buildCreateFamilyPayload(fields)
    assertTrue(createPayload.containsKey("head_name_en"))
    assertFalse(createPayload.containsKey("head_name_gu"))
    assertFalse(createPayload.containsKey("occupations"))
    assertTrue(createPayload.containsKey("mobile_numbers"))

    val updatePayload = com.example.feature.admin.buildUpdateFamilyPayload(fields)
    assertTrue(updatePayload.containsKey("head_name_gu"))
    assertTrue(updatePayload.containsKey("occupations"))
    assertTrue(updatePayload.containsKey("mobile_numbers"))
  }

  @Test
  fun correctionDiff_includesOnlyChangedTrimmedFields() {
    val original = com.example.feature.directory.FamilyDetails(
      headNameEn = "Iqbal",
      villageCityEn = "Morbi",
      areaEn = "Ravapar",
    )
    val unchanged = com.example.feature.admin.CorrectionFormFields.fromFamilyDetails(original)
    assertTrue(com.example.feature.admin.buildCorrectionDiff(original, unchanged).isEmpty())

    val edited = unchanged.copy(areaEn = "  Station Road  ", homeMapUrl = "https://maps.google.com/?q=morbi")
    val diff = com.example.feature.admin.buildCorrectionDiff(original, edited)
    assertEquals(2, diff.size)
    assertTrue(diff.containsKey("area_en"))
    assertTrue(diff.containsKey("home_map_url"))
    assertFalse(diff.containsKey("head_name_en"))

    assertTrue(com.example.feature.admin.isValidOptionalHttpsUrl(""))
    assertTrue(com.example.feature.admin.isValidOptionalHttpsUrl("https://maps.app.goo.gl/abc"))
    assertFalse(com.example.feature.admin.isValidOptionalHttpsUrl("http://example.com"))
  }

  @Test
  fun phase10PersonPayloads_andCreatedPersonIdParsing() {
    val form = com.example.feature.admin.PersonFormData(
      firstNameEn = "  Salim  ",
      lastNameEn = "Ajmeri",
      gender = com.example.feature.admin.PersonGenderOption.MALE,
      dateOfBirth = "1990-05-14",
      isDeceased = false,
      status = com.example.feature.admin.PersonStatusOption.ACTIVE,
    )
    val createJson = com.example.feature.admin.buildCreatePersonPayload(form)
    assertTrue(createJson.containsKey("first_name_en"))
    assertFalse(createJson.containsKey("first_name_gu"))
    assertFalse(createJson.containsKey("date_of_death"))
    assertTrue(createJson.containsKey("gender"))

    val updateJson = com.example.feature.admin.buildUpdatePersonPayload(form)
    assertTrue(updateJson.containsKey("first_name_gu"))
    assertTrue(updateJson.containsKey("date_of_death"))

    val idFromString = com.example.feature.admin.parseCreatedPersonId(
      SupabaseClientProvider.appJson.parseToJsonElement("\"p-uuid-123\""),
    )
    assertEquals("p-uuid-123", idFromString)

    val idFromObject = com.example.feature.admin.parseCreatedPersonId(
      SupabaseClientProvider.appJson.parseToJsonElement("""{"id": "p-uuid-456", "extra": 1}"""),
    )
    assertEquals("p-uuid-456", idFromObject)
  }

  @Test
  fun phase10RelationshipPayloads_andDuplicateDetector() {
    val direct = com.example.feature.admin.buildAdminCreateRelationshipPayload(
      personAId = "person-a",
      personBId = "person-b",
      relationshipType = com.example.feature.admin.RelationshipTypeOption.PARENT_CHILD,
      validFrom = "2000-01-01",
      validTo = "",
    )
    assertEquals("\"person-a\"", direct["person_a_id"].toString())
    assertEquals("\"parent_child\"", direct["relationship_type"].toString())
    assertEquals("null", direct["valid_to"].toString())

    val proposal = com.example.feature.admin.buildProposeRelationshipPayload(
      action = com.example.feature.admin.RelationshipAction.CHANGE,
      existingRelationshipId = "rel-99",
      personAId = "person-a",
      personBId = "person-b",
      relationshipType = com.example.feature.admin.RelationshipTypeOption.SPOUSE,
      validFrom = "",
      validTo = "2024-12-31",
      note = "  Verified marriage date ",
    )
    assertEquals("\"change\"", proposal["action"].toString())
    assertEquals("\"rel-99\"", proposal["existing_relationship_id"].toString())
    assertEquals("null", proposal["valid_from"].toString())

    assertTrue(com.example.feature.admin.isDuplicateRelationshipError("Duplicate relationship already exists"))
    assertFalse(com.example.feature.admin.isDuplicateRelationshipError("Permission denied"))
  }

  @Test
  fun phase11Events_isoTimestampRoundtrip_createAndDiffPayloads() {
    val iso = com.example.feature.events.localDateTimeToIsoOffset("2026-08-15", 18, 30)
    assertNotNull(iso)
    assertTrue(iso!!.startsWith("2026-08-15T18:30:00"))
    val parts = com.example.feature.events.isoTimestampToLocalParts(iso)
    assertEquals("2026-08-15", parts?.isoDate)
    assertEquals(18, parts?.hour)
    assertEquals(30, parts?.minute)

    val original = com.example.feature.events.EventFormData(
      titleGu = "લગ્ન પ્રસંગ",
      titleEn = "Wedding",
      category = com.example.feature.events.EventCategory.WEDDING,
      startDate = "2026-08-15",
      startHour = 18,
      startMinute = 30,
      audienceScope = com.example.feature.events.EventAudienceScope.FAMILY,
      familyId = "fam-1",
      rsvpEnabled = true,
    )
    val createPayload = com.example.feature.events.buildCreateEventPayload(original, publish = false)
    assertEquals("false", createPayload["publish"].toString())
    assertEquals("\"fam-1\"", createPayload["family_id"].toString())
    assertEquals("null", createPayload["targets"].toString())

    assertTrue(com.example.feature.events.buildUpdateEventDiffPayload(original, original).isEmpty())
    val edited = original.copy(venueEn = "Community Hall", rsvpEnabled = false)
    val diff = com.example.feature.events.buildUpdateEventDiffPayload(original, edited)
    assertEquals(2, diff.size)
    assertTrue(diff.containsKey("venue_en"))
    assertTrue(diff.containsKey("rsvp_enabled"))
    assertFalse(diff.containsKey("audience_scope"))
    assertFalse(diff.containsKey("family_id"))

    val parsedId = com.example.feature.events.parseCreatedEventId(
      SupabaseClientProvider.appJson.parseToJsonElement("""{"id": "evt-789", "status": "draft"}"""),
    )
    assertEquals("evt-789", parsedId)
  }

  @Test
  fun phase11Business_validators_createOmitsEmpty_andUpdateDiff() {
    assertTrue(com.example.feature.business.isValidOptionalPincode(""))
    assertTrue(com.example.feature.business.isValidOptionalPincode("363641"))
    assertFalse(com.example.feature.business.isValidOptionalPincode("36364"))

    assertTrue(com.example.feature.business.isValidOptionalHttpsMapUrl("https://maps.app.goo.gl/xyz"))
    assertFalse(com.example.feature.business.isValidOptionalHttpsMapUrl("http://maps.google.com"))

    assertTrue(com.example.feature.business.isValidOptionalHttpWebsite("http://example.com"))
    assertTrue(com.example.feature.business.isValidOptionalHttpWebsite("https://example.com"))
    assertFalse(com.example.feature.business.isValidOptionalHttpWebsite("example.com"))

    assertTrue(com.example.feature.business.isValidOptionalYearEstablished("1998", maxYear = 2026))
    assertFalse(com.example.feature.business.isValidOptionalYearEstablished("1799", maxYear = 2026))
    assertFalse(com.example.feature.business.isValidOptionalYearEstablished("2030", maxYear = 2026))

    val original = com.example.feature.business.BusinessFormData(
      nameGu = "અજમેરી મેડિકલ",
      nameEn = "Ajmeri Medical",
      listingType = com.example.feature.business.BusinessListingTypeOption.SHOP,
      category = com.example.feature.business.BusinessCategoryOption.MEDICAL,
      phone = "+91 98765 43210",
      isHomeBased = false,
      serviceMode = com.example.feature.business.BusinessServiceModeOption.OFFLINE,
    )
    val createPayload = com.example.feature.business.buildCreateBusinessPayload(original)
    assertEquals("\"9876543210\"", createPayload["phone"].toString())
    assertFalse(createPayload.containsKey("whatsapp"))
    assertFalse(createPayload.containsKey("pincode"))

    assertTrue(com.example.feature.business.buildUpdateBusinessDiffPayload(original, original).isEmpty())
    val edited = original.copy(pincode = "363641", isHomeBased = true)
    val diff = com.example.feature.business.buildUpdateBusinessDiffPayload(original, edited)
    assertEquals(2, diff.size)
    assertEquals("\"363641\"", diff["pincode"].toString())
    assertEquals("true", diff["is_home_based"].toString())

    val parsedId = com.example.feature.business.parseCreatedBusinessId(
      SupabaseClientProvider.appJson.parseToJsonElement("\"biz-uuid-555\""),
    )
    assertEquals("biz-uuid-555", parsedId)
  }

  @Test
  fun phase12TrustOfficer_permissions_panMasking_validators_andJsonDecoding() {
    val none = com.example.feature.more.TrustOfficerPermissions()
    assertFalse(none.hasAnyOfficerAccess)
    assertTrue(none.visibleSections().isEmpty())

    val recorder = com.example.feature.more.TrustOfficerPermissions(canRecord = true)
    assertTrue(recorder.hasAnyOfficerAccess)
    assertEquals(
      listOf(
        com.example.feature.more.TrustOfficerSection.ENTRIES,
        com.example.feature.more.TrustOfficerSection.DONATIONS,
        com.example.feature.more.TrustOfficerSection.BALANCES,
      ),
      recorder.visibleSections(),
    )

    val approver = com.example.feature.more.TrustOfficerPermissions(canApprove = true)
    assertEquals(listOf(com.example.feature.more.TrustOfficerSection.APPROVALS), approver.visibleSections())

    val privateViewer = com.example.feature.more.TrustOfficerPermissions(canViewPrivate = true)
    assertEquals(listOf(com.example.feature.more.TrustOfficerSection.STUDENT_AID), privateViewer.visibleSections())

    val superAdmin = com.example.feature.more.TrustOfficerPermissions(isSuperAdmin = true)
    assertEquals(5, superAdmin.visibleSections().size)

    assertEquals("******234F", com.example.feature.more.maskPanLast4("ABCDE1234F"))
    assertEquals("1234", com.example.feature.more.maskPanLast4("1234"))
    assertEquals(null, com.example.feature.more.maskPanLast4("   "))

    assertEquals(1250.5, com.example.feature.more.parseOfficerPositiveAmount("1,250.50")!!, 0.001)
    assertEquals(null, com.example.feature.more.parseOfficerPositiveAmount("0"))
    assertEquals(null, com.example.feature.more.parseOfficerPositiveAmount("-50"))
    assertEquals(null, com.example.feature.more.parseOfficerPositiveAmount("12.345"))

    assertEquals(0.0, com.example.feature.more.parseOfficerBalanceAmount("0")!!, 0.001)
    assertEquals(-500.25, com.example.feature.more.parseOfficerBalanceAmount("-500.25")!!, 0.001)

    assertTrue(com.example.feature.more.isFutureIsoDate("2026-12-11", todayIso = "2026-12-10"))
    assertFalse(com.example.feature.more.isFutureIsoDate("2026-12-10", todayIso = "2026-12-10"))

    assertEquals(
      "vouchers/u1.pdf",
      com.example.feature.more.buildOfficerStoragePath("vouchers", "receipt.PDF", "application/pdf", uuid = "u1"),
    )
    assertEquals(
      "statements/u2.png",
      com.example.feature.more.buildOfficerStoragePath("statements", null, "image/png", uuid = "u2"),
    )

    val txn = SupabaseClientProvider.appJson.decodeFromString<com.example.feature.more.TrustTransactionRecord>(
      """{"id": 42, "fund_id": 1, "amount": "5500.75", "direction": "credit", "status": "pending_approval", "extra_unknown_col": true}""",
    )
    assertEquals("42", txn.id)
    assertEquals("1", txn.fundId)
    assertEquals(5500.75, txn.amount!!, 0.001)
    assertTrue(txn.isCredit)

    val aid = SupabaseClientProvider.appJson.decodeFromString<com.example.feature.more.TrustOfficerAidApplication>(
      """{"id": "aid-9", "applicant_id": "user-1", "student_name": "Aarav", "amount_requested": "15000", "status": "under_review", "unexpected": 123}""",
    )
    assertEquals("aid-9", aid.id)
    assertEquals(15000.0, aid.amountRequested!!, 0.001)
    assertEquals("under_review", aid.normalizedStatus)
  }

  @Test
  fun studentAidSubmit_exactRpcParams_storagePath_andPhoneValidation() {
    val payload = com.example.feature.more.buildSubmitAidRpcParams(
      relation = "self",
      studentName = "Zoya Patel",
      course = "B.Sc.",
      institution = "Morbi College",
      academicYear = "2026-27",
      amount = 15000.0,
      purpose = "tuition",
      need = "Need financial support for college tuition fees this year.",
      incomeBand = "below_1l",
      phone = "+91 98765-43210",
      payee = "College Fee Account",
      consent = true,
    )
    val expectedKeys = setOf(
      "p_relation",
      "p_student_name",
      "p_course",
      "p_institution",
      "p_academic_year",
      "p_amount",
      "p_purpose",
      "p_need",
      "p_income_band",
      "p_phone",
      "p_payee",
      "p_consent",
    )
    assertEquals(expectedKeys, payload.keys)
    assertEquals("15000.0", payload["p_amount"].toString())
    assertEquals("true", payload["p_consent"].toString())
    assertFalse(payload.containsKey("p_amount_requested"))
    assertFalse(payload.containsKey("p_need_statement"))
    assertFalse(payload.containsKey("p_family_income"))
    assertFalse(payload.containsKey("p_contact_phone"))
    assertFalse(payload.containsKey("p_payee_details"))
    assertFalse(payload.containsKey("p_documents"))

    assertEquals(
      "user-123/uuid-1.pdf",
      com.example.feature.more.buildAidDocumentStoragePath("user-123", "marksheet.PDF", "application/pdf", uuid = "uuid-1"),
    )

    assertTrue(com.example.feature.more.isValidOptionalAidPhone(""))
    assertTrue(com.example.feature.more.isValidOptionalAidPhone("+91 98765-4321"))
    assertFalse(com.example.feature.more.isValidOptionalAidPhone("1234567"))
    assertFalse(com.example.feature.more.isValidOptionalAidPhone("1234567890123456"))
    assertFalse(com.example.feature.more.isValidOptionalAidPhone("98765abcde"))
  }

  @Test
  fun phase13_accountValidators_andProvisionBodyOmitsEmptyFields() {
    assertFalse(com.example.feature.admin.isValidAccountDisplayName("A"))
    assertTrue(com.example.feature.admin.isValidAccountDisplayName("Ali Patel"))
    assertFalse(com.example.feature.admin.isValidAccountDisplayName("a".repeat(121)))

    assertFalse(com.example.feature.admin.isValidAccountPassword("short1234"))
    assertTrue(com.example.feature.admin.isValidAccountPassword("StrongPass10"))
    assertFalse(com.example.feature.admin.isValidAccountPassword("x".repeat(129)))

    assertTrue(com.example.feature.admin.isValidOptionalMemberCode(""))
    assertTrue(com.example.feature.admin.isValidOptionalMemberCode("AJM_1042+a-b"))
    assertFalse(com.example.feature.admin.isValidOptionalMemberCode("1234"))
    assertFalse(com.example.feature.admin.isValidOptionalMemberCode("BAD CODE!"))

    assertTrue(com.example.feature.admin.isValidSubAdminEmail("subadmin@example.org"))
    assertFalse(com.example.feature.admin.isValidSubAdminEmail("not-an-email"))

    val memberBody = com.example.feature.admin.buildProvisionAccountBody(
      displayName = "  Amina Ajmeri  ",
      role = "member",
      password = "Password1234!",
      loginIdentifier = "9876543210",
      email = "   ",
      memberCode = "",
    )
    assertEquals(setOf("display_name", "role", "password", "login_identifier"), memberBody.keys)
    assertFalse(memberBody.containsKey("email"))
    assertFalse(memberBody.containsKey("member_code"))

    val subAdminBody = com.example.feature.admin.buildProvisionAccountBody(
      displayName = "Farhan",
      role = "sub_admin",
      password = "Password1234!",
      loginIdentifier = "",
      email = "farhan@example.org",
      memberCode = "AJM-2026",
    )
    assertEquals(setOf("display_name", "role", "password", "email", "member_code"), subAdminBody.keys)
    assertFalse(subAdminBody.containsKey("login_identifier"))
  }

  @Test
  fun phase13_edgeFunctionHttpErrorMappers_andRpcIntCount() {
    assertEquals(
      "An account with this login ID or email already exists.",
      com.example.feature.admin.mapProvisionAccountHttpError(409),
    )
    assertEquals("Super Admin access required.", com.example.feature.admin.mapProvisionAccountHttpError(403))
    assertEquals("Session expired. Sign in again.", com.example.feature.admin.mapProvisionAccountHttpError(401))
    assertEquals(
      "Invalid details. Check the email / login ID and password.",
      com.example.feature.admin.mapProvisionAccountHttpError(400),
    )
    assertNull(com.example.feature.admin.mapProvisionAccountHttpError(500))

    assertEquals("Super Admin access required.", com.example.feature.admin.mapResetPasswordHttpError(403))
    assertEquals("Account not found.", com.example.feature.admin.mapResetPasswordHttpError(404))
    assertEquals("Invalid password or target account.", com.example.feature.admin.mapResetPasswordHttpError(400))
    assertNull(com.example.feature.admin.mapResetPasswordHttpError(502))

    assertEquals(12, com.example.feature.admin.extractRpcIntCount(kotlinx.serialization.json.JsonPrimitive(12)))
    val obj = kotlinx.serialization.json.buildJsonObject {
      put("updated_families", kotlinx.serialization.json.JsonPrimitive(7))
    }
    assertEquals(7, com.example.feature.admin.extractRpcIntCount(obj))
  }

  @Test
  fun phase13_globalSettings_defaultsAndPreservesUnknownKeys() {
    val raw = kotlinx.serialization.json.buildJsonObject {
      put("custom_flag", kotlinx.serialization.json.JsonPrimitive("keep_me"))
      put("nested_unknown", kotlinx.serialization.json.buildJsonObject {
        put("x", kotlinx.serialization.json.JsonPrimitive(42))
      })
      put("field_visibility", kotlinx.serialization.json.buildJsonObject {
        put("mobile", kotlinx.serialization.json.JsonPrimitive("members"))
        put("extra_field", kotlinx.serialization.json.JsonPrimitive("private"))
      })
    }

    val model = com.example.feature.admin.GlobalSettingsModel.fromJsonObject(raw)
    assertEquals("members", model.fieldVisibility["mobile"])
    assertEquals("public", model.fieldVisibility["head_name"])
    assertTrue(model.memberRelationshipProposals)

    val updated = model.copy(
      fieldVisibility = model.fieldVisibility + ("address" to "members"),
      memberRelationshipProposals = false,
    )
    val merged = updated.toMergedJsonObject()
    assertEquals("\"keep_me\"", merged["custom_flag"].toString())
    assertEquals("{\"x\":42}", merged["nested_unknown"].toString())
    assertEquals("false", merged["member_relationship_proposals"].toString())
    val mergedFields = merged["field_visibility"] as kotlinx.serialization.json.JsonObject
    assertEquals("\"members\"", mergedFields["address"].toString())
    assertEquals("\"members\"", mergedFields["mobile"].toString())
    assertEquals("\"private\"", mergedFields["extra_field"].toString())
  }

  @Test
  fun phase14b_treeLayout_horizontalAndVertical_noOverlappingCards_andProperLinks() {
    val nodes = listOf(
      com.example.feature.tree.FamilyTreeNode(id = "gp1", name = "દાદા", nameEn = "Grandfather", gender = "male", birthYear = kotlinx.serialization.json.JsonPrimitive(1940), deathYear = kotlinx.serialization.json.JsonPrimitive(2015)),
      com.example.feature.tree.FamilyTreeNode(id = "gp2", name = "દાદી", nameEn = "Grandmother", gender = "female", birthYear = kotlinx.serialization.json.JsonPrimitive(1944)),
      com.example.feature.tree.FamilyTreeNode(id = "p1", name = "પિતા", nameEn = "Father", gender = "male", birthYear = kotlinx.serialization.json.JsonPrimitive(1970)),
      com.example.feature.tree.FamilyTreeNode(id = "p2", name = "માતા", nameEn = "Mother", gender = "female", birthYear = kotlinx.serialization.json.JsonPrimitive(1973)),
      com.example.feature.tree.FamilyTreeNode(id = "u1", name = "કાકા", nameEn = "Uncle", gender = "male", birthYear = kotlinx.serialization.json.JsonPrimitive(1975)),
      com.example.feature.tree.FamilyTreeNode(id = "c1", name = "પુત્ર ૧", nameEn = "Child One", gender = "male", birthYear = kotlinx.serialization.json.JsonPrimitive(1998)),
      com.example.feature.tree.FamilyTreeNode(id = "c2", name = "પુત્રી ૨", nameEn = "Child Two", gender = "female", birthYear = kotlinx.serialization.json.JsonPrimitive(2001)),
      com.example.feature.tree.FamilyTreeNode(id = "c3", name = "પિતરાઈ", nameEn = "Cousin", gender = "other", birthYear = kotlinx.serialization.json.JsonPrimitive(2003)),
    )
    val edges = listOf(
      com.example.feature.tree.FamilyTreeEdge(source = "gp1", target = "gp2", type = "spouse"),
      com.example.feature.tree.FamilyTreeEdge(source = "gp1", target = "p1", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "gp2", target = "p1", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "gp1", target = "u1", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "gp2", target = "u1", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "p1", target = "p2", type = "spouse"),
      com.example.feature.tree.FamilyTreeEdge(source = "p1", target = "c1", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "p2", target = "c1", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "p1", target = "c2", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "p2", target = "c2", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "u1", target = "c3", type = "parent_child"),
    )
    val tree = com.example.feature.tree.organizeFamilyTree(
      rootPersonId = "p1",
      response = com.example.feature.tree.FamilyTreeResponse(nodes = nodes, edges = edges),
      language = com.example.core.preferences.AppLanguage.ENGLISH,
    )

    assertEquals(-1, tree.generationById["gp1"])
    assertEquals(-1, tree.generationById["gp2"])
    assertEquals(0, tree.generationById["p1"])
    assertEquals(0, tree.generationById["p2"])
    assertEquals(0, tree.generationById["u1"])
    assertEquals(1, tree.generationById["c1"])
    assertEquals(1, tree.generationById["c2"])
    assertEquals(1, tree.generationById["c3"])

    for (orientation in com.example.feature.tree.TreeOrientation.entries) {
      val layout = com.example.feature.tree.computeFamilyTreeLayout(tree, "p1", orientation)
      assertEquals(nodes.size, layout.nodes.size)
      assertEquals(2, layout.spouseConnectors.size)
      assertTrue(layout.parentChildConnectors.isNotEmpty())

      // Zero overlapping cards
      for (i in layout.nodes.indices) {
        for (j in i + 1 until layout.nodes.size) {
          assertFalse(
            "Overlap in $orientation between ${layout.nodes[i].id} and ${layout.nodes[j].id}",
            layout.nodes[i].rect.overlaps(layout.nodes[j].rect),
          )
        }
      }

      val gpRect = layout.nodeById.getValue("gp1").rect
      val pRect = layout.nodeById.getValue("p1").rect
      val cRect = layout.nodeById.getValue("c1").rect
      if (orientation == com.example.feature.tree.TreeOrientation.HORIZONTAL) {
        assertTrue(gpRect.left < pRect.left)
        assertTrue(pRect.left < cRect.left)
      } else {
        assertTrue(gpRect.top < pRect.top)
        assertTrue(pRect.top < cRect.top)
      }
    }
  }

  @Test
  fun phase14b_treeCsv_communityCsv_andPdfPageGeometry() {
    val nodes = listOf(
      com.example.feature.tree.FamilyTreeNode(id = "f", name = "અહમદ", nameEn = "Ahmed", gender = "male", birthYear = kotlinx.serialization.json.JsonPrimitive(1960), deathYear = kotlinx.serialization.json.JsonPrimitive(2020)),
      com.example.feature.tree.FamilyTreeNode(id = "m", name = "ફાતિમા", nameEn = "Fatima", gender = "female", birthYear = kotlinx.serialization.json.JsonPrimitive(1965)),
      com.example.feature.tree.FamilyTreeNode(id = "o", name = "અન્ય", nameEn = "Guardian", gender = "unknown"),
      com.example.feature.tree.FamilyTreeNode(
        id = "c",
        name = "ઝોયા",
        nameEn = "Zoya",
        gender = "female",
        birthYear = kotlinx.serialization.json.JsonPrimitive(1995),
        familyAssociations = kotlinx.serialization.json.buildJsonArray {
          add(kotlinx.serialization.json.buildJsonObject {
            put("head_name_en", kotlinx.serialization.json.JsonPrimitive("Ahmed Patel"))
            put("family_code", kotlinx.serialization.json.JsonPrimitive("AJM-01"))
          })
        },
      ),
    )
    val edges = listOf(
      com.example.feature.tree.FamilyTreeEdge(source = "f", target = "m", type = "spouse"),
      com.example.feature.tree.FamilyTreeEdge(source = "f", target = "c", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "m", target = "c", type = "parent_child"),
      com.example.feature.tree.FamilyTreeEdge(source = "o", target = "c", type = "parent_child"),
    )
    val tree = com.example.feature.tree.organizeFamilyTree(
      rootPersonId = "c",
      response = com.example.feature.tree.FamilyTreeResponse(nodes = nodes, edges = edges),
      language = com.example.core.preferences.AppLanguage.ENGLISH,
    )
    val csv = com.example.feature.tree.buildTreeCsvString(tree, com.example.core.preferences.AppLanguage.ENGLISH)
    assertTrue(csv.startsWith("\uFEFF"))
    val lines = csv.removePrefix("\uFEFF").trimEnd().split("\r\n")
    assertEquals(
      "Generation,Name (Gujarati),Name (English),Gender,Born,Died,Status,Father,Mother,Other parent,Spouse,Children,Family",
      lines.first(),
    )
    assertTrue(lines.any { it.contains("Deceased") && it.contains("અહમદ") })
    assertTrue(lines.any { it.startsWith("0,ઝોયા,Zoya,female,1995,,Living / not recorded,Ahmed,Fatima,Guardian,,,Ahmed Patel (AJM-01)") })

    // Community CSV dynamic keys
    val commRows = listOf(
      kotlinx.serialization.json.buildJsonObject {
        put("person_id", kotlinx.serialization.json.JsonPrimitive("1"))
        put("name_gu", kotlinx.serialization.json.JsonPrimitive("અલી, ભાઈ"))
      },
      kotlinx.serialization.json.buildJsonObject {
        put("person_id", kotlinx.serialization.json.JsonPrimitive("2"))
        put("extra_col", kotlinx.serialization.json.JsonPrimitive("val"))
      },
    )
    val commCsv = com.example.feature.tree.buildCommunityCsvString(commRows)
    assertTrue(commCsv.startsWith("\uFEFF"))
    val commLines = commCsv.removePrefix("\uFEFF").trimEnd().split("\r\n")
    assertEquals("person_id,name_gu,extra_col", commLines[0])
    assertEquals("1,\"અલી, ભાઈ\",", commLines[1])
    assertEquals("2,,val", commLines[2])

    // PDF 4000px cap
    val hugePdf = com.example.feature.tree.computePdfPageGeometry(worldWidth = 9000f, worldHeight = 6000f)
    assertTrue(hugePdf.pageWidth <= 4000)
    assertTrue(hugePdf.pageHeight <= 4000)
    assertTrue(hugePdf.drawScale < 1f)
  }

  @Test
  fun phase15_synneraDestinationRules_validateStrictSchemes() {
    // brand_hub
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.BrandHub,
      com.example.feature.synnera.resolveSynneraDestination("brand_hub", null),
    )

    // website: https only
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.ExternalUrl("https://synnera.in", "website"),
      com.example.feature.synnera.resolveSynneraDestination("website", "https://synnera.in"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("website", "http://synnera.in"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("website", "javascript:alert(1)"),
    )

    // whatsapp: wa.me, api.whatsapp.com, or 10..15 digits
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.ExternalUrl("https://wa.me/919876543210", "whatsapp"),
      com.example.feature.synnera.resolveSynneraDestination("whatsapp", "https://wa.me/919876543210"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.ExternalUrl("https://api.whatsapp.com/send?phone=919876543210", "whatsapp"),
      com.example.feature.synnera.resolveSynneraDestination("whatsapp", "https://api.whatsapp.com/send?phone=919876543210"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.ExternalUrl("https://wa.me/919876543210", "whatsapp"),
      com.example.feature.synnera.resolveSynneraDestination("whatsapp", "919876543210"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("whatsapp", "https://evil.example/wa"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("whatsapp", "12345"),
    )

    // phone: optional + and 10..15 digits
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.PhoneDial("tel:+919876543210"),
      com.example.feature.synnera.resolveSynneraDestination("phone", "+919876543210"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.PhoneDial("tel:9876543210"),
      com.example.feature.synnera.resolveSynneraDestination("phone", "9876543210"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("phone", "+91-9876543210"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("phone", "123456789"),
    )

    // brochure & product: https only
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.ExternalUrl("https://synnera.in/cat.pdf", "brochure"),
      com.example.feature.synnera.resolveSynneraDestination("brochure", "https://synnera.in/cat.pdf"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.ExternalUrl("https://synnera.in/p1", "product"),
      com.example.feature.synnera.resolveSynneraDestination("product", "https://synnera.in/p1"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("brochure", "file:///etc/passwd"),
    )
    assertEquals(
      com.example.feature.synnera.ResolvedSynneraDestination.None,
      com.example.feature.synnera.resolveSynneraDestination("unknown_type", "https://synnera.in"),
    )
  }

  @Test
  fun phase15_synneraHexColor_jsonDecoding_andBusinessInsertionIndex() {
    val fallback = androidx.compose.ui.graphics.Color(0xFF330066)
    assertEquals(
      androidx.compose.ui.graphics.Color(0xFFFFD700),
      com.example.feature.synnera.parseSynneraHexColor("#FFD700", fallback),
    )
    assertEquals(fallback, com.example.feature.synnera.parseSynneraHexColor("not-a-color", fallback))
    assertEquals(fallback, com.example.feature.synnera.parseSynneraHexColor("#12345", fallback))

    // Placement JSON decoding with unknown fields & null handling
    val json = kotlinx.serialization.json.Json
    val placementJson = """{"campaign_id":"c1","advertisement_id":"a1","placement_key":"directory_banner","title":"Synnera Pipes","destination_type":"brand_hub","extra_unknown":123}"""
    val placement = com.example.feature.synnera.SynneraRepository.decodePlacement(json.parseToJsonElement(placementJson))
    assertEquals("c1", placement?.campaignId)
    assertEquals("Synnera Pipes", placement?.cleanTitle)
    assertNull(com.example.feature.synnera.SynneraRepository.decodePlacement(json.parseToJsonElement("null")))
    assertNull(com.example.feature.synnera.SynneraRepository.decodePlacement(json.parseToJsonElement("{}")))

    // Brand hub decoding with sections and unknown keys
    val hubJson = """{
      "language":"en",
      "brand":{"name":"Synnera","tagline":"Let your Life Flow","primary_color":"#330066","gold_color":"#FFD700","unknown_brand_field":true},
      "sections":[
        {"key":"about","enabled":true,"title":"About","body":"Quality PVC"},
        {"key":"offers","enabled":false,"title":"Hidden Offer","items":[]}
      ]
    }"""
    val hub = com.example.feature.synnera.SynneraRepository.decodeBrandHub(json.parseToJsonElement(hubJson))
    assertEquals("Synnera", hub?.brand?.name)
    assertEquals(2, hub?.sections?.size)
    assertTrue(hub?.sections?.get(0)?.enabled == true)
    assertFalse(hub?.sections?.get(1)?.enabled == true)

    // Business sponsored split index: after 5th item (index 5) or after last item if < 5
    assertEquals(0, com.example.feature.business.businessSponsoredSplitIndex(0))
    assertEquals(1, com.example.feature.business.businessSponsoredSplitIndex(1))
    assertEquals(3, com.example.feature.business.businessSponsoredSplitIndex(3))
    assertEquals(5, com.example.feature.business.businessSponsoredSplitIndex(5))
    assertEquals(5, com.example.feature.business.businessSponsoredSplitIndex(12))
  }

  @Test
  fun phase16A_photoMimeValidation_scaling_andImageKitParsing() {
    // Allowed MIME types: JPEG, PNG, WEBP only
    assertTrue(com.example.core.media.isAllowedPhotoMimeType("image/jpeg"))
    assertTrue(com.example.core.media.isAllowedPhotoMimeType("IMAGE/PNG"))
    assertTrue(com.example.core.media.isAllowedPhotoMimeType("image/webp; charset=binary"))
    assertFalse(com.example.core.media.isAllowedPhotoMimeType("image/gif"))
    assertFalse(com.example.core.media.isAllowedPhotoMimeType("image/svg+xml"))
    assertFalse(com.example.core.media.isAllowedPhotoMimeType("application/pdf"))
    assertFalse(com.example.core.media.isAllowedPhotoMimeType(null))

    // Longest-side scaling <= 1600 px
    assertEquals(1600 to 800, com.example.core.media.computeScaledDimensions(3200, 1600))
    assertEquals(1200 to 1600, com.example.core.media.computeScaledDimensions(3000, 4000))
    assertEquals(800 to 600, com.example.core.media.computeScaledDimensions(800, 600))
    assertEquals(1600 to 1600, com.example.core.media.computeScaledDimensions(1600, 1600))

    // ImageKit auth parsing (numeric expire & unknown fields tolerated, missing fields rejected)
    val validAuth = com.example.core.media.parseImageKitAuth(
      """{"token":"tok_1","expire":1760000000,"signature":"sig_1","publicKey":"pk_1","extra":"ignored"}""",
    )
    assertNotNull(validAuth)
    assertEquals("tok_1", validAuth?.token)
    assertEquals("1760000000", validAuth?.expire)
    assertEquals("sig_1", validAuth?.signature)
    assertEquals("pk_1", validAuth?.publicKey)

    assertNull(
      com.example.core.media.parseImageKitAuth(
        """{"token":"tok_1","expire":1760000000,"signature":"","publicKey":"pk_1"}""",
      ),
    )
    assertNull(
      com.example.core.media.parseImageKitAuth(
        """{"token":"tok_1","expire":1760000000}""",
      ),
    )

    // ImageKit uploaded URL must be https://
    assertEquals(
      "https://ik.imagekit.io/demo/ajmeri/families/f1.jpg",
      com.example.core.media.extractImageKitHttpsUrl(
        """{"url":"https://ik.imagekit.io/demo/ajmeri/families/f1.jpg","fileId":"abc"}""",
      ),
    )
    assertNull(
      com.example.core.media.extractImageKitHttpsUrl(
        """{"url":"http://ik.imagekit.io/demo/f1.jpg"}""",
      ),
    )
    assertNull(com.example.core.media.extractImageKitHttpsUrl("""{"fileId":"abc"}"""))
  }

  @Test
  fun phase16A_nonAdminErrorMapping_andErrorRedaction() {
    val strings = com.example.core.i18n.EnglishStrings
    assertTrue(com.example.core.media.isNonAdminUploadError(403, null))
    assertTrue(com.example.core.media.isNonAdminUploadError(401, null))
    assertTrue(com.example.core.media.isNonAdminUploadError(400, "Permission denied for non-admin"))
    assertFalse(com.example.core.media.isNonAdminUploadError(500, "Internal server error"))

    assertEquals(
      "Only admins can upload photos.",
      com.example.core.media.formatPhotoUploadError(
        com.example.core.media.PhotoUploadException(com.example.core.media.PhotoUploadErrorKind.ADMIN_ONLY),
        strings,
      ),
    )
    assertEquals(
      "Please choose a JPEG, PNG or WEBP image.",
      com.example.core.media.formatPhotoUploadError(
        com.example.core.media.PhotoUploadException(com.example.core.media.PhotoUploadErrorKind.INVALID_TYPE),
        strings,
      ),
    )
    assertEquals(
      "Photo is too large. Choose a smaller image.",
      com.example.core.media.formatPhotoUploadError(
        com.example.core.media.PhotoUploadException(com.example.core.media.PhotoUploadErrorKind.TOO_LARGE),
        strings,
      ),
    )
    assertEquals(
      "Upload is not available right now.",
      com.example.core.media.formatPhotoUploadError(
        com.example.core.media.PhotoUploadException(com.example.core.media.PhotoUploadErrorKind.UNAVAILABLE),
        strings,
      ),
    )
    // Error formatter strips token/signature/publicKey
    val formatted = com.example.core.config.formatCleanSupabaseError(
      RuntimeException("Failed token=secret_tok signature=sig_123 publicKey=pk_999"),
    )
    assertFalse(formatted.contains("secret_tok"))
    assertFalse(formatted.contains("sig_123"))
    assertFalse(formatted.contains("pk_999"))
  }

  @Test
  fun phase16B_memberRelationshipProposalPayload_duplicateDetection_andGlobalSettingsToggle() {
    val parentChildPayload = com.example.feature.more.buildMemberRelationshipProposalPayload(
      personAId = "person-parent-1",
      personBId = "person-child-2",
      relationshipType = com.example.feature.admin.RelationshipTypeOption.PARENT_CHILD,
      validFrom = "2001-05-10",
      validTo = "",
      note = "  Verified from family register  ",
    )
    assertEquals("add", (parentChildPayload["action"] as kotlinx.serialization.json.JsonPrimitive).content)
    assertEquals(kotlinx.serialization.json.JsonNull, parentChildPayload["existing_relationship_id"])
    assertEquals("person-parent-1", (parentChildPayload["person_a_id"] as kotlinx.serialization.json.JsonPrimitive).content)
    assertEquals("person-child-2", (parentChildPayload["person_b_id"] as kotlinx.serialization.json.JsonPrimitive).content)
    assertEquals("parent_child", (parentChildPayload["relationship_type"] as kotlinx.serialization.json.JsonPrimitive).content)
    assertEquals("2001-05-10", (parentChildPayload["valid_from"] as kotlinx.serialization.json.JsonPrimitive).content)
    assertEquals(kotlinx.serialization.json.JsonNull, parentChildPayload["valid_to"])
    assertEquals("Verified from family register", (parentChildPayload["note"] as kotlinx.serialization.json.JsonPrimitive).content)

    val spousePayload = com.example.feature.more.buildMemberRelationshipProposalPayload(
      personAId = "p1",
      personBId = "p2",
      relationshipType = com.example.feature.admin.RelationshipTypeOption.SPOUSE,
      validFrom = null,
      validTo = null,
      note = "   ",
    )
    assertEquals("spouse", (spousePayload["relationship_type"] as kotlinx.serialization.json.JsonPrimitive).content)
    assertEquals(kotlinx.serialization.json.JsonNull, spousePayload["valid_from"])
    assertEquals(kotlinx.serialization.json.JsonNull, spousePayload["note"])

    // Duplicate relationship detection
    assertTrue(com.example.feature.more.isDuplicateRelationshipError("duplicate key value violates unique constraint (23505)"))
    assertTrue(com.example.feature.more.isDuplicateRelationshipError("Relationship already exists"))
    assertTrue(com.example.feature.more.isDuplicateRelationshipError("This proposal is already pending review"))
    assertFalse(com.example.feature.more.isDuplicateRelationshipError("Network error"))

    // Global settings member_relationship_proposals flag
    val json = kotlinx.serialization.json.Json
    val disabledSettings = com.example.feature.admin.GlobalSettingsModel.fromJsonObject(
      json.parseToJsonElement("""{"member_relationship_proposals":false}""") as kotlinx.serialization.json.JsonObject,
    )
    assertFalse(disabledSettings.memberRelationshipProposals)

    val enabledSettings = com.example.feature.admin.GlobalSettingsModel.fromJsonObject(
      json.parseToJsonElement("""{"member_relationship_proposals":true}""") as kotlinx.serialization.json.JsonObject,
    )
    assertTrue(enabledSettings.memberRelationshipProposals)
  }

  @Test
  fun phase17A_slug_imageUrl_andDestinationValidators() {
    // Slug validation: lowercase letters, digits, single hyphens
    assertTrue(com.example.feature.synnera.admin.isValidSynneraSlug("diwali-offer-2026"))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraSlug("promo1"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraSlug("Diwali-Offer"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraSlug("diwali--offer"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraSlug("-leading"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraSlug("trailing-"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraSlug("has space"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraSlug(""))

    // Quick Ad slug generator
    val quickSlug = com.example.feature.synnera.admin.generateQuickAdSlug(1_760_000_000_000L)
    assertTrue(quickSlug.startsWith("quick-ad-"))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraSlug(quickSlug))

    // Image URL validation: blank ok, https + image extension before ?, or imagekit.io host
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl(""))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl("   "))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://cdn.example.com/banner.jpg"))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://cdn.example.com/banner.JPEG?w=800"))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://cdn.example.com/hero.png?v=2#top"))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://cdn.example.com/pic.webp"))
    assertTrue(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://ik.imagekit.io/demo/tr:w-800/banner"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraImageUrl("http://cdn.example.com/banner.jpg"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://example.com/about-us"))
    assertFalse(com.example.feature.synnera.admin.isValidSynneraImageUrl("https://example.com/doc.pdf"))

    // Destination validation across all 6 types
    val brandHub = com.example.feature.synnera.admin.validateSynneraDestination(
      com.example.feature.synnera.admin.SynneraDestinationType.BRAND_HUB,
      "anything",
    )
    assertTrue(brandHub is com.example.feature.synnera.admin.DestinationValidationResult.Valid)
    assertEquals("brand_hub", (brandHub as com.example.feature.synnera.admin.DestinationValidationResult.Valid).normalizedValue)

    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.WEBSITE,
        "https://synnera.in/offers",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.WEBSITE,
        "http://synnera.in",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Invalid,
    )

    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.WHATSAPP,
        "919876543210",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.WHATSAPP,
        "https://wa.me/919876543210",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.WHATSAPP,
        "https://api.whatsapp.com/send?phone=919876543210",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.WHATSAPP,
        "12345",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Invalid,
    )

    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.PHONE,
        "+919876543210",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.PHONE,
        "9876543210",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.PHONE,
        "+91-9876543210",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Invalid,
    )

    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.PRODUCT,
        "prod-123",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Valid,
    )
    assertTrue(
      com.example.feature.synnera.admin.validateSynneraDestination(
        com.example.feature.synnera.admin.SynneraDestinationType.BROCHURE,
        "   ",
      ) is com.example.feature.synnera.admin.DestinationValidationResult.Invalid,
    )
  }

  @Test
  fun phase17A_quickAdStatus_andCampaignTransitions() {
    val now = com.example.feature.synnera.admin.parseIsoTimestampToEpochMillis("2026-06-15T12:00:00Z")!!

    val activeCampaign = com.example.feature.synnera.admin.SynneraAdminCampaign(
      id = "c1",
      slug = "quick-ad-1",
      status = "published",
      isEnabled = true,
      startsAt = "2026-06-01T00:00:00Z",
      endsAt = "2026-06-30T23:59:59Z",
    )
    assertEquals(
      com.example.feature.synnera.admin.QuickAdBadgeStatus.ACTIVE,
      com.example.feature.synnera.admin.computeQuickAdStatus(activeCampaign, now),
    )

    val endedCampaign = activeCampaign.copy(endsAt = "2026-06-10T23:59:59Z")
    assertEquals(
      com.example.feature.synnera.admin.QuickAdBadgeStatus.ENDED,
      com.example.feature.synnera.admin.computeQuickAdStatus(endedCampaign, now),
    )

    val startsLaterCampaign = activeCampaign.copy(startsAt = "2026-06-20T00:00:00Z")
    assertEquals(
      com.example.feature.synnera.admin.QuickAdBadgeStatus.STARTS_LATER,
      com.example.feature.synnera.admin.computeQuickAdStatus(startsLaterCampaign, now),
    )

    val offCampaign = activeCampaign.copy(isEnabled = false)
    assertEquals(
      com.example.feature.synnera.admin.QuickAdBadgeStatus.OFF,
      com.example.feature.synnera.admin.computeQuickAdStatus(offCampaign, now),
    )

    // Campaign transitions (including schedule requiring starts_at, and archived returning empty)
    val draftNoStart = com.example.feature.synnera.admin.SynneraAdminCampaign(status = "draft", startsAt = null)
    assertFalse(com.example.feature.synnera.admin.allowedCampaignTransitions(draftNoStart).contains(com.example.feature.synnera.admin.SynneraCampaignAction.SCHEDULE))

    val draftWithStart = draftNoStart.copy(startsAt = "2026-07-01T10:00:00+05:30")
    assertTrue(com.example.feature.synnera.admin.allowedCampaignTransitions(draftWithStart).contains(com.example.feature.synnera.admin.SynneraCampaignAction.SCHEDULE))

    val approvedWithStart = com.example.feature.synnera.admin.SynneraAdminCampaign(status = "approved", startsAt = "2026-07-01T10:00:00+05:30")
    val approvedActions = com.example.feature.synnera.admin.allowedCampaignTransitions(approvedWithStart)
    assertTrue(approvedActions.contains(com.example.feature.synnera.admin.SynneraCampaignAction.PUBLISH))
    assertTrue(approvedActions.contains(com.example.feature.synnera.admin.SynneraCampaignAction.SCHEDULE))

    val archived = com.example.feature.synnera.admin.SynneraAdminCampaign(status = "archived")
    assertTrue(com.example.feature.synnera.admin.allowedCampaignTransitions(archived).isEmpty())
  }

  @Test
  fun phase17B_placementJsonValidation_andDynamicAnalyticsParsing() {
    val json = kotlinx.serialization.json.Json

    // Placement settings JSON object validation
    val validObj = com.example.feature.synnera.admin.parsePlacementSettingsJsonObject("""{"max_items":2,"theme":"gold"}""")
    assertNotNull(validObj)
    assertEquals(2, validObj?.size)
    assertNull(com.example.feature.synnera.admin.parsePlacementSettingsJsonObject("""[1,2,3]"""))
    assertNull(com.example.feature.synnera.admin.parsePlacementSettingsJsonObject("""{"broken": """))
    assertNull(com.example.feature.synnera.admin.parsePlacementSettingsJsonObject("""   """))

    // Key humanization
    assertEquals("Total Impressions", com.example.feature.synnera.admin.humanizeAnalyticsKey("total_impressions"))
    assertEquals("Unique Clicks", com.example.feature.synnera.admin.humanizeAnalyticsKey("unique_clicks"))

    // Dynamic analytics parsing: object -> KeyValueCards with thousands separators
    val objRoot = json.parseToJsonElement("""{"aggregates":{"total_impressions":12450,"unique_clicks":342,"ctr_percent":2.75}}""")
    val objView = com.example.feature.synnera.admin.parseAnalyticsAggregates(objRoot, java.util.Locale.US)
    assertTrue(objView is com.example.feature.synnera.admin.SynneraAnalyticsView.KeyValueCards)
    val kvItems = (objView as com.example.feature.synnera.admin.SynneraAnalyticsView.KeyValueCards).items.toMap()
    assertEquals("12,450", kvItems["Total Impressions"])
    assertEquals("342", kvItems["Unique Clicks"])
    assertEquals("2.75", kvItems["Ctr Percent"])

    // Dynamic analytics parsing: array -> RowCards
    val arrRoot = json.parseToJsonElement("""{"aggregates":[{"placement_key":"directory_banner","impressions":1500}]}""")
    val arrView = com.example.feature.synnera.admin.parseAnalyticsAggregates(arrRoot, java.util.Locale.US)
    assertTrue(arrView is com.example.feature.synnera.admin.SynneraAnalyticsView.RowCards)
    val rows = (arrView as com.example.feature.synnera.admin.SynneraAnalyticsView.RowCards).rows
    assertEquals(1, rows.size)
    assertEquals("1,500", rows[0].toMap()["Impressions"])

    // Empty aggregates
    assertEquals(
      com.example.feature.synnera.admin.SynneraAnalyticsView.Empty,
      com.example.feature.synnera.admin.parseAnalyticsAggregates(json.parseToJsonElement("""{"aggregates":[]}""")),
    )
    assertEquals(
      com.example.feature.synnera.admin.SynneraAnalyticsView.Empty,
      com.example.feature.synnera.admin.parseAnalyticsAggregates(json.parseToJsonElement("""{"aggregates":{}}""")),
    )

    // Timezone ISO offset formatting
    val ist = java.util.TimeZone.getTimeZone("GMT+05:30")
    assertEquals(
      "2026-10-31T23:59:59+05:30",
      com.example.feature.synnera.admin.localDateToEndOfDayIsoOffset("2026-10-31", ist),
    )
  }

  @Test
  fun phase17C_brandHubModels_andBrandSettingValidators() {
    val strings = com.example.core.i18n.EnglishStrings
    val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    // Exact order of the 8 Brand setting keys
    assertEquals(
      listOf("brand_name", "tagline", "about", "website", "whatsapp", "phone", "primary_color", "gold_color"),
      com.example.feature.synnera.admin.SynneraBrandSettingKey.entries.map { it.dbKey },
    )

    // Brand setting validation rules
    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WEBSITE, "", "", strings))
    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WEBSITE, "https://synnera.in", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WEBSITE, "http://synnera.in", "", strings))

    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WHATSAPP, "", "", strings))
    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WHATSAPP, "919876543210", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WHATSAPP, "+919876543210", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.WHATSAPP, "12345", "", strings))

    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PHONE, "", "", strings))
    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PHONE, "+919876543210", "", strings))
    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PHONE, "9876543210", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PHONE, "+91-9876543210", "", strings))

    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PRIMARY_COLOR, "#330066", "", strings))
    assertNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.GOLD_COLOR, "#FFD700", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PRIMARY_COLOR, "330066", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.GOLD_COLOR, "#FFF", "", strings))
    assertNotNull(com.example.feature.synnera.admin.validateBrandSettingInput(com.example.feature.synnera.admin.SynneraBrandSettingKey.PRIMARY_COLOR, "", "", strings))

    // JSON decoding with unknown keys + safe HTTPS checks
    val design = json.decodeFromString(
      com.example.feature.synnera.admin.SynneraAdminDesign.serializer(),
      """{"id":"d1","title_en":"Royal Sofa","image_url":"https://ik.imagekit.io/demo/sofa.jpg","status":"published","sort_order":10,"is_enabled":true,"extra_field":"ok"}""",
    )
    assertEquals("https://ik.imagekit.io/demo/sofa.jpg", design.safeImageUrl)
    assertEquals("Royal Sofa", design.displayTitle(com.example.core.preferences.AppLanguage.ENGLISH))

    val unsafeDesign = design.copy(imageUrl = "http://example.com/sofa.jpg")
    assertNull(unsafeDesign.safeImageUrl)

    val brochure = json.decodeFromString(
      com.example.feature.synnera.admin.SynneraAdminBrochure.serializer(),
      """{"id":"b1","title_en":"2026 Catalog","language":"both","file_url":"https://synnera.in/catalog.pdf","status":"draft","sort_order":20,"is_enabled":false,"unknown_col":99}""",
    )
    assertEquals("https://synnera.in/catalog.pdf", brochure.safeFileUrl)
    assertEquals(com.example.feature.synnera.admin.SynneraBrochureLanguage.BOTH, com.example.feature.synnera.admin.SynneraBrochureLanguage.fromRaw(brochure.language))
    assertNull(brochure.copy(fileUrl = "javascript:alert(1)").safeFileUrl)

    val edu = json.decodeFromString(
      com.example.feature.synnera.admin.SynneraAdminEducation.serializer(),
      """{"id":"e1","slug":"how-to-choose-a-mattress","title_en":"How to Choose","body_en":"Check density","status":"published","sort_order":5,"is_enabled":true}""",
    )
    assertTrue(com.example.feature.synnera.admin.isValidSynneraSlug(edu.slug))
    assertEquals("How to Choose", edu.displayTitle(com.example.core.preferences.AppLanguage.ENGLISH))
  }

  @Test
  fun phase18A_trustSetupValidators_andStoragePath() {
    // PAN last 4: empty ok, exactly 4 alphanumeric ok, otherwise false
    assertTrue(com.example.feature.more.isValidOptionalPanLast4(""))
    assertTrue(com.example.feature.more.isValidOptionalPanLast4("   "))
    assertTrue(com.example.feature.more.isValidOptionalPanLast4("123F"))
    assertTrue(com.example.feature.more.isValidOptionalPanLast4("ab12"))
    assertFalse(com.example.feature.more.isValidOptionalPanLast4("123"))
    assertFalse(com.example.feature.more.isValidOptionalPanLast4("12345"))
    assertFalse(com.example.feature.more.isValidOptionalPanLast4("12-F"))

    // Financial year YYYY-YY and April-March boundary
    assertTrue(com.example.feature.more.isValidFinancialYear("2025-26"))
    assertFalse(com.example.feature.more.isValidFinancialYear("2025-2026"))
    assertFalse(com.example.feature.more.isValidFinancialYear("25-26"))

    val mar2026 = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.MARCH, 31) }
    val apr2026 = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.APRIL, 1) }
    assertEquals("2025-26", com.example.feature.more.currentFinancialYearString(mar2026))
    assertEquals("2026-27", com.example.feature.more.currentFinancialYearString(apr2026))

    // Optional IFSC & UPI
    assertTrue(com.example.feature.more.isValidOptionalIfsc(""))
    assertTrue(com.example.feature.more.isValidOptionalIfsc("sbin0001234"))
    assertFalse(com.example.feature.more.isValidOptionalIfsc("SBIN1001234"))
    assertFalse(com.example.feature.more.isValidOptionalIfsc("SBIN00012"))

    assertTrue(com.example.feature.more.isValidOptionalUpiId(""))
    assertTrue(com.example.feature.more.isValidOptionalUpiId("ajmeri.trust_1@sbi"))
    assertFalse(com.example.feature.more.isValidOptionalUpiId("not-a-upi"))
    assertFalse(com.example.feature.more.isValidOptionalUpiId("trust@1"))

    // Storage path sanitization: <folder>/<uuid>.<lowercase extension without symbols>
    val path1 = com.example.feature.more.buildTrustPublicStoragePath(
      folder = "certificates",
      fileName = "80G_Cert.PDF",
      mimeType = "application/pdf",
      uuid = "11111111-2222-3333-4444-555555555555",
    )
    assertEquals("certificates/11111111-2222-3333-4444-555555555555.pdf", path1)

    val path2 = com.example.feature.more.buildTrustPublicStoragePath(
      folder = "qr",
      fileName = "qr_code.PN$%G",
      mimeType = "image/png",
      uuid = "abcd",
    )
    assertEquals("qr/abcd.png", path2)

    val path3 = com.example.feature.more.buildTrustPublicStoragePath(
      folder = "reports",
      fileName = "no_extension",
      mimeType = "application/pdf",
      uuid = "efgh",
    )
    assertEquals("reports/efgh.pdf", path3)
  }

  @Test
  fun phase18B_receipt80gEligibility_andPdfFilename() {
    // 80G eligibility: reg_80g_no filled AND (valid_until empty OR valid_until >= paid_on)
    assertFalse(com.example.feature.more.shouldShow80gOnReceipt(null, null, "2026-04-10"))
    assertFalse(com.example.feature.more.shouldShow80gOnReceipt("   ", "2027-03-31", "2026-04-10"))
    assertTrue(com.example.feature.more.shouldShow80gOnReceipt("80G/2024/123", null, "2026-04-10"))
    assertTrue(com.example.feature.more.shouldShow80gOnReceipt("80G/2024/123", "", "2026-04-10"))
    assertTrue(com.example.feature.more.shouldShow80gOnReceipt("80G/2024/123", "2027-03-31", "2026-04-10"))
    assertTrue(com.example.feature.more.shouldShow80gOnReceipt("80G/2024/123", "2026-04-10", "2026-04-10"))
    assertFalse(com.example.feature.more.shouldShow80gOnReceipt("80G/2024/123", "2026-04-09", "2026-04-10"))

    // Receipt filename removes symbols -> receipt-<cleaned>.pdf
    assertEquals("receipt-AJM20260042.pdf", com.example.feature.more.sanitizeReceiptPdfFileName("AJM/2026-0042"))
    assertEquals("receipt-REC99.pdf", com.example.feature.more.sanitizeReceiptPdfFileName(" REC #99! "))
    assertEquals("receipt-donation.pdf", com.example.feature.more.sanitizeReceiptPdfFileName("///"))

    // Confirmed pledge with receipt_no & full donor PAN
    val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    val confirmed = json.decodeFromString(
      com.example.feature.more.TrustDonationPledge.serializer(),
      """{"id":"p1","amount":125000,"paid_on":"2026-04-10","utr":"UTR12345678","status":"confirmed","receipt_no":"AJM/26-27/001","donor_name":"Imran Ajmeri","donor_pan":"ABCDE1234F","extra_col":1}""",
    )
    assertTrue(confirmed.hasReceipt)
    assertEquals("Imran Ajmeri", confirmed.cleanDonorName)
    assertEquals("ABCDE1234F", confirmed.cleanDonorPan)

    val submitted = confirmed.copy(status = "submitted")
    assertFalse(submitted.hasReceipt)

    val noReceipt = confirmed.copy(receiptNo = "   ")
    assertFalse(noReceipt.hasReceipt)
  }

  @Test
  fun themeMode_parsesAndResolvesDarkThemeCorrectly() {
    assertEquals(com.example.core.preferences.AppThemeMode.SYSTEM, com.example.core.preferences.AppThemeMode.fromCode(null))
    assertEquals(com.example.core.preferences.AppThemeMode.SYSTEM, com.example.core.preferences.AppThemeMode.fromCode(""))
    assertEquals(com.example.core.preferences.AppThemeMode.SYSTEM, com.example.core.preferences.AppThemeMode.fromCode("unknown"))
    assertEquals(com.example.core.preferences.AppThemeMode.SYSTEM, com.example.core.preferences.AppThemeMode.fromCode("system"))
    assertEquals(com.example.core.preferences.AppThemeMode.LIGHT, com.example.core.preferences.AppThemeMode.fromCode("light"))
    assertEquals(com.example.core.preferences.AppThemeMode.DARK, com.example.core.preferences.AppThemeMode.fromCode("DARK"))

    assertTrue(com.example.core.preferences.AppThemeMode.SYSTEM.resolveDarkTheme(systemIsDark = true))
    assertFalse(com.example.core.preferences.AppThemeMode.SYSTEM.resolveDarkTheme(systemIsDark = false))
    assertFalse(com.example.core.preferences.AppThemeMode.LIGHT.resolveDarkTheme(systemIsDark = true))
    assertFalse(com.example.core.preferences.AppThemeMode.LIGHT.resolveDarkTheme(systemIsDark = false))
    assertTrue(com.example.core.preferences.AppThemeMode.DARK.resolveDarkTheme(systemIsDark = false))
    assertTrue(com.example.core.preferences.AppThemeMode.DARK.resolveDarkTheme(systemIsDark = true))
  }

  @Test
  fun brandHubContrastHelpers_chooseReadableTextAndFallbackAccents() {
    val deepPurple = androidx.compose.ui.graphics.Color(0xFF330066)
    val brightGold = androidx.compose.ui.graphics.Color(0xFFFFD700)
    val darkSurface = androidx.compose.ui.graphics.Color(0xFF161D18)
    val lightSurface = androidx.compose.ui.graphics.Color(0xFFF0F6F1)
    val fallback = androidx.compose.ui.graphics.Color(0xFF146C43)

    assertEquals(
      androidx.compose.ui.graphics.Color.White,
      com.example.feature.synnera.accessibleOnAccentColor(deepPurple),
    )
    assertEquals(
      androidx.compose.ui.graphics.Color.Black,
      com.example.feature.synnera.accessibleOnAccentColor(brightGold),
    )
    // Bright gold on dark surface has high contrast -> kept
    assertEquals(
      brightGold,
      com.example.feature.synnera.accessibleAccentOnSurface(brightGold, darkSurface, fallback),
    )
    // Bright gold on light surface has poor contrast -> falls back to theme primary
    assertEquals(
      fallback,
      com.example.feature.synnera.accessibleAccentOnSurface(brightGold, lightSurface, fallback),
    )
    // Deep purple on dark surface has poor contrast -> falls back
    assertEquals(
      fallback,
      com.example.feature.synnera.accessibleAccentOnSurface(deepPurple, darkSurface, fallback),
    )
  }
}





