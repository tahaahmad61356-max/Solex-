package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.CountryFlagCatalog
import com.example.core.model.LookupVerificationStatus
import com.example.core.model.NumberLookupResult
import com.example.core.telecom.TelecomMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `verify SOLEX app identity and mandatory telecom fallback messages`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SOLEX", appName)

    assertEquals("Real number service is not activated yet.", TelecomMessages.SERVICE_NOT_ACTIVATED)
    assertEquals("No working numbers currently available.", TelecomMessages.NO_NUMBERS_AVAILABLE)
    assertEquals("No messages received yet.", TelecomMessages.NO_MESSAGES_RECEIVED)
    assertEquals("Owner identity unavailable.", TelecomMessages.OWNER_IDENTITY_UNAVAILABLE)
  }

  @Test
  fun `verify country flag auto detection and normalized E164 lookup defaults`() {
    val ukMatch = CountryFlagCatalog.detectFromPhoneInput("+44 7418 350991")
    assertNotNull(ukMatch)
    assertEquals("GB", ukMatch?.isoCode)
    assertEquals("+44", ukMatch?.dialCode)
    assertEquals("🇬🇧", ukMatch?.flagEmoji)

    val pkMatch = CountryFlagCatalog.detectFromPhoneInput("0092 300 1234567")
    assertNotNull(pkMatch)
    assertEquals("PK", pkMatch?.isoCode)
    assertEquals("+92", pkMatch?.dialCode)
    assertEquals("🇵🇰", pkMatch?.flagEmoji)

    val caMatch = CountryFlagCatalog.detectFromPhoneInput("+14165550199")
    assertEquals("CA", caMatch?.isoCode)

    val defaultLookup = NumberLookupResult(phoneNumber = "+447418350991")
    assertEquals(LookupVerificationStatus.UNAVAILABLE, defaultLookup.verificationStatus)
    assertFalse(defaultLookup.verificationStatus.isVerified)
    assertEquals("Owner identity unavailable.", defaultLookup.unavailableMessage)
    assertTrue(LookupVerificationStatus.VERIFIED_ORGANIZATION.isVerified)
    assertFalse(LookupVerificationStatus.UNVERIFIED_CALLER_NAME.isVerified)
  }
}
