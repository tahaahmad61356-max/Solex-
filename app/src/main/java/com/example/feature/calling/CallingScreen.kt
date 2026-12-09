package com.example.feature.calling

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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.designsystem.formatCents
import com.example.core.designsystem.formatDuration
import com.example.core.telecom.TelecomMessages
import com.example.navigation.ActiveCallUiState
import com.example.navigation.SolexMainUiState

@Composable
fun CallingScreen(
    uiState: SolexMainUiState,
    onPlaceCall: (remoteNumber: String, contactName: String) -> Unit,
    onLookupNumber: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var dialedNumber by remember { mutableStateOf("") }
    var historyFilter by remember { mutableStateOf("ALL") }

    val providerConnected = uiState.telecomConnection.providerConnected
    val activeLine = remember(uiState.numbers, uiState.profile?.activeNumberId) {
        uiState.numbers.firstOrNull { it.id == uiState.profile?.activeNumberId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(0 to "Dialer", 1 to "Call History (${uiState.calls.size})").forEach { (idx, title) ->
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
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) SolexColors.PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Caller ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = activeLine?.let { "${it.resolvedFlag()} ${it.e164Number}" }
                                    ?: "No active virtual number",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = LocalSolexColors.current.cyanAccent
                            )
                        }
                        TelecomStatusBadge(
                            connected = providerConnected,
                            label = if (providerConnected) "VOICE LIVE" else "NOT ACTIVATED"
                        )
                    }

                    if (!providerConnected) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = TelecomMessages.SERVICE_NOT_ACTIVATED,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalSolexColors.current.warning
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    SolexGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        highlighted = dialedNumber.isNotEmpty()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dialedNumber.ifBlank { "Enter E.164 number (+44...)" },
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (dialedNumber.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (dialedNumber.length >= 4) {
                                IconButton(
                                    onClick = { onLookupNumber(dialedNumber) },
                                    modifier = Modifier.testTag("dialpad_lookup_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.PersonSearch,
                                        contentDescription = "Lookup Number Identity",
                                        tint = LocalSolexColors.current.cyanAccent
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (dialedNumber.isNotEmpty()) dialedNumber = dialedNumber.dropLast(1)
                                },
                                modifier = Modifier.testTag("dialpad_backspace")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                            }
                        }
                    }
                }

                val keys = listOf(
                    listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                    listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                    listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
                    listOf("*" to "", "0" to "+", "#" to "")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    keys.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { (digit, sub) ->
                                Surface(
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            dialedNumber += if (digit == "0" && dialedNumber.isEmpty()) "+" else digit
                                        },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = digit,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        if (sub.isNotEmpty()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SolexGradientButton(
                    text = if (providerConnected) "Place Carrier Call" else "Carrier Call Unavailable",
                    icon = Icons.Rounded.Call,
                    enabled = providerConnected && activeLine != null && dialedNumber.isNotBlank() && !uiState.busy,
                    loading = uiState.busy,
                    testTag = "dialpad_call_button",
                    onClick = { onPlaceCall(dialedNumber, "") }
                )
            }
        } else {
            val filteredCalls = remember(uiState.calls, historyFilter) {
                if (historyFilter == "MISSED") {
                    uiState.calls.filter { it.status == "MISSED" || it.status == "DECLINED" }
                } else {
                    uiState.calls
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = historyFilter == "ALL",
                            onClick = { historyFilter = "ALL" },
                            label = { Text("All Calls") }
                        )
                        FilterChip(
                            selected = historyFilter == "MISSED",
                            onClick = { historyFilter = "MISSED" },
                            label = { Text("Missed / Declined") }
                        )
                    }
                }

                if (filteredCalls.isEmpty()) {
                    item {
                        SolexEmptyState(
                            icon = Icons.Rounded.Call,
                            title = "No Call Records",
                            subtitle = if (providerConnected) {
                                "Incoming and outgoing carrier calls will appear here with duration and status."
                            } else {
                                TelecomMessages.SERVICE_NOT_ACTIVATED
                            }
                        )
                    }
                } else {
                    items(filteredCalls, key = { it.id }) { call ->
                        SolexGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                dialedNumber = call.remoteNumber
                                selectedTab = 0
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val icon = when {
                                        call.status == "MISSED" || call.status == "DECLINED" -> Icons.Rounded.CallMissed
                                        call.direction == "INCOMING" -> Icons.Rounded.CallReceived
                                        else -> Icons.Rounded.CallMade
                                    }
                                    val color = if (call.status == "MISSED" || call.status == "DECLINED") SolexColors.ErrorRed else LocalSolexColors.current.success
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(color.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = call.status, tint = color, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(call.contactName.ifBlank { call.remoteNumber }, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${call.remoteNumber} • ${call.status} • ${formatDuration(call.durationSeconds)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        formatCents(call.costCents),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    SolexStatusChip(call.providerId, SolexColors.NeonCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveCallOverlay(
    callState: ActiveCallUiState,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onEndCall: () -> Unit
) {
    var showDtmfPad by remember { mutableStateOf(false) }
    var dtmfSequence by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SolexColors.ObsidianBg, Color(0xFF0E1B44), SolexColors.ObsidianBg)
                )
            )
            .systemBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TelecomStatusBadge(connected = true, label = "CARRIER VOICE: ${callState.statusLabel.ifBlank { "ACTIVE" }}")
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (callState.onHold) "On Hold" else "Dialing via ${callState.virtualNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SolexColors.SubtleTextDark
                )
                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = CircleShape,
                            ambientColor = SolexColors.Violet.copy(alpha = 0.65f),
                            spotColor = SolexColors.ElectricBlue.copy(alpha = 0.65f)
                        )
                        .clip(CircleShape)
                        .background(Brush.linearGradient(colors = listOf(SolexColors.Violet, SolexColors.ElectricBlue)))
                        .border(2.dp, SolexColors.NeonCyan.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "Caller Avatar",
                        tint = SolexColors.PureWhite,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = callState.contactName.ifBlank { callState.remoteNumber },
                    style = MaterialTheme.typography.headlineLarge,
                    color = SolexColors.PureWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = callState.remoteNumber,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = SolexColors.NeonCyan
                )
                if (callState.providerCallSid.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "SID: ${callState.providerCallSid}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SolexColors.SubtleTextDark
                    )
                }
                if (dtmfSequence.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "DTMF: $dtmfSequence",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SolexColors.NeonCyan
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showDtmfPad) {
                    SolexGlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#")).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { d ->
                                    Surface(
                                        shape = CircleShape,
                                        color = SolexColors.ElevatedNavy,
                                        modifier = Modifier.size(48.dp).clickable { dtmfSequence += d }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(d, style = MaterialTheme.typography.titleMedium, color = SolexColors.PureWhite)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CallControlButton(
                        icon = if (callState.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        label = if (callState.muted) "Muted" else "Mute",
                        active = callState.muted,
                        onClick = onToggleMute
                    )
                    CallControlButton(
                        icon = Icons.Rounded.Dialpad,
                        label = "Keypad",
                        active = showDtmfPad,
                        onClick = { showDtmfPad = !showDtmfPad }
                    )
                    CallControlButton(
                        icon = Icons.Rounded.VolumeUp,
                        label = "Speaker",
                        active = callState.speakerOn,
                        onClick = onToggleSpeaker
                    )
                    CallControlButton(
                        icon = if (callState.onHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        label = if (callState.onHold) "Resume" else "Hold",
                        active = callState.onHold,
                        onClick = onToggleHold
                    )
                }
                Spacer(modifier = Modifier.height(30.dp))
                Button(
                    onClick = onEndCall,
                    colors = ButtonDefaults.buttonColors(containerColor = SolexColors.ErrorRed),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(74.dp)
                        .shadow(14.dp, CircleShape, ambientColor = SolexColors.ErrorRed, spotColor = SolexColors.ErrorRed)
                        .testTag("active_call_end")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "Close call card", modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    if (active) Brush.linearGradient(listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue))
                    else Brush.linearGradient(listOf(SolexColors.ElevatedNavy, SolexColors.DeepNavy))
                )
                .border(
                    1.dp,
                    if (active) SolexColors.NeonCyan else SolexColors.SurfaceBorderDark,
                    CircleShape
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = SolexColors.PureWhite, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = SolexColors.SubtleTextDark)
    }
}
