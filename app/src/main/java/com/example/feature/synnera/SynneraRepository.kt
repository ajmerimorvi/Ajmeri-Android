package com.example.feature.synnera

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.preferences.AppLanguage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.put

class SynneraRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client },
) {

    /**
     * Calls RPC `synnera_get_public_placement` with `p_placement_key` and `p_language`.
     * Never throws on network/backend errors — returns null silently so screens are never blocked.
     */
    suspend fun getPublicPlacement(
        placementKey: String,
        language: AppLanguage,
    ): SynneraPlacement? {
        if (!SupabaseConfig.isConfigured) return null
        return try {
            val rpcParams = buildJsonObject {
                put("p_placement_key", placementKey)
                put("p_language", language.code)
            }
            val element = clientProvider().postgrest
                .rpc(function = RPC_GET_PUBLIC_PLACEMENT, parameters = rpcParams)
                .decodeAs<JsonElement>()

            decodePlacement(element)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Calls RPC `synnera_record_campaign_event`.
     * All errors are ignored per specification.
     */
    suspend fun recordCampaignEvent(
        campaignId: String?,
        advertisementId: String?,
        eventType: String,
        placementKey: String,
        language: AppLanguage,
        metadata: JsonObject = buildJsonObject {},
        clientEventId: String = generateSynneraClientEventId(),
    ) {
        if (!SupabaseConfig.isConfigured) return
        try {
            val rpcParams = buildJsonObject {
                putNullableString("p_campaign_id", campaignId?.trim()?.takeIf { it.isNotEmpty() })
                putNullableString("p_advertisement_id", advertisementId?.trim()?.takeIf { it.isNotEmpty() })
                put("p_event_type", eventType)
                put("p_placement_key", placementKey)
                put("p_language", language.code)
                put("p_client_event_id", clientEventId)
                put("p_metadata", metadata)
            }
            clientProvider().postgrest.rpc(
                function = RPC_RECORD_CAMPAIGN_EVENT,
                parameters = rpcParams,
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Explicitly ignored per specification
        }
    }

    /**
     * Calls RPC `synnera_get_public_brand_hub` with `p_language`.
     * Returns null if unavailable or if an error occurs.
     */
    suspend fun getPublicBrandHub(
        language: AppLanguage,
    ): SynneraBrandHubResponse? {
        if (!SupabaseConfig.isConfigured) return null
        return try {
            val rpcParams = buildJsonObject {
                put("p_language", language.code)
            }
            val element = clientProvider().postgrest
                .rpc(function = RPC_GET_PUBLIC_BRAND_HUB, parameters = rpcParams)
                .decodeAs<JsonElement>()

            decodeBrandHub(element)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private fun JsonObjectBuilder.putNullableString(key: String, value: String?) {
        if (value == null) {
            put(key, JsonNull)
        } else {
            put(key, JsonPrimitive(value))
        }
    }

    companion object {
        const val PLACEMENT_DIRECTORY_BANNER = "directory_banner"
        const val PLACEMENT_BUSINESS_SPONSORED = "business_sponsored"
        const val PLACEMENT_BRAND_HUB_OFFERS = "brand_hub_section_offers"

        const val EVENT_IMPRESSION = "impression"
        const val EVENT_CLICK = "click"
        const val EVENT_OUTBOUND_CLICK = "outbound_click"

        private const val RPC_GET_PUBLIC_PLACEMENT = "synnera_get_public_placement"
        private const val RPC_RECORD_CAMPAIGN_EVENT = "synnera_record_campaign_event"
        private const val RPC_GET_PUBLIC_BRAND_HUB = "synnera_get_public_brand_hub"

        internal fun decodePlacement(element: JsonElement): SynneraPlacement? {
            val json = SupabaseClientProvider.appJson
            val obj = when (element) {
                is JsonNull -> null
                is JsonObject -> element.takeIf { it.isNotEmpty() }
                is JsonArray -> element.firstOrNull()?.let { first ->
                    (first as? JsonObject)?.takeIf { it.isNotEmpty() }
                }
                else -> null
            } ?: return null

            val decoded = runCatching {
                json.decodeFromJsonElement<SynneraPlacement>(obj)
            }.getOrNull() ?: return null

            return decoded.takeIf { it.hasRenderableContent }
        }

        internal fun decodeBrandHub(element: JsonElement): SynneraBrandHubResponse? {
            val json = SupabaseClientProvider.appJson
            val obj = when (element) {
                is JsonNull -> null
                is JsonObject -> element.takeIf { it.isNotEmpty() }
                is JsonArray -> element.firstOrNull()?.let { first ->
                    (first as? JsonObject)?.takeIf { it.isNotEmpty() }
                }
                else -> null
            } ?: return null

            return runCatching {
                json.decodeFromJsonElement<SynneraBrandHubResponse>(obj)
            }.getOrNull()
        }
    }
}
