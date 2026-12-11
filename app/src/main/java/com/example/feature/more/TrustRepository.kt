package com.example.feature.more

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration.Companion.seconds

class TrustRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Reads one row from `trust_profile` where `id = 1`, selecting only allowed public columns
     * (never `pan_last4` or `certificate_path`).
     */
    suspend fun fetchTrustProfile(): Result<TrustProfile?> = runSuspendCatching {
        ensureConfigured()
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
     * Reads all rows from view `v_trust_fund_summary` ordered by `sort_order`.
     */
    suspend fun fetchFundSummaries(): Result<List<TrustFundSummary>> = runSuspendCatching {
        ensureConfigured()
        clientProvider().from(VIEW_FUND_SUMMARY)
            .select(Columns.raw(FUND_SUMMARY_COLUMNS)) {
                order(column = "sort_order", order = Order.ASCENDING)
            }
            .decodeList<TrustFundSummary>()
    }

    /**
     * Reads active funds from `trust_funds` for the Ledger fund filter dropdown.
     */
    suspend fun fetchActiveFunds(): Result<List<TrustFundOption>> = runSuspendCatching {
        ensureConfigured()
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
     * Reads paginated entries from view `v_trust_ledger` ordered by `txn_date` desc then
     * `approved_at` desc, 50 per page using Postgrest `range`.
     */
    suspend fun fetchLedgerPage(
        fundId: String?,
        direction: LedgerDirectionFilter,
        financialYear: FinancialYearOption?,
        offset: Int,
        pageSize: Int = LEDGER_PAGE_SIZE,
    ): Result<List<TrustLedgerItem>> = runSuspendCatching {
        ensureConfigured()
        val fromIndex = offset.toLong()
        val toIndex = (offset + pageSize - 1).toLong()

        clientProvider().from(VIEW_LEDGER)
            .select(Columns.raw(LEDGER_COLUMNS)) {
                filter {
                    if (!fundId.isNullOrBlank()) {
                        eq("fund_id", fundId.trim())
                    }
                    direction.dbValue?.let { dir ->
                        eq("direction", dir)
                    }
                    if (financialYear != null) {
                        gte("txn_date", financialYear.startDateIso)
                        lte("txn_date", financialYear.endDateIso)
                    }
                }
                order(column = "txn_date", order = Order.DESCENDING)
                order(column = "approved_at", order = Order.DESCENDING)
                range(from = fromIndex, to = toIndex)
            }
            .decodeList<TrustLedgerItem>()
    }

    /**
     * Reads active trustees ordered by `sort_order` ascending and resolves non-empty photo paths.
     */
    suspend fun fetchActiveTrustees(): Result<List<TrusteeDisplayModel>> = runSuspendCatching {
        ensureConfigured()
        val rows = clientProvider().from(TABLE_TRUSTEES)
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
     * Reads published trust reports ordered by `financial_year` desc then `uploaded_at` desc.
     */
    suspend fun fetchPublishedReports(): Result<List<TrustReportItem>> = runSuspendCatching {
        ensureConfigured()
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

        private const val TABLE_TRUST_PROFILE = "trust_profile"
        private const val VIEW_FUND_SUMMARY = "v_trust_fund_summary"
        private const val TABLE_TRUST_FUNDS = "trust_funds"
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
