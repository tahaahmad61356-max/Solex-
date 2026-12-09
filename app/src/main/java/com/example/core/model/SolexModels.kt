package com.example.core.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "customer",
    val accountStatus: String = "ACTIVE",
    val kycStatus: String = "UNVERIFIED",
    val walletBalanceCents: Long = 0L,
    val currency: String = "USD",
    val subscriptionTier: String = "FREE",
    val billingCycle: String = "MONTHLY",
    val subscriptionStatus: String = "ACTIVE",
    val activeNumberId: String = "",
    val activeNumberE164: String = "",
    val preferredCountryIso: String = "GB",
    val preferredProviderId: String = "TWILIO",
    val smsNotificationsEnabled: Boolean = true,
    val callNotificationsEnabled: Boolean = true,
    val languageCode: String = "en",
    val shareIdentityWithConsent: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "email" to email,
        "displayName" to displayName,
        "role" to role,
        "accountStatus" to accountStatus,
        "kycStatus" to kycStatus,
        "walletBalanceCents" to walletBalanceCents,
        "currency" to currency,
        "subscriptionTier" to subscriptionTier,
        "billingCycle" to billingCycle,
        "subscriptionStatus" to subscriptionStatus,
        "activeNumberId" to activeNumberId,
        "activeNumberE164" to activeNumberE164,
        "preferredCountryIso" to preferredCountryIso,
        "preferredProviderId" to preferredProviderId,
        "smsNotificationsEnabled" to smsNotificationsEnabled,
        "callNotificationsEnabled" to callNotificationsEnabled,
        "languageCode" to languageCode,
        "shareIdentityWithConsent" to shareIdentityWithConsent,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VirtualNumber(
    @DocumentId val id: String = "",
    val userId: String = "",
    val e164Number: String = "",
    val countryIso: String = "GB",
    val countryName: String = "United Kingdom",
    val dialCode: String = "+44",
    val countryFlag: String = "🇬🇧",
    val numberType: String = "MOBILE",
    val monthlyPriceCents: Long = 499L,
    val status: String = "ACTIVE",
    val providerId: String = "TWILIO",
    val providerNumberSid: String = "",
    val forwardingEnabled: Boolean = false,
    val forwardingNumber: String = "",
    val smsEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val voicemailEnabled: Boolean = false,
    val activatedAtIso: String = "",
    val expiresAtIso: String = "",
    val renewalDateLabel: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isGenuineProviderIssued(): Boolean =
        providerId in setOf("TWILIO", "TELNYX", "VONAGE") && providerNumberSid.isNotBlank() && e164Number.isNotBlank()

    fun resolvedFlag(): String = countryFlag.ifBlank { CountryFlagCatalog.flagForIso(countryIso) }

    fun resolvedDialCode(): String = dialCode.ifBlank { CountryFlagCatalog.dialCodeForIso(countryIso) }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "e164Number" to e164Number,
        "countryIso" to countryIso,
        "countryName" to countryName,
        "dialCode" to dialCode,
        "countryFlag" to countryFlag,
        "numberType" to numberType,
        "monthlyPriceCents" to monthlyPriceCents,
        "status" to status,
        "providerId" to providerId,
        "providerNumberSid" to providerNumberSid,
        "forwardingEnabled" to forwardingEnabled,
        "forwardingNumber" to forwardingNumber,
        "smsEnabled" to smsEnabled,
        "voiceEnabled" to voiceEnabled,
        "voicemailEnabled" to voicemailEnabled,
        "activatedAtIso" to activatedAtIso,
        "expiresAtIso" to expiresAtIso,
        "renewalDateLabel" to renewalDateLabel,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numberId: String = "",
    val virtualNumber: String = "",
    val remoteNumber: String = "",
    val contactName: String = "",
    val direction: String = "OUTGOING",
    val status: String = "COMPLETED",
    val durationSeconds: Long = 0L,
    val costCents: Long = 0L,
    val providerId: String = "TWILIO",
    val providerCallSid: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "numberId" to numberId,
        "virtualNumber" to virtualNumber,
        "remoteNumber" to remoteNumber,
        "contactName" to contactName,
        "direction" to direction,
        "status" to status,
        "durationSeconds" to durationSeconds,
        "costCents" to costCents,
        "providerId" to providerId,
        "providerCallSid" to providerCallSid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SmsConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numberId: String = "",
    val virtualNumber: String = "",
    val remoteNumber: String = "",
    val contactName: String = "",
    val lastMessage: String = "",
    val unreadCount: Long = 0L,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "numberId" to numberId,
        "virtualNumber" to virtualNumber,
        "remoteNumber" to remoteNumber,
        "contactName" to contactName,
        "lastMessage" to lastMessage,
        "unreadCount" to unreadCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SmsMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numberId: String = "",
    val conversationId: String = "",
    val virtualNumber: String = "",
    val remoteNumber: String = "",
    val senderName: String = "",
    val direction: String = "INBOUND",
    val body: String = "",
    val otpCode: String = "",
    val deliveryStatus: String = "RECEIVED",
    val providerMessageSid: String = "",
    val unread: Boolean = false,
    val costCents: Long = 0L,
    val receivedAtIso: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "numberId" to numberId,
        "conversationId" to conversationId,
        "virtualNumber" to virtualNumber,
        "remoteNumber" to remoteNumber,
        "senderName" to senderName,
        "direction" to direction,
        "body" to body,
        "otpCode" to otpCode,
        "deliveryStatus" to deliveryStatus,
        "providerMessageSid" to providerMessageSid,
        "unread" to unread,
        "costCents" to costCents,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "TOP_UP",
    val amountCents: Long = 0L,
    val description: String = "",
    val status: String = "COMPLETED",
    val referenceId: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "txType" to txType,
        "amountCents" to amountCents,
        "description" to description,
        "status" to status,
        "referenceId" to referenceId,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val unread: Boolean = true,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title,
        "body" to body,
        "category" to category,
        "unread" to unread,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val category: String = "NUMBERS",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "subject" to subject,
        "category" to category,
        "message" to message,
        "status" to status,
        "adminReply" to adminReply,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CountryConfig(
    @DocumentId val id: String = "",
    val isoCode: String = "GB",
    val name: String = "United Kingdom",
    val dialCode: String = "+44",
    val flagEmoji: String = "🇬🇧",
    val enabled: Boolean = true,
    val voiceSupported: Boolean = true,
    val smsSupported: Boolean = true,
    val regulatoryStatus: String = "LAUNCH_MARKET_APPROVED",
    val complianceSummary: String = "",
    val emergencyDisclaimer: String = "Virtual numbers do not support emergency calling (999/911/112).",
    val thirdPartyDisclaimer: String = "Third-party OTP or app verification acceptance depends on the originating service's policy.",
    val callRatePerMinCents: Long = 4L,
    val smsRateCents: Long = 2L,
    val monthlyBasePriceCents: Long = 499L,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "isoCode" to isoCode,
        "name" to name,
        "dialCode" to dialCode,
        "flagEmoji" to flagEmoji,
        "enabled" to enabled,
        "voiceSupported" to voiceSupported,
        "smsSupported" to smsSupported,
        "regulatoryStatus" to regulatoryStatus,
        "complianceSummary" to complianceSummary,
        "emergencyDisclaimer" to emergencyDisclaimer,
        "thirdPartyDisclaimer" to thirdPartyDisclaimer,
        "callRatePerMinCents" to callRatePerMinCents,
        "smsRateCents" to smsRateCents,
        "monthlyBasePriceCents" to monthlyBasePriceCents,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class InventoryNumber(
    @DocumentId val id: String = "",
    val e164Number: String = "",
    val countryIso: String = "GB",
    val countryName: String = "United Kingdom",
    val dialCode: String = "+44",
    val countryFlag: String = "🇬🇧",
    val cityRegion: String = "",
    val numberType: String = "MOBILE",
    val setupPriceCents: Long = 199L,
    val monthlyPriceCents: Long = 499L,
    val voiceSupported: Boolean = true,
    val smsSupported: Boolean = true,
    val available: Boolean = true,
    val assignedUserId: String = "",
    val providerId: String = "TWILIO",
    val providerNumberSid: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedFlag(): String = countryFlag.ifBlank { CountryFlagCatalog.flagForIso(countryIso) }

    fun toCreateMap(): Map<String, Any> = mapOf(
        "e164Number" to e164Number,
        "countryIso" to countryIso,
        "countryName" to countryName,
        "dialCode" to dialCode,
        "countryFlag" to countryFlag,
        "cityRegion" to cityRegion,
        "numberType" to numberType,
        "setupPriceCents" to setupPriceCents,
        "monthlyPriceCents" to monthlyPriceCents,
        "voiceSupported" to voiceSupported,
        "smsSupported" to smsSupported,
        "available" to available,
        "assignedUserId" to assignedUserId,
        "providerId" to providerId,
        "providerNumberSid" to providerNumberSid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val tier: String = "FREE",
    val name: String = "SOLEX Standard",
    val tagline: String = "Single-line virtual telecom with pay-as-you-go carrier usage",
    val monthlyPriceCents: Long = 0L,
    val annualPriceCents: Long = 0L,
    val includedMinutes: Long = 0L,
    val includedSms: Long = 0L,
    val maxNumbers: Long = 1L,
    val features: List<String> = emptyList(),
    val active: Boolean = true,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "tier" to tier,
        "name" to name,
        "tagline" to tagline,
        "monthlyPriceCents" to monthlyPriceCents,
        "annualPriceCents" to annualPriceCents,
        "includedMinutes" to includedMinutes,
        "includedSms" to includedSms,
        "maxNumbers" to maxNumbers,
        "features" to features,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetPath: String = "",
    val summary: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "actorUid" to actorUid,
        "actorEmail" to actorEmail,
        "action" to action,
        "targetPath" to targetPath,
        "summary" to summary,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class NumberDirectoryEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val e164Number: String = "",
    val countryIso: String = "GB",
    val countryName: String = "United Kingdom",
    val dialCode: String = "+44",
    val countryFlag: String = "🇬🇧",
    val displayName: String = "",
    val organizationName: String = "",
    val verifiedBusiness: Boolean = false,
    val consentGranted: Boolean = false,
    val identitySource: String = "SOLEX Consented Account Directory",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerUid" to ownerUid,
        "e164Number" to e164Number,
        "countryIso" to countryIso,
        "countryName" to countryName,
        "dialCode" to dialCode,
        "countryFlag" to countryFlag,
        "displayName" to displayName,
        "organizationName" to organizationName,
        "verifiedBusiness" to verifiedBusiness,
        "consentGranted" to consentGranted,
        "identitySource" to identitySource,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class LookupVerificationStatus(val label: String, val isVerified: Boolean) {
    VERIFIED_ORGANIZATION("Verified Business / Organization", true),
    CONSENTED_SOLEX_PROFILE("Verified SOLEX Consent Profile", true),
    AUTHORIZED_SOLEX_HOLDER("Authorized SOLEX Account Access", true),
    UNVERIFIED_CALLER_NAME("Unverified Caller-Name (CNAM)", false),
    UNAVAILABLE("Unavailable", false)
}

data class NumberLookupResult(
    val phoneNumber: String,
    val countryIso: String = "",
    val countryName: String = "Unknown Region",
    val dialCode: String = "",
    val countryFlag: String = "🌐",
    val isSolexNumber: Boolean = false,
    val verifiedBusinessName: String = "",
    val publicCallerIdentity: String = "",
    val consentedProfileName: String = "",
    val solexDisplayName: String = "",
    val carrierName: String = "",
    val lineType: String = "",
    val verificationStatus: LookupVerificationStatus = LookupVerificationStatus.UNAVAILABLE,
    val identitySource: String = "None available",
    val unavailableMessage: String = "Owner identity unavailable.",
    val privacyNotice: String = "SOLEX queries only consented SOLEX profiles and lawful public caller-name directories. Private SIM registration and government databases are never accessed."
)

enum class TelecomProviderType(val displayName: String) {
    TWILIO("Twilio Programmable Voice & SMS"),
    TELNYX("Telnyx Global SIP & Messaging"),
    VONAGE("Vonage Communications API")
}

data class CountryPrefixMatch(
    val isoCode: String,
    val name: String,
    val dialCode: String,
    val flagEmoji: String
)

object CountryFlagCatalog {
    private val prefixList = listOf(
        CountryPrefixMatch("GB", "United Kingdom", "+44", "🇬🇧"),
        CountryPrefixMatch("US", "United States / North America", "+1", "🇺🇸"),
        CountryPrefixMatch("PK", "Pakistan", "+92", "🇵🇰"),
        CountryPrefixMatch("AE", "United Arab Emirates", "+971", "🇦🇪"),
        CountryPrefixMatch("SA", "Saudi Arabia", "+966", "🇸🇦"),
        CountryPrefixMatch("QA", "Qatar", "+974", "🇶🇦"),
        CountryPrefixMatch("KW", "Kuwait", "+965", "🇰🇼"),
        CountryPrefixMatch("BH", "Bahrain", "+973", "🇧🇭"),
        CountryPrefixMatch("IN", "India", "+91", "🇮🇳"),
        CountryPrefixMatch("DE", "Germany", "+49", "🇩🇪"),
        CountryPrefixMatch("FR", "France", "+33", "🇫🇷"),
        CountryPrefixMatch("AU", "Australia", "+61", "🇦🇺"),
        CountryPrefixMatch("SG", "Singapore", "+65", "🇸🇬"),
        CountryPrefixMatch("ES", "Spain", "+34", "🇪🇸"),
        CountryPrefixMatch("IT", "Italy", "+39", "🇮🇹"),
        CountryPrefixMatch("NL", "Netherlands", "+31", "🇳🇱"),
        CountryPrefixMatch("SE", "Sweden", "+46", "🇸🇪"),
        CountryPrefixMatch("CH", "Switzerland", "+41", "🇨🇭"),
        CountryPrefixMatch("IE", "Ireland", "+353", "🇮🇪"),
        CountryPrefixMatch("JP", "Japan", "+81", "🇯🇵"),
        CountryPrefixMatch("CN", "China", "+86", "🇨🇳"),
        CountryPrefixMatch("TR", "Turkey", "+90", "🇹🇷"),
        CountryPrefixMatch("EG", "Egypt", "+20", "🇪🇬"),
        CountryPrefixMatch("NG", "Nigeria", "+234", "🇳🇬"),
        CountryPrefixMatch("ZA", "South Africa", "+27", "🇿🇦"),
        CountryPrefixMatch("BR", "Brazil", "+55", "🇧🇷"),
        CountryPrefixMatch("MX", "Mexico", "+52", "🇲🇽"),
        CountryPrefixMatch("MY", "Malaysia", "+60", "🇲🇾"),
        CountryPrefixMatch("ID", "Indonesia", "+62", "🇮🇩"),
        CountryPrefixMatch("PH", "Philippines", "+63", "🇵🇭"),
        CountryPrefixMatch("BD", "Bangladesh", "+880", "🇧🇩"),
        CountryPrefixMatch("LK", "Sri Lanka", "+94", "🇱🇰"),
        CountryPrefixMatch("NZ", "New Zealand", "+64", "🇳🇿"),
        CountryPrefixMatch("PL", "Poland", "+48", "🇵🇱"),
        CountryPrefixMatch("PT", "Portugal", "+351", "🇵🇹"),
        CountryPrefixMatch("BE", "Belgium", "+32", "🇧🇪"),
        CountryPrefixMatch("AT", "Austria", "+43", "🇦🇹")
    ).sortedByDescending { it.dialCode.length }

    private val canadianNpas = setOf(
        "204", "226", "236", "249", "250", "289", "306", "343", "365", "403",
        "416", "418", "431", "437", "438", "450", "506", "514", "519", "548",
        "579", "581", "587", "604", "613", "639", "647", "672", "705", "709",
        "778", "780", "782", "807", "819", "825", "867", "873", "902", "905"
    )

    private val dialCodes = prefixList.associate { it.isoCode to it.dialCode } + mapOf("CA" to "+1")

    fun flagForIso(isoCode: String): String {
        val clean = isoCode.trim().uppercase()
        if (clean.length != 2 || !clean.all { it in 'A'..'Z' }) return "🌐"
        val first = Character.codePointAt(clean, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(clean, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun dialCodeForIso(isoCode: String): String =
        dialCodes[isoCode.trim().uppercase()] ?: "+44"

    fun normalizePhoneInput(rawInput: String): String {
        var cleaned = rawInput.trim().replace(Regex("[\\s\\-().]"), "")
        if (cleaned.isEmpty()) return ""
        if (cleaned.startsWith("00")) {
            cleaned = "+${cleaned.drop(2)}"
        } else if (!cleaned.startsWith("+") && cleaned.all { it.isDigit() }) {
            cleaned = "+$cleaned"
        }
        val filtered = cleaned.filter { it == '+' || it.isDigit() }
        return if (filtered.startsWith("+")) filtered else "+$filtered"
    }

    fun detectFromPhoneInput(rawInput: String): CountryPrefixMatch? {
        val normalized = normalizePhoneInput(rawInput)
        if (normalized.length < 2) return null
        val match = prefixList.firstOrNull { normalized.startsWith(it.dialCode) } ?: return null
        if (match.dialCode == "+1" && normalized.length >= 5) {
            val npa = normalized.substring(2, 5)
            if (npa in canadianNpas) {
                return CountryPrefixMatch("CA", "Canada", "+1", "🇨🇦")
            }
        }
        return match
    }
}
