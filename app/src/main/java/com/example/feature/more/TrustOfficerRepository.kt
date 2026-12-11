package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.seconds

class TrustOfficerRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val json = SupabaseClientProvider.appJson

    fun currentUserId(): String? = runCatching {
        clientProvider().auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    suspend fun fetchMyPermissions(): Result<TrustOfficerPermissions> = withContext(Dispatchers.IO) {
        runCatching {
            val response = clientProvider().postgrest.rpc("trust_my_permissions")
            val element = response.decodeAs<JsonElement>()
            if (element is JsonNull) {
                TrustOfficerPermissions()
            } else {
                json.decodeFromJsonElement<TrustOfficerPermissions>(element)
            }
        }
    }

    suspend fun fetchActiveFunds(): Result<List<TrustFundOption>> = withContext(Dispatchers.IO) {
        runCatching {
            clientProvider()
                .from("trust_funds")
                .select {
                    filter {
                        eq("is_active", true)
                    }
                    order(column = "sort_order", order = Order.ASCENDING)
                }
                .decodeList<TrustFundOption>()
        }
    }

    suspend fun fetchActiveCategories(): Result<List<TrustCategoryOption>> = withContext(Dispatchers.IO) {
        runCatching {
            clientProvider()
                .from("trust_categories")
                .select {
                    filter {
                        eq("is_active", true)
                    }
                    order(column = "sort_order", order = Order.ASCENDING)
                }
                .decodeList<TrustCategoryOption>()
        }
    }

    suspend fun fetchInProgressTransactions(userId: String): Result<List<TrustTransactionRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_transactions")
                    .select {
                        filter {
                            isIn("status", listOf("draft", "pending_approval", "rejected"))
                            eq("created_by", userId)
                        }
                        order(column = "created_at", order = Order.DESCENDING)
                        limit(200)
                    }
                    .decodeList<TrustTransactionRecord>()
            }
        }

    suspend fun fetchApprovedTransactions(): Result<List<TrustTransactionRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_transactions")
                    .select {
                        filter {
                            eq("status", "approved")
                        }
                        order(column = "created_at", order = Order.DESCENDING)
                        limit(200)
                    }
                    .decodeList<TrustTransactionRecord>()
            }
        }

    suspend fun fetchPendingApprovalTransactions(): Result<List<TrustTransactionRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_transactions")
                    .select {
                        filter {
                            eq("status", "pending_approval")
                        }
                        order(column = "created_at", order = Order.DESCENDING)
                        limit(200)
                    }
                    .decodeList<TrustTransactionRecord>()
            }
        }

    suspend fun fetchPendingApprovalStatements(): Result<List<TrustStatementRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_statements")
                    .select {
                        filter {
                            eq("status", "pending_approval")
                        }
                        order(column = "created_at", order = Order.DESCENDING)
                        limit(200)
                    }
                    .decodeList<TrustStatementRecord>()
            }
        }

    suspend fun fetchMyStatements(userId: String): Result<List<TrustStatementRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_statements")
                    .select {
                        filter {
                            eq("created_by", userId)
                        }
                        order(column = "created_at", order = Order.DESCENDING)
                        limit(100)
                    }
                    .decodeList<TrustStatementRecord>()
            }
        }

    suspend fun fetchSubmittedPledges(): Result<List<TrustOfficerPledgeRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_donation_pledges")
                    .select {
                        filter {
                            eq("status", "submitted")
                        }
                        order(column = "created_at", order = Order.ASCENDING)
                        limit(200)
                    }
                    .decodeList<TrustOfficerPledgeRecord>()
            }
        }

    suspend fun fetchAidApplications(filter: OfficerAidFilter): Result<List<TrustOfficerAidApplication>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_aid_applications")
                    .select {
                        val statuses = filter.statuses
                        if (!statuses.isNullOrEmpty()) {
                            filter {
                                isIn("status", statuses)
                            }
                        }
                        order(column = "created_at", order = Order.ASCENDING)
                        limit(200)
                    }
                    .decodeList<TrustOfficerAidApplication>()
            }
        }

    suspend fun fetchAidDocuments(applicationId: String): Result<List<TrustAidDocumentRecord>> =
        withContext(Dispatchers.IO) {
            runCatching {
                clientProvider()
                    .from("trust_aid_documents")
                    .select {
                        filter {
                            val numeric = applicationId.toLongOrNull()
                            if (numeric != null) {
                                eq("application_id", numeric)
                            } else {
                                eq("application_id", applicationId)
                            }
                        }
                    }
                    .decodeList<TrustAidDocumentRecord>()
            }
        }

    suspend fun uploadPrivateFile(
        folder: String,
        fileName: String?,
        mimeType: String?,
        bytes: ByteArray,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val objectPath = buildOfficerStoragePath(
                folder = folder,
                fileName = fileName,
                mimeType = mimeType,
            )
            clientProvider().storage.from(BUCKET_TRUST_PRIVATE).upload(
                path = objectPath,
                data = bytes,
            ) {
                upsert = true
            }
            objectPath
        }
    }

    suspend fun createSignedUrl(bucket: String, rawPath: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = rawPath.trim().trimStart('/').removePrefix("$bucket/")
                val signed = clientProvider()
                    .storage
                    .from(bucket)
                    .createSignedUrl(path = clean, expiresIn = SIGNED_URL_EXPIRY_SECONDS.seconds)
                normalizeStorageUrl(signed)
            }
        }

    suspend fun saveTransaction(
        id: String?,
        fundId: String,
        txnDate: String,
        direction: String,
        amount: Double,
        categoryId: String,
        descriptionGu: String?,
        descriptionEn: String?,
        voucherNo: String?,
        attachmentPath: String?,
        internalRef: String?,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                putNullableId("p_id", id)
                putId("p_fund_id", fundId)
                put("p_txn_date", txnDate.trim())
                put("p_direction", direction.trim().lowercase())
                put("p_amount", amount)
                putId("p_category_id", categoryId)
                putNullableText("p_description_gu", descriptionGu)
                putNullableText("p_description_en", descriptionEn)
                putNullableText("p_voucher_no", voucherNo)
                putNullableText("p_attachment_path", attachmentPath)
                putNullableText("p_internal_ref", internalRef)
            }
            val element = clientProvider().postgrest
                .rpc("trust_save_transaction", params)
                .decodeAs<JsonElement>()
            extractOfficerRpcText(element).orEmpty()
        }
    }

    suspend fun callWorkflow(
        kind: String,
        id: String,
        action: String,
        reason: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                put("p_kind", kind)
                putId("p_id", id)
                put("p_action", action)
                putNullableText("p_reason", reason)
            }
            clientProvider().postgrest.rpc("trust_workflow", params)
            Unit
        }
    }

    suspend fun createReversal(id: String, reason: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val params = buildJsonObject {
                    putId("p_id", id)
                    put("p_reason", reason.trim())
                }
                val element = clientProvider().postgrest
                    .rpc("trust_create_reversal", params)
                    .decodeAs<JsonElement>()
                extractOfficerRpcText(element).orEmpty()
            }
        }

    suspend fun confirmPledge(id: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                putId("p_id", id)
            }
            val element = clientProvider().postgrest
                .rpc("trust_confirm_pledge", params)
                .decodeAs<JsonElement>()
            extractOfficerRpcText(element).orEmpty()
        }
    }

    suspend fun rejectPledge(id: String, reason: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                putId("p_id", id)
                put("p_reason", reason.trim())
            }
            clientProvider().postgrest.rpc("trust_reject_pledge", params)
            Unit
        }
    }

    suspend fun aidStartReview(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                putId("p_id", id)
            }
            clientProvider().postgrest.rpc("trust_aid_start_review", params)
            Unit
        }
    }

    suspend fun aidDecide(
        id: String,
        approve: Boolean,
        amount: Double?,
        note: String?,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                putId("p_id", id)
                put("p_approve", approve)
                if (approve && amount != null) {
                    put("p_amount", amount)
                } else {
                    put("p_amount", JsonNull)
                }
                putNullableText("p_note", note)
            }
            clientProvider().postgrest.rpc("trust_aid_decide", params)
            Unit
        }
    }

    suspend fun aidDisburse(id: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val params = buildJsonObject {
                putId("p_id", id)
            }
            val element = clientProvider().postgrest
                .rpc("trust_aid_disburse", params)
                .decodeAs<JsonElement>()
            extractOfficerRpcText(element).orEmpty()
        }
    }

    suspend fun saveAndSubmitStatement(
        fundId: String,
        asOfDate: String,
        closingBalance: Double,
        statementPath: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val saveParams = buildJsonObject {
                put("p_id", JsonNull)
                putId("p_fund_id", fundId)
                put("p_as_of_date", asOfDate.trim())
                put("p_closing_balance", closingBalance)
                put("p_statement_path", statementPath)
            }
            val element = clientProvider().postgrest
                .rpc("trust_save_statement", saveParams)
                .decodeAs<JsonElement>()
            val statementId = extractOfficerRpcText(element)
                ?.takeIf { it.isNotEmpty() }
                ?: error("Could not read saved statement ID.")

            val submitParams = buildJsonObject {
                put("p_kind", "statement")
                putId("p_id", statementId)
                put("p_action", "submit")
                put("p_reason", JsonNull)
            }
            clientProvider().postgrest.rpc("trust_workflow", submitParams)
            statementId
        }
    }

    private fun JsonObjectBuilder.putId(key: String, rawId: String) {
        val numeric = rawId.trim().toLongOrNull()
        if (numeric != null) {
            put(key, numeric)
        } else {
            put(key, rawId.trim())
        }
    }

    private fun JsonObjectBuilder.putNullableId(key: String, rawId: String?) {
        val clean = rawId?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) {
            put(key, JsonNull)
        } else {
            putId(key, clean)
        }
    }

    private fun JsonObjectBuilder.putNullableText(key: String, value: String?) {
        val clean = value?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) {
            put(key, JsonNull)
        } else {
            put(key, clean)
        }
    }

    private fun normalizeStorageUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val baseUrl = SupabaseConfig.supabaseUrl.trimEnd('/')
        if (baseUrl.isEmpty()) return trimmed
        val normalizedPath = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        return if (normalizedPath.startsWith("/storage/v1")) {
            "$baseUrl$normalizedPath"
        } else {
            "$baseUrl/storage/v1$normalizedPath"
        }
    }

    companion object {
        const val BUCKET_TRUST_PRIVATE = "trust-private"
        const val BUCKET_TRUST_AID = "trust-aid"
        const val SIGNED_URL_EXPIRY_SECONDS = 300L
    }
}
