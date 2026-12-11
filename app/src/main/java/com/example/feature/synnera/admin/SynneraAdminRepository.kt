package com.example.feature.synnera.admin

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.SupabaseNotConfiguredException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class SynneraAdminRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {
    private val appJson = SupabaseClientProvider.appJson

    suspend fun listCampaigns(
        status: String? = null,
        limit: Int = 50,
        offset: Int = 0,
    ): Result<List<SynneraAdminCampaign>> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_status", status)
            put("p_limit", limit)
            put("p_offset", offset)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_list_campaigns", params)
        decodeList(response.data)
    }

    suspend fun saveCampaign(
        id: String?,
        slug: String,
        name: String,
        status: String,
        startsAt: String?,
        endsAt: String?,
        priority: Int,
        placements: List<String>,
        isEnabled: Boolean,
        reviewNote: String? = null,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_id", id)
            put("p_slug", slug.trim())
            put("p_name", name.trim())
            put("p_status", status.trim())
            putNullableText("p_starts_at", startsAt)
            putNullableText("p_ends_at", endsAt)
            put("p_priority", priority)
            put(
                "p_placements",
                buildJsonArray {
                    placements.map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { add(it) }
                },
            )
            put("p_is_enabled", isEnabled)
            putNullableText("p_review_note", reviewNote)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_save_campaign", params)
        extractSavedId(response.data) ?: id.orEmpty()
    }

    suspend fun transitionCampaign(
        id: String,
        action: String,
        reason: String? = null,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_id", id.trim())
            put("p_action", action.trim())
            putNullableText("p_reason", reason)
        }
        clientProvider().postgrest.rpc("synnera_admin_transition_campaign", params)
    }.map { }

    suspend fun listAdvertisements(
        campaignId: String? = null,
    ): Result<List<SynneraAdminAd>> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_campaign_id", campaignId)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_list_advertisements", params)
        decodeList(response.data)
    }

    suspend fun saveAdvertisement(
        id: String?,
        campaignId: String,
        format: String,
        titleGu: String?,
        titleEn: String?,
        bodyGu: String?,
        bodyEn: String?,
        ctaLabelGu: String?,
        ctaLabelEn: String?,
        imageUrl: String?,
        imageAltGu: String?,
        imageAltEn: String?,
        destinationType: String,
        destinationValue: String?,
        productId: String? = null,
        brochureId: String? = null,
        sortOrder: Int = 100,
        isEnabled: Boolean = true,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_id", id)
            put("p_campaign_id", campaignId.trim())
            put("p_format", format.trim())
            putNullableText("p_title_gu", titleGu)
            putNullableText("p_title_en", titleEn)
            putNullableText("p_body_gu", bodyGu)
            putNullableText("p_body_en", bodyEn)
            putNullableText("p_cta_label_gu", ctaLabelGu)
            putNullableText("p_cta_label_en", ctaLabelEn)
            putNullableText("p_image_url", imageUrl)
            putNullableText("p_image_alt_gu", imageAltGu)
            putNullableText("p_image_alt_en", imageAltEn)
            put("p_destination_type", destinationType.trim())
            putNullableText("p_destination_value", destinationValue)
            putNullableText("p_product_id", productId)
            putNullableText("p_brochure_id", brochureId)
            put("p_sort_order", sortOrder)
            put("p_is_enabled", isEnabled)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_save_advertisement", params)
        extractSavedId(response.data) ?: id.orEmpty()
    }

    suspend fun listProducts(): Result<List<SynneraAdminProduct>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc("synnera_admin_list_products")
        decodeList(response.data)
    }

    suspend fun saveProduct(
        id: String?,
        slug: String,
        nameGu: String?,
        nameEn: String,
        category: String,
        descriptionGu: String?,
        descriptionEn: String?,
        primaryImageUrl: String?,
        productUrl: String?,
        status: String,
        sortOrder: Int,
        isEnabled: Boolean,
        specifications: JsonObject,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_id", id)
            put("p_slug", slug.trim())
            putNullableText("p_name_gu", nameGu)
            put("p_name_en", nameEn.trim())
            put("p_category", category.trim())
            putNullableText("p_description_gu", descriptionGu)
            putNullableText("p_description_en", descriptionEn)
            putNullableText("p_primary_image_url", primaryImageUrl)
            putNullableText("p_product_url", productUrl)
            put("p_status", status.trim())
            put("p_sort_order", sortOrder)
            put("p_is_enabled", isEnabled)
            put("p_specifications", specifications)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_save_product", params)
        extractSavedId(response.data) ?: id.orEmpty()
    }

    suspend fun listPlacementSettings(): Result<List<SynneraPlacementSetting>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc("synnera_admin_list_placement_settings")
        decodeList(response.data)
    }

    suspend fun savePlacementSettings(
        placementKey: String,
        isEnabled: Boolean,
        sortOrder: Int,
        settings: JsonObject?,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_placement_key", placementKey.trim())
            put("p_is_enabled", isEnabled)
            put("p_sort_order", sortOrder)
            if (settings == null) put("p_settings", JsonNull) else put("p_settings", settings)
        }
        clientProvider().postgrest.rpc("synnera_admin_save_placement_settings", params)
    }.map { }

    suspend fun getCampaignAnalytics(
        campaignId: String? = null,
        fromIso: String? = null,
        toIso: String? = null,
    ): Result<JsonElement> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_campaign_id", campaignId)
            putNullableText("p_from", fromIso)
            putNullableText("p_to", toIso)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_campaign_analytics", params)
        val raw = response.data.trim()
        if (raw.isEmpty() || raw == "null") {
            JsonNull
        } else {
            appJson.parseToJsonElement(raw)
        }
    }

    // ---- Part C: Brand Hub Content RPCs ----

    suspend fun listDesigns(): Result<List<SynneraAdminDesign>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc("synnera_admin_list_designs")
        decodeList<SynneraAdminDesign>(response.data).sortedBy { it.sortOrder ?: 100 }
    }

    suspend fun saveDesign(
        id: String?,
        titleGu: String?,
        titleEn: String?,
        captionGu: String?,
        captionEn: String?,
        category: String?,
        imageUrl: String,
        imageAltGu: String?,
        imageAltEn: String?,
        status: String,
        sortOrder: Int,
        isEnabled: Boolean,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_id", id)
            putNullableText("p_title_gu", titleGu)
            putNullableText("p_title_en", titleEn)
            putNullableText("p_caption_gu", captionGu)
            putNullableText("p_caption_en", captionEn)
            putNullableText("p_category", category)
            put("p_image_url", imageUrl.trim())
            putNullableText("p_image_alt_gu", imageAltGu)
            putNullableText("p_image_alt_en", imageAltEn)
            put("p_status", status.trim())
            put("p_sort_order", sortOrder)
            put("p_is_enabled", isEnabled)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_save_design", params)
        extractSavedId(response.data) ?: id.orEmpty()
    }

    suspend fun listBrochures(): Result<List<SynneraAdminBrochure>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc("synnera_admin_list_brochures")
        decodeList<SynneraAdminBrochure>(response.data).sortedBy { it.sortOrder ?: 100 }
    }

    suspend fun saveBrochure(
        id: String?,
        titleGu: String?,
        titleEn: String,
        descriptionGu: String?,
        descriptionEn: String?,
        language: String,
        fileUrl: String,
        status: String,
        sortOrder: Int,
        isEnabled: Boolean,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_id", id)
            putNullableText("p_title_gu", titleGu)
            put("p_title_en", titleEn.trim())
            putNullableText("p_description_gu", descriptionGu)
            putNullableText("p_description_en", descriptionEn)
            put("p_language", language.trim())
            put("p_file_url", fileUrl.trim())
            put("p_status", status.trim())
            put("p_sort_order", sortOrder)
            put("p_is_enabled", isEnabled)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_save_brochure", params)
        extractSavedId(response.data) ?: id.orEmpty()
    }

    suspend fun listEducation(): Result<List<SynneraAdminEducation>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc("synnera_admin_list_education")
        decodeList<SynneraAdminEducation>(response.data).sortedBy { it.sortOrder ?: 100 }
    }

    suspend fun saveEducation(
        id: String?,
        slug: String,
        titleGu: String?,
        titleEn: String,
        bodyGu: String?,
        bodyEn: String?,
        status: String,
        sortOrder: Int,
        isEnabled: Boolean,
    ): Result<String> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            putNullableText("p_id", id)
            put("p_slug", slug.trim())
            putNullableText("p_title_gu", titleGu)
            put("p_title_en", titleEn.trim())
            putNullableText("p_body_gu", bodyGu)
            putNullableText("p_body_en", bodyEn)
            put("p_status", status.trim())
            put("p_sort_order", sortOrder)
            put("p_is_enabled", isEnabled)
        }
        val response = clientProvider().postgrest.rpc("synnera_admin_save_education", params)
        extractSavedId(response.data) ?: id.orEmpty()
    }

    suspend fun listBrandSettings(): Result<List<SynneraBrandSettingRow>> = runIoCatching {
        ensureConfigured()
        val response = clientProvider().postgrest.rpc("synnera_admin_list_brand_settings")
        decodeList(response.data)
    }

    suspend fun saveBrandSetting(
        settingKey: String,
        valueEn: String?,
        valueGu: String?,
    ): Result<Unit> = runIoCatching {
        ensureConfigured()
        val params = buildJsonObject {
            put("p_setting_key", settingKey.trim())
            putNullableText("p_value_en", valueEn)
            putNullableText("p_value_gu", valueGu)
            put("p_value_json", JsonNull)
        }
        clientProvider().postgrest.rpc("synnera_admin_save_brand_setting", params)
    }.map { }

    // --- Decoding helpers ---

    private inline fun <reified T> decodeList(raw: String): List<T> {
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

    private fun extractSavedId(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null") return null
        val element = runCatching { appJson.parseToJsonElement(trimmed) }.getOrNull() ?: return null
        return when (element) {
            is JsonPrimitive -> element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            is JsonObject -> (element["id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            is JsonArray -> element.firstOrNull()?.let { first ->
                when (first) {
                    is JsonPrimitive -> first.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                    is JsonObject -> (first["id"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                    is JsonArray -> null
                }
            }
        }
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

    private fun JsonObjectBuilder.putNullableText(key: String, value: String?) {
        val clean = value?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == null) put(key, JsonNull) else put(key, clean)
    }
}
