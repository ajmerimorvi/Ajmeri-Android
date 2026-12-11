package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.core.config.SupabaseClientProvider
import com.example.core.config.formatCleanSupabaseError
import com.example.feature.more.TrustFundSummary
import com.example.feature.more.TrustProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Ajmeri Community", appName)
  }

  @Test
  fun `main activity launches without crashing`() {
    composeTestRule.waitForIdle()
  }

  @Test
  fun `trust models decode decimal strings nulls and unknown keys safely`() {
    val profileJson = """
      {"name_en":"Ajmeri Trust","address_gu":"મોરબી, ગુજરાત","address_en":"Morbi, Gujarat","pan_last4":"1234","unknown_col":"ignored"}
    """.trimIndent()
    val profile = SupabaseClientProvider.appJson.decodeFromString<TrustProfile>(profileJson)
    assertEquals("Ajmeri Trust", profile.nameEn)
    assertEquals("મોરબી, ગુજરાત", profile.addressGu)
    assertEquals("Morbi, Gujarat", profile.addressEn)
    assertNull(profile.reg12aNo)

    val fundJson = """
      {
        "fund_id": 42,
        "code": "EDU",
        "name_en": "Education Fund",
        "balance": "125000.50",
        "fy_credits": 50000,
        "fy_debits": null,
        "annual_target": "",
        "extra_field": true
      }
    """.trimIndent()
    val fund = SupabaseClientProvider.appJson.decodeFromString<TrustFundSummary>(fundJson)
    assertEquals("42", fund.fundId)
    assertEquals(125000.50, fund.balance!!, 0.001)
    assertEquals(50000.0, fund.fyCredits!!, 0.001)
    assertNull(fund.fyDebits)
    assertNull(fund.annualTarget)
  }

  @Test
  fun `clean error formatter strips urls headers tokens and keeps postgrest fields`() {
    val rawError = RuntimeException(
      """
      {"message":"permission denied for view v_trust_fund_summary","code":"42501","details":"RLS policy blocked","hint":"Check grants"}
      URL: https://secret-project.supabase.co/rest/v1/v_trust_fund_summary?select=*
      Headers: [Authorization=[Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.payload.sig], apikey=[eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.anon.sig]]
      Http Method: GET
      """.trimIndent(),
    )
    val formatted = formatCleanSupabaseError(rawError)
    assertTrue(formatted.contains("permission denied for view v_trust_fund_summary"))
    assertTrue(formatted.contains("Code: 42501"))
    assertTrue(formatted.contains("Details: RLS policy blocked"))
    assertTrue(formatted.contains("Hint: Check grants"))
    assertFalse(formatted.contains("https://"))
    assertFalse(formatted.contains("Authorization"))
    assertFalse(formatted.contains("apikey"))
    assertFalse(formatted.contains("eyJhbGci"))
  }
}
