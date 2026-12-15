package com.example

import com.example.core.config.SupabaseClientProvider
import com.example.core.config.SupabaseConfig
import com.example.feature.auth.isOriginNotAllowedError
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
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
    fun loginAllowedOriginIsBareHttpsOriginWithNoPathOrTrailingSlash() {
        val origin = SupabaseConfig.LOGIN_ALLOWED_ORIGIN
        assertTrue("Origin must start with https://", origin.startsWith("https://"))
        assertFalse("Origin must not have a trailing slash", origin.endsWith("/"))

        val afterScheme = origin.removePrefix("https://")
        assertTrue("Origin must have a non-empty host", afterScheme.isNotBlank())
        assertFalse("Origin must not contain any path after the host", afterScheme.contains("/"))

        val uri = URI(origin)
        assertTrue("Parsed host must be non-empty", !uri.host.isNullOrBlank())
        assertTrue("Parsed path must be empty", uri.rawPath.isNullOrEmpty())
        assertTrue("Parsed query must be empty", uri.rawQuery.isNullOrEmpty())
        assertTrue("Parsed fragment must be empty", uri.rawFragment.isNullOrEmpty())
    }

    @Test
    fun detectsHttp403OriginNotAllowedError() {
        assertTrue(isOriginNotAllowedError(403, """{"error":"Origin not allowed."}"""))
        assertFalse(isOriginNotAllowedError(401, """{"error":"Origin not allowed."}"""))
        assertFalse(isOriginNotAllowedError(403, """{"error":"Forbidden"}"""))
        assertFalse(isOriginNotAllowedError(200, """{"access_token":"abc"}"""))
    }

    @Test
    fun okHttpEngineSendsOriginHeaderOnlyWhenSpecified() = runBlocking {
        val capturedOrigins = mutableListOf<String?>()
        val testClient = createSupabaseClient(
            supabaseUrl = "https://example.supabase.co",
            supabaseKey = "test-anon-key",
        ) {
            defaultSerializer = KotlinXSerializer(SupabaseClientProvider.appJson)
            httpEngine = OkHttp.create {
                addInterceptor { chain ->
                    val request = chain.request()
                    capturedOrigins.add(request.header("Origin"))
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
                headers = Headers.build {
                    append(HttpHeaders.Origin, SupabaseConfig.LOGIN_ALLOWED_ORIGIN)
                },
            )
            testClient.functions.invoke(
                function = "other-function",
                body = buildJsonObject {},
            )
        } finally {
            testClient.close()
        }

        assertEquals(2, capturedOrigins.size)
        assertEquals(SupabaseConfig.LOGIN_ALLOWED_ORIGIN, capturedOrigins[0])
        assertNull(capturedOrigins[1])
    }
}
