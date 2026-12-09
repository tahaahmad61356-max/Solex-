package com.example.core.network

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.squareup.moshi.JsonClass
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class BackendHealthResponse(
    val status: String = "ok",
    val service: String = "solex-telecom-api",
    val version: String = "2.0.0",
    val providerConnected: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ProviderStatusItemDto(
    val providerId: String = "",
    val displayName: String = "",
    val configured: Boolean = false,
    val message: String = ""
)

@JsonClass(generateAdapter = true)
data class TelecomStatusResponseDto(
    val providerConnected: Boolean = false,
    val activeProviderId: String = "",
    val activeProviderName: String = "",
    val message: String = "Real number service is not activated yet.",
    val providers: List<ProviderStatusItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AvailableNumberDto(
    val id: String = "",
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
    val providerId: String = "TWILIO",
    val providerNumberSid: String = ""
)

@JsonClass(generateAdapter = true)
data class AvailableNumbersResponseDto(
    val providerConnected: Boolean = false,
    val providerId: String = "",
    val message: String = "Real number service is not activated yet.",
    val numbers: List<AvailableNumberDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PurchaseNumberRequestDto(
    val e164Number: String,
    val countryIso: String,
    val numberType: String,
    val monthlyPriceCents: Long,
    val providerId: String
)

@JsonClass(generateAdapter = true)
data class ProvisionedNumberDto(
    val numberId: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userDisplayName: String = "",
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
    val smsEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val activatedAtIso: String = "",
    val expiresAtIso: String = "",
    val renewalDateLabel: String = "",
    val unreadCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class ProvisionNumberResponseDto(
    val number: ProvisionedNumberDto
)

@JsonClass(generateAdapter = true)
data class MyNumbersResponseDto(
    val numbers: List<ProvisionedNumberDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PortalSmsMessageDto(
    val messageId: String = "",
    val numberId: String = "",
    val userId: String = "",
    val virtualNumber: String = "",
    val remoteNumber: String = "",
    val senderName: String = "",
    val direction: String = "INBOUND",
    val body: String = "",
    val otpCode: String = "",
    val deliveryStatus: String = "RECEIVED",
    val providerMessageSid: String = "",
    val unread: Boolean = false,
    val receivedAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class PortalCallRecordDto(
    val callId: String = "",
    val numberId: String = "",
    val userId: String = "",
    val virtualNumber: String = "",
    val remoteNumber: String = "",
    val contactName: String = "",
    val direction: String = "INCOMING",
    val status: String = "RINGING",
    val durationSeconds: Long = 0L,
    val providerId: String = "TWILIO",
    val providerCallSid: String = "",
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class NumberPortalResponseDto(
    val number: ProvisionedNumberDto,
    val unreadCount: Int = 0,
    val messages: List<PortalSmsMessageDto> = emptyList(),
    val otpMessages: List<PortalSmsMessageDto> = emptyList(),
    val calls: List<PortalCallRecordDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SendSmsRequestDto(
    val numberId: String,
    val toNumber: String,
    val body: String
)

@JsonClass(generateAdapter = true)
data class SendSmsResponseDto(
    val message: PortalSmsMessageDto
)

@JsonClass(generateAdapter = true)
data class InitiateCallRequestDto(
    val numberId: String,
    val toNumber: String,
    val contactName: String = ""
)

@JsonClass(generateAdapter = true)
data class InitiateCallResponseDto(
    val call: PortalCallRecordDto
)

@JsonClass(generateAdapter = true)
data class IdentityConsentRequestDto(
    val shareIdentityWithConsent: Boolean,
    val displayName: String = ""
)

@JsonClass(generateAdapter = true)
data class IdentityConsentResponseDto(
    val updatedCount: Int = 0,
    val shareIdentityWithConsent: Boolean = false
)

@JsonClass(generateAdapter = true)
data class NumberLookupResponseDto(
    val phoneNumber: String = "",
    val countryIso: String = "",
    val countryName: String = "",
    val dialCode: String = "",
    val countryFlag: String = "🌐",
    val isSolexNumber: Boolean = false,
    val verifiedBusinessName: String = "",
    val publicCallerIdentity: String = "",
    val consentedProfileName: String = "",
    val solexDisplayName: String = "",
    val carrierName: String = "",
    val lineType: String = "",
    val verificationStatus: String = "UNAVAILABLE",
    val verificationLabel: String = "Unavailable",
    val isIdentityVerified: Boolean = false,
    val identitySource: String = "None available",
    val displayMessage: String = "Owner identity unavailable.",
    val privacyNotice: String = ""
)

/**
 * Retrofit contract for the authenticated SOLEX telecom backend (Twilio & Telnyx REST + Webhooks).
 */
interface SolexBackendApi {
    @GET("api/v1/health")
    suspend fun checkHealth(): Response<BackendHealthResponse>

    @GET("api/v1/telecom/status")
    suspend fun getTelecomStatus(): Response<TelecomStatusResponseDto>

    @GET("api/v1/telecom/available-numbers")
    suspend fun getAvailableNumbers(
        @Query("countryIso") countryIso: String,
        @Query("numberType") numberType: String = "ALL",
        @Query("areaCode") areaCode: String = ""
    ): Response<AvailableNumbersResponseDto>

    @POST("api/v1/telecom/numbers/purchase")
    suspend fun purchaseNumber(@Body request: PurchaseNumberRequestDto): Response<ProvisionNumberResponseDto>

    @GET("api/v1/telecom/numbers/mine")
    suspend fun getMyNumbers(): Response<MyNumbersResponseDto>

    @GET("api/v1/telecom/numbers/{numberId}/portal")
    suspend fun getNumberPortal(@Path("numberId") numberId: String): Response<NumberPortalResponseDto>

    @POST("api/v1/telecom/numbers/{numberId}/read")
    suspend fun markNumberMessagesRead(@Path("numberId") numberId: String): Response<Map<String, Int>>

    @POST("api/v1/telecom/numbers/{numberId}/renew")
    suspend fun renewNumber(@Path("numberId") numberId: String): Response<ProvisionNumberResponseDto>

    @POST("api/v1/telecom/numbers/{numberId}/release")
    suspend fun releaseNumber(@Path("numberId") numberId: String): Response<ProvisionNumberResponseDto>

    @POST("api/v1/telecom/sms/send")
    suspend fun sendSms(@Body request: SendSmsRequestDto): Response<SendSmsResponseDto>

    @POST("api/v1/telecom/calls/initiate")
    suspend fun initiateCall(@Body request: InitiateCallRequestDto): Response<InitiateCallResponseDto>

    @GET("api/v1/telecom/lookup")
    suspend fun lookupPhoneNumber(@Query("phoneNumber") phoneNumber: String): Response<NumberLookupResponseDto>

    @POST("api/v1/telecom/identity/consent")
    suspend fun updateIdentityConsent(@Body request: IdentityConsentRequestDto): Response<IdentityConsentResponseDto>
}

object SolexNetworkFactory {
    fun createApi(baseUrl: String, auth: FirebaseAuth = FirebaseAuth.getInstance()): SolexBackendApi {
        val safeUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val authInterceptor = Interceptor { chain ->
            val builder = chain.request().newBuilder()
            val user = auth.currentUser
            if (user != null) {
                try {
                    val token = Tasks.await(user.getIdToken(false)).token
                    if (!token.isNullOrBlank()) {
                        builder.header("Authorization", "Bearer $token")
                    }
                } catch (_: Exception) {
                    // Proceed cleanly if token refresh temporarily unavailable
                }
            }
            chain.proceed(builder.build())
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(safeUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(SolexBackendApi::class.java)
    }
}
