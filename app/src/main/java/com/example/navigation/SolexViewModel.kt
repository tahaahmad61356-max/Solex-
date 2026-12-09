package com.example.navigation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.database.AppPreferences
import com.example.core.database.SeedCatalogData
import com.example.core.database.SolexFirestoreRepository
import com.example.core.database.UserPreferencesDataStore
import com.example.core.model.AppNotification
import com.example.core.model.AuditLogEntry
import com.example.core.model.CallRecord
import com.example.core.model.CountryConfig
import com.example.core.model.CountryFlagCatalog
import com.example.core.model.InventoryNumber
import com.example.core.model.LookupVerificationStatus
import com.example.core.model.NumberLookupResult
import com.example.core.model.SmsConversation
import com.example.core.model.SmsMessage
import com.example.core.model.SubscriptionPlan
import com.example.core.model.SupportTicket
import com.example.core.model.UserProfile
import com.example.core.model.VirtualNumber
import com.example.core.model.WalletTransaction
import com.example.core.network.NumberPortalResponseDto
import com.example.core.network.SolexNetworkFactory
import com.example.core.telecom.RemoteTelecomGateway
import com.example.core.telecom.TelecomConnectionState
import com.example.core.telecom.TelecomMessages
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveCallUiState(
    val inCall: Boolean = false,
    val incomingRinging: Boolean = false,
    val remoteNumber: String = "",
    val contactName: String = "",
    val virtualNumber: String = "",
    val direction: String = "OUTGOING",
    val durationSeconds: Long = 0L,
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val onHold: Boolean = false,
    val providerCallSid: String = "",
    val statusLabel: String = ""
)

data class LiveInventoryUiState(
    val loading: Boolean = false,
    val numbers: List<InventoryNumber> = emptyList(),
    val statusMessage: String = TelecomMessages.SERVICE_NOT_ACTIVATED
)

data class SolexMainUiState(
    val profile: UserProfile? = null,
    val isAdmin: Boolean = false,
    val numbers: List<VirtualNumber> = emptyList(),
    val calls: List<CallRecord> = emptyList(),
    val conversations: List<SmsConversation> = emptyList(),
    val messages: List<SmsMessage> = emptyList(),
    val transactions: List<WalletTransaction> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val tickets: List<SupportTicket> = emptyList(),
    val countries: List<CountryConfig> = emptyList(),
    val inventory: List<InventoryNumber> = emptyList(),
    val inventoryStatusMessage: String = TelecomMessages.SERVICE_NOT_ACTIVATED,
    val loadingInventory: Boolean = false,
    val telecomConnection: TelecomConnectionState = TelecomConnectionState(),
    val activePortalSnapshot: NumberPortalResponseDto? = null,
    val portalRefreshing: Boolean = false,
    val lookupResult: NumberLookupResult? = null,
    val lookupLoading: Boolean = false,
    val plans: List<SubscriptionPlan> = emptyList(),
    val adminUsers: List<UserProfile> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val activeCall: ActiveCallUiState = ActiveCallUiState(),
    val snackbarMessage: String? = null,
    val errorMessage: String? = null,
    val backendProbeStatus: String? = null,
    val busy: Boolean = false
)

class SolexViewModel(
    private val repository: SolexFirestoreRepository,
    private val prefsDataStore: UserPreferencesDataStore,
    val telecomGateway: RemoteTelecomGateway,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    private val _activeCall = MutableStateFlow(ActiveCallUiState())
    private val _transientState = MutableStateFlow(TransientUiMessages())
    private val _telecomConnection = MutableStateFlow(TelecomConnectionState())
    private val _liveInventory = MutableStateFlow(LiveInventoryUiState())
    private val _activePortalSnapshot = MutableStateFlow<NumberPortalResponseDto?>(null)
    private val _portalRefreshing = MutableStateFlow(false)
    private val _lookupResult = MutableStateFlow<NumberLookupResult?>(null)
    private val _lookupLoading = MutableStateFlow(false)
    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(emptyList())

    private data class TransientUiMessages(
        val snackbar: String? = null,
        val error: String? = null,
        val backendStatus: String? = null,
        val busy: Boolean = false
    )

    val preferences: StateFlow<AppPreferences> = prefsDataStore.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppPreferences()
    )

    private fun <T> Flow<T>.unwrapFirestore(tag: String, fallback: T): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(tag, "Stream error: ${root.message}", root)
            _transientState.update { it.copy(error = root.message ?: "Firestore sync error") }
            emit(fallback)
        }

    private val userStreamsFlow = combine(
        repository.observeUserProfile(currentUserId).unwrapFirestore("SolexProfile", null),
        repository.observeVirtualNumbers(currentUserId).unwrapFirestore("SolexNumbers", emptyList()),
        repository.observeCallRecords(currentUserId).unwrapFirestore("SolexCalls", emptyList()),
        repository.observeConversations(currentUserId).unwrapFirestore("SolexConvs", emptyList()),
        repository.observeSmsMessages(currentUserId).unwrapFirestore("SolexMsgs", emptyList())
    ) { profile, numbers, calls, convs, msgs ->
        UserStreamsBundle(profile, numbers, calls, convs, msgs)
    }

    private val financeAndSupportFlow = combine(
        repository.observeTransactions(currentUserId).unwrapFirestore("SolexTx", emptyList()),
        repository.observeNotifications(currentUserId).unwrapFirestore("SolexNotifs", emptyList()),
        repository.observeSupportTickets(currentUserId).unwrapFirestore("SolexTickets", emptyList())
    ) { txs, notifs, tickets ->
        Triple(txs, notifs, tickets)
    }

    private val catalogFlow = combine(
        repository.observeCountries(currentUserId).unwrapFirestore("SolexCountries", emptyList()),
        repository.observeInventory(currentUserId).unwrapFirestore("SolexInventory", emptyList()),
        repository.observePlans(currentUserId).unwrapFirestore("SolexPlans", emptyList()),
        _liveInventory,
        _telecomConnection
    ) { countries, _, plans, liveInventory, connection ->
        val resolvedCountries = countries.ifEmpty { SeedCatalogData.defaultCountries.map { it.second } }
        val resolvedPlans = plans.ifEmpty { SeedCatalogData.defaultPlans.map { it.second } }
        CatalogBundle(
            countries = resolvedCountries,
            liveInventory = liveInventory,
            plans = resolvedPlans,
            connection = connection
        )
    }

    private val adminAndPortalFlow = combine(
        _isAdmin,
        _adminUsers,
        _auditLogs,
        _activeCall,
        _transientState,
        _activePortalSnapshot,
        _portalRefreshing,
        _lookupResult,
        _lookupLoading
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        AdminAndCallBundle(
            isAdmin = args[0] as Boolean,
            adminUsers = args[1] as List<UserProfile>,
            auditLogs = args[2] as List<AuditLogEntry>,
            activeCall = args[3] as ActiveCallUiState,
            transient = args[4] as TransientUiMessages,
            portalSnapshot = args[5] as NumberPortalResponseDto?,
            portalRefreshing = args[6] as Boolean,
            lookupResult = args[7] as NumberLookupResult?,
            lookupLoading = args[8] as Boolean
        )
    }

    val uiState: StateFlow<SolexMainUiState> = combine(
        userStreamsFlow,
        financeAndSupportFlow,
        catalogFlow,
        adminAndPortalFlow
    ) { userBundle, finance, catalog, adminBundle ->
        SolexMainUiState(
            profile = userBundle.profile,
            isAdmin = adminBundle.isAdmin,
            numbers = userBundle.numbers.sortedByDescending { it.createdAt?.seconds ?: 0L },
            calls = userBundle.calls.sortedByDescending { it.createdAt?.seconds ?: 0L },
            conversations = userBundle.convs.sortedByDescending { it.updatedAt?.seconds ?: 0L },
            messages = userBundle.msgs.sortedBy { it.createdAt?.seconds ?: 0L },
            transactions = finance.first.sortedByDescending { it.createdAt?.seconds ?: 0L },
            notifications = finance.second.sortedByDescending { it.createdAt?.seconds ?: 0L },
            tickets = finance.third.sortedByDescending { it.createdAt?.seconds ?: 0L },
            countries = catalog.countries.sortedBy { it.name },
            inventory = catalog.liveInventory.numbers.sortedBy { it.monthlyPriceCents },
            inventoryStatusMessage = catalog.liveInventory.statusMessage,
            loadingInventory = catalog.liveInventory.loading,
            telecomConnection = catalog.connection,
            activePortalSnapshot = adminBundle.portalSnapshot,
            portalRefreshing = adminBundle.portalRefreshing,
            lookupResult = adminBundle.lookupResult,
            lookupLoading = adminBundle.lookupLoading,
            plans = catalog.plans.sortedBy { it.monthlyPriceCents },
            adminUsers = adminBundle.adminUsers,
            auditLogs = adminBundle.auditLogs.sortedByDescending { it.createdAt?.seconds ?: 0L },
            activeCall = adminBundle.activeCall,
            snackbarMessage = adminBundle.transient.snackbar,
            errorMessage = adminBundle.transient.error,
            backendProbeStatus = adminBundle.transient.backendStatus,
            busy = adminBundle.transient.busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SolexMainUiState()
    )

    private data class UserStreamsBundle(
        val profile: UserProfile?,
        val numbers: List<VirtualNumber>,
        val calls: List<CallRecord>,
        val convs: List<SmsConversation>,
        val msgs: List<SmsMessage>
    )

    private data class CatalogBundle(
        val countries: List<CountryConfig>,
        val liveInventory: LiveInventoryUiState,
        val plans: List<SubscriptionPlan>,
        val connection: TelecomConnectionState
    )

    private data class AdminAndCallBundle(
        val isAdmin: Boolean,
        val adminUsers: List<UserProfile>,
        val auditLogs: List<AuditLogEntry>,
        val activeCall: ActiveCallUiState,
        val transient: TransientUiMessages,
        val portalSnapshot: NumberPortalResponseDto?,
        val portalRefreshing: Boolean,
        val lookupResult: NumberLookupResult?,
        val lookupLoading: Boolean
    )

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            repository.ensureUserBootstrapped(currentUserId, userEmail, userDisplayName)
                .onFailure { err ->
                    _transientState.update { it.copy(error = err.localizedMessage ?: "Failed to initialize profile") }
                }

            val admin = repository.checkIsAdmin(currentUserId, userEmail)
            _isAdmin.value = admin
            if (admin) {
                repository.seedCatalogIfAdmin(true)
                launch {
                    repository.observeAllUsersForAdmin(currentUserId)
                        .unwrapFirestore("SolexAdminUsers", emptyList())
                        .collect { _adminUsers.value = it }
                }
                launch {
                    repository.observeAuditLogsForAdmin(currentUserId)
                        .unwrapFirestore("SolexAuditLogs", emptyList())
                        .collect { _auditLogs.value = it }
                }
            }

            val prefs = prefsDataStore.preferences.first()
            refreshTelecomState(baseUrl = prefs.backendBaseUrl, countryIso = prefs.selectedCountryIso)
        }
    }

    fun clearSnackbar() = _transientState.update { it.copy(snackbar = null) }
    fun clearError() = _transientState.update { it.copy(error = null) }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsDataStore.setDarkTheme(enabled) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            prefsDataStore.setSelectedLanguage(code)
            repository.updateUserProfilePreferences(languageCode = code)
            _transientState.update { it.copy(snackbar = "Language updated to ${code.uppercase()}") }
        }
    }

    fun updateProfileDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateUserProfilePreferences(displayName = name)
                .onSuccess { _transientState.update { it.copy(snackbar = "Profile updated") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun toggleNotifications(calls: Boolean, sms: Boolean) {
        viewModelScope.launch {
            repository.updateUserProfilePreferences(
                callNotificationsEnabled = calls,
                smsNotificationsEnabled = sms
            )
        }
    }

    fun toggleIdentityLookupConsent(enabled: Boolean) {
        val state = uiState.value
        val profile = state.profile ?: return
        viewModelScope.launch {
            repository.updateIdentityLookupConsent(profile, state.numbers, enabled)
                .onSuccess {
                    telecomGateway.syncIdentityConsent(
                        baseUrl = preferences.value.backendBaseUrl,
                        shareIdentityWithConsent = enabled,
                        displayName = profile.displayName
                    )
                    _transientState.update {
                        it.copy(
                            snackbar = if (enabled) {
                                "Number Directory consent enabled for your SOLEX numbers"
                            } else {
                                "Number Directory consent disabled — your identity stays private"
                            }
                        )
                    }
                }
                .onFailure { e ->
                    _transientState.update { it.copy(error = e.localizedMessage) }
                }
        }
    }

    fun clearLookupResult() {
        _lookupResult.value = null
    }

    fun performNumberIdentityLookup(rawPhoneInput: String) {
        val normalized = CountryFlagCatalog.normalizePhoneInput(rawPhoneInput)
        if (!Regex("^\\+\\d{6,15}$").matches(normalized)) {
            _transientState.update {
                it.copy(error = "Enter a valid phone number with country code (e.g. +447418350991).")
            }
            return
        }

        viewModelScope.launch {
            _lookupLoading.value = true
            val detected = CountryFlagCatalog.detectFromPhoneInput(normalized)
            val baseUrl = preferences.value.backendBaseUrl

            // 1. Check backend lawful lookup (Twilio Lookup v2 / Telnyx / SOLEX backend store)
            val backendResult = telecomGateway.lookupPhoneIdentity(baseUrl, normalized)

            // 2. Check Firestore consent-gated directory (enforced by zero-trust security rules)
            val dirEntry = repository.lookupSolexConsentedDirectory(normalized)

            // 3. Check if caller owns this exact SOLEX virtual number locally
            val state = uiState.value
            val ownedMatch = state.numbers.firstOrNull {
                CountryFlagCatalog.normalizePhoneInput(it.e164Number) == normalized && it.status != "RELEASED"
            }
            val currentProfile = state.profile
            val authorizedOwnName = if (ownedMatch != null) {
                currentProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName
            } else ""

            val verifiedBusinessName = listOfNotNull(
                backendResult?.verifiedBusinessName?.takeIf { it.isNotBlank() },
                dirEntry?.organizationName?.takeIf { it.isNotBlank() && dirEntry.verifiedBusiness }
            ).firstOrNull().orEmpty()

            val consentedName = listOfNotNull(
                backendResult?.consentedProfileName?.takeIf { it.isNotBlank() },
                dirEntry?.displayName?.takeIf { it.isNotBlank() && dirEntry.consentGranted }
            ).firstOrNull().orEmpty()

            val solexHolderName = listOfNotNull(
                consentedName.takeIf { it.isNotBlank() },
                backendResult?.solexDisplayName?.takeIf { it.isNotBlank() },
                dirEntry?.displayName?.takeIf { it.isNotBlank() && (dirEntry.ownerUid == currentUserId || state.isAdmin) },
                authorizedOwnName.takeIf { it.isNotBlank() }
            ).firstOrNull().orEmpty()

            val publicCallerIdentity = backendResult?.publicCallerIdentity.orEmpty()

            val status = when {
                verifiedBusinessName.isNotBlank() -> LookupVerificationStatus.VERIFIED_ORGANIZATION
                consentedName.isNotBlank() -> LookupVerificationStatus.CONSENTED_SOLEX_PROFILE
                solexHolderName.isNotBlank() -> LookupVerificationStatus.AUTHORIZED_SOLEX_HOLDER
                publicCallerIdentity.isNotBlank() -> LookupVerificationStatus.UNVERIFIED_CALLER_NAME
                else -> LookupVerificationStatus.UNAVAILABLE
            }

            val sources = mutableListOf<String>()
            if (dirEntry != null && dirEntry.consentGranted) {
                sources.add("SOLEX Consented Account Directory")
            } else if (solexHolderName.isNotBlank() && (ownedMatch != null || state.isAdmin)) {
                sources.add("SOLEX Account Holder Authorization")
            }
            if (backendResult != null && backendResult.identitySource != "None available") {
                if (backendResult.identitySource !in sources) {
                    sources.add(backendResult.identitySource)
                }
            }

            val finalCountryIso = backendResult?.countryIso?.ifBlank { null }
                ?: dirEntry?.countryIso?.ifBlank { null }
                ?: ownedMatch?.countryIso?.ifBlank { null }
                ?: detected?.isoCode.orEmpty()
            val finalCountryName = backendResult?.countryName?.takeIf { it.isNotBlank() && it != "Unknown Region" }
                ?: dirEntry?.countryName?.ifBlank { null }
                ?: ownedMatch?.countryName?.ifBlank { null }
                ?: detected?.name
                ?: "International Number"
            val finalDialCode = backendResult?.dialCode?.ifBlank { null }
                ?: dirEntry?.dialCode?.ifBlank { null }
                ?: ownedMatch?.resolvedDialCode()?.ifBlank { null }
                ?: detected?.dialCode.orEmpty()
            val finalFlag = backendResult?.countryFlag?.takeIf { it.isNotBlank() && it != "🌐" }
                ?: dirEntry?.countryFlag?.ifBlank { null }
                ?: ownedMatch?.resolvedFlag()?.ifBlank { null }
                ?: detected?.flagEmoji
                ?: "🌐"

            _lookupResult.value = NumberLookupResult(
                phoneNumber = normalized,
                countryIso = finalCountryIso,
                countryName = finalCountryName,
                dialCode = finalDialCode,
                countryFlag = finalFlag,
                isSolexNumber = (dirEntry != null) || (ownedMatch != null) || (backendResult?.isSolexNumber == true),
                verifiedBusinessName = verifiedBusinessName,
                publicCallerIdentity = publicCallerIdentity,
                consentedProfileName = consentedName,
                solexDisplayName = solexHolderName,
                carrierName = backendResult?.carrierName.orEmpty(),
                lineType = backendResult?.lineType.orEmpty(),
                verificationStatus = status,
                identitySource = if (sources.isNotEmpty()) sources.distinct().joinToString(" · ") else "None available",
                unavailableMessage = TelecomMessages.OWNER_IDENTITY_UNAVAILABLE
            )
            _lookupLoading.value = false
        }
    }

    fun requestAccountDeletion() {
        viewModelScope.launch {
            repository.updateUserProfilePreferences(accountStatus = "DELETION_REQUESTED")
                .onSuccess {
                    _transientState.update {
                        it.copy(snackbar = "Account deletion request recorded. Audit records remain retained per compliance.")
                    }
                }
        }
    }

    fun refreshTelecomState(
        baseUrl: String = preferences.value.backendBaseUrl,
        countryIso: String = "GB",
        numberType: String = "ALL"
    ) {
        viewModelScope.launch {
            _liveInventory.update { it.copy(loading = true) }
            val conn = telecomGateway.fetchProviderStatus(baseUrl)
            _telecomConnection.value = conn
            if (!conn.providerConnected) {
                _liveInventory.value = LiveInventoryUiState(
                    loading = false,
                    numbers = emptyList(),
                    statusMessage = TelecomMessages.SERVICE_NOT_ACTIVATED
                )
            } else {
                val res = telecomGateway.fetchAvailableNumbers(
                    baseUrl = baseUrl,
                    countryIso = if (countryIso == "ALL") "GB" else countryIso,
                    numberType = numberType
                )
                _liveInventory.value = LiveInventoryUiState(
                    loading = false,
                    numbers = res.numbers,
                    statusMessage = res.message
                )
            }
        }
    }

    fun searchAvailableNumbers(countryIso: String, numberType: String) {
        viewModelScope.launch {
            val baseUrl = preferences.value.backendBaseUrl
            _liveInventory.update { it.copy(loading = true) }
            val conn = telecomGateway.fetchProviderStatus(baseUrl)
            _telecomConnection.value = conn
            if (!conn.providerConnected) {
                _liveInventory.value = LiveInventoryUiState(
                    loading = false,
                    numbers = emptyList(),
                    statusMessage = TelecomMessages.SERVICE_NOT_ACTIVATED
                )
                return@launch
            }
            val effectiveCountry = if (countryIso == "ALL") "GB" else countryIso
            val result = telecomGateway.fetchAvailableNumbers(baseUrl, effectiveCountry, numberType)
            _liveInventory.value = LiveInventoryUiState(
                loading = false,
                numbers = result.numbers,
                statusMessage = result.message
            )
        }
    }

    fun purchaseNumber(item: InventoryNumber) {
        val state = uiState.value
        val profile = state.profile ?: return
        if (!state.telecomConnection.providerConnected) {
            _transientState.update { it.copy(error = TelecomMessages.SERVICE_NOT_ACTIVATED) }
            return
        }
        val country = state.countries.firstOrNull { it.isoCode == item.countryIso }
        if (country != null && !country.enabled) {
            _transientState.update { it.copy(error = "${country.name} is currently disabled by compliance rules.") }
            return
        }
        val activePlan = state.plans.firstOrNull { it.tier == profile.subscriptionTier }
        val maxNumbers = activePlan?.maxNumbers ?: 1L
        val activeCount = state.numbers.count { it.status == "ACTIVE" }.toLong()
        if (activeCount >= maxNumbers) {
            _transientState.update {
                it.copy(error = "${profile.subscriptionTier} plan supports up to $maxNumbers active number(s). Upgrade to Global Pro for up to 10 numbers.")
            }
            return
        }

        viewModelScope.launch {
            _transientState.update { it.copy(busy = true) }
            val baseUrl = preferences.value.backendBaseUrl
            val prov = telecomGateway.provisionNumber(baseUrl, item)
            val confirmed = prov.number
            if (!prov.success || confirmed == null || confirmed.providerNumberSid.isBlank()) {
                _transientState.update { it.copy(busy = false, error = prov.message) }
                return@launch
            }
            repository.saveProviderConfirmedNumber(profile, confirmed)
                .onSuccess { savedNum ->
                    _transientState.update {
                        it.copy(
                            busy = false,
                            snackbar = "Activated ${savedNum.resolvedFlag()} ${savedNum.e164Number} (${savedNum.providerId})"
                        )
                    }
                    searchAvailableNumbers(item.countryIso, "ALL")
                }
                .onFailure { err ->
                    _transientState.update { it.copy(busy = false, error = err.localizedMessage ?: "Failed to save activated number") }
                }
        }
    }

    fun refreshNumberPortal(numberId: String, markRead: Boolean = false) {
        viewModelScope.launch {
            _portalRefreshing.value = true
            val baseUrl = preferences.value.backendBaseUrl
            val portal = telecomGateway.fetchNumberPortal(baseUrl, numberId)
            if (portal != null) {
                _activePortalSnapshot.value = portal
                repository.syncNumberPortalSnapshot(portal)
                if (markRead && portal.unreadCount > 0) {
                    telecomGateway.markPortalRead(baseUrl, numberId)
                }
            }
            if (markRead) {
                repository.markNumberMessagesReadInFirestore(numberId, uiState.value.messages)
            }
            _portalRefreshing.value = false
        }
    }

    fun clearActivePortalSnapshot() {
        _activePortalSnapshot.value = null
    }

    fun renewNumber(number: VirtualNumber) {
        viewModelScope.launch {
            val baseUrl = preferences.value.backendBaseUrl
            if (!uiState.value.telecomConnection.providerConnected) {
                _transientState.update { it.copy(error = TelecomMessages.SERVICE_NOT_ACTIVATED) }
                return@launch
            }
            val renewed = telecomGateway.renewNumber(baseUrl, number.id)
            if (renewed == null) {
                _transientState.update { it.copy(error = "Unable to renew number with backend carrier.") }
                return@launch
            }
            repository.updateNumberRenewal(
                numberId = number.id,
                expiresAtIso = renewed.expiresAtIso,
                renewalDateLabel = renewed.renewalDateLabel,
                status = renewed.status
            ).onSuccess {
                _transientState.update { it.copy(snackbar = "Renewed ${number.e164Number} until ${renewed.renewalDateLabel}") }
                refreshNumberPortal(number.id)
            }.onFailure { e ->
                _transientState.update { it.copy(error = e.localizedMessage) }
            }
        }
    }

    fun setActiveNumber(number: VirtualNumber) {
        viewModelScope.launch {
            repository.setActiveVirtualNumber(number)
                .onSuccess { _transientState.update { it.copy(snackbar = "Active line set to ${number.e164Number}") } }
        }
    }

    fun updateNumberRouting(
        numberId: String,
        voice: Boolean,
        sms: Boolean,
        voicemail: Boolean,
        forwarding: Boolean,
        forwardingTarget: String
    ) {
        viewModelScope.launch {
            repository.updateNumberSettings(numberId, voice, sms, voicemail, forwarding, forwardingTarget)
                .onSuccess { _transientState.update { it.copy(snackbar = "Number routing settings saved") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun releaseNumber(number: VirtualNumber) {
        val profile = uiState.value.profile ?: return
        viewModelScope.launch {
            val baseUrl = preferences.value.backendBaseUrl
            val released = telecomGateway.releaseNumber(baseUrl, number.id)
            if (!released && uiState.value.telecomConnection.providerConnected) {
                _transientState.update { it.copy(error = "Carrier rejected release request for ${number.e164Number}") }
                return@launch
            }
            repository.markNumberReleased(profile, number)
                .onSuccess { _transientState.update { it.copy(snackbar = "Released ${number.e164Number}") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun startOutgoingCall(remoteNumber: String, contactName: String = "") {
        val state = uiState.value
        val profile = state.profile ?: return
        if (profile.accountStatus != "ACTIVE") {
            _transientState.update { it.copy(error = "Account status (${profile.accountStatus}) prevents placing calls.") }
            return
        }
        val activeLine = state.numbers.firstOrNull { it.id == profile.activeNumberId && it.status == "ACTIVE" }
        if (activeLine == null) {
            _transientState.update { it.copy(error = "Activate a real virtual number before placing calls.") }
            return
        }
        if (!state.telecomConnection.providerConnected) {
            _transientState.update { it.copy(error = TelecomMessages.SERVICE_NOT_ACTIVATED) }
            return
        }
        val cleanedRemote = remoteNumber.trim()
        if (cleanedRemote.length < 4) {
            _transientState.update { it.copy(error = "Enter a valid E.164 destination phone number.") }
            return
        }

        viewModelScope.launch {
            _transientState.update { it.copy(busy = true) }
            val result = telecomGateway.initiateCall(
                baseUrl = preferences.value.backendBaseUrl,
                numberId = activeLine.id,
                toNumber = cleanedRemote,
                contactName = contactName
            )
            if (!result.success) {
                _transientState.update { it.copy(busy = false, error = result.message) }
                return@launch
            }
            repository.recordConfirmedCall(
                number = activeLine,
                remoteNumber = cleanedRemote,
                contactName = contactName.ifBlank { cleanedRemote },
                providerCallSid = result.providerCallSid,
                status = result.status
            )
            _activeCall.value = ActiveCallUiState(
                inCall = true,
                incomingRinging = false,
                remoteNumber = cleanedRemote,
                contactName = contactName.ifBlank { cleanedRemote },
                virtualNumber = activeLine.e164Number,
                direction = "OUTGOING",
                durationSeconds = 0L,
                providerCallSid = result.providerCallSid,
                statusLabel = result.status
            )
            _transientState.update { it.copy(busy = false, snackbar = result.message) }
        }
    }

    fun dismissActiveCallUi() {
        _activeCall.value = ActiveCallUiState()
    }

    fun toggleMute() = _activeCall.update { it.copy(muted = !it.muted) }
    fun toggleSpeaker() = _activeCall.update { it.copy(speakerOn = !it.speakerOn) }
    fun toggleHold() = _activeCall.update { it.copy(onHold = !it.onHold) }

    fun sendSms(
        numberIdOverride: String? = null,
        conversationId: String?,
        remoteNumber: String,
        contactName: String,
        body: String
    ) {
        val state = uiState.value
        val profile = state.profile ?: return
        if (profile.accountStatus != "ACTIVE") {
            _transientState.update { it.copy(error = "Account status (${profile.accountStatus}) prevents sending SMS.") }
            return
        }
        val targetLine = state.numbers.firstOrNull { it.id == (numberIdOverride ?: profile.activeNumberId) && it.status == "ACTIVE" }
        if (targetLine == null) {
            _transientState.update { it.copy(error = "Activate a real virtual number before sending SMS.") }
            return
        }
        if (!state.telecomConnection.providerConnected) {
            _transientState.update { it.copy(error = TelecomMessages.SERVICE_NOT_ACTIVATED) }
            return
        }
        val country = state.countries.firstOrNull { it.isoCode == targetLine.countryIso }
        val smsCost = country?.smsRateCents ?: 2L

        viewModelScope.launch {
            _transientState.update { it.copy(busy = true) }
            val result = telecomGateway.sendSms(
                baseUrl = preferences.value.backendBaseUrl,
                numberId = targetLine.id,
                toNumber = remoteNumber.trim(),
                bodyText = body.trim()
            )
            if (!result.success) {
                _transientState.update { it.copy(busy = false, error = result.message) }
                return@launch
            }
            repository.recordConfirmedOutboundSms(
                profile = profile,
                number = targetLine,
                existingConversationId = conversationId,
                remoteNumber = remoteNumber.trim(),
                contactName = contactName.ifBlank { remoteNumber.trim() },
                body = body.trim(),
                providerMessageSid = result.providerMessageSid,
                deliveryStatus = result.status,
                smsCostCents = smsCost
            ).onSuccess {
                _transientState.update { it.copy(busy = false, snackbar = result.message) }
                refreshNumberPortal(targetLine.id)
            }.onFailure { err ->
                _transientState.update { it.copy(busy = false, error = err.localizedMessage) }
            }
        }
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch { repository.markConversationRead(conversationId) }
    }

    fun subscribeToPlan(plan: SubscriptionPlan, billingCycle: String) {
        val profile = uiState.value.profile ?: return
        viewModelScope.launch {
            repository.changeSubscriptionPlan(profile, plan, billingCycle)
                .onSuccess { _transientState.update { it.copy(snackbar = "Switched to ${plan.name} ($billingCycle)") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun cancelSubscription() {
        val profile = uiState.value.profile ?: return
        viewModelScope.launch {
            repository.cancelSubscription(profile)
                .onSuccess { _transientState.update { it.copy(snackbar = "Subscription cancelled. Moved to SOLEX Free.") } }
        }
    }

    fun submitSupportTicket(subject: String, category: String, message: String) {
        viewModelScope.launch {
            repository.createSupportTicket(subject, category, message)
                .onSuccess { _transientState.update { it.copy(snackbar = "Support ticket submitted") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead(uiState.value.notifications) }
    }

    fun probeCustomBackend(baseUrl: String) {
        viewModelScope.launch {
            prefsDataStore.setBackendBaseUrl(baseUrl)
            _transientState.update { it.copy(backendStatus = "Connecting to $baseUrl ...") }
            try {
                val api = SolexNetworkFactory.createApi(baseUrl)
                val resp = api.checkHealth()
                if (resp.isSuccessful) {
                    val conn = telecomGateway.fetchProviderStatus(baseUrl)
                    _telecomConnection.value = conn
                    _transientState.update {
                        it.copy(
                            backendStatus = if (conn.providerConnected) {
                                "Connected: ${conn.activeProviderName}"
                            } else {
                                TelecomMessages.SERVICE_NOT_ACTIVATED
                            }
                        )
                    }
                    refreshTelecomState(baseUrl = baseUrl, countryIso = preferences.value.selectedCountryIso)
                } else {
                    _telecomConnection.value = TelecomConnectionState(providerConnected = false)
                    _liveInventory.value = LiveInventoryUiState(statusMessage = TelecomMessages.SERVICE_NOT_ACTIVATED)
                    _transientState.update {
                        it.copy(backendStatus = "${TelecomMessages.SERVICE_NOT_ACTIVATED} (HTTP ${resp.code()})")
                    }
                }
            } catch (_: Exception) {
                _telecomConnection.value = TelecomConnectionState(providerConnected = false)
                _liveInventory.value = LiveInventoryUiState(statusMessage = TelecomMessages.SERVICE_NOT_ACTIVATED)
                _transientState.update {
                    it.copy(backendStatus = TelecomMessages.SERVICE_NOT_ACTIVATED)
                }
            }
        }
    }

    // Admin actions
    fun adminToggleCountry(country: CountryConfig, enabled: Boolean) {
        viewModelScope.launch {
            repository.adminToggleCountry(country, enabled, userEmail)
                .onSuccess { _transientState.update { it.copy(snackbar = "${country.name} ${if (enabled) "enabled" else "disabled"}") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun adminUpdateCountryPricing(countryId: String, baseCents: Long, callCents: Long, smsCents: Long) {
        viewModelScope.launch {
            repository.adminUpdateCountryPricing(countryId, baseCents, callCents, smsCents, userEmail)
                .onSuccess { _transientState.update { it.copy(snackbar = "Country pricing updated") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun adminUpdatePlanPricing(planId: String, monthlyCents: Long, annualCents: Long) {
        viewModelScope.launch {
            repository.adminUpdatePlanPricing(planId, monthlyCents, annualCents, userEmail)
                .onSuccess { _transientState.update { it.copy(snackbar = "Subscription plan pricing updated") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun adminToggleUserSuspension(target: UserProfile, suspend: Boolean) {
        viewModelScope.launch {
            repository.adminToggleUserSuspension(target, suspend, userEmail)
                .onSuccess { _transientState.update { it.copy(snackbar = "${target.email} updated") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }

    fun adminIssueCreditAdjustment(target: UserProfile, amountCents: Long, reason: String) {
        viewModelScope.launch {
            repository.adminIssueCreditAdjustment(target, amountCents, reason, "REFUND", userEmail)
                .onSuccess { _transientState.update { it.copy(snackbar = "Credit adjustment issued to ${target.email}") } }
                .onFailure { e -> _transientState.update { it.copy(error = e.localizedMessage) } }
        }
    }
}
