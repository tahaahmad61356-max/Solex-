package com.example.feature.numbers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.PhoneForwarded
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexSectionHeader
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.designsystem.formatDuration
import com.example.core.model.VirtualNumber
import com.example.core.telecom.TelecomMessages
import com.example.navigation.SolexMainUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

private data class PortalMessageUi(
    val id: String,
    val senderName: String,
    val remoteNumber: String,
    val direction: String,
    val body: String,
    val otpCode: String,
    val deliveryStatus: String,
    val unread: Boolean,
    val timestampLabel: String
)

private data class PortalCallUi(
    val id: String,
    val remoteNumber: String,
    val contactName: String,
    val direction: String,
    val status: String,
    val durationSeconds: Long,
    val timestampLabel: String
)

@Composable
fun NumberProfilePortalScreen(
    numberId: String,
    uiState: SolexMainUiState,
    onBack: () -> Unit,
    onRefreshPortal: (numberId: String, markRead: Boolean) -> Unit,
    onClearPortalSnapshot: () -> Unit,
    onSetActiveNumber: (VirtualNumber) -> Unit,
    onUpdateNumberRouting: (String, Boolean, Boolean, Boolean, Boolean, String) -> Unit,
    onRenewNumber: (VirtualNumber) -> Unit,
    onReleaseNumber: (VirtualNumber) -> Unit,
    onSendSms: (numberId: String, remoteNumber: String, body: String) -> Unit
) {
    BackHandler(onBack = onBack)

    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    val number = remember(uiState.numbers, numberId) {
        uiState.numbers.firstOrNull { it.id == numberId }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var copiedNotice by remember { mutableStateOf<String?>(null) }
    var showReleaseConfirm by remember { mutableStateOf(false) }

    // Initial load + automatic background refresh every 10s while the portal stays open
    LaunchedEffect(numberId) {
        onRefreshPortal(numberId, true)
        while (true) {
            delay(10_000L)
            onRefreshPortal(numberId, false)
        }
    }

    DisposableEffect(numberId) {
        onDispose { onClearPortalSnapshot() }
    }

    if (number == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Number Profile", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(20.dp))
            SolexEmptyState(
                icon = Icons.Rounded.SimCard,
                title = "Number Not Found",
                subtitle = "This virtual number could not be found in your verified SOLEX numbers.",
                actionLabel = "Go Back",
                onAction = onBack
            )
        }
        return
    }

    val snapshot = uiState.activePortalSnapshot?.takeIf { it.number.numberId == number.id }

    // Merge real messages from backend portal snapshot + Firestore strictly for this numberId
    val portalMessages = remember(snapshot, uiState.messages, number.id, number.e164Number) {
        val byKey = linkedMapOf<String, PortalMessageUi>()
        snapshot?.messages?.forEach { dto ->
            val key = dto.providerMessageSid.ifBlank { dto.messageId }
            byKey[key] = PortalMessageUi(
                id = dto.messageId.ifBlank { key },
                senderName = dto.senderName.ifBlank { dto.remoteNumber },
                remoteNumber = dto.remoteNumber,
                direction = dto.direction,
                body = dto.body,
                otpCode = dto.otpCode,
                deliveryStatus = dto.deliveryStatus,
                unread = dto.unread,
                timestampLabel = dto.receivedAtIso.take(19).replace("T", " ")
            )
        }
        uiState.messages
            .filter { it.numberId == number.id || it.virtualNumber == number.e164Number }
            .forEach { msg ->
                val key = msg.providerMessageSid.ifBlank { msg.id }
                if (!byKey.containsKey(key)) {
                    val ts = msg.createdAt?.toDate()?.let { dateFormatter.format(it) }
                        ?: msg.receivedAtIso.take(19).replace("T", " ").ifBlank { "Recorded" }
                    byKey[key] = PortalMessageUi(
                        id = msg.id.ifBlank { key },
                        senderName = msg.senderName.ifBlank { msg.remoteNumber },
                        remoteNumber = msg.remoteNumber,
                        direction = msg.direction,
                        body = msg.body,
                        otpCode = msg.otpCode,
                        deliveryStatus = msg.deliveryStatus,
                        unread = msg.unread,
                        timestampLabel = ts
                    )
                }
            }
        byKey.values.toList().reversed()
    }

    val otpMessages = remember(portalMessages) {
        portalMessages.filter { it.otpCode.isNotBlank() }
    }

    val unreadCount = remember(portalMessages, snapshot) {
        maxOf(
            snapshot?.unreadCount ?: 0,
            portalMessages.count { it.unread }
        )
    }

    val portalCalls = remember(snapshot, uiState.calls, number.id, number.e164Number) {
        val byKey = linkedMapOf<String, PortalCallUi>()
        snapshot?.calls?.forEach { c ->
            val key = c.providerCallSid.ifBlank { c.callId }
            byKey[key] = PortalCallUi(
                id = c.callId.ifBlank { key },
                remoteNumber = c.remoteNumber,
                contactName = c.contactName.ifBlank { c.remoteNumber },
                direction = c.direction,
                status = c.status,
                durationSeconds = c.durationSeconds,
                timestampLabel = c.createdAtIso.take(19).replace("T", " ")
            )
        }
        uiState.calls
            .filter { it.numberId == number.id || it.virtualNumber == number.e164Number }
            .forEach { c ->
                val key = c.providerCallSid.ifBlank { c.id }
                if (!byKey.containsKey(key)) {
                    val ts = c.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Recorded"
                    byKey[key] = PortalCallUi(
                        id = c.id.ifBlank { key },
                        remoteNumber = c.remoteNumber,
                        contactName = c.contactName.ifBlank { c.remoteNumber },
                        direction = c.direction,
                        status = c.status,
                        durationSeconds = c.durationSeconds,
                        timestampLabel = ts
                    )
                }
            }
        byKey.values.toList()
    }

    val statusColor = when (number.status.uppercase()) {
        "ACTIVE" -> SolexColors.SuccessGreen
        "EXPIRED" -> SolexColors.ErrorRed
        else -> SolexColors.WarningAmber
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Portal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("portal_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to numbers")
                }
                Text(
                    text = "${number.resolvedFlag()} Number Profile & OTP Portal",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { onRefreshPortal(number.id, true) },
                modifier = Modifier.testTag("portal_refresh_button")
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = "Refresh inbox",
                    tint = LocalSolexColors.current.cyanAccent
                )
            }
        }

        // Hero Number Identity Header Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = number.status == "ACTIVE",
                glowAccent = if (number.status == "ACTIVE") SolexColors.NeonCyan else statusColor
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SolexColors.ElectricBlue.copy(alpha = 0.18f))
                                .border(1.dp, LocalSolexColors.current.cyanAccent.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(number.resolvedFlag(), style = MaterialTheme.typography.headlineMedium)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${number.countryName} (${number.resolvedDialCode()})",
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalSolexColors.current.cyanAccent
                            )
                            Text(
                                text = number.e164Number,
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${number.numberType} • ${number.providerId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        SolexStatusChip(number.status, statusColor)
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = SolexColors.ElectricBlue.copy(alpha = 0.16f),
                            contentColor = LocalSolexColors.current.cyanAccent,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, LocalSolexColors.current.cyanAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    clipboard.setText(AnnotatedString(number.e164Number))
                                    copiedNotice = "Copied ${number.e164Number}"
                                }
                                .testTag("portal_copy_number")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy number", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (copiedNotice != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = copiedNotice!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalSolexColors.current.success
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SolexStatusChip(
                        label = if (number.smsEnabled) "SMS: ACTIVE" else "SMS: OFF",
                        color = if (number.smsEnabled) SolexColors.SuccessGreen else SolexColors.MutedGrey
                    )
                    SolexStatusChip(
                        label = if (number.voiceEnabled) "VOICE: ACTIVE" else "VOICE: OFF",
                        color = if (number.voiceEnabled) SolexColors.NeonCyan else SolexColors.MutedGrey
                    )
                    if (unreadCount > 0) {
                        Badge { Text("$unreadCount NEW") }
                    }
                }
            }
        }

        // Segmented Portal Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                0 to "OTP & SMS (${portalMessages.size})",
                1 to "Calls (${portalCalls.size})",
                2 to "Profile & Settings"
            ).forEach { (idx, label) ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { selectedTab = idx }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) SolexColors.PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                var toInput by remember { mutableStateOf("") }
                var bodyInput by remember { mutableStateOf("") }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!uiState.telecomConnection.providerConnected) {
                        item {
                            TelecomStatusBadge(
                                connected = false,
                                label = TelecomMessages.SERVICE_NOT_ACTIVATED
                            )
                        }
                    }

                    if (otpMessages.isNotEmpty()) {
                        item {
                            SolexSectionHeader(title = "Detected OTP & Verification Codes")
                        }
                        items(otpMessages, key = { "otp_${it.id}" }) { otpMsg ->
                            SolexGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                highlighted = true,
                                glowAccent = SolexColors.NeonCyan
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Key, contentDescription = "OTP code", tint = SolexColors.NeonCyan)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = otpMsg.otpCode,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SolexColors.NeonCyan
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(otpMsg.otpCode))
                                            copiedNotice = "Copied OTP code ${otpMsg.otpCode}"
                                        },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copy OTP")
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "From: ${otpMsg.senderName} (${otpMsg.remoteNumber})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = otpMsg.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Received: ${otpMsg.timestampLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalSolexColors.current.cyanAccent
                                )
                            }
                        }
                    }

                    item {
                        SolexSectionHeader(
                            title = "SMS Inbox & History",
                            actionLabel = if (uiState.portalRefreshing) "Syncing..." else "Refresh",
                            onAction = { onRefreshPortal(number.id, true) }
                        )
                    }

                    if (portalMessages.isEmpty()) {
                        item {
                            SolexEmptyState(
                                icon = Icons.Rounded.Message,
                                title = TelecomMessages.NO_MESSAGES_RECEIVED,
                                subtitle = "Incoming webhook SMS messages and verification codes sent to ${number.e164Number} appear here automatically."
                            )
                        }
                    } else {
                        items(portalMessages, key = { it.id }) { msg ->
                            SolexGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                highlighted = msg.unread,
                                glowAccent = if (msg.unread) SolexColors.Violet else LocalSolexColors.current.cardBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (msg.direction == "OUTBOUND") "To: ${msg.remoteNumber}" else msg.senderName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = msg.remoteNumber,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = LocalSolexColors.current.cyanAccent
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (msg.unread) SolexStatusChip("UNREAD", SolexColors.Violet)
                                        SolexStatusChip(msg.deliveryStatus, SolexColors.SuccessGreen)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                if (msg.otpCode.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SolexStatusChip("OTP: ${msg.otpCode}", SolexColors.NeonCyan)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${msg.direction} • ${msg.timestampLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Send SMS from this specific real number
                    if (number.status == "ACTIVE" && number.smsEnabled) {
                        item {
                            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Send SMS from ${number.e164Number}", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = toInput,
                                    onValueChange = { toInput = it },
                                    label = { Text("Recipient E.164 Number") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = bodyInput,
                                        onValueChange = { bodyInput = it },
                                        label = { Text("Message") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            if (toInput.isNotBlank() && bodyInput.isNotBlank()) {
                                                onSendSms(number.id, toInput, bodyInput)
                                                bodyInput = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet)))
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send SMS", tint = SolexColors.PureWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (portalCalls.isEmpty()) {
                        item {
                            SolexEmptyState(
                                icon = Icons.Rounded.Call,
                                title = "No Call Records Yet",
                                subtitle = "Incoming and outgoing voice calls for ${number.e164Number} will be listed here when routed through the connected carrier."
                            )
                        }
                    } else {
                        items(portalCalls, key = { it.id }) { call ->
                            val isMissed = call.status in listOf("MISSED", "DECLINED", "FAILED")
                            val icon = when {
                                isMissed -> Icons.Rounded.CallMissed
                                call.direction == "INCOMING" -> Icons.Rounded.CallReceived
                                else -> Icons.Rounded.CallMade
                            }
                            val accent = if (isMissed) SolexColors.ErrorRed else LocalSolexColors.current.success
                            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = call.direction, tint = accent, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(call.contactName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${call.remoteNumber} • ${call.timestampLabel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            formatDuration(call.durationSeconds),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        SolexStatusChip(call.status, accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                var voice by remember(number.id) { mutableStateOf(number.voiceEnabled) }
                var sms by remember(number.id) { mutableStateOf(number.smsEnabled) }
                var voicemail by remember(number.id) { mutableStateOf(number.voicemailEnabled) }
                var forwarding by remember(number.id) { mutableStateOf(number.forwardingEnabled) }
                var forwardNum by remember(number.id) { mutableStateOf(number.forwardingNumber) }
                val isPrimaryLine = uiState.profile?.activeNumberId == number.id

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SolexGlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = SolexColors.NeonCyan) {
                            Text("Verified Number Profile", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            ProfileSpecRow("Country", "${number.resolvedFlag()} ${number.countryName}")
                            ProfileSpecRow("Dialing Code", number.resolvedDialCode())
                            ProfileSpecRow("Virtual Number", number.e164Number)
                            ProfileSpecRow("Status", number.status)
                            ProfileSpecRow("Number Type", number.numberType)
                            ProfileSpecRow("Carrier Provider", number.providerId)
                            ProfileSpecRow("Carrier SID", number.providerNumberSid)
                            ProfileSpecRow(
                                "Activated",
                                number.activatedAtIso.take(10).ifBlank {
                                    number.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Confirmed"
                                }
                            )
                            ProfileSpecRow(
                                "Expires / Renews",
                                number.expiresAtIso.take(10).ifBlank { number.renewalDateLabel.ifBlank { "Monthly" } }
                            )
                            ProfileSpecRow(
                                "Assigned User",
                                listOfNotNull(
                                    uiState.profile?.displayName?.takeIf { it.isNotBlank() },
                                    uiState.profile?.email?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ").ifBlank { number.userId }
                            )
                            ProfileSpecRow("SMS Reception", if (number.smsEnabled) "Enabled (Webhook Active)" else "Disabled")
                            ProfileSpecRow("Incoming Calls", if (number.voiceEnabled) "Supported (Active)" else "Disabled")
                        }
                    }

                    item {
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Number Routing Settings", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            PortalToggleRow("Voice Calling", Icons.Rounded.Call, voice) { voice = it }
                            PortalToggleRow("SMS Reception & Outbound", Icons.Rounded.Message, sms) { sms = it }
                            PortalToggleRow("Cloud Voicemail", Icons.Rounded.SimCard, voicemail) { voicemail = it }
                            PortalToggleRow("Call Forwarding", Icons.Rounded.PhoneForwarded, forwarding) { forwarding = it }
                            if (forwarding) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = forwardNum,
                                    onValueChange = { forwardNum = it },
                                    label = { Text("Forwarding Target (E.164)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            SolexGradientButton(
                                text = "Save Number Settings",
                                onClick = {
                                    onUpdateNumberRouting(number.id, voice, sms, voicemail, forwarding, forwardNum)
                                }
                            )
                        }
                    }

                    item {
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Subscription & Lifecycle", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            if (number.status == "ACTIVE" && !isPrimaryLine) {
                                OutlinedButton(
                                    onClick = { onSetActiveNumber(number) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Set as Primary Outbound Line")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            if (number.status != "RELEASED") {
                                OutlinedButton(
                                    onClick = { onRenewNumber(number) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Renew Subscription (+30 Days)")
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showReleaseConfirm = true },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SolexColors.ErrorRed)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Release Virtual Number", color = SolexColors.ErrorRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReleaseConfirm) {
        AlertDialog(
            onDismissRequest = { showReleaseConfirm = false },
            title = { Text("Release ${number.e164Number}?") },
            text = {
                Text("Releasing disconnects this virtual number with ${number.providerId}. Any incoming calls or OTP SMS sent afterward will no longer arrive.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReleaseConfirm = false
                        onReleaseNumber(number)
                    }
                ) {
                    Text("Release Number", color = SolexColors.ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReleaseConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileSpecRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun PortalToggleRow(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = LocalSolexColors.current.cyanAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
