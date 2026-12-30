package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.model.ProfileRow
import com.example.feature.auth.ProfileVerificationResult
import com.example.feature.auth.SessionTokenSnapshot
import com.example.feature.auth.executeVerifyProfileWithRetry
import com.example.feature.auth.refreshSessionIfNeededSerialized
import com.example.feature.tree.SafeViewportInsets
import com.example.feature.tree.clampPanOffset
import com.example.feature.tree.computeCenteredOffset
import com.example.feature.tree.computeFitScaleForVisibleArea
import com.example.feature.tree.computeVisibleBounds
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.HttpClient
import io.ktor.client.call.HttpClientCall
import io.ktor.client.request.HttpRequest
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpMethod
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.util.Attributes
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.InternalAPI
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

class Fixes1122SessionAndTreeTest {

    @OptIn(InternalAPI::class)
    private fun restException401(): RestException {
        val fakeCall = HttpClientCall(HttpClient())
        val fakeRequest = object : HttpRequest {
            override val call = fakeCall
            override val method = HttpMethod.Post
            override val url = Url("https://example.supabase.co/rest/v1/rpc/get_my_profile")
            override val attributes = Attributes()
            override val content: OutgoingContent = TextContent("", ContentType.Application.Json)
            override val headers: Headers = Headers.Empty
        }
        val fakeResponse = object : HttpResponse() {
            override val call = fakeCall
            override val status: HttpStatusCode = HttpStatusCode.Unauthorized
            override val version: HttpProtocolVersion = HttpProtocolVersion.HTTP_1_1
            override val requestTime: GMTDate = GMTDate.START
            override val responseTime: GMTDate = GMTDate.START
            @InternalAPI
            override val rawContent: ByteReadChannel = ByteReadChannel.Empty
            override val headers: Headers = Headers.Empty
            override val coroutineContext: CoroutineContext = EmptyCoroutineContext
        }
        val cls = HttpClientCall::class.java
        cls.getDeclaredField("request").apply { isAccessible = true }.set(fakeCall, fakeRequest)
        cls.getDeclaredField("response").apply { isAccessible = true }.set(fakeCall, fakeResponse)
        return RestException(error = "http_401", description = "JWT expired", response = fakeResponse)
    }

    // ---- PART A: Refresh race guard & bilingual strings ----

    @Test
    fun tokenAlreadyChangedByLibrarySkipsExplicitRefresh() = runTest {
        val mutex = Mutex()
        val refreshCalls = AtomicInteger(0)
        val failedSnapshot = SessionTokenSnapshot(accessToken = "old-access", refreshToken = "old-refresh")
        val currentSession = SessionTokenSnapshot(accessToken = "new-access", refreshToken = "new-refresh")

        val didRefresh = refreshSessionIfNeededSerialized(
            mutex = mutex,
            failedSnapshot = failedSnapshot,
            readCurrentSession = { currentSession },
            isExpiringSoon = { true },
            performRefresh = { refreshCalls.incrementAndGet() },
        )

        assertFalse(didRefresh)
        assertEquals(0, refreshCalls.get())
    }

    @Test
    fun unchangedExpiredTokenPerformsExactlyOneRefresh() = runTest {
        val mutex = Mutex()
        val refreshCalls = AtomicInteger(0)
        val expiredSnapshot = SessionTokenSnapshot(accessToken = "expired-access", refreshToken = "refresh-1")

        val didRefresh = refreshSessionIfNeededSerialized(
            mutex = mutex,
            failedSnapshot = expiredSnapshot,
            readCurrentSession = { expiredSnapshot },
            isExpiringSoon = { true },
            performRefresh = { refreshCalls.incrementAndGet() },
        )

        assertTrue(didRefresh)
        assertEquals(1, refreshCalls.get())
    }

    @Test
    fun twoConcurrentRefreshCallersResultInOneRefresh() = runTest {
        val mutex = Mutex()
        val refreshCalls = AtomicInteger(0)
        val failedSnapshot = SessionTokenSnapshot(accessToken = "expired-access", refreshToken = "refresh-1")
        val currentRef = AtomicReference(failedSnapshot)

        val first = async {
            refreshSessionIfNeededSerialized(
                mutex = mutex,
                failedSnapshot = failedSnapshot,
                readCurrentSession = { currentRef.get() },
                isExpiringSoon = { it == "expired-access" },
                performRefresh = {
                    delay(50)
                    refreshCalls.incrementAndGet()
                    currentRef.set(SessionTokenSnapshot(accessToken = "fresh-access", refreshToken = "refresh-2"))
                },
            )
        }
        val second = async {
            refreshSessionIfNeededSerialized(
                mutex = mutex,
                failedSnapshot = failedSnapshot,
                readCurrentSession = { currentRef.get() },
                isExpiringSoon = { it == "expired-access" },
                performRefresh = {
                    delay(50)
                    refreshCalls.incrementAndGet()
                    currentRef.set(SessionTokenSnapshot(accessToken = "fresh-access-2", refreshToken = "refresh-3"))
                },
            )
        }

        val r1 = first.await()
        val r2 = second.await()
        assertEquals(1, refreshCalls.get())
        assertTrue(r1 != r2) // Exactly one caller refreshed, the other skipped and retries.
    }

    @Test
    fun verifyProfile401SkipsRefreshWhenLibraryAlreadyRotatedToken() = runTest {
        val mutex = Mutex()
        val refreshCalls = AtomicInteger(0)
        var rpcCalls = 0
        var session = SessionTokenSnapshot(accessToken = "old-access", refreshToken = "old-refresh")

        val result = executeVerifyProfileWithRetry(
            callRpc = {
                rpcCalls++
                if (rpcCalls == 1) {
                    // Simulate library auto-refresh completing concurrently before 401 handler runs
                    session = SessionTokenSnapshot(accessToken = "rotated-access", refreshToken = "rotated-refresh")
                    throw restException401()
                }
                ProfileRow(id = "u1", role = "member", fullName = "Ali", memberId = "M-1", isActive = true)
            },
            readProfilesTable = { null },
            captureTokenSnapshot = { session },
            refreshSessionWithSnapshot = { failedSnap ->
                refreshSessionIfNeededSerialized(
                    mutex = mutex,
                    failedSnapshot = failedSnap,
                    readCurrentSession = { session },
                    isExpiringSoon = { true },
                    performRefresh = { refreshCalls.incrementAndGet() },
                )
                Result.success(Unit)
            },
            delayMs = {},
        )

        assertEquals(2, rpcCalls)
        assertEquals(0, refreshCalls.get())
        assertTrue(result is ProfileVerificationResult.Valid)
    }

    @Test
    fun partAAndPartBStringsExistInBothLanguages() {
        assertEquals(
            "You were signed out because this account was logged out on another device or the session expired. Please sign in again.",
            EnglishStrings.sessionEndedSignedOutElsewhereMessage,
        )
        listOf(GujaratiStrings, EnglishStrings).forEach { s ->
            assertTrue(s.sessionEndedSignedOutElsewhereMessage.isNotBlank())
            assertTrue(s.accountOpenByDefaultTitle.isNotBlank())
            assertTrue(s.accountOpenByDefaultSubtitle.isNotBlank())
        }
    }

    // ---- PART C: Visible-area centering & pan clamp math ----

    @Test
    fun visibleBoundsAndCenteredOffsetRespectPortraitAndLandscapeInsets() {
        // Portrait with status bar (top=80) and gesture bar (bottom=60)
        val portraitInsets = SafeViewportInsets(left = 0f, top = 80f, right = 0f, bottom = 60f)
        val portraitVisible = computeVisibleBounds(viewportWidth = 1080f, viewportHeight = 2400f, insets = portraitInsets)
        assertEquals(0f, portraitVisible.left, 0.01f)
        assertEquals(80f, portraitVisible.top, 0.01f)
        assertEquals(1080f, portraitVisible.width, 0.01f)
        assertEquals(2260f, portraitVisible.height, 0.01f)
        assertEquals(540f, portraitVisible.centerX, 0.01f)
        assertEquals(1210f, portraitVisible.centerY, 0.01f)

        val portraitOffset = computeCenteredOffset(
            viewportWidth = 1080f,
            viewportHeight = 2400f,
            insets = portraitInsets,
            worldCenterX = 500f,
            worldCenterY = 400f,
            scale = 1f,
        )
        assertEquals(40f, portraitOffset.x, 0.01f)
        assertEquals(810f, portraitOffset.y, 0.01f)

        // Landscape with left cutout (120) and right gesture inset (40)
        val landscapeInsets = SafeViewportInsets(left = 120f, top = 0f, right = 40f, bottom = 24f)
        val landscapeVisible = computeVisibleBounds(viewportWidth = 2400f, viewportHeight = 1080f, insets = landscapeInsets)
        assertEquals(120f, landscapeVisible.left, 0.01f)
        assertEquals(2240f, landscapeVisible.width, 0.01f)
        assertEquals(1240f, landscapeVisible.centerX, 0.01f)
        assertEquals(528f, landscapeVisible.centerY, 0.01f)

        val landscapeOffset = computeCenteredOffset(
            viewportWidth = 2400f,
            viewportHeight = 1080f,
            insets = landscapeInsets,
            worldCenterX = 200f,
            worldCenterY = 100f,
            scale = 1.5f,
        )
        assertEquals(1240f - 300f, landscapeOffset.x, 0.01f)
        assertEquals(528f - 150f, landscapeOffset.y, 0.01f)
    }

    @Test
    fun fitScaleUsesVisibleAreaNotWholeWindow() {
        val noInsetScale = computeFitScaleForVisibleArea(
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            insets = SafeViewportInsets(),
            worldWidth = 1000f,
            worldHeight = 1000f,
            paddingPx = 0f,
        )
        val insetScale = computeFitScaleForVisibleArea(
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            insets = SafeViewportInsets(left = 100f, top = 100f, right = 100f, bottom = 100f),
            worldWidth = 1000f,
            worldHeight = 1000f,
            paddingPx = 0f,
        )
        assertEquals(1.0f, noInsetScale, 0.001f)
        assertEquals(0.8f, insetScale, 0.001f)
    }

    @Test
    fun panClampKeepsAtLeast25PercentOfTreeInsideVisibleArea() {
        val insets = SafeViewportInsets(left = 100f, top = 50f, right = 100f, bottom = 50f)
        // Visible rect: x in [100, 500] (w=400), y in [50, 350] (h=300)
        // Scaled tree: w=800, h=600 -> 25% kept: keepW=200, keepH=150
        val farLeft = clampPanOffset(
            offsetX = -9999f,
            offsetY = -9999f,
            scale = 1f,
            worldWidth = 800f,
            worldHeight = 600f,
            viewportWidth = 600f,
            viewportHeight = 400f,
            insets = insets,
        )
        // Right edge of tree (offsetX + 800) must be >= visible.left (100) + 200 = 300 => offsetX >= -500
        assertEquals(-500f, farLeft.x, 0.01f)
        // Bottom edge of tree (offsetY + 600) must be >= visible.top (50) + 150 = 200 => offsetY >= -400
        assertEquals(-400f, farLeft.y, 0.01f)

        val farRight = clampPanOffset(
            offsetX = 9999f,
            offsetY = 9999f,
            scale = 1f,
            worldWidth = 800f,
            worldHeight = 600f,
            viewportWidth = 600f,
            viewportHeight = 400f,
            insets = insets,
        )
        // Left edge of tree must be <= visible.right (500) - 200 = 300
        assertEquals(300f, farRight.x, 0.01f)
        // Top edge of tree must be <= visible.bottom (350) - 150 = 200
        assertEquals(200f, farRight.y, 0.01f)

        // Offset already inside valid bounds is untouched
        val inside = clampPanOffset(
            offsetX = 0f,
            offsetY = 0f,
            scale = 1f,
            worldWidth = 800f,
            worldHeight = 600f,
            viewportWidth = 600f,
            viewportHeight = 400f,
            insets = insets,
        )
        assertEquals(0f, inside.x, 0.01f)
        assertEquals(0f, inside.y, 0.01f)
    }

    @Test
    fun panClampWorksWhenTreeIsSmallerThanViewport() {
        val insets = SafeViewportInsets(left = 0f, top = 0f, right = 0f, bottom = 0f)
        // Visible: [0, 400], scaled tree: w=200 -> 25% kept = 50
        val farRight = clampPanOffset(
            offsetX = 1000f,
            offsetY = 0f,
            scale = 1f,
            worldWidth = 200f,
            worldHeight = 200f,
            viewportWidth = 400f,
            viewportHeight = 400f,
            insets = insets,
        )
        assertEquals(350f, farRight.x, 0.01f) // [350, 550] overlaps [0, 400] by 50 (25%)

        val farLeft = clampPanOffset(
            offsetX = -1000f,
            offsetY = 0f,
            scale = 1f,
            worldWidth = 200f,
            worldHeight = 200f,
            viewportWidth = 400f,
            viewportHeight = 400f,
            insets = insets,
        )
        assertEquals(-150f, farLeft.x, 0.01f) // [-150, 50] overlaps [0, 400] by 50 (25%)
    }
}
