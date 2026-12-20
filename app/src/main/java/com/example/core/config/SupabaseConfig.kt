package com.example.core.config

import com.example.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json

/**
 * Single configuration entry point for Supabase credentials.
 *
 * Set SUPABASE_URL and SUPABASE_ANON_KEY in the AI Studio Secrets panel (backed by .env / BuildConfig),
 * or replace the placeholder constants below during local setup.
 */
object SupabaseConfig {
    const val PLACEHOLDER_SUPABASE_URL = "https://YOUR_PROJECT_REF.supabase.co"
    const val PLACEHOLDER_SUPABASE_ANON_KEY = "YOUR_SUPABASE_ANON_KEY"
    const val DEFAULT_LOGIN_ALLOWED_ORIGIN = "https://resplendent-pony-50f294.netlify.app"
    const val DEFAULT_PWA_ORIGIN = "https://resplendent-pony-50f294.netlify.app"

    val LOGIN_ALLOWED_ORIGIN: String = BuildConfig.LOGIN_ALLOWED_ORIGIN
        .trim()
        .ifBlank { DEFAULT_LOGIN_ALLOWED_ORIGIN }
        .trimEnd('/')

    val PWA_ORIGIN: String = BuildConfig.PWA_ORIGIN
        .trim()
        .ifBlank { DEFAULT_PWA_ORIGIN }
        .trimEnd('/')

    val PWA_HOST: String = runCatching {
        java.net.URI(PWA_ORIGIN).host?.lowercase().orEmpty()
    }.getOrDefault("").ifBlank { "resplendent-pony-50f294.netlify.app" }

    fun familyShareUrl(familyId: String): String = "$PWA_ORIGIN/?family=${familyId.trim()}"
    fun businessShareUrl(businessId: String): String = "$PWA_ORIGIN/?business=${businessId.trim()}"
    fun eventShareUrl(eventId: String): String = "$PWA_ORIGIN/?v3event=${eventId.trim()}"

    val supabaseUrl: String = BuildConfig.SUPABASE_URL.ifBlank { PLACEHOLDER_SUPABASE_URL }
    val supabaseAnonKey: String = BuildConfig.SUPABASE_ANON_KEY.ifBlank { PLACEHOLDER_SUPABASE_ANON_KEY }

    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() &&
            supabaseAnonKey.isNotBlank() &&
            !supabaseUrl.contains("YOUR_PROJECT_REF") &&
            !supabaseAnonKey.contains("YOUR_SUPABASE_ANON_KEY")
}

object SupabaseClientProvider {

    val appJson: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SupabaseConfig.supabaseUrl,
            supabaseKey = SupabaseConfig.supabaseAnonKey,
        ) {
            defaultSerializer = KotlinXSerializer(appJson)
            httpEngine = OkHttp.create()
            install(Auth)
            install(Postgrest)
            install(Functions)
            install(Realtime)
            install(Storage)
        }
    }
}
