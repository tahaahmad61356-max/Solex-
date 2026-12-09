package com.example.core.database

import com.example.core.model.CountryConfig
import com.example.core.model.SubscriptionPlan

/**
 * Regulatory country rules and subscription plan definitions only.
 * Virtual numbers are NEVER seeded or fabricated locally—every number comes exclusively from
 * the authenticated SOLEX telecom backend connected to licensed carriers (Twilio / Telnyx / Vonage).
 */
object SeedCatalogData {

    val defaultCountries: List<Pair<String, CountryConfig>> = listOf(
        "GB" to CountryConfig(
            id = "GB",
            isoCode = "GB",
            name = "United Kingdom",
            dialCode = "+44",
            flagEmoji = "🇬🇧",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "LAUNCH_MARKET_APPROVED",
            complianceSummary = "Primary SOLEX rollout market. Genuine UK (+44) numbers are retrieved live from the connected telecom provider with Ofcom CLI compliance.",
            callRatePerMinCents = 4L,
            smsRateCents = 2L,
            monthlyBasePriceCents = 499L
        ),
        "US" to CountryConfig(
            id = "US",
            isoCode = "US",
            name = "United States",
            dialCode = "+1",
            flagEmoji = "🇺🇸",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "CARRIER_COMPLIANCE_REQUIRED",
            complianceSummary = "A2P 10DLC & STIR/SHAKEN carrier verification applies to live US (+1) numbers.",
            callRatePerMinCents = 3L,
            smsRateCents = 2L,
            monthlyBasePriceCents = 399L
        ),
        "PK" to CountryConfig(
            id = "PK",
            isoCode = "PK",
            name = "Pakistan",
            dialCode = "+92",
            flagEmoji = "🇵🇰",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "CARRIER_COMPLIANCE_REQUIRED",
            complianceSummary = "Genuine Pakistan (+92) virtual numbers depend on active licensed carrier inventory and PTA rules.",
            callRatePerMinCents = 9L,
            smsRateCents = 5L,
            monthlyBasePriceCents = 899L
        ),
        "CA" to CountryConfig(
            id = "CA",
            isoCode = "CA",
            name = "Canada",
            dialCode = "+1",
            flagEmoji = "🇨🇦",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "CARRIER_COMPLIANCE_REQUIRED",
            complianceSummary = "CRTC telecom compliance checks required for Canadian (+1) lines.",
            callRatePerMinCents = 4L,
            smsRateCents = 2L,
            monthlyBasePriceCents = 449L
        ),
        "DE" to CountryConfig(
            id = "DE",
            isoCode = "DE",
            name = "Germany",
            dialCode = "+49",
            flagEmoji = "🇩🇪",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "KYC_ADDRESS_REQUIRED",
            complianceSummary = "Bundesnetzagentur rules require verified local German street address for live provisioning.",
            callRatePerMinCents = 6L,
            smsRateCents = 4L,
            monthlyBasePriceCents = 699L
        ),
        "FR" to CountryConfig(
            id = "FR",
            isoCode = "FR",
            name = "France",
            dialCode = "+33",
            flagEmoji = "🇫🇷",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "KYC_ID_REQUIRED",
            complianceSummary = "ARCEP identity verification required prior to live French number assignment.",
            callRatePerMinCents = 6L,
            smsRateCents = 4L,
            monthlyBasePriceCents = 649L
        ),
        "AE" to CountryConfig(
            id = "AE",
            isoCode = "AE",
            name = "United Arab Emirates",
            dialCode = "+971",
            flagEmoji = "🇦🇪",
            enabled = false,
            voiceSupported = true,
            smsSupported = false,
            regulatoryStatus = "PENDING_REGULATORY_APPROVAL",
            complianceSummary = "TDRA licensing & enterprise registration pending. Disabled until carrier compliance sign-off.",
            callRatePerMinCents = 14L,
            smsRateCents = 8L,
            monthlyBasePriceCents = 1499L
        ),
        "SG" to CountryConfig(
            id = "SG",
            isoCode = "SG",
            name = "Singapore",
            dialCode = "+65",
            flagEmoji = "🇸🇬",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "CARRIER_KYC_REQUIRED",
            complianceSummary = "IMDA sender-ID registration required for commercial Singapore messaging.",
            callRatePerMinCents = 5L,
            smsRateCents = 3L,
            monthlyBasePriceCents = 799L
        ),
        "AU" to CountryConfig(
            id = "AU",
            isoCode = "AU",
            name = "Australia",
            dialCode = "+61",
            flagEmoji = "🇦🇺",
            enabled = true,
            voiceSupported = true,
            smsSupported = true,
            regulatoryStatus = "CARRIER_KYC_REQUIRED",
            complianceSummary = "ACMA KYC identity validation required for live Australian mobile & geographic numbers.",
            callRatePerMinCents = 5L,
            smsRateCents = 3L,
            monthlyBasePriceCents = 599L
        )
    )

    val defaultPlans: List<Pair<String, SubscriptionPlan>> = listOf(
        "plan_free" to SubscriptionPlan(
            id = "plan_free",
            tier = "FREE",
            name = "SOLEX Standard",
            tagline = "Single real virtual line with pay-as-you-go carrier usage billing",
            monthlyPriceCents = 0L,
            annualPriceCents = 0L,
            includedMinutes = 0L,
            includedSms = 0L,
            maxNumbers = 1L,
            features = listOf(
                "1 active real virtual number",
                "Individual Number Profile & OTP Portal",
                "Webhook-delivered real SMS inbox",
                "Standard call history & carrier billing",
                "Ticket & compliance support"
            ),
            active = true
        ),
        "plan_premium" to SubscriptionPlan(
            id = "plan_premium",
            tier = "PREMIUM",
            name = "SOLEX Global Pro",
            tagline = "Multi-country real numbers, priority webhook routing & voice forwarding",
            monthlyPriceCents = 1499L,
            annualPriceCents = 14900L,
            includedMinutes = 500L,
            includedSms = 1000L,
            maxNumbers = 10L,
            features = listOf(
                "Up to 10 global virtual numbers",
                "500 voice minutes & 1,000 SMS allowance",
                "Call forwarding & smart voicemail",
                "Multi-carrier failover (Twilio / Telnyx)",
                "Priority 24/7 telecom support"
            ),
            active = true
        )
    )
}
