package com.example

import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.GujaratiStrings
import com.example.core.model.ProfileRow
import com.example.core.model.UserProfile
import com.example.core.model.UserRole
import com.example.feature.auth.AuthRepository
import com.example.feature.auth.AuthSessionState
import com.example.feature.auth.AuthViewModel
import com.example.feature.auth.LoginMode
import com.example.feature.auth.ProfileVerificationResult
import com.example.feature.auth.SessionEndReason
import com.example.feature.auth.SessionRestoreResult
import com.example.feature.auth.decodeJwtExpiryEpochMs
import com.example.feature.auth.executeVerifyProfileWithRetry
import com.example.feature.auth.isAccessTokenExpiringSoon
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.HttpClient
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpProtocolVersion
import io.ktor.http.HttpStatusCode
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.InternalAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.Base64
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class Fixes1121AuthAndStringsTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @OptIn(InternalAPI::class)
    private fun restException(statusCode: Int, description: String = "error"): RestException {
        val status = HttpStatusCode.fromValue(statusCode)
        val fakeCall = io.ktor.client.call.HttpClientCall(HttpClient())
        val fakeRequest = object : io.ktor.client.request.HttpRequest {
            override val call = fakeCall
            override val method = io.ktor.http.HttpMethod.Post
            override val url = io.ktor.http.Url("https://example.supabase.co/rest/v1/rpc/get_my_profile")
            override val attributes = io.ktor.util.Attributes()
            override val content: io.ktor.http.content.OutgoingContent = io.ktor.http.content.TextContent("", io.ktor.http.ContentType.Application.Json)
            override val headers: Headers = Headers.Empty
        }
        val fakeResponse = object : HttpResponse() {
            override val call = fakeCall
            override val status: HttpStatusCode = status
            override val version: HttpProtocolVersion = HttpProtocolVersion.HTTP_1_1
            override val requestTime: GMTDate = GMTDate.START
            override val responseTime: GMTDate = GMTDate.START
            @InternalAPI
            override val rawContent: ByteReadChannel = ByteReadChannel.Empty
            override val headers: Headers = Headers.Empty
            override val coroutineContext: CoroutineContext = testDispatcher
        }
        fakeCall.setRequestAndResponse(fakeRequest, fakeResponse)
        return RestException(
            error = "http_$statusCode",
            description = description,
            response = fakeResponse,
        )
    }

    @InternalAPI
    private fun io.ktor.client.call.HttpClientCall.setRequestAndResponse(
        req: io.ktor.client.request.HttpRequest,
        res: HttpResponse,
    ) {
        val cls = io.ktor.client.call.HttpClientCall::class.java
        cls.getDeclaredField("request").apply { isAccessible = true }.set(this, req)
        cls.getDeclaredField("response").apply { isAccessible = true }.set(this, res)
    }

    private val activeMemberRow = ProfileRow(
        id = "user-1",
        role = "member",
        fullName = "Ali",
        memberId = "M-1",
        isActive = true,
    )

    @Test
    fun unauthorized401ThenSuccessfulRefreshStaysSignedIn() = runTest {
        var rpcCalls = 0
        var refreshCalls = 0

        val result = executeVerifyProfileWithRetry(
            callRpc = {
                rpcCalls++
                if (rpcCalls == 1) throw restException(401, "JWT expired")
                activeMemberRow
            },
            readProfilesTable = { null },
            refreshSession = {
                refreshCalls++
                Result.success(Unit)
            },
            delayMs = {},
        )

        assertEquals(2, rpcCalls)
        assertEquals(1, refreshCalls)
        assertTrue(result is ProfileVerificationResult.Valid)
        assertEquals("user-1", (result as ProfileVerificationResult.Valid).profile.id)
    }

    @Test
    fun unauthorized401ThenRejectedRefreshReturnsInvalid() = runTest {
        var refreshCalls = 0

        val result = executeVerifyProfileWithRetry(
            callRpc = { throw restException(401, "JWT expired") },
            readProfilesTable = { null },
            refreshSession = {
                refreshCalls++
                Result.failure(restException(400, "invalid_grant"))
            },
            delayMs = {},
        )

        assertEquals(1, refreshCalls)
        assertTrue(result is ProfileVerificationResult.Invalid)
        assertEquals(
            SessionEndReason.UNAUTHORIZED_REFRESH_REJECTED,
            (result as ProfileVerificationResult.Invalid).endReason,
        )
    }

    @Test
    fun unauthorized401ThenNetworkErrorRefreshReturnsTransientError() = runTest {
        val result = executeVerifyProfileWithRetry(
            callRpc = { throw restException(401, "JWT expired") },
            readProfilesTable = { null },
            refreshSession = { Result.failure(IOException("offline")) },
            delayMs = {},
        )

        assertTrue(result is ProfileVerificationResult.TransientError)
    }

    @Test
    fun nullRpcProfileFallsBackToProfilesTableAndStaysValid() = runTest {
        var rpcCalls = 0
        var tableCalls = 0
        val delays = mutableListOf<Long>()

        val result = executeVerifyProfileWithRetry(
            callRpc = {
                rpcCalls++
                null
            },
            readProfilesTable = {
                tableCalls++
                activeMemberRow
            },
            refreshSession = { Result.success(Unit) },
            delayMs = { delays.add(it) },
        )

        assertEquals(1, rpcCalls)
        assertEquals(1, tableCalls)
        assertTrue(delays.isEmpty())
        assertTrue(result is ProfileVerificationResult.Valid)
    }

    @Test
    fun nullOnBothAttemptsRetriesAfter2SecondsThenReturnsProfileMissing() = runTest {
        var rpcCalls = 0
        var tableCalls = 0
        val delays = mutableListOf<Long>()

        val result = executeVerifyProfileWithRetry(
            callRpc = {
                rpcCalls++
                null
            },
            readProfilesTable = {
                tableCalls++
                null
            },
            refreshSession = { Result.success(Unit) },
            delayMs = { delays.add(it) },
        )

        assertEquals(2, rpcCalls)
        assertEquals(2, tableCalls)
        assertEquals(listOf(2_000L), delays)
        assertTrue(result is ProfileVerificationResult.Invalid)
        assertEquals(
            SessionEndReason.PROFILE_MISSING,
            (result as ProfileVerificationResult.Invalid).endReason,
        )
    }

    @Test
    fun inactiveAccountReturnsInvalidImmediatelyWithoutRetry() = runTest {
        var rpcCalls = 0
        val delays = mutableListOf<Long>()

        val result = executeVerifyProfileWithRetry(
            callRpc = {
                rpcCalls++
                activeMemberRow.copy(isActive = false)
            },
            readProfilesTable = { null },
            refreshSession = { Result.success(Unit) },
            delayMs = { delays.add(it) },
        )

        assertEquals(1, rpcCalls)
        assertTrue(delays.isEmpty())
        assertTrue(result is ProfileVerificationResult.Invalid)
        assertEquals(
            SessionEndReason.ACCOUNT_INACTIVE,
            (result as ProfileVerificationResult.Invalid).endReason,
        )
    }

    @Test
    fun coldStartTransientErrorEntersReconnectingNotUnauthenticated() = runTest(testDispatcher) {
        val fakeRepo = object : AuthRepository() {
            override suspend fun restoreSessionResult(): SessionRestoreResult =
                SessionRestoreResult.TransientError(IOException("timeout"))
            override suspend fun signOutLocally() = Unit
        }
        val vm = AuthViewModel(
            authRepository = fakeRepo,
            isNetworkAvailable = { false },
            autoStart = false,
        )

        try {
            vm.restoreSession()
            testDispatcher.scheduler.runCurrent()

            assertEquals(AuthSessionState.Reconnecting, vm.sessionState.value)
            assertFalse(vm.sessionEndedBanner.value)
        } finally {
            // Stop the endless 2/5/10/30s backoff timer before TestScope exits.
            vm.onSignInAgainFromReconnecting()
            testDispatcher.scheduler.runCurrent()
        }
    }

    @Test
    fun offlineResumeSkipsReverifyAndKeepsUserSignedIn() = runTest {
        var verifyCalls = 0
        val fakeRepo = object : AuthRepository() {
            override suspend fun restoreSessionResult(): SessionRestoreResult =
                SessionRestoreResult.Authenticated(
                    UserProfile(id = "u1", role = UserRole.MEMBER, fullName = "Ali", memberId = "M-1"),
                )
            override suspend fun verifyActiveSession(): ProfileVerificationResult {
                verifyCalls++
                return ProfileVerificationResult.Invalid("should not run", SessionEndReason.PROFILE_MISSING)
            }
            override suspend fun refreshSessionIfExpiringSoon(thresholdMs: Long): Result<Unit> =
                Result.success(Unit)
            override suspend fun signOutLocally() = Unit
        }
        val vm = AuthViewModel(
            authRepository = fakeRepo,
            isNetworkAvailable = { false },
            autoStart = false,
        )

        vm.restoreSession()
        advanceUntilIdle()
        assertTrue(vm.sessionState.value is AuthSessionState.Authenticated)

        vm.reverifyCurrentSession()
        advanceUntilIdle()
        assertEquals(0, verifyCalls)
        assertTrue(vm.sessionState.value is AuthSessionState.Authenticated)
    }

    @Test
    fun jwtExpiryDecodingAndThresholdCheckWork() {
        val expSeconds = 1_800_000_000L
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"alg":"HS256"}""".toByteArray())
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"exp":$expSeconds}""".toByteArray())
        val token = "$header.$payload.sig"

        val decodedMs = decodeJwtExpiryEpochMs(token)
        assertEquals(expSeconds * 1_000L, decodedMs)
        assertTrue(isAccessTokenExpiringSoon(decodedMs, nowEpochMs = decodedMs!! - 30_000L))
        assertTrue(isAccessTokenExpiringSoon(decodedMs, nowEpochMs = decodedMs + 10_000L))
        assertFalse(isAccessTokenExpiringSoon(decodedMs, nowEpochMs = decodedMs - 120_000L))
    }

    @Test
    fun switchingLoginModeClearsPasswordAndError() {
        val vm = AuthViewModel(
            authRepository = object : AuthRepository() {},
            autoStart = false,
        )
        vm.onPasswordChanged("secret1234")
        vm.submitLogin() // empty identifier triggers error
        assertTrue(vm.formState.value.errorType != null)

        vm.onModeSelected(LoginMode.ADMIN)
        assertEquals(LoginMode.ADMIN, vm.formState.value.mode)
        assertEquals("", vm.formState.value.password)
        assertEquals(null, vm.formState.value.errorType)

        vm.onPasswordChanged("adminPass12")
        vm.onModeSelected(LoginMode.MEMBER)
        assertEquals(LoginMode.MEMBER, vm.formState.value.mode)
        assertEquals("", vm.formState.value.password)
        assertEquals(null, vm.formState.value.errorType)
    }

    @Test
    fun newStringsExistInBothGujaratiAndEnglish() {
        listOf(GujaratiStrings, EnglishStrings).forEach { s ->
            assertTrue(s.sessionReconnectingLabel.isNotBlank())
            assertTrue(s.sessionReconnectingRetryButton.isNotBlank())
            assertTrue(s.sessionReconnectingSignInAgainButton.isNotBlank())
            assertTrue(s.loginAdminSwitchLink.isNotBlank())
            assertTrue(s.loginBackToMemberLink.isNotBlank())
        }
    }
}
