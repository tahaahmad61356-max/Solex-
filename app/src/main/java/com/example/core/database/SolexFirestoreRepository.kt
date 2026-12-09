package com.example.core.database

import android.content.Context
import com.example.R
import com.example.core.model.AppNotification
import com.example.core.model.AuditLogEntry
import com.example.core.model.CallRecord
import com.example.core.model.CountryConfig
import com.example.core.model.CountryFlagCatalog
import com.example.core.model.InventoryNumber
import com.example.core.model.NumberDirectoryEntry
import com.example.core.model.SmsConversation
import com.example.core.model.SmsMessage
import com.example.core.model.SubscriptionPlan
import com.example.core.model.SupportTicket
import com.example.core.model.UserProfile
import com.example.core.model.VirtualNumber
import com.example.core.model.WalletTransaction
import com.example.core.network.NumberPortalResponseDto
import com.example.core.network.ProvisionedNumberDto
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SolexFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> safeCollectionFlow(
        userId: String,
        path: String,
        query: Query,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.documents.mapNotNull(mapper) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Strictly filters out any non-provider-issued or legacy simulated numbers so only real,
     * provider-confirmed virtual numbers ever appear in SOLEX.
     */
    fun observeVirtualNumbers(userId: String): Flow<List<VirtualNumber>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/virtual_numbers",
            query = db.collection("users").document(userId).collection("virtual_numbers")
        ) { snap ->
            snap.toObject(VirtualNumber::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.takeIf { it.isGenuineProviderIssued() }
        }

    fun observeCallRecords(userId: String): Flow<List<CallRecord>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/call_records",
            query = db.collection("users").document(userId).collection("call_records")
        ) { snap ->
            snap.toObject(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.takeIf { it.providerId in setOf("TWILIO", "TELNYX", "VONAGE") && it.virtualNumber.isNotBlank() }
        }

    fun observeConversations(userId: String): Flow<List<SmsConversation>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/conversations",
            query = db.collection("users").document(userId).collection("conversations")
        ) { snap ->
            snap.toObject(SmsConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.takeIf { it.numberId.isNotBlank() && it.virtualNumber.isNotBlank() }
        }

    fun observeSmsMessages(userId: String): Flow<List<SmsMessage>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/sms_messages",
            query = db.collection("users").document(userId).collection("sms_messages")
        ) { snap ->
            snap.toObject(SmsMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.takeIf { it.numberId.isNotBlank() && it.virtualNumber.isNotBlank() }
        }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/transactions",
            query = db.collection("users").document(userId).collection("transactions")
        ) { it.toObject(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/notifications",
            query = db.collection("users").document(userId).collection("notifications")
        ) { it.toObject(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> =
        safeCollectionFlow(
            userId = userId,
            path = "users/$userId/support_tickets",
            query = db.collection("users").document(userId).collection("support_tickets")
        ) { it.toObject(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeCountries(userId: String): Flow<List<CountryConfig>> =
        safeCollectionFlow(
            userId = userId,
            path = "countries",
            query = db.collection("countries")
        ) { it.toObject(CountryConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeInventory(userId: String): Flow<List<InventoryNumber>> =
        safeCollectionFlow(
            userId = userId,
            path = "number_inventory",
            query = db.collection("number_inventory")
        ) { snap ->
            snap.toObject(InventoryNumber::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.takeIf { it.providerId in setOf("TWILIO", "TELNYX", "VONAGE") && it.providerNumberSid.isNotBlank() }
        }

    fun observePlans(userId: String): Flow<List<SubscriptionPlan>> =
        safeCollectionFlow(
            userId = userId,
            path = "subscription_plans",
            query = db.collection("subscription_plans")
        ) { it.toObject(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllUsersForAdmin(userId: String): Flow<List<UserProfile>> =
        safeCollectionFlow(
            userId = userId,
            path = "users",
            query = db.collection("users")
        ) { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAuditLogsForAdmin(userId: String): Flow<List<AuditLogEntry>> =
        safeCollectionFlow(
            userId = userId,
            path = "audit_logs",
            query = db.collection("audit_logs")
        ) { it.toObject(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun checkIsAdmin(userId: String, email: String?): Boolean {
        if (email.equals("tahaahmad61357@gmail.com", ignoreCase = true)) return true
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserBootstrapped(
        userId: String,
        email: String,
        displayName: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "UID mismatch during bootstrap" }
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        if (!snap.exists()) {
            val safeName = displayName.trim().ifBlank { email.substringBefore("@").ifBlank { "SOLEX Member" } }.take(100)
            val profile = UserProfile(
                userId = uid,
                email = email.take(200),
                displayName = safeName,
                role = "customer",
                accountStatus = "ACTIVE",
                kycStatus = "UNVERIFIED",
                walletBalanceCents = 0L,
                currency = "USD",
                subscriptionTier = "FREE",
                billingCycle = "MONTHLY",
                subscriptionStatus = "ACTIVE",
                activeNumberId = "",
                activeNumberE164 = "",
                preferredCountryIso = "GB",
                preferredProviderId = "TWILIO",
                smsNotificationsEnabled = true,
                callNotificationsEnabled = true,
                languageCode = "en",
                shareIdentityWithConsent = false
            )
            userRef.set(profile.toCreateMap()).await()

            val welcomeNotif = AppNotification(
                userId = uid,
                title = "Welcome to SOLEX",
                body = "Your SOLEX account is ready. Connect a licensed telecom provider endpoint in Profile to browse and activate real virtual numbers.",
                category = "SYSTEM",
                unread = true
            )
            userRef.collection("notifications").document().set(welcomeNotif.toCreateMap()).await()

            logAuditEvent(uid, email, "USER_BOOTSTRAP", "users/$uid", "Initialized SOLEX account profile ($0.00 balance)")
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    /**
     * Seeds regulatory countries & plan definitions only. Never seeds fake phone numbers.
     */
    suspend fun seedCatalogIfAdmin(isAdminUser: Boolean): Result<Unit> = try {
        if (!isAdminUser) return Result.success(Unit)
        requireUserId()

        val countriesSnap = db.collection("countries").limit(1).get().await()
        if (countriesSnap.isEmpty) {
            SeedCatalogData.defaultCountries.forEach { (id, item) ->
                db.collection("countries").document(id).set(item.toCreateMap()).await()
            }
        }

        val plansSnap = db.collection("subscription_plans").limit(1).get().await()
        if (plansSnap.isEmpty) {
            SeedCatalogData.defaultPlans.forEach { (id, plan) ->
                db.collection("subscription_plans").document(id).set(plan.toCreateMap()).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
        Result.failure(e)
    }

    suspend fun saveProviderConfirmedNumber(
        profile: UserProfile,
        provisioned: ProvisionedNumberDto
    ): Result<VirtualNumber> = try {
        val uid = requireUserId()
        require(provisioned.providerNumberSid.isNotBlank()) {
            "Carrier confirmation SID missing. Cannot activate unverified number."
        }
        val docId = provisioned.numberId.ifBlank {
            db.collection("users").document(uid).collection("virtual_numbers").document().id
        }
        val virtualNumber = VirtualNumber(
            id = docId,
            userId = uid,
            e164Number = provisioned.e164Number,
            countryIso = provisioned.countryIso,
            countryName = provisioned.countryName,
            dialCode = provisioned.dialCode.ifBlank { CountryFlagCatalog.dialCodeForIso(provisioned.countryIso) },
            countryFlag = provisioned.countryFlag.ifBlank { CountryFlagCatalog.flagForIso(provisioned.countryIso) },
            numberType = provisioned.numberType,
            monthlyPriceCents = provisioned.monthlyPriceCents,
            status = provisioned.status.ifBlank { "ACTIVE" },
            providerId = provisioned.providerId,
            providerNumberSid = provisioned.providerNumberSid,
            forwardingEnabled = false,
            forwardingNumber = "",
            smsEnabled = provisioned.smsEnabled,
            voiceEnabled = provisioned.voiceEnabled,
            voicemailEnabled = false,
            activatedAtIso = provisioned.activatedAtIso,
            expiresAtIso = provisioned.expiresAtIso,
            renewalDateLabel = provisioned.renewalDateLabel
        )
        db.collection("users").document(uid).collection("virtual_numbers").document(docId)
            .set(virtualNumber.toCreateMap()).await()

        db.collection("users").document(uid).update(
            mapOf(
                "activeNumberId" to docId,
                "activeNumberE164" to provisioned.e164Number,
                "preferredCountryIso" to provisioned.countryIso,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        syncNumberDirectoryEntry(
            uid = uid,
            number = virtualNumber,
            displayName = profile.displayName.ifBlank { "SOLEX Member" },
            consentGranted = profile.shareIdentityWithConsent
        )

        val notif = AppNotification(
            userId = uid,
            title = "Real Number Activated",
            body = "${virtualNumber.resolvedFlag()} ${virtualNumber.e164Number} is verified and active (${virtualNumber.providerId}).",
            category = "SYSTEM",
            unread = true
        )
        db.collection("users").document(uid).collection("notifications").document().set(notif.toCreateMap()).await()
        logAuditEvent(
            uid,
            profile.email,
            "NUMBER_PROVISIONED",
            "users/$uid/virtual_numbers/$docId",
            "Verified ${virtualNumber.e164Number} (${virtualNumber.providerId}:${virtualNumber.providerNumberSid})"
        )
        Result.success(virtualNumber)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/virtual_numbers")
        Result.failure(e)
    }

    suspend fun syncNumberPortalSnapshot(
        portal: NumberPortalResponseDto
    ): Result<Unit> = try {
        val uid = requireUserId()
        val numberDocId = portal.number.numberId
        val numRef = db.collection("users").document(uid).collection("virtual_numbers").document(numberDocId)
        val snap = numRef.get().await()
        if (snap.exists()) {
            numRef.update(
                mapOf(
                    "status" to portal.number.status,
                    "expiresAtIso" to portal.number.expiresAtIso,
                    "renewalDateLabel" to portal.number.renewalDateLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        for (dto in portal.messages) {
            if (dto.messageId.isBlank() || dto.body.isBlank()) continue
            val convId = "conv_${numberDocId}_${dto.remoteNumber.replace(Regex("[^a-zA-Z0-9]"), "")}"
            val convRef = db.collection("users").document(uid).collection("conversations").document(convId)
            val convSnap = convRef.get().await()
            if (!convSnap.exists()) {
                val conv = SmsConversation(
                    id = convId,
                    userId = uid,
                    numberId = numberDocId,
                    virtualNumber = dto.virtualNumber,
                    remoteNumber = dto.remoteNumber,
                    contactName = dto.senderName.ifBlank { dto.remoteNumber },
                    lastMessage = dto.body.take(1000),
                    unreadCount = if (dto.unread) 1L else 0L
                )
                convRef.set(conv.toCreateMap()).await()
            } else {
                convRef.update(
                    mapOf(
                        "lastMessage" to dto.body.take(1000),
                        "unreadCount" to portal.unreadCount.toLong(),
                        "contactName" to dto.senderName.ifBlank { dto.remoteNumber },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val msgRef = db.collection("users").document(uid).collection("sms_messages").document(dto.messageId)
            val msgSnap = msgRef.get().await()
            if (!msgSnap.exists()) {
                val sms = SmsMessage(
                    id = dto.messageId,
                    userId = uid,
                    numberId = numberDocId,
                    conversationId = convId,
                    virtualNumber = dto.virtualNumber,
                    remoteNumber = dto.remoteNumber,
                    senderName = dto.senderName.ifBlank { dto.remoteNumber },
                    direction = dto.direction,
                    body = dto.body.take(1000),
                    otpCode = dto.otpCode,
                    deliveryStatus = dto.deliveryStatus,
                    providerMessageSid = dto.providerMessageSid,
                    unread = dto.unread,
                    costCents = 0L
                )
                msgRef.set(sms.toCreateMap()).await()
            } else {
                msgRef.update(
                    mapOf(
                        "deliveryStatus" to dto.deliveryStatus,
                        "unread" to dto.unread,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        for (callDto in portal.calls) {
            if (callDto.callId.isBlank()) continue
            val callRef = db.collection("users").document(uid).collection("call_records").document(callDto.callId)
            val callSnap = callRef.get().await()
            if (!callSnap.exists()) {
                val rec = CallRecord(
                    id = callDto.callId,
                    userId = uid,
                    numberId = numberDocId,
                    virtualNumber = callDto.virtualNumber,
                    remoteNumber = callDto.remoteNumber,
                    contactName = callDto.contactName.ifBlank { callDto.remoteNumber },
                    direction = callDto.direction,
                    status = callDto.status,
                    durationSeconds = callDto.durationSeconds,
                    costCents = 0L,
                    providerId = callDto.providerId,
                    providerCallSid = callDto.providerCallSid
                )
                callRef.set(rec.toCreateMap()).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/portal_sync")
        Result.failure(e)
    }

    suspend fun setActiveVirtualNumber(number: VirtualNumber): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).update(
            mapOf(
                "activeNumberId" to number.id,
                "activeNumberE164" to number.e164Number,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun updateNumberSettings(
        numberId: String,
        voiceEnabled: Boolean,
        smsEnabled: Boolean,
        voicemailEnabled: Boolean,
        forwardingEnabled: Boolean,
        forwardingNumber: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("virtual_numbers").document(numberId).update(
            mapOf(
                "voiceEnabled" to voiceEnabled,
                "smsEnabled" to smsEnabled,
                "voicemailEnabled" to voicemailEnabled,
                "forwardingEnabled" to forwardingEnabled,
                "forwardingNumber" to forwardingNumber.take(32),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/virtual_numbers/$numberId")
        Result.failure(e)
    }

    suspend fun updateNumberRenewal(
        numberId: String,
        expiresAtIso: String,
        renewalDateLabel: String,
        status: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("virtual_numbers").document(numberId).update(
            mapOf(
                "expiresAtIso" to expiresAtIso,
                "renewalDateLabel" to renewalDateLabel,
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/virtual_numbers/$numberId")
        Result.failure(e)
    }

    suspend fun markNumberReleased(profile: UserProfile, number: VirtualNumber): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("virtual_numbers").document(number.id).update(
            mapOf(
                "status" to "RELEASED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (profile.activeNumberId == number.id) {
            db.collection("users").document(uid).update(
                mapOf(
                    "activeNumberId" to "",
                    "activeNumberE164" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        try {
            db.collection("number_directory").document(directoryDocId(number.e164Number)).delete().await()
        } catch (_: Exception) {
            // Best-effort directory cleanup on release
        }

        val notif = AppNotification(
            userId = uid,
            title = "Virtual Number Released",
            body = "${number.e164Number} was released with ${number.providerId}.",
            category = "BILLING",
            unread = true
        )
        db.collection("users").document(uid).collection("notifications").document().set(notif.toCreateMap()).await()
        logAuditEvent(uid, profile.email, "NUMBER_RELEASED", "users/$uid/virtual_numbers/${number.id}", "Released ${number.e164Number}")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/virtual_numbers/${number.id}")
        Result.failure(e)
    }

    suspend fun markNumberMessagesReadInFirestore(numberId: String, messages: List<SmsMessage>): Result<Unit> = try {
        val uid = requireUserId()
        messages.filter { it.numberId == numberId && it.unread && it.id.isNotBlank() }.forEach { msg ->
            db.collection("users").document(uid).collection("sms_messages").document(msg.id)
                .update(mapOf("unread" to false, "updatedAt" to FieldValue.serverTimestamp())).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/sms_messages")
        Result.failure(e)
    }

    suspend fun markConversationRead(conversationId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("conversations").document(conversationId).update(
            mapOf(
                "unreadCount" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/conversations/$conversationId")
        Result.failure(e)
    }

    suspend fun recordConfirmedOutboundSms(
        profile: UserProfile,
        number: VirtualNumber,
        existingConversationId: String?,
        remoteNumber: String,
        contactName: String,
        body: String,
        providerMessageSid: String,
        deliveryStatus: String,
        smsCostCents: Long
    ): Result<String> = try {
        val uid = requireUserId()
        val trimmedBody = body.trim().take(1000)
        val convCol = db.collection("users").document(uid).collection("conversations")
        val convId = if (!existingConversationId.isNullOrBlank()) {
            convCol.document(existingConversationId).update(
                mapOf(
                    "lastMessage" to trimmedBody,
                    "unreadCount" to 0L,
                    "contactName" to contactName.ifBlank { remoteNumber },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            existingConversationId
        } else {
            val newConvRef = convCol.document()
            val conv = SmsConversation(
                id = newConvRef.id,
                userId = uid,
                numberId = number.id,
                virtualNumber = number.e164Number,
                remoteNumber = remoteNumber,
                contactName = contactName.ifBlank { remoteNumber },
                lastMessage = trimmedBody,
                unreadCount = 0L
            )
            newConvRef.set(conv.toCreateMap()).await()
            newConvRef.id
        }

        val sms = SmsMessage(
            userId = uid,
            numberId = number.id,
            conversationId = convId,
            virtualNumber = number.e164Number,
            remoteNumber = remoteNumber,
            senderName = number.e164Number,
            direction = "OUTBOUND",
            body = trimmedBody,
            otpCode = "",
            deliveryStatus = deliveryStatus,
            providerMessageSid = providerMessageSid,
            unread = false,
            costCents = smsCostCents
        )
        db.collection("users").document(uid).collection("sms_messages").document().set(sms.toCreateMap()).await()
        Result.success(convId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/sms_messages")
        Result.failure(e)
    }

    suspend fun recordConfirmedCall(
        number: VirtualNumber,
        remoteNumber: String,
        contactName: String,
        providerCallSid: String,
        status: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val rec = CallRecord(
            userId = uid,
            numberId = number.id,
            virtualNumber = number.e164Number,
            remoteNumber = remoteNumber,
            contactName = contactName.ifBlank { remoteNumber },
            direction = "OUTGOING",
            status = status,
            durationSeconds = 0L,
            costCents = 0L,
            providerId = number.providerId,
            providerCallSid = providerCallSid
        )
        db.collection("users").document(uid).collection("call_records").document().set(rec.toCreateMap()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/call_records")
        Result.failure(e)
    }

    suspend fun changeSubscriptionPlan(
        profile: UserProfile,
        targetPlan: SubscriptionPlan,
        billingCycle: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val price = if (billingCycle == "ANNUAL") targetPlan.annualPriceCents else targetPlan.monthlyPriceCents
        if (price > 0L) {
            require(profile.walletBalanceCents >= price) {
                "Insufficient wallet balance for ${targetPlan.name} ($billingCycle). Payment gateway activation required to fund wallet."
            }
        }
        val newBalance = (profile.walletBalanceCents - price).coerceAtLeast(0L)
        db.collection("users").document(uid).update(
            mapOf(
                "subscriptionTier" to targetPlan.tier,
                "billingCycle" to billingCycle,
                "subscriptionStatus" to "ACTIVE",
                "walletBalanceCents" to newBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (price > 0L) {
            val tx = WalletTransaction(
                userId = uid,
                txType = "SUBSCRIPTION",
                amountCents = -price,
                description = "${targetPlan.name} ($billingCycle)",
                status = "COMPLETED",
                referenceId = targetPlan.id
            )
            db.collection("users").document(uid).collection("transactions").document().set(tx.toCreateMap()).await()
        }
        logAuditEvent(uid, profile.email, "SUBSCRIPTION_CHANGE", "users/$uid", "Changed to ${targetPlan.tier} ($billingCycle)")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun cancelSubscription(profile: UserProfile): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).update(
            mapOf(
                "subscriptionTier" to "FREE",
                "subscriptionStatus" to "CANCELLED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAuditEvent(uid, profile.email, "SUBSCRIPTION_CANCEL", "users/$uid", "Cancelled paid subscription")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun updateUserProfilePreferences(
        displayName: String? = null,
        preferredCountryIso: String? = null,
        preferredProviderId: String? = null,
        smsNotificationsEnabled: Boolean? = null,
        callNotificationsEnabled: Boolean? = null,
        languageCode: String? = null,
        accountStatus: String? = null
    ): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (displayName != null && displayName.isNotBlank()) updates["displayName"] = displayName.trim().take(100)
        if (preferredCountryIso != null) updates["preferredCountryIso"] = preferredCountryIso.take(2)
        if (preferredProviderId != null && preferredProviderId in setOf("TWILIO", "TELNYX", "VONAGE")) {
            updates["preferredProviderId"] = preferredProviderId
        }
        if (smsNotificationsEnabled != null) updates["smsNotificationsEnabled"] = smsNotificationsEnabled
        if (callNotificationsEnabled != null) updates["callNotificationsEnabled"] = callNotificationsEnabled
        if (languageCode != null) updates["languageCode"] = languageCode.take(10)
        if (accountStatus != null) updates["accountStatus"] = accountStatus
        db.collection("users").document(uid).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    private fun directoryDocId(e164Number: String): String =
        "num_" + e164Number.filter { it.isDigit() }

    private suspend fun syncNumberDirectoryEntry(
        uid: String,
        number: VirtualNumber,
        displayName: String,
        consentGranted: Boolean
    ) {
        val docId = directoryDocId(number.e164Number)
        if (docId == "num_") return
        val ref = db.collection("number_directory").document(docId)
        val safeName = displayName.trim().ifBlank { "SOLEX Member" }.take(100)
        val snap = try {
            ref.get().await()
        } catch (_: Exception) {
            null
        }
        if (snap != null && snap.exists()) {
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "consentGranted" to consentGranted,
                    "identitySource" to if (consentGranted) {
                        "SOLEX Consented Account Directory"
                    } else {
                        "SOLEX Private Registry (Consent Not Granted)"
                    },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val entry = NumberDirectoryEntry(
                id = docId,
                ownerUid = uid,
                e164Number = number.e164Number,
                countryIso = number.countryIso,
                countryName = number.countryName,
                dialCode = number.resolvedDialCode(),
                countryFlag = number.resolvedFlag(),
                displayName = safeName,
                organizationName = "",
                verifiedBusiness = false,
                consentGranted = consentGranted,
                identitySource = if (consentGranted) {
                    "SOLEX Consented Account Directory"
                } else {
                    "SOLEX Private Registry (Consent Not Granted)"
                }
            )
            ref.set(entry.toCreateMap()).await()
        }
    }

    suspend fun updateIdentityLookupConsent(
        profile: UserProfile,
        numbers: List<VirtualNumber>,
        consentGranted: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).update(
            mapOf(
                "shareIdentityWithConsent" to consentGranted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        numbers.filter { it.status == "ACTIVE" || it.status == "INACTIVE" }.forEach { num ->
            syncNumberDirectoryEntry(
                uid = uid,
                number = num,
                displayName = profile.displayName,
                consentGranted = consentGranted
            )
        }
        logAuditEvent(
            uid,
            profile.email,
            "DIRECTORY_CONSENT_UPDATE",
            "users/$uid",
            "Updated SOLEX Number Directory consentGranted=$consentGranted"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    /**
     * Reads only consented / owner / admin-authorized SOLEX directory records.
     * PERMISSION_DENIED on private unconsented records returns null safely without error leakage.
     */
    suspend fun lookupSolexConsentedDirectory(e164Number: String): NumberDirectoryEntry? {
        val docId = directoryDocId(e164Number)
        if (docId.length <= 5) return null
        return try {
            val snap = db.collection("number_directory").document(docId).get().await()
            if (snap.exists()) {
                snap.toObject(NumberDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createSupportTicket(subject: String, category: String, message: String): Result<Unit> = try {
        val uid = requireUserId()
        require(subject.trim().length >= 3) { "Subject must be at least 3 characters." }
        require(message.trim().length >= 5) { "Message must be at least 5 characters." }
        val ticket = SupportTicket(
            userId = uid,
            subject = subject.trim().take(140),
            category = category,
            message = message.trim().take(2000),
            status = "OPEN",
            adminReply = ""
        )
        db.collection("users").document(uid).collection("support_tickets").document().set(ticket.toCreateMap()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/support_tickets")
        Result.failure(e)
    }

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> = try {
        val uid = requireUserId()
        notifications.filter { it.unread && it.id.isNotBlank() }.forEach { notif ->
            db.collection("users").document(uid).collection("notifications").document(notif.id)
                .update(mapOf("unread" to false, "updatedAt" to FieldValue.serverTimestamp())).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}/notifications")
        Result.failure(e)
    }

    // --- ADMIN ACTIONS ---

    suspend fun adminToggleCountry(country: CountryConfig, enabled: Boolean, actorEmail: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("countries").document(country.id).update(
            mapOf(
                "enabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAuditEvent(uid, actorEmail, "ADMIN_COUNTRY_TOGGLE", "countries/${country.id}", "${country.name} set enabled=$enabled")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "countries/${country.id}")
        Result.failure(e)
    }

    suspend fun adminUpdateCountryPricing(
        countryId: String,
        monthlyBaseCents: Long,
        callRateCents: Long,
        smsRateCents: Long,
        actorEmail: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("countries").document(countryId).update(
            mapOf(
                "monthlyBasePriceCents" to monthlyBaseCents.coerceAtLeast(0L),
                "callRatePerMinCents" to callRateCents.coerceAtLeast(0L),
                "smsRateCents" to smsRateCents.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAuditEvent(uid, actorEmail, "ADMIN_PRICING_UPDATE", "countries/$countryId", "Updated rates: base=$monthlyBaseCents, call=$callRateCents, sms=$smsRateCents")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "countries/$countryId")
        Result.failure(e)
    }

    suspend fun adminUpdatePlanPricing(
        planId: String,
        monthlyPriceCents: Long,
        annualPriceCents: Long,
        actorEmail: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("subscription_plans").document(planId).update(
            mapOf(
                "monthlyPriceCents" to monthlyPriceCents.coerceAtLeast(0L),
                "annualPriceCents" to annualPriceCents.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAuditEvent(uid, actorEmail, "ADMIN_PLAN_UPDATE", "subscription_plans/$planId", "Updated plan pricing monthly=$monthlyPriceCents annual=$annualPriceCents")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "subscription_plans/$planId")
        Result.failure(e)
    }

    suspend fun adminToggleUserSuspension(targetUser: UserProfile, suspend: Boolean, actorEmail: String): Result<Unit> = try {
        val uid = requireUserId()
        val newStatus = if (suspend) "SUSPENDED" else "ACTIVE"
        db.collection("users").document(targetUser.userId).update(
            mapOf(
                "accountStatus" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAuditEvent(uid, actorEmail, "ADMIN_ACCOUNT_STATUS", "users/${targetUser.userId}", "Set ${targetUser.email} status=$newStatus")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${targetUser.userId}")
        Result.failure(e)
    }

    suspend fun adminIssueCreditAdjustment(
        targetUser: UserProfile,
        creditCents: Long,
        reason: String,
        txType: String,
        actorEmail: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(creditCents > 0L) { "Amount must be positive" }
        val newBalance = (targetUser.walletBalanceCents + creditCents).coerceAtMost(10_000_000L)
        db.collection("users").document(targetUser.userId).update(
            mapOf(
                "walletBalanceCents" to newBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val tx = WalletTransaction(
            userId = targetUser.userId,
            txType = txType,
            amountCents = creditCents,
            description = reason.ifBlank { "Verified account credit" },
            status = "COMPLETED",
            referenceId = "admin_${uid.take(8)}"
        )
        db.collection("users").document(targetUser.userId).collection("transactions").document().set(tx.toCreateMap()).await()
        logAuditEvent(uid, actorEmail, "ADMIN_WALLET_CREDIT", "users/${targetUser.userId}", "Credited ${creditCents}c ($txType) to ${targetUser.email}")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${targetUser.userId}/transactions")
        Result.failure(e)
    }

    private suspend fun logAuditEvent(
        actorUid: String,
        actorEmail: String,
        action: String,
        targetPath: String,
        summary: String
    ) {
        try {
            val entry = AuditLogEntry(
                actorUid = actorUid,
                actorEmail = actorEmail,
                action = action,
                targetPath = targetPath,
                summary = summary
            )
            db.collection("audit_logs").document().set(entry.toCreateMap()).await()
        } catch (_: Exception) {
            // Non-blocking audit log
        }
    }
}
