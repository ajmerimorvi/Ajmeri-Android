package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.seconds

data class EducationFundSetupBundle(
    val fund: TrustFundFull?,
    val donationSettings: TrustDonationSettings? = null,
    val impact: TrustFundImpactRow? = null,
    val financialYear: String = currentFinancialYearString(),
)

/**
 * Repository for Phase 18 Part A (Trust Setup - Super Admin) and Part B (Receipt lookups).
 * Every table read selects all columns (`select()` with no column list) so data classes
 * with `ignoreUnknownKeys = true` and nullable defaults safely pick what they need.
 */
class TrustSetupRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val appJson = SupabaseClientProvider.appJson

    private fun currentUserIdOrThrow(): String {
        val uid = clientProvider().auth.currentUserOrNull()?.id?.trim()
        if (uid.isNullOrEmpty()) {
            throw IllegalStateException("Please sign in to perform this action.")
        }
        return uid
    }

    // ---- File Upload & Signed URLs (bucket "trust-public") ----

    suspend fun uploadTrustPublicFile(
        folder: String,
        fileName: String?,
        mimeType: String?,
        bytes: ByteArray,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        if (bytes.size > TRUST_SETUP_MAX_FILE_BYTES) {
            throw IllegalArgumentException("File must be 10 MB or smaller.")
        }
        val path = buildTrustPublicStoragePath(
            folder = folder,
            fileName = fileName,
            mimeType = mimeType,
        )
        clientProvider().storage
            .from(BUCKET_TRUST_PUBLIC)
            .upload(path = path, data = bytes) {
                upsert = false
            }
        path
    }

    suspend fun createPublicSignedUrl(rawPath: String): Result<String> = runIoCatching {
        ensureConfigured()
        val trimmed = rawPath.trim()
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return@runIoCatching trimmed
        }
        val cleanPath = trimmed.removePrefix("/").removePrefix("$BUCKET_TRUST_PUBLIC/")
        val signed = clientProvider().storage
            .from(BUCKET_TRUST_PUBLIC)
            .createSignedUrl(path = cleanPath, expiresIn = SIGNED_URL_EXPIRY_SECONDS.seconds)
        normalizeStorageUrl(signed)
    }

    private suspend fun trySignPublicUrl(rawPath: String?): String? {
        val clean = rawPath?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return createPublicSignedUrl(clean).getOrNull()
    }

    // ---- 1. Trust Profile ----

    suspend fun fetchTrustProfileFull(): Result<TrustProfileFull?> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_TRUST_PROFILE)
            .select {
                filter { eq("id", 1) }
                limit(1)
            }
            .decodeList<TrustProfileFull>()
            .firstOrNull()
    }

    suspend fun updateTrustProfile(
        nameGu: String,
        nameEn: String,
        registrationNo: String?,
        registrationDate: String?,
        addressGu: String?,
        addressEn: String?,
        panLast4: String?,
        reg12aNo: String?,
        reg80gNo: String?,
        reg80gValidUntil: String?,
        certificatePath: String?,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = currentUserIdOrThrow()
        val payload = buildJsonObject {
            put("name_gu", nameGu.trim())
            put("name_en", nameEn.trim())
            putNullableText("registration_no", registrationNo)
            putNullableText("registration_date", registrationDate)
            putNullableText("address_gu", addressGu)
            putNullableText("address_en", addressEn)
            putNullableText("pan_last4", panLast4?.trim()?.uppercase()?.takeIf { it.isNotEmpty() })
            putNullableText("reg_12a_no", reg12aNo)
            putNullableText("reg_80g_no", reg80gNo)
            putNullableText("reg_80g_valid_until", reg80gValidUntil)
            putNullableText("certificate_path", certificatePath)
            put("updated_at", nowIsoUtcTimestamp())
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_TRUST_PROFILE)
            .update(payload) {
                filter { eq("id", 1) }
            }
    }.map { }

    // ---- 2. Trustees ----

    suspend fun fetchAllTrustees(): Result<List<TrusteeDisplayModel>> = runIoCatching {
        ensureConfigured()
        val rows = clientProvider()
            .from(TABLE_TRUSTEES)
            .select {
                order(column = "sort_order", order = Order.ASCENDING)
            }
            .decodeList<TrusteeItem>()
        rows.map { item ->
            TrusteeDisplayModel(
                item = item,
                resolvedPhotoUrl = trySignPublicUrl(item.cleanPhotoPath),
            )
        }
    }

    suspend fun createTrustee(
        displayNameGu: String,
        displayNameEn: String,
        roleKey: String,
        roleLabelGu: String?,
        roleLabelEn: String?,
        termStart: String?,
        termEnd: String?,
        phonePublic: String?,
        sortOrder: Int,
        isActive: Boolean,
        photoPath: String?,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("display_name_gu", displayNameGu.trim())
            put("display_name_en", displayNameEn.trim())
            put("role_key", roleKey.trim())
            putNullableText("role_label_gu", roleLabelGu)
            putNullableText("role_label_en", roleLabelEn)
            putNullableText("term_start", termStart)
            putNullableText("term_end", termEnd)
            putNullableText("phone_public", phonePublic)
            put("sort_order", sortOrder)
            put("is_active", isActive)
            putNullableText("photo_path", photoPath)
        }
        clientProvider().from(TABLE_TRUSTEES).insert(payload)
    }.map { }

    suspend fun updateTrustee(
        id: String,
        displayNameGu: String,
        displayNameEn: String,
        roleKey: String,
        roleLabelGu: String?,
        roleLabelEn: String?,
        termStart: String?,
        termEnd: String?,
        phonePublic: String?,
        sortOrder: Int,
        isActive: Boolean,
        photoPath: String?,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("display_name_gu", displayNameGu.trim())
            put("display_name_en", displayNameEn.trim())
            put("role_key", roleKey.trim())
            putNullableText("role_label_gu", roleLabelGu)
            putNullableText("role_label_en", roleLabelEn)
            putNullableText("term_start", termStart)
            putNullableText("term_end", termEnd)
            putNullableText("phone_public", phonePublic)
            put("sort_order", sortOrder)
            put("is_active", isActive)
            putNullableText("photo_path", photoPath)
            put("updated_at", nowIsoUtcTimestamp())
        }
        clientProvider()
            .from(TABLE_TRUSTEES)
            .update(payload) {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    suspend fun deleteTrustee(id: String): Result<Unit> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_TRUSTEES)
            .delete {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    // ---- 3. Reports ----

    suspend fun fetchAllReports(): Result<List<TrustReportItem>> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_TRUST_REPORTS)
            .select {
                order(column = "uploaded_at", order = Order.DESCENDING)
            }
            .decodeList<TrustReportItem>()
    }

    suspend fun createReport(
        titleGu: String,
        titleEn: String,
        financialYear: String,
        reportType: String,
        filePath: String,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = currentUserIdOrThrow()
        val payload = buildJsonObject {
            put("title_gu", titleGu.trim())
            put("title_en", titleEn.trim())
            put("financial_year", financialYear.trim())
            put("report_type", reportType.trim())
            put("file_path", filePath.trim())
            put("published", false)
            put("uploaded_by", uid)
        }
        clientProvider().from(TABLE_TRUST_REPORTS).insert(payload)
    }.map { }

    suspend fun setReportPublished(id: String, published: Boolean): Result<Unit> = runIoCatching {
        ensureConfigured()
        val payload = buildJsonObject {
            put("published", published)
        }
        clientProvider()
            .from(TABLE_TRUST_REPORTS)
            .update(payload) {
                filter { eq("id", id.trim()) }
            }
    }.map { }

    // ---- 4. Education Fund Settings ----

    suspend fun fetchEducationFundFull(): Result<TrustFundFull?> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_TRUST_FUNDS)
            .select {
                filter { eq("code", EDUCATION_FUND_CODE) }
                limit(1)
            }
            .decodeList<TrustFundFull>()
            .firstOrNull()
    }

    suspend fun fetchEducationFundBundle(): Result<EducationFundSetupBundle> = runIoCatching {
        ensureConfigured()
        val fy = currentFinancialYearString()
        val fund = clientProvider()
            .from(TABLE_TRUST_FUNDS)
            .select {
                filter { eq("code", EDUCATION_FUND_CODE) }
                limit(1)
            }
            .decodeList<TrustFundFull>()
            .firstOrNull()

        val fundId = fund?.id?.trim()?.takeIf { it.isNotEmpty() }
            ?: return@runIoCatching EducationFundSetupBundle(fund = null, financialYear = fy)

        val settings = clientProvider()
            .from(TABLE_TRUST_DONATION_SETTINGS)
            .select {
                filter { eq("fund_id", fundId) }
                limit(1)
            }
            .decodeList<TrustDonationSettings>()
            .firstOrNull()

        val impact = clientProvider()
            .from(TABLE_TRUST_FUND_IMPACT)
            .select {
                filter {
                    eq("fund_id", fundId)
                    eq("financial_year", fy)
                }
                limit(1)
            }
            .decodeList<TrustFundImpactRow>()
            .firstOrNull()

        EducationFundSetupBundle(
            fund = fund,
            donationSettings = settings,
            impact = impact,
            financialYear = fy,
        )
    }

    suspend fun saveEducationFundBundle(
        fundId: String,
        financialYear: String,
        upiId: String?,
        upiPayeeName: String?,
        bankName: String?,
        accountName: String?,
        accountNo: String?,
        ifsc: String?,
        instructionsGu: String?,
        instructionsEn: String?,
        upiQrPath: String?,
        annualTarget: Double?,
        descriptionGu: String?,
        descriptionEn: String?,
        studentsSupported: Int,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = currentUserIdOrThrow()
        val nowIso = nowIsoUtcTimestamp()

        // a. Payment details UPSERT on trust_donation_settings
        val donationPayload = buildJsonObject {
            putIdValue("fund_id", fundId)
            putNullableText("upi_id", upiId)
            putNullableText("upi_payee_name", upiPayeeName)
            putNullableText("bank_name", bankName)
            putNullableText("account_name", accountName)
            putNullableText("account_no", accountNo)
            putNullableText("ifsc", ifsc?.trim()?.uppercase()?.takeIf { it.isNotEmpty() })
            putNullableText("instructions_gu", instructionsGu)
            putNullableText("instructions_en", instructionsEn)
            putNullableText("upi_qr_path", upiQrPath)
            put("updated_at", nowIso)
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_TRUST_DONATION_SETTINGS)
            .upsert(donationPayload) {
                onConflict = "fund_id"
            }

        // b. Fund basics UPDATE on trust_funds
        val fundPayload = buildJsonObject {
            if (annualTarget == null) put("annual_target", JsonNull) else put("annual_target", annualTarget)
            putNullableText("description_gu", descriptionGu)
            putNullableText("description_en", descriptionEn)
        }
        clientProvider()
            .from(TABLE_TRUST_FUNDS)
            .update(fundPayload) {
                filter { eq("id", fundId.trim()) }
            }

        // c. Impact UPSERT on trust_fund_impact (conflict on fund_id, financial_year)
        val impactPayload = buildJsonObject {
            putIdValue("fund_id", fundId)
            put("financial_year", financialYear.trim())
            put("students_supported", studentsSupported)
            put("updated_at", nowIso)
        }
        clientProvider()
            .from(TABLE_TRUST_FUND_IMPACT)
            .upsert(impactPayload) {
                onConflict = "fund_id,financial_year"
            }
    }.map { }

    // ---- 5. Student Aid Settings ----

    suspend fun fetchAidSettingsFull(): Result<TrustAidSettingsFull?> = runIoCatching {
        ensureConfigured()
        clientProvider()
            .from(TABLE_TRUST_AID_SETTINGS)
            .select {
                filter { eq("id", 1) }
                limit(1)
            }
            .decodeList<TrustAidSettingsFull>()
            .firstOrNull()
    }

    suspend fun updateAidSettings(
        applicationsOpen: Boolean,
        maxAmount: Double,
        guidelinesGu: String?,
        guidelinesEn: String?,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val uid = currentUserIdOrThrow()
        val payload = buildJsonObject {
            put("applications_open", applicationsOpen)
            put("max_amount", maxAmount)
            putNullableText("guidelines_gu", guidelinesGu)
            putNullableText("guidelines_en", guidelinesEn)
            put("updated_at", nowIsoUtcTimestamp())
            put("updated_by", uid)
        }
        clientProvider()
            .from(TABLE_TRUST_AID_SETTINGS)
            .update(payload) {
                filter { eq("id", 1) }
            }
    }.map { }

    // ---- 6. Officers ----

    suspend fun listOfficers(): Result<List<TrustOfficerSummary>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc(RPC_LIST_OFFICERS)
        decodeRpcList(response.data)
    }

    suspend fun setOfficerPermission(
        profileId: String,
        canRecord: Boolean,
        canApprove: Boolean,
        canViewPrivate: Boolean,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_profile_id", profileId.trim())
            put("p_can_record", canRecord)
            put("p_can_approve", canApprove)
            put("p_can_view_private", canViewPrivate)
        }
        clientProvider().postgrest.rpc(RPC_SET_OFFICER_PERMISSION, params)
    }.map { }

    suspend fun findAccounts(query: String): Result<List<TrustAccountSearchResult>> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_query", query.trim())
        }
        val response = clientProvider().postgrest.rpc(RPC_FIND_ACCOUNTS, params)
        decodeRpcList(response.data)
    }

    // ---- Helpers ----

    private inline fun <reified T> decodeRpcList(raw: String): List<T> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "[]") return emptyList()
        val element = appJson.parseToJsonElement(trimmed)
        return when (element) {
            is JsonArray -> element.mapNotNull { row ->
                runCatching { appJson.decodeFromJsonElement<T>(row) }.getOrNull()
            }
            is JsonObject -> listOfNotNull(
                runCatching { appJson.decodeFromJsonElement<T>(element) }.getOrNull(),
            )
            else -> emptyList()
        }
    }

    private fun normalizeStorageUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        val base = SupabaseConfig.supabaseUrl.trimEnd('/')
        return when {
            trimmed.startsWith("/storage/") -> "$base$trimmed"
            trimmed.startsWith("storage/") -> "$base/$trimmed"
            trimmed.startsWith("/") -> "$base/storage/v1$trimmed"
            else -> "$base/storage/v1/$trimmed"
        }
    }

    private fun JsonObjectBuilder.putNullableText(key: String, value: String?) {
        val clean = value?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) put(key, JsonNull) else put(key, clean)
    }

    private fun JsonObjectBuilder.putIdValue(key: String, id: String) {
        val trimmed = id.trim()
        val asLong = trimmed.toLongOrNull()
        if (asLong != null) put(key, asLong) else put(key, trimmed)
    }

    private suspend inline fun <T> runIoCatching(crossinline block: suspend () -> T): Result<T> =
        withContext(Dispatchers.IO) {
            try {
                Result.success(block())
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    companion object {
        private const val BUCKET_TRUST_PUBLIC = "trust-public"
        private const val SIGNED_URL_EXPIRY_SECONDS = 300
        private const val EDUCATION_FUND_CODE = "education"

        private const val TABLE_TRUST_PROFILE = "trust_profile"
        private const val TABLE_TRUSTEES = "trustees"
        private const val TABLE_TRUST_REPORTS = "trust_reports"
        private const val TABLE_TRUST_FUNDS = "trust_funds"
        private const val TABLE_TRUST_DONATION_SETTINGS = "trust_donation_settings"
        private const val TABLE_TRUST_FUND_IMPACT = "trust_fund_impact"
        private const val TABLE_TRUST_AID_SETTINGS = "trust_aid_settings"

        private const val RPC_LIST_OFFICERS = "trust_list_officers"
        private const val RPC_SET_OFFICER_PERMISSION = "trust_set_officer_permission"
        private const val RPC_FIND_ACCOUNTS = "trust_find_accounts"
    }
}
