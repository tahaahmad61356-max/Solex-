package com.example.core.telecom

import com.example.core.model.InventoryNumber
import com.example.core.model.LookupVerificationStatus
import com.example.core.model.NumberLookupResult
import com.example.core.model.TelecomProviderType
import com.example.core.network.IdentityConsentRequestDto
import com.example.core.network.InitiateCallRequestDto
import com.example.core.network.NumberPortalResponseDto
import com.example.core.network.ProvisionedNumberDto
import com.example.core.network.PurchaseNumberRequestDto
import com.example.core.network.SendSmsRequestDto
import com.example.core.network.SolexBackendApi
import com.example.core.network.SolexNetworkFactory
import com.google.firebase.auth.FirebaseAuth

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object TelecomMessages {
    const val SERVICE_NOT_ACTIVATED = "Real number service is not activated yet."
    const val NO_NUMBERS_AVAILABLE = "No working numbers currently available."
    const val NO_MESSAGES_RECEIVED = "No messages received yet."
    const val OWNER_IDENTITY_UNAVAILABLE = "Owner identity unavailable."
}

data class TelecomConnectionState(
    val providerConnected: Boolean = false,
    val activeProviderId: String = "",
    val activeProviderName: String = "",
    val statusMessage: String = TelecomMessages.SERVICE_NOT_ACTIVATED
)

data class AvailableInventoryResult(
    val providerConnected: Boolean,
    val message: String,
    val numbers: List<InventoryNumber>
)

data class RealProvisionResult(
    val success: Boolean,
    val number: ProvisionedNumberDto? = null,
    val message: String
)

data class RealCallResult(
    val success: Boolean,
    val providerCallSid: String = "",
    val status: String = "",
    val message: String
)

data class RealSmsResult(
    val success: Boolean,
    val providerMessageSid: String = "",
    val status: String = "",
    val message: String
)

/**
 * Provider-independent telecom gateway communicating strictly with the authenticated SOLEX backend.
 * Never returns simulated phone numbers, simulated SMS, or fabricated calls.
 */
class RemoteTelecomGateway(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun apiFor(baseUrl: String): SolexBackendApi? {
        val trimmed = baseUrl.trim()
        if (trimmed.isBlank() || trimmed == "https://api.solex.local/") {
            return null
        }
        val withTrailingSlash = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        if (withTrailingSlash.toHttpUrlOrNull() == null) {
            return null
        }
        return SolexNetworkFactory.createApi(withTrailingSlash, auth)
    }

    suspend fun fetchProviderStatus(baseUrl: String): TelecomConnectionState {
        val api = apiFor(baseUrl)
            ?: return TelecomConnectionState(
                providerConnected = false,
                statusMessage = TelecomMessages.SERVICE_NOT_ACTIVATED
            )
        return try {
            val res = api.getTelecomStatus()
            val body = res.body()
            if (res.isSuccessful && body != null && body.providerConnected) {
                TelecomConnectionState(
                    providerConnected = true,
                    activeProviderId = body.activeProviderId,
                    activeProviderName = body.activeProviderName,
                    statusMessage = body.message
                )
            } else {
                TelecomConnectionState(
                    providerConnected = false,
                    statusMessage = body?.message ?: TelecomMessages.SERVICE_NOT_ACTIVATED
                )
            }
        } catch (_: Exception) {
            TelecomConnectionState(
                providerConnected = false,
                statusMessage = TelecomMessages.SERVICE_NOT_ACTIVATED
            )
        }
    }

    suspend fun fetchAvailableNumbers(
        baseUrl: String,
        countryIso: String,
        numberType: String = "ALL"
    ): AvailableInventoryResult {
        val api = apiFor(baseUrl)
            ?: return AvailableInventoryResult(
                providerConnected = false,
                message = TelecomMessages.SERVICE_NOT_ACTIVATED,
                numbers = emptyList()
            )
        return try {
            val res = api.getAvailableNumbers(countryIso = countryIso, numberType = numberType)
            val body = res.body()
            if (!res.isSuccessful || body == null || !body.providerConnected) {
                AvailableInventoryResult(
                    providerConnected = false,
                    message = body?.message ?: TelecomMessages.SERVICE_NOT_ACTIVATED,
                    numbers = emptyList()
                )
            } else {
                val mapped = body.numbers.map { dto ->
                    InventoryNumber(
                        id = dto.id,
                        e164Number = dto.e164Number,
                        countryIso = dto.countryIso,
                        countryName = dto.countryName,
                        dialCode = dto.dialCode,
                        countryFlag = dto.countryFlag,
                        cityRegion = dto.cityRegion,
                        numberType = dto.numberType,
                        setupPriceCents = dto.setupPriceCents,
                        monthlyPriceCents = dto.monthlyPriceCents,
                        voiceSupported = dto.voiceSupported,
                        smsSupported = dto.smsSupported,
                        available = dto.available,
                        assignedUserId = "",
                        providerId = dto.providerId,
                        providerNumberSid = dto.providerNumberSid
                    )
                }
                AvailableInventoryResult(
                    providerConnected = true,
                    message = if (mapped.isEmpty()) TelecomMessages.NO_NUMBERS_AVAILABLE else body.message,
                    numbers = mapped
                )
            }
        } catch (_: Exception) {
            AvailableInventoryResult(
                providerConnected = false,
                message = TelecomMessages.SERVICE_NOT_ACTIVATED,
                numbers = emptyList()
            )
        }
    }

    suspend fun provisionNumber(baseUrl: String, item: InventoryNumber): RealProvisionResult {
        val api = apiFor(baseUrl)
            ?: return RealProvisionResult(success = false, message = TelecomMessages.SERVICE_NOT_ACTIVATED)
        return try {
            val res = api.purchaseNumber(
                PurchaseNumberRequestDto(
                    e164Number = item.e164Number,
                    countryIso = item.countryIso,
                    numberType = item.numberType,
                    monthlyPriceCents = item.monthlyPriceCents,
                    providerId = item.providerId
                )
            )
            val body = res.body()
            if (res.isSuccessful && body != null && body.number.providerNumberSid.isNotBlank()) {
                RealProvisionResult(
                    success = true,
                    number = body.number,
                    message = "Activated ${body.number.e164Number} via ${body.number.providerId}"
                )
            } else {
                RealProvisionResult(
                    success = false,
                    message = TelecomMessages.SERVICE_NOT_ACTIVATED
                )
            }
        } catch (e: Exception) {
            RealProvisionResult(
                success = false,
                message = e.localizedMessage ?: TelecomMessages.SERVICE_NOT_ACTIVATED
            )
        }
    }

    suspend fun fetchNumberPortal(baseUrl: String, numberId: String): NumberPortalResponseDto? {
        val api = apiFor(baseUrl) ?: return null
        return try {
            val res = api.getNumberPortal(numberId)
            if (res.isSuccessful) res.body() else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun markPortalRead(baseUrl: String, numberId: String) {
        val api = apiFor(baseUrl) ?: return
        try {
            api.markNumberMessagesRead(numberId)
        } catch (_: Exception) {
        }
    }

    suspend fun renewNumber(baseUrl: String, numberId: String): ProvisionedNumberDto? {
        val api = apiFor(baseUrl) ?: return null
        return try {
            val res = api.renewNumber(numberId)
            if (res.isSuccessful) res.body()?.number else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun releaseNumber(baseUrl: String, numberId: String): Boolean {
        val api = apiFor(baseUrl) ?: return false
        return try {
            api.releaseNumber(numberId).isSuccessful
        } catch (_: Exception) {
            false
        }
    }

    suspend fun sendSms(baseUrl: String, numberId: String, toNumber: String, bodyText: String): RealSmsResult {
        val api = apiFor(baseUrl)
            ?: return RealSmsResult(success = false, message = TelecomMessages.SERVICE_NOT_ACTIVATED)
        return try {
            val res = api.sendSms(SendSmsRequestDto(numberId = numberId, toNumber = toNumber, body = bodyText))
            val msg = res.body()?.message
            if (res.isSuccessful && msg != null) {
                RealSmsResult(
                    success = true,
                    providerMessageSid = msg.providerMessageSid,
                    status = msg.deliveryStatus,
                    message = "SMS sent via ${msg.deliveryStatus}"
                )
            } else {
                RealSmsResult(success = false, message = TelecomMessages.SERVICE_NOT_ACTIVATED)
            }
        } catch (e: Exception) {
            RealSmsResult(success = false, message = e.localizedMessage ?: TelecomMessages.SERVICE_NOT_ACTIVATED)
        }
    }

    suspend fun initiateCall(
        baseUrl: String,
        numberId: String,
        toNumber: String,
        contactName: String
    ): RealCallResult {
        val api = apiFor(baseUrl)
            ?: return RealCallResult(success = false, message = TelecomMessages.SERVICE_NOT_ACTIVATED)
        return try {
            val res = api.initiateCall(
                InitiateCallRequestDto(numberId = numberId, toNumber = toNumber, contactName = contactName)
            )
            val call = res.body()?.call
            if (res.isSuccessful && call != null) {
                RealCallResult(
                    success = true,
                    providerCallSid = call.providerCallSid,
                    status = call.status,
                    message = "Call initiated (${call.status})"
                )
            } else {
                RealCallResult(success = false, message = TelecomMessages.SERVICE_NOT_ACTIVATED)
            }
        } catch (e: Exception) {
            RealCallResult(success = false, message = e.localizedMessage ?: TelecomMessages.SERVICE_NOT_ACTIVATED)
        }
    }

    suspend fun lookupPhoneIdentity(baseUrl: String, phoneNumber: String): NumberLookupResult? {
        val api = apiFor(baseUrl) ?: return null
        return try {
            val res = api.lookupPhoneNumber(phoneNumber)
            val dto = res.body()
            if (!res.isSuccessful || dto == null) return null
            val status = LookupVerificationStatus.entries.firstOrNull {
                it.name == dto.verificationStatus
            } ?: LookupVerificationStatus.UNAVAILABLE

            NumberLookupResult(
                phoneNumber = dto.phoneNumber.ifBlank { phoneNumber },
                countryIso = dto.countryIso,
                countryName = dto.countryName.ifBlank { "Unknown Region" },
                dialCode = dto.dialCode,
                countryFlag = dto.countryFlag.ifBlank { "🌐" },
                isSolexNumber = dto.isSolexNumber,
                verifiedBusinessName = dto.verifiedBusinessName,
                publicCallerIdentity = dto.publicCallerIdentity,
                consentedProfileName = dto.consentedProfileName,
                solexDisplayName = dto.solexDisplayName,
                carrierName = dto.carrierName,
                lineType = dto.lineType,
                verificationStatus = status,
                identitySource = dto.identitySource.ifBlank { "None available" },
                unavailableMessage = dto.displayMessage.ifBlank { TelecomMessages.OWNER_IDENTITY_UNAVAILABLE },
                privacyNotice = dto.privacyNotice.ifBlank {
                    "SOLEX queries only consented profiles and lawful public caller directories. Private SIM or government records are never accessed."
                }
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun syncIdentityConsent(
        baseUrl: String,
        shareIdentityWithConsent: Boolean,
        displayName: String
    ): Boolean {
        val api = apiFor(baseUrl) ?: return false
        return try {
            api.updateIdentityConsent(
                IdentityConsentRequestDto(
                    shareIdentityWithConsent = shareIdentityWithConsent,
                    displayName = displayName
                )
            ).isSuccessful
        } catch (_: Exception) {
            false
        }
    }

    fun supportedProviders(): List<TelecomProviderType> = TelecomProviderType.entries
}
