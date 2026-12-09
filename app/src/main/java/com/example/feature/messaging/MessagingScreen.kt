package com.example.feature.messaging

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.model.SmsConversation
import com.example.core.telecom.TelecomMessages
import com.example.navigation.SolexMainUiState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingScreen(
    uiState: SolexMainUiState,
    onSendSms: (conversationId: String?, remoteNumber: String, contactName: String, body: String) -> Unit,
    onMarkConversationRead: (String) -> Unit,
    onOpenNumberPortal: (String) -> Unit
) {
    var activeConversation by remember { mutableStateOf<SmsConversation?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("ALL") }
    var showNewMessageSheet by remember { mutableStateOf(false) }

    val timeFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val providerConnected = uiState.telecomConnection.providerConnected

    if (activeConversation != null) {
        val conv = activeConversation!!
        BackHandler { activeConversation = null }
        val threadMessages = remember(uiState.messages, conv.id) {
            uiState.messages.filter { it.conversationId == conv.id }
        }
        var draftText by remember { mutableStateOf("") }
        val initials = conv.contactName.ifBlank { conv.remoteNumber }.trim().take(2).uppercase()

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { activeConversation = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to inbox")
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials, style = MaterialTheme.typography.labelLarge, color = SolexColors.PureWhite)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = conv.contactName.ifBlank { conv.remoteNumber },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Line: ${conv.virtualNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalSolexColors.current.cyanAccent
                            )
                        }
                    }
                    if (conv.numberId.isNotBlank()) {
                        TextButton(onClick = { onOpenNumberPortal(conv.numberId) }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("OTP Portal")
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (threadMessages.isEmpty()) {
                    item {
                        SolexEmptyState(
                            icon = Icons.Rounded.Message,
                            title = TelecomMessages.NO_MESSAGES_RECEIVED,
                            subtitle = "Messages sent or received through ${conv.virtualNumber} appear here."
                        )
                    }
                } else {
                    items(threadMessages, key = { it.id }) { msg ->
                        val isOutbound = msg.direction == "OUTBOUND"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isOutbound) Arrangement.End else Arrangement.Start
                        ) {
                            val bubbleShape = if (isOutbound) {
                                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
                            } else {
                                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .clip(bubbleShape)
                                    .background(
                                        if (isOutbound) {
                                            Brush.linearGradient(
                                                colors = listOf(SolexColors.OutboundBubbleStart, SolexColors.OutboundBubbleEnd)
                                            )
                                        } else {
                                            Brush.linearGradient(
                                                colors = listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)
                                            )
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isOutbound) SolexColors.PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                                if (msg.otpCode.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    SolexStatusChip("OTP: ${msg.otpCode}", SolexColors.NeonCyan)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val ts = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: msg.receivedAtIso.take(16)
                                    Text(
                                        "$ts • ${msg.deliveryStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOutbound) SolexColors.PureWhite.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        Icons.Rounded.DoneAll,
                                        contentDescription = msg.deliveryStatus,
                                        tint = if (isOutbound) SolexColors.PureWhite else LocalSolexColors.current.cyanAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text(if (providerConnected) "Type an SMS..." else TelecomMessages.SERVICE_NOT_ACTIVATED) },
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        focusedBorderColor = LocalSolexColors.current.cyanAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onSendSms(conv.id, conv.remoteNumber, conv.contactName, draftText)
                            draftText = ""
                        }
                    },
                    enabled = providerConnected && draftText.isNotBlank(),
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet)))
                        .testTag("sms_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send SMS", tint = SolexColors.PureWhite)
                }
            }
        }
    } else {
        val filteredConversations = remember(uiState.conversations, uiState.messages, searchQuery, filterTab) {
            uiState.conversations.filter { conv ->
                val matchesSearch = searchQuery.isBlank() ||
                    conv.remoteNumber.contains(searchQuery, ignoreCase = true) ||
                    conv.contactName.contains(searchQuery, ignoreCase = true) ||
                    conv.lastMessage.contains(searchQuery, ignoreCase = true)
                val matchesTab = when (filterTab) {
                    "UNREAD" -> conv.unreadCount > 0
                    "SENT" -> uiState.messages.any { it.conversationId == conv.id && it.direction == "OUTBOUND" }
                    else -> true
                }
                matchesSearch && matchesTab
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Messages & OTP", style = MaterialTheme.typography.headlineMedium)
                        TelecomStatusBadge(
                            connected = providerConnected,
                            label = if (providerConnected) "SMS LIVE" else "NOT ACTIVATED"
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search sender or message...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LocalSolexColors.current.cyanAccent) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            focusedBorderColor = LocalSolexColors.current.cyanAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "Inbox", "SENT" to "Sent", "UNREAD" to "Unread").forEach { (key, label) ->
                            FilterChip(
                                selected = filterTab == key,
                                onClick = { filterTab = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (filteredConversations.isEmpty()) {
                    item {
                        SolexEmptyState(
                            icon = Icons.Rounded.Message,
                            title = TelecomMessages.NO_MESSAGES_RECEIVED,
                            subtitle = if (providerConnected) {
                                "Webhook SMS messages and verification codes sent to your active virtual numbers will appear here."
                            } else {
                                TelecomMessages.SERVICE_NOT_ACTIVATED
                            },
                            actionLabel = if (providerConnected) "Compose SMS" else null,
                            onAction = if (providerConnected) { { showNewMessageSheet = true } } else null
                        )
                    }
                } else {
                    items(filteredConversations, key = { it.id }) { conv ->
                        val initials = conv.contactName.ifBlank { conv.remoteNumber }.trim().take(2).uppercase()
                        SolexGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            highlighted = conv.unreadCount > 0,
                            glowAccent = if (conv.unreadCount > 0) SolexColors.NeonCyan else LocalSolexColors.current.cardBorder,
                            onClick = {
                                onMarkConversationRead(conv.id)
                                activeConversation = conv
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet)))
                                            .border(1.dp, if (conv.unreadCount > 0) SolexColors.NeonCyan else Color.Transparent, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SolexColors.PureWhite
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.contactName.ifBlank { conv.remoteNumber },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${conv.remoteNumber} -> ${conv.virtualNumber}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = LocalSolexColors.current.cyanAccent
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = conv.lastMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (conv.unreadCount > 0) {
                                    Badge { Text("${conv.unreadCount}") }
                                }
                            }
                        }
                    }
                }
            }

            if (providerConnected && uiState.numbers.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showNewMessageSheet = true },
                    containerColor = SolexColors.Violet,
                    contentColor = SolexColors.PureWhite,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(20.dp)
                        .testTag("new_sms_fab")
                ) {
                    Icon(Icons.Rounded.AddComment, contentDescription = "New SMS")
                }
            }
        }
    }

    if (showNewMessageSheet) {
        var recipient by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { showNewMessageSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Compose Carrier SMS", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient E.164 Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message body") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                SolexGradientButton(
                    text = "Send SMS",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    onClick = {
                        if (recipient.isNotBlank() && body.isNotBlank()) {
                            onSendSms(null, recipient, "", body)
                            showNewMessageSheet = false
                        }
                    }
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
