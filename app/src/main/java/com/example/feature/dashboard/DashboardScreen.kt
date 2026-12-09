package com.example.feature.dashboard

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.core.designsystem.formatCents
import com.example.core.designsystem.formatDuration
import com.example.core.telecom.TelecomMessages
import com.example.navigation.SolexMainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: SolexMainUiState,
    onNavigateMarketplace: () -> Unit,
    onOpenNumberPortal: (String) -> Unit,
    onNavigateCalls: () -> Unit,
    onNavigateMessages: () -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateSubscriptions: () -> Unit,
    onNavigateLookup: () -> Unit,
    onNavigateSupport: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onMarkNotificationsRead: () -> Unit
) {
    val profile = uiState.profile
    val unreadNotifs = uiState.notifications.count { it.unread }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val activeNumObj = remember(uiState.numbers, profile?.activeNumberId) {
        uiState.numbers.firstOrNull { it.id == profile?.activeNumberId } ?: uiState.numbers.firstOrNull()
    }
    val countryFlag = remember(uiState.countries, activeNumObj?.countryIso, profile?.preferredCountryIso) {
        activeNumObj?.resolvedFlag()
            ?: uiState.countries.firstOrNull { it.isoCode == (profile?.preferredCountryIso ?: "GB") }?.flagEmoji
            ?: "🇬🇧"
    }
    val providerConnected = uiState.telecomConnection.providerConnected

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. User Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val initials = (profile?.displayName ?: "S").trim().take(2).uppercase()
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet)))
                            .border(1.5.dp, SolexColors.NeonCyan.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SolexColors.PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile?.displayName ?: "SOLEX Member",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val isPro = profile?.subscriptionTier == "PREMIUM"
                        Surface(
                            color = (if (isPro) SolexColors.WarningAmber else SolexColors.NeonCyan).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                (if (isPro) SolexColors.WarningAmber else SolexColors.NeonCyan).copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.clickable(onClick = onNavigateSubscriptions)
                        ) {
                            Text(
                                text = if (isPro) "Global Pro Active" else "Standard Plan • Upgrade",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPro) SolexColors.WarningAmber else LocalSolexColors.current.cyanAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.isAdmin) {
                        IconButton(
                            onClick = onNavigateAdmin,
                            modifier = Modifier.testTag("dashboard_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Admin Dashboard",
                                tint = SolexColors.Violet
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("dashboard_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifs > 0) {
                                        Badge { Text("$unreadNotifs") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = LocalSolexColors.current.cyanAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Account Balance Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = SolexColors.ElectricBlue.copy(alpha = 0.40f),
                        spotColor = SolexColors.NeonCyan.copy(alpha = 0.30f)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(SolexColors.BalanceCardStart, SolexColors.BalanceCardEnd)
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                SolexColors.NeonCyan.copy(alpha = 0.55f),
                                SolexColors.Violet.copy(alpha = 0.45f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable(onClick = onNavigateWallet)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Account Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolexColors.SubtleTextDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatCents(profile?.walletBalanceCents ?: 0L),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = SolexColors.PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (providerConnected) {
                                "${uiState.telecomConnection.activeProviderName} Connected"
                            } else {
                                TelecomMessages.SERVICE_NOT_ACTIVATED
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SolexColors.NeonCyan.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue)))
                            .clickable(onClick = onNavigateWallet)
                    ) {
                        Text(
                            text = "Billing",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SolexColors.PureWhite,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // 3. Active Real Number Card -> Opens Number Profile & OTP Portal
        item {
            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = activeNumObj != null,
                glowAccent = SolexColors.ElectricBlue,
                onClick = {
                    if (activeNumObj != null) onOpenNumberPortal(activeNumObj.id)
                    else onNavigateMarketplace()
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
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .border(1.dp, LocalSolexColors.current.cyanAccent.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = countryFlag, style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (activeNumObj != null) "${activeNumObj.countryName} (${activeNumObj.resolvedDialCode()})" else "Active Virtual Number",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = activeNumObj?.e164Number ?: "No Active Number",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                            if (activeNumObj != null) {
                                Text(
                                    text = "Tap to open Number Profile & OTP Portal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalSolexColors.current.cyanAccent
                                )
                            }
                        }
                    }
                    TelecomStatusBadge(
                        connected = providerConnected,
                        label = if (providerConnected) uiState.telecomConnection.activeProviderId else "INACTIVE"
                    )
                }
                if (activeNumObj == null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SolexGradientButton(
                        text = if (providerConnected) "Browse Available Numbers" else "Check Number Availability",
                        icon = Icons.Rounded.Public,
                        testTag = "dashboard_buy_number_cta",
                        onClick = onNavigateMarketplace
                    )
                }
            }
        }

        // 4. Quick Actions
        item {
            SolexSectionHeader(title = "Quick Actions")
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionIconTile(
                    icon = Icons.Rounded.PhoneAndroid,
                    label = "Numbers",
                    gradientColors = listOf(Color(0xFF3282FF), Color(0xFF1B57D6)),
                    modifier = Modifier.weight(1f).testTag("quick_buy_number"),
                    onClick = onNavigateMarketplace
                )
                QuickActionIconTile(
                    icon = Icons.Rounded.Message,
                    label = "OTP & SMS",
                    gradientColors = listOf(Color(0xFF00D4FF), Color(0xFF1F7EFF)),
                    modifier = Modifier.weight(1f).testTag("quick_send_sms"),
                    onClick = {
                        if (activeNumObj != null) onOpenNumberPortal(activeNumObj.id) else onNavigateMessages()
                    }
                )
                QuickActionIconTile(
                    icon = Icons.Rounded.Call,
                    label = "Voice Call",
                    gradientColors = listOf(Color(0xFF22D3A0), Color(0xFF0E9F72)),
                    modifier = Modifier.weight(1f).testTag("quick_make_call"),
                    onClick = onNavigateCalls
                )
                QuickActionIconTile(
                    icon = Icons.Rounded.Add,
                    label = "Wallet",
                    gradientColors = listOf(Color(0xFFFFB22E), Color(0xFFE97E18)),
                    modifier = Modifier.weight(1f).testTag("quick_add_funds"),
                    onClick = onNavigateWallet
                )
            }
        }

        // Support & Subscription quick row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SolexGlassCard(
                    modifier = Modifier.weight(1f),
                    glowAccent = SolexColors.Violet,
                    onClick = onNavigateSubscriptions
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = SolexColors.Violet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Plans", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (profile?.subscriptionTier == "PREMIUM") "Global Pro Active" else "Standard • View Pro",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalSolexColors.current.cyanAccent
                    )
                }
                SolexGlassCard(
                    modifier = Modifier.weight(1f).testTag("quick_support"),
                    glowAccent = SolexColors.SuccessGreen,
                    onClick = onNavigateSupport
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = LocalSolexColors.current.success, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Support", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Help & Compliance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Number Identity Lookup Card
        item {
            SolexGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_identity_lookup_card"),
                glowAccent = SolexColors.NeonCyan,
                onClick = onNavigateLookup
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SolexColors.NeonCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonSearch,
                                contentDescription = "Number Identity Lookup",
                                tint = LocalSolexColors.current.cyanAccent
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Number Identity Lookup", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Identify country flags & check lawful caller or consented SOLEX identity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = LocalSolexColors.current.cyanAccent
                    )
                }
            }
        }

        // 5. Recent Verified Activity
        item {
            SolexSectionHeader(
                title = "Recent Activity",
                actionLabel = "Calls",
                onAction = onNavigateCalls
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (uiState.calls.isEmpty() && uiState.conversations.isEmpty()) {
                SolexEmptyState(
                    icon = Icons.Rounded.Call,
                    title = if (providerConnected) "No Recent Telecom Activity" else TelecomMessages.SERVICE_NOT_ACTIVATED,
                    subtitle = if (providerConnected) {
                        "Verified incoming & outgoing calls and webhook SMS messages appear here."
                    } else {
                        "Configure your SOLEX telecom backend in Profile to connect licensed carriers."
                    },
                    actionLabel = "Open Marketplace",
                    onAction = onNavigateMarketplace
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.calls.take(2).forEach { call ->
                        val isMissed = call.status == "MISSED" || call.status == "DECLINED"
                        val icon = when {
                            isMissed -> Icons.Rounded.CallMissed
                            call.direction == "INCOMING" -> Icons.Rounded.CallReceived
                            else -> Icons.Rounded.CallMade
                        }
                        val accent = if (isMissed) SolexColors.ErrorRed else SolexColors.ElectricBlue
                        SolexGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onNavigateCalls
                        ) {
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
                                            .background(accent.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = call.direction, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${if (call.direction == "INCOMING") "Incoming" else "Outgoing"} • ${call.contactName.ifBlank { call.remoteNumber }}",
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatDuration(call.durationSeconds)} • ${call.providerId} • ${call.status}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    uiState.conversations.take(2).forEach { conv ->
                        SolexGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (conv.numberId.isNotBlank()) onOpenNumberPortal(conv.numberId)
                                else onNavigateMessages()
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
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(SolexColors.NeonCyan.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Message, contentDescription = "SMS", tint = LocalSolexColors.current.cyanAccent, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "SMS • ${conv.contactName.ifBlank { conv.remoteNumber }}",
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = conv.lastMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (conv.unreadCount > 0) {
                                        Badge { Text("${conv.unreadCount}") }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notifications", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = onMarkNotificationsRead) {
                        Text("Mark all read", color = LocalSolexColors.current.cyanAccent)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.notifications.isEmpty()) {
                    Text(
                        "No notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    uiState.notifications.take(10).forEach { item ->
                        SolexGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            highlighted = item.unread,
                            glowAccent = if (item.unread) SolexColors.NeonCyan else LocalSolexColors.current.cardBorder
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                if (item.unread) {
                                    SolexStatusChip("NEW", SolexColors.NeonCyan)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                item.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun QuickActionIconTile(
    icon: ImageVector,
    label: String,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = gradientColors.first().copy(alpha = 0.45f),
                    spotColor = gradientColors.first().copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(gradientColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = SolexColors.PureWhite,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
