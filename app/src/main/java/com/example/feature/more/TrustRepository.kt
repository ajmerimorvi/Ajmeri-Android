package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

class TrustRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Reads trust profile via RPC `trust_get_profile` first, falling back to `trust_profile` (`id = 1`)
     * selecting only allowed public columns (never `pan_last4` or `certificate_path`).
     */
    suspend fun fetchTrustProfile(): Result<TrustProfile?> = runSuspendCatching {
        ensureConfigured()
        tryRpcObject<TrustProfile>(RPC_GET_PROFILE)?.let { return@runSuspendCatching it }
        clientProvider().from(TABLE_TRUST_PROFILE)
            .select(Columns.raw(TRUST_PROFILE_COLUMNS)) {
                filter {
                    eq("id", 1)
                }
                limit(1)
            }
            .decodeList<TrustProfile>()
            .firstOrNull()
    }

    /**
     * Reads fund summaries via RPC `trust_list_fund_summaries` first, falling back to view `v_trust_fund_summary`.
     */
    suspend fun fetchFundSummaries(): Result<List<TrustFundSummary>> = runSuspendCatching {
        ensureConfigured()
        tryRpcList<TrustFundSummary>(RPC_LIST_FUND_SUMMARIES)?.let { return@runSuspendCatching it }
        clientProvider().from(VIEW_FUND_SUMMARY)
            .select(Columns.raw(FUND_SUMMARY_COLUMNS)) {
                order(column = "sort_order", order = Order.ASCENDING)
            }
            .decodeList<TrustFundSummary>()
    }

    /**
     * Reads active funds via RPC `trust_list_funds` first, falling back to `trust_funds`.
     */
    suspend fun fetchActiveFunds(): Result<List<TrustFundOption>> = runSuspendCatching {
        ensureConfigured()
        tryRpcList<TrustFundOption>(RPC_LIST_FUNDS)?.let { return@runSuspendCatching it }
        clientProvider().from(TABLE_TRUST_FUNDS)
            .select(Columns.raw(TRUST_FUNDS_COLUMNS)) {
                filter {
                    eq("is_active", true)
                }
                order(column = "sort_order", order = Order.ASCENDING)
            }
            .decodeList<TrustFundOption>()
    }

    /**
     * Reads active ledger categories via RPC `trust_list_categories` first, falling back to `trust_categories`.
     */
    suspend fun fetchActiveCategories(): Result<List<TrustCategoryOption>> = runSuspendCatching {
        ensureConfigured()
        tryRpcList<TrustCategoryOption>(RPC_LIST_CATEGORIES)?.let { return@runSuspendCatching it }
        clientProvider().from(TABLE_TRUST_CATEGORIES)
            .select {
                filter {
                    eq("is_active", true)
                }
                order(column = "sort_order", order = Order.ASCENDING)
            }
            .decodeList<TrustCategoryOption>()
    }

    /**
     * Reads monthly totals via RPC `trust_list_monthly_totals` (optional FY filter).
     */
    suspend fun fetchMonthlyTotals(financialYear: FinancialYearOption? = null): Result<List<TrustMonthlyTotal>> =
        runSuspendCatching {
            ensureConfigured()
            val params = buildJsonObject {
                val fy = financialYear?.label?.trim()?.takeIf { it.isNotEmpty() }
                if (fy != null) put("p_fy", fy) else put("p_fy", JsonNull)
            }
            tryRpcList<TrustMonthlyTotal>(RPC_LIST_MONTHLY_TOTALS, params).orEmpty()
        }

    /**
     * Reads paginated entries via RPC `trust_list_ledger` first with
     * `p_fund_id`, `p_direction`, `p_category_id`, `p_fy`, `p_month`, `p_offset`, `p_limit` (50 per page),
     * falling back to view `v_trust_ledger` if the RPC fails.
     */
    suspend fun fetchLedgerPage(
        fundId: String?,
        direction: LedgerDirectionFilter,
        financialYear: FinancialYearOption?,
        offset: Int,
        pageSize: Int = LEDGER_PAGE_SIZE,
        categoryId: String? = null,
        month: Int? = null,
    ): Result<List<TrustLedgerItem>> = runSuspendCatching {
        ensureConfigured()
        val cleanCategoryId = categoryId?.trim()?.takeIf { it.isNotEmpty() }
        val validMonth = month?.takeIf { it in 1..12 }
        val rpcParams = buildTrustLedgerRpcParams(
            fundId = fundId,
            direction = direction,
            categoryId = cleanCategoryId,
            fyLabel = financialYear?.label,
            month = validMonth,
            offset = offset,
            limit = pageSize,
        )
        tryRpcList<TrustLedgerItem>(RPC_LIST_LEDGER, rpcParams)?.let { return@runSuspendCatching it }

        val fromIndex = offset.toLong()
        val toIndex = (offset + pageSize - 1).toLong()
        val rawRows = clientProvider().from(VIEW_LEDGER)
            .select(Columns.raw(LEDGER_COLUMNS)) {
                filter {
                    if (!fundId.isNullOrBlank()) {
                        eq("fund_id", fundId.trim())
                    }
                    direction.dbValue?.let { dir ->
                        eq("direction", dir)
                    }
                    if (cleanCategoryId != null) {
                        val numericCat = cleanCategoryId.toLongOrNull()
                        if (numericCat != null) eq("category_id", numericCat) else eq("category_id", cleanCategoryId)
                    }
                    if (financialYear != null) {
                        gte("txn_date", financialYear.startDateIso)
                        lte("txn_date", financialYear.endDateIso)
                    }
                }
                order(column = "txn_date", order = Order.DESCENDING)
                order(column = "approved_at", order = Order.DESCENDING)
                if (validMonth == null) {
                    range(from = fromIndex, to = toIndex)
                }
            }
            .decodeList<TrustLedgerItem>()

        if (validMonth != null) {
            val monthToken = String.format(Locale.US, "-%02d-", validMonth)
            rawRows.filter { it.txnDate?.contains(monthToken) == true }
                .drop(offset.coerceAtLeast(0))
                .take(pageSize.coerceAtLeast(1))
        } else {
            rawRows
        }
    }

    /**
     * Reads active trustees via RPC `trust_list_trustees` first, falling back to `trustees`,
     * and resolves non-empty photo paths.
     */
    suspend fun fetchActiveTrustees(): Result<List<TrusteeDisplayModel>> = runSuspendCatching {
        ensureConfigured()
        val rows = tryRpcList<TrusteeItem>(RPC_LIST_TRUSTEES)
            ?: clientProvider().from(TABLE_TRUSTEES)
                .select(Columns.raw(TRUSTEES_COLUMNS)) {
                    filter {
                        eq("is_active", true)
                    }
                    order(column = "sort_order", order = Order.ASCENDING)
                }
                .decodeList<TrusteeItem>()

        rows.map { item ->
            val photoPath = item.cleanPhotoPath
            val resolvedPhoto = if (photoPath == null) {
                null
            } else {
                resolveTrusteePhotoUrl(photoPath)
            }
            TrusteeDisplayModel(item = item, resolvedPhotoUrl = resolvedPhoto)
        }
    }

    /**
     * Reads published trust reports via RPC `trust_list_reports` first, falling back to `trust_reports`.
     */
    suspend fun fetchPublishedReports(): Result<List<TrustReportItem>> = runSuspendCatching {
        ensureConfigured()
        tryRpcList<TrustReportItem>(RPC_LIST_REPORTS)?.let { return@runSuspendCatching it }
        clientProvider().from(TABLE_TRUST_REPORTS)
            .select(Columns.raw(TRUST_REPORTS_COLUMNS)) {
                filter {
                    eq("published", true)
                }
                order(column = "financial_year", order = Order.DESCENDING)
                order(column = "uploaded_at", order = Order.DESCENDING)
            }
            .decodeList<TrustReportItem>()
    }

    /**
     * Creates a signed URL valid for 300 seconds from storage bucket `trust-public` for `filePath`.
     */
    suspend fun createReportSignedUrl(filePath: String): Result<String> = runSuspendCatching {
        ensureConfigured()
        val trimmed = filePath.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Report file path is empty.")
        }
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return@runSuspendCatching trimmed
        }

        val cleanPath = trimmed.removePrefix("/").removePrefix("$BUCKET_TRUST_PUBLIC/")
        val rawSigned = clientProvider().storage
            .from(BUCKET_TRUST_PUBLIC)
            .createSignedUrl(path = cleanPath, expiresIn = SIGNED_URL_EXPIRY_SECONDS.seconds)

        normalizeStorageUrl(rawSigned)
    }

    private suspend fun resolveTrusteePhotoUrl(rawPath: String): String? {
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
            runCatching {
                normalizeStorageUrl(clientProvider().storage.from(BUCKET_TRUST_PUBLIC).publicUrl(cleanPath))
            }.getOrNull()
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
        const val LEDGER_PAGE_SIZE = 50
        private const val SIGNED_URL_EXPIRY_SECONDS = 300

        private const val RPC_GET_PROFILE = "trust_get_profile"
        private const val RPC_LIST_FUND_SUMMARIES = "trust_list_fund_summaries"
        private const val RPC_LIST_FUNDS = "trust_list_funds"
        private const val RPC_LIST_CATEGORIES = "trust_list_categories"
        private const val RPC_LIST_LEDGER = "trust_list_ledger"
        private const val RPC_LIST_MONTHLY_TOTALS = "trust_list_monthly_totals"
        private const val RPC_LIST_TRUSTEES = "trust_list_trustees"
        private const val RPC_LIST_REPORTS = "trust_list_reports"

        private const val TABLE_TRUST_PROFILE = "trust_profile"
        private const val VIEW_FUND_SUMMARY = "v_trust_fund_summary"
        private const val TABLE_TRUST_FUNDS = "trust_funds"
        private const val TABLE_TRUST_CATEGORIES = "trust_categories"
        private const val VIEW_LEDGER = "v_trust_ledger"
        private const val TABLE_TRUSTEES = "trustees"
        private const val TABLE_TRUST_REPORTS = "trust_reports"
        private const val BUCKET_TRUST_PUBLIC = "trust-public"

        private const val TRUST_PROFILE_COLUMNS =
            "name_gu, name_en, registration_no, registration_date, address_gu, address_en, reg_12a_no, reg_80g_no, reg_80g_valid_until"
        private const val FUND_SUMMARY_COLUMNS =
            "fund_id, code, name_gu, name_en, description_gu, description_en, annual_target, accepts_donations, balance_as_of, balance, fy_start, fy_credits, fy_debits, sort_order"
        private const val LEDGER_COLUMNS =
            "id, fund_id, txn_date, direction, amount, category_id, category_code, category_name_gu, category_name_en, description_gu, description_en, voucher_no, reverses_id, has_attachment, approved_at"
        private const val TRUST_FUNDS_COLUMNS =
            "id, code, name_gu, name_en, sort_order, is_active"
        private const val TRUSTEES_COLUMNS =
            "id, person_id, display_name_gu, display_name_en, role_key, role_label_gu, role_label_en, term_start, term_end, photo_path, phone_public, sort_order, is_active"
        private const val TRUST_REPORTS_COLUMNS =
            "id, title_gu, title_en, financial_year, report_type, file_path, published, uploaded_at"
    }
}
