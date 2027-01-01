package com.example

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.feature.admin.SERVER_ORIGIN_CONFIG_ERROR
import com.example.feature.admin.localizeAdminEdgeError
import com.example.feature.admin.mapProvisionAccountHttpError
import com.example.feature.admin.mapResetPasswordHttpError
import com.example.feature.admin.parseEdgeFunctionError
import com.example.feature.auth.isOriginNotAllowedError
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class LoginOriginConfigTest {

    @Test
    fun pwaOriginRemainsBareHttpsOriginForRecoveryAndDeepLinks() {
        val origin = SupabaseConfig.PWA_ORIGIN
        assertTrue("PWA_ORIGIN must start with https://", origin.startsWith("https://"))
        assertFalse("PWA_ORIGIN must not have a trailing slash", origin.endsWith("/"))

        val uri = URI(origin)
        assertTrue("Parsed host must be non-empty", !uri.host.isNullOrBlank())
        assertTrue("Parsed path must be empty", uri.rawPath.isNullOrEmpty())
        assertTrue("Parsed query must be empty", uri.rawQuery.isNullOrEmpty())
        assertTrue("Parsed fragment must be empty", uri.rawFragment.isNullOrEmpty())
    }

    @Test
    fun detectsHttp403OriginNotAllowedErrors() {
        assertTrue(isOriginNotAllowedError(403, """{"error":"origin_not_allowed"}"""))
        assertTrue(isOriginNotAllowedError(403, """{"code":"origin_not_allowed","message":"Origin not allowed."}"""))
        assertTrue(isOriginNotAllowedError(403, """{"error":"Origin not allowed."}"""))
        assertFalse(isOriginNotAllowedError(401, """{"error":"origin_not_allowed"}"""))
        assertFalse(isOriginNotAllowedError(403, """{"error":"Forbidden"}"""))
        assertFalse(isOriginNotAllowedError(200, """{"access_token":"abc"}"""))
    }

    @Test
    fun adminEdgeFunctionMappers_map403OriginNotAllowedToServerConfigMessage() {
        val body = """{"error":"origin_not_allowed"}"""
        val provisionMsg = mapProvisionAccountHttpError(403, body)
        val resetMsg = mapResetPasswordHttpError(403, body)
        val lifecycleInfo = parseEdgeFunctionError(403, body)

        assertEquals(SERVER_ORIGIN_CONFIG_ERROR, provisionMsg)
        assertEquals(SERVER_ORIGIN_CONFIG_ERROR, resetMsg)
        assertEquals(SERVER_ORIGIN_CONFIG_ERROR, lifecycleInfo.message)
        assertEquals("origin_not_allowed", lifecycleInfo.code)

        assertFalse(provisionMsg.orEmpty().contains("Super Admin", ignoreCase = true))
        assertFalse(resetMsg.orEmpty().contains("permission denied", ignoreCase = true))
        assertFalse(lifecycleInfo.toDisplayString().contains("Super Admin", ignoreCase = true))
        assertFalse(lifecycleInfo.toDisplayString().contains("permission denied", ignoreCase = true))

        // Generic 403 without origin_not_allowed keeps permission error
        assertEquals("Super Admin access required.", mapProvisionAccountHttpError(403, """{"error":"forbidden"}"""))
        assertEquals("Super Admin access required.", mapResetPasswordHttpError(403, null))

        // Localization helper returns English and Gujarati messages
        assertEquals(
            "Server configuration problem. Please contact the system admin.",
            localizeAdminEdgeError(SERVER_ORIGIN_CONFIG_ERROR, EnglishStrings),
        )
        assertEquals(
            GujaratiStrings.errorLoginOriginNotAllowed,
            localizeAdminEdgeError(lifecycleInfo.toDisplayString(), GujaratiStrings),
        )
        assertTrue(GujaratiStrings.errorLoginOriginNotAllowed.isNotBlank())
    }

    @Test
    fun loginAndAdminEdgeFunctionCalls_sendNoOriginHeader() = runBlocking {
        val captured = mutableListOf<Pair<String, String?>>()
        val testClient = createSupabaseClient(
            supabaseUrl = "https://example.supabase.co",
            supabaseKey = "test-anon-key",
        ) {
            defaultSerializer = KotlinXSerializer(SupabaseClientProvider.appJson)
            httpEngine = OkHttp.create {
                addInterceptor { chain ->
                    val request = chain.request()
                    captured.add(request.url.encodedPath to request.header("Origin"))
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body("""{"ok":true}""".toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
            install(Functions)
        }

        try {
            testClient.functions.invoke(
                function = "login-with-identifier",
                body = buildJsonObject {
                    put("identifier", "9999999999")
                    put("password", "unused")
                },
            )
            testClient.functions.invoke(
                function = "admin-provision-account",
                body = buildJsonObject { put("role", "member") },
            )
            testClient.functions.invoke(
                function = "admin-reset-password",
                body = buildJsonObject { put("profile_id", "123") },
            )
            testClient.functions.invoke(
                function = "admin-account-lifecycle",
                body = buildJsonObject { put("action", "list") },
            )
        } finally {
            testClient.close()
        }

        assertEquals(4, captured.size)
        captured.forEach { (path, originHeader) ->
            assertNull("Expected NO Origin header for $path", originHeader)
        }
    }
}
