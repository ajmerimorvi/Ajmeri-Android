package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.config.formatCleanSupabaseError
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.seconds

data class TrustDonationSettingsResolved(
    val settings: TrustDonationSettings,
    val signedQrUrl: String? = null,
)

data class SubmitPledgeParams(
    val fundId: String,
    val amount: Double,
    val paidOnIso: String,
    val utr: String,
    val pan: String,
    val showName: Boolean,
    val showAmount: Boolean,
)

data class SubmitAidParams(
    val relation: AidRelationOption,
    val studentName: String,
    val course: String,
    val academicYear: String,
    val institution: String,
    val amountRequested: Double,
    val purpose: AidPurposeOption,
    val needStatement: String,
    val familyIncome: AidIncomeOption,
    val contactPhone: String,
    val payeeDetails: String,
    val consent: Boolean,
    val documents: List<PendingAidDocument>,
)

/**
 * Supabase repository for Phase 8 (Donate & Student Aid).
 *
 * Every table/view read requests all columns (`select()` with no column list) so
 * `ignoreUnknownKeys = true` lets each data class safely pick the fields it needs.
 */
class TrustPhase8Repository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    // --- Donate ---

    suspend fun fetchEducationStats(): Result<TrustEducationStats?> = runSuspendCatching {
        ensureConfigured()
        tryRpcObject<TrustEducationStats>(RPC_GET_EDUCATION_STATS)?.let { return@runSuspendCatching it }
        clientProvider().from(VIEW_EDUCATION_STATS)
            .select {
                filter {
                    eq("code", EDUCATION_FUND_CODE)
                }
                limit(1)
            }
            .decodeList<TrustEducationStats>()
            .firstOrNull()
    }

    suspend fun fetchDonationSettings(fundId: String): Result<TrustDonationSettingsResolved?> =
        runSuspendCatching {
            ensureConfigured()
            val rpcParams = buildJsonObject {
                putIdValue("p_fund_id", fundId)
            }
            val settings = tryRpcObject<TrustDonationSettings>(RPC_GET_DONATION_SETTINGS, rpcParams)
                ?: clientProvider().from(TABLE_DONATION_SETTINGS)
                    .select {
                        filter {
                            eq("fund_id", fundId)
                        }
                        limit(1)
                    }
                    .decodeList<TrustDonationSettings>()
                    .firstOrNull()
                ?: return@runSuspendCatching null

            val qrPath = settings.cleanUpiQrPath
            val signedQr = if (qrPath != null) resolveSignedPublicUrl(qrPath) else null
            TrustDonationSettingsResolved(settings = settings, signedQrUrl = signedQr)
        }

    suspend fun fetchMyDonations(): Result<List<TrustDonationPledge>> = runSuspendCatching {
        ensureConfigured()
        tryRpcList<TrustDonationPledge>(RPC_LIST_MY_PLEDGES)?.let { return@runSuspendCatching it }
        val userId = currentUserIdOrThrow()
        clientProvider().from(TABLE_DONATION_PLEDGES)
            .select {
                filter {
                    eq("profile_id", userId)
                }
                order(column = "created_at", order = Order.DESCENDING)
                limit(MY_DONATIONS_LIMIT)
            }
            .decodeList<TrustDonationPledge>()
    }

    suspend fun fetchDonorWall(fundId: String): Result<List<TrustDonorWallEntry>> = runSuspendCatching {
        ensureConfigured()
        val rpcParams = buildJsonObject {
            putIdValue("p_fund_id", fundId)
        }
        tryRpcList<TrustDonorWallEntry>(RPC_LIST_DONOR_WALL, rpcParams)?.let { return@runSuspendCatching it }
        clientProvider().from(VIEW_DONOR_WALL)
            .select {
                filter {
                    eq("fund_id", fundId)
                }
                order(column = "paid_on", order = Order.DESCENDING)
                limit(DONOR_WALL_LIMIT)
            }
            .decodeList<TrustDonorWallEntry>()
    }

    suspend fun submitPledge(params: SubmitPledgeParams): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val rpcParams = buildJsonObject {
            putIdValue("p_fund_id", params.fundId)
            put("p_amount", params.amount)
            put("p_paid_on", params.paidOnIso)
            put("p_utr", normalizeUtr(params.utr))
            put("p_pan", normalizePan(params.pan))
            put("p_show_name", params.showName)
            put("p_show_amount", params.showName && params.showAmount)
        }
        clientProvider().postgrest.rpc(function = RPC_SUBMIT_PLEDGE, parameters = rpcParams)
    }

    suspend fun withdrawPledge(pledgeId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val rpcParams = buildJsonObject {
            putIdValue("p_id", pledgeId)
        }
        clientProvider().postgrest.rpc(function = RPC_WITHDRAW_PLEDGE, parameters = rpcParams)
    }

    // --- Student Aid ---

    suspend fun fetchAidSettings(): Result<TrustAidSettings?> = runSuspendCatching {
        ensureConfigured()
        tryRpcObject<TrustAidSettings>(RPC_GET_AID_SETTINGS)?.let { return@runSuspendCatching it }
        clientProvider().from(TABLE_AID_SETTINGS)
            .select {
                filter {
                    eq("id", 1)
                }
                limit(1)
            }
            .decodeList<TrustAidSettings>()
            .firstOrNull()
    }

    suspend fun fetchAidSummary(): Result<TrustAidSummary?> = runSuspendCatching {
        ensureConfigured()
        tryRpcObject<TrustAidSummary>(RPC_GET_AID_SUMMARY)?.let { return@runSuspendCatching it }
        clientProvider().from(VIEW_AID_SUMMARY)
            .select {
                order(column = "financial_year", order = Order.DESCENDING)
                limit(1)
            }
            .decodeList<TrustAidSummary>()
            .firstOrNull()
    }

    suspend fun fetchMyAidApplications(): Result<List<TrustAidApplication>> = runSuspendCatching {
        ensureConfigured()
        tryRpcList<TrustAidApplication>(RPC_LIST_MY_AID_APPLICATIONS)?.let { return@runSuspendCatching it }
        val userId = currentUserIdOrThrow()
        clientProvider().from(TABLE_AID_APPLICATIONS)
            .select {
                filter {
                    eq("applicant_id", userId)
                }
                order(column = "created_at", order = Order.DESCENDING)
                limit(MY_AID_APPLICATIONS_LIMIT)
            }
            .decodeList<TrustAidApplication>()
    }

    suspend fun withdrawAidApplication(applicationId: String): Result<Unit> = runSuspendCatching {
        ensureConfigured()
        val rpcParams = buildJsonObject {
            putIdValue("p_id", applicationId)
        }
        clientProvider().postgrest.rpc(function = RPC_WITHDRAW_AID, parameters = rpcParams)
    }

    suspend fun submitAidApplication(params: SubmitAidParams): Result<AidSubmitOutcome> = runSuspendCatching {
        ensureConfigured()
        val userId = currentUserIdOrThrow()

        // 1. Call trust_submit_aid FIRST with exact 12 parameters (no files uploaded yet)
        val rpcParams = buildSubmitAidRpcParams(
            relation = params.relation.dbValue,
            studentName = params.studentName,
            course = params.course,
            institution = params.institution,
            academicYear = params.academicYear,
            amount = params.amountRequested,
            purpose = params.purpose.dbValue,
            need = params.needStatement,
            incomeBand = params.familyIncome.dbValue,
            phone = params.contactPhone,
            payee = params.payeeDetails,
            consent = params.consent,
        )

        val result = clientProvider().postgrest.rpc(
            function = RPC_SUBMIT_AID,
            parameters = rpcParams,
        )
        val applicationId = extractCreatedId(result.data)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("Application was submitted, but no application ID was returned.")

        // 2. Upload each selected document to bucket "trust-aid" and link via RPC "trust_add_aid_document".
        //    Never throw or lose the application if any document fails.
        val validDocs = params.documents.filter { it.hasFile }.take(AID_MAX_DOCUMENT_ROWS)
        val failedDocs = mutableListOf<FailedAidDocumentUpload>()

        for ((index, doc) in validDocs.withIndex()) {
            val bytes = doc.bytes ?: continue
            val displayName = doc.fileName?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Document ${index + 1}"
            val storagePath = buildAidDocumentStoragePath(
                userId = userId,
                fileName = doc.fileName,
                mimeType = doc.mimeType,
            )

            var uploaded = false
            try {
                clientProvider().storage
                    .from(BUCKET_TRUST_AID)
                    .upload(path = storagePath, data = bytes) {
                        upsert = false
                    }
                uploaded = true

                val addDocParams = buildJsonObject {
                    putIdValue("p_application_id", applicationId)
                    put("p_doc_type", doc.docType.dbValue)
                    put("p_path", storagePath)
                }
                clientProvider().postgrest.rpc(
                    function = RPC_ADD_AID_DOCUMENT,
                    parameters = addDocParams,
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                if (uploaded) {
                    runCatching {
                        clientProvider().storage
                            .from(BUCKET_TRUST_AID)
                            .delete(storagePath)
                    }
                }
                failedDocs.add(
                    FailedAidDocumentUpload(
                        fileName = displayName,
                        errorMessage = formatCleanSupabaseError(t),
                    ),
                )
            }
        }

        AidSubmitOutcome(
            applicationId = applicationId,
            failedDocuments = failedDocs,
        )
    }

    private fun extractCreatedId(rawJson: String): String? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty() || trimmed == "null") return null
        return runCatching {
            when (val elem = SupabaseClientProvider.appJson.parseToJsonElement(trimmed)) {
                is JsonPrimitive -> elem.contentOrNull
                is JsonObject -> (elem["id"] as? JsonPrimitive)?.contentOrNull
                is JsonArray -> (elem.firstOrNull() as? JsonObject)?.get("id")
                    ?.let { (it as? JsonPrimitive)?.contentOrNull }
            }
        }.getOrNull()
    }

    private suspend fun resolveSignedPublicUrl(rawPath: String): String? {
        val trimmed = rawPath.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        val cleanPath = trimmed.removePrefix("/").removePrefix("$BUCKET_TRUST_PUBLIC/")
        return try {
            val signed = clientProvider().storage
                .from(BUCKET_TRUST_PUBLIC)
                .createSignedUrl(path = cleanPath, expiresIn = SIGNED_URL_EXPIRY_SECONDS.seconds)
            normalizeStorageUrl(signed)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private fun normalizeStorageUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        val baseUrl = SupabaseConfig.supabaseUrl.trimEnd('/')
        return when {
            trimmed.startsWith("/storage/v1/") -> "$baseUrl$trimmed"
            trimmed.startsWith("storage/v1/") -> "$baseUrl/$trimmed"
            trimmed.startsWith("/") -> "$baseUrl/storage/v1$trimmed"
            else -> "$baseUrl/storage/v1/$trimmed"
        }
    }


    private fun kotlinx.serialization.json.JsonObjectBuilder.putIdValue(key: String, rawId: String) {
        val trimmed = rawId.trim()
        val asLong = trimmed.toLongOrNull()
        if (asLong != null) {
            put(key, asLong)
        } else {
            put(key, trimmed)
        }
    }

    private fun currentUserIdOrThrow(): String =
        clientProvider().auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("Please sign in again to continue.")

    private suspend inline fun <reified T> tryRpcObject(
        function: String,
        parameters: JsonObject? = null,
    ): T? = try {
        val response = if (parameters != null) {
            clientProvider().postgrest.rpc(function = function, parameters = parameters)
        } else {
            clientProvider().postgrest.rpc(function = function)
        }
        val element = response.decodeAs<JsonElement>()
        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> null
            is JsonObject -> if (element.isEmpty()) null else json.decodeFromJsonElement<T>(element)
            is JsonArray -> element.firstOrNull()
                ?.takeUnless { it is JsonNull }
                ?.let { json.decodeFromJsonElement<T>(it) }
            else -> null
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }

    private suspend inline fun <reified T> tryRpcList(
        function: String,
        parameters: JsonObject? = null,
    ): List<T>? = try {
        val response = if (parameters != null) {
            clientProvider().postgrest.rpc(function = function, parameters = parameters)
        } else {
            clientProvider().postgrest.rpc(function = function)
        }
        val element = response.decodeAs<JsonElement>()
        val json = SupabaseClientProvider.appJson
        when (element) {
            is JsonNull -> emptyList()
            is JsonArray -> element.mapNotNull { item ->
                if (item is JsonNull) null else runCatching { json.decodeFromJsonElement<T>(item) }.getOrNull()
            }
            is JsonObject -> {
                val arr = element["items"] ?: element["data"] ?: element["rows"]
                if (arr is JsonArray) {
                    arr.mapNotNull { item ->
                        if (item is JsonNull) null else runCatching { json.decodeFromJsonElement<T>(item) }.getOrNull()
                    }
                } else {
                    null
                }
            }
            else -> null
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        null
    }

    private suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    private fun ensureConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseNotConfiguredException()
        }
    }

    companion object {
        private const val EDUCATION_FUND_CODE = "education"
        private const val SIGNED_URL_EXPIRY_SECONDS = 300
        private const val MY_DONATIONS_LIMIT = 50L
        private const val DONOR_WALL_LIMIT = 100L
        private const val MY_AID_APPLICATIONS_LIMIT = 20L

        private const val RPC_GET_EDUCATION_STATS = "trust_get_education_stats"
        private const val RPC_GET_DONATION_SETTINGS = "trust_get_donation_settings"
        private const val RPC_LIST_MY_PLEDGES = "trust_list_my_pledges"
        private const val RPC_LIST_DONOR_WALL = "trust_list_donor_wall"
        private const val RPC_GET_AID_SETTINGS = "trust_get_aid_settings"
        private const val RPC_GET_AID_SUMMARY = "trust_get_aid_summary"
        private const val RPC_LIST_MY_AID_APPLICATIONS = "trust_list_my_aid_applications"

        private const val VIEW_EDUCATION_STATS = "v_trust_education_stats"
        private const val TABLE_DONATION_SETTINGS = "trust_donation_settings"
        private const val TABLE_DONATION_PLEDGES = "trust_donation_pledges"
        private const val VIEW_DONOR_WALL = "v_trust_donor_wall"
        private const val RPC_SUBMIT_PLEDGE = "trust_submit_pledge"
        private const val RPC_WITHDRAW_PLEDGE = "trust_withdraw_pledge"

        private const val TABLE_AID_SETTINGS = "trust_aid_settings"
        private const val VIEW_AID_SUMMARY = "v_trust_aid_summary"
        private const val TABLE_AID_APPLICATIONS = "trust_aid_applications"
        private const val RPC_SUBMIT_AID = "trust_submit_aid"
        private const val RPC_ADD_AID_DOCUMENT = "trust_add_aid_document"
        private const val RPC_WITHDRAW_AID = "trust_withdraw_aid"

        private const val BUCKET_TRUST_PUBLIC = "trust-public"
        private const val BUCKET_TRUST_AID = "trust-aid"
    }
}
