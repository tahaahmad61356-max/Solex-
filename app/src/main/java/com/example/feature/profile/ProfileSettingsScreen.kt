package com.example.feature.profile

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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.database.AppPreferences
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.feature.auth.signOutSolex
import com.example.navigation.SolexMainUiState

@Composable
fun ProfileSettingsScreen(
    uiState: SolexMainUiState,
    preferences: AppPreferences,
    onUpdateDisplayName: (String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleNotifications: (calls: Boolean, sms: Boolean) -> Unit,
    onToggleIdentityConsent: (Boolean) -> Unit,
    onNavigateLookup: () -> Unit,
    onProbeBackend: (String) -> Unit,
    onRequestDeletion: () -> Unit,
    onNavigateSupport: () -> Unit,
    onNavigateAdmin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profile = uiState.profile
    val providerConnected = uiState.telecomConnection.providerConnected

    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var backendUrlInput by remember(preferences.backendBaseUrl) { mutableStateOf(preferences.backendBaseUrl) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val initials = (profile?.displayName ?: "S").trim().take(2).uppercase()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet)))
                        .border(2.dp, SolexColors.NeonCyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = SolexColors.PureWhite
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = profile?.displayName ?: "SOLEX Member",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = profile?.email ?: "Signed in with Google",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = LocalSolexColors.current.success.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, LocalSolexColors.current.success.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = LocalSolexColors.current.success,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "KYC Status: ${profile?.kycStatus ?: "UNVERIFIED"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalSolexColors.current.success
                        )
                    }
                }
            }
        }

        item {
            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                ProfileMenuRow(
                    icon = Icons.Rounded.PersonSearch,
                    iconTint = LocalSolexColors.current.cyanAccent,
                    title = "Number Identity Lookup",
                    subtitle = "Check country, public CNAM, or consented SOLEX identity",
                    modifier = Modifier.testTag("profile_lookup_button"),
                    onClick = onNavigateLookup
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                ProfileMenuRow(
                    icon = Icons.Rounded.SupportAgent,
                    iconTint = SolexColors.NeonCyan,
                    title = "Help & Support Tickets",
                    subtitle = "${uiState.tickets.size} ticket(s)",
                    modifier = Modifier.testTag("profile_support_button"),
                    onClick = onNavigateSupport
                )
                if (uiState.isAdmin) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 8.dp))
                    ProfileMenuRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        iconTint = SolexColors.Violet,
                        title = "SOLEX Admin Panel",
                        subtitle = "Countries, pricing, carrier providers & users",
                        modifier = Modifier.testTag("profile_admin_button"),
                        onClick = onNavigateAdmin
                    )
                }
            }
        }

        item {
            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = LocalSolexColors.current.cyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Account Identity", style = MaterialTheme.typography.titleMedium)
                    }
                    SolexStatusChip(profile?.accountStatus ?: "ACTIVE", SolexColors.SuccessGreen)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                SolexGradientButton(
                    text = "Save Display Name",
                    onClick = { onUpdateDisplayName(nameInput) }
                )
            }
        }

        item {
            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = SolexColors.Violet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Cosmic Dark Theme", style = MaterialTheme.typography.titleSmall)
                            Text("Midnight Navy SOLEX theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = preferences.darkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("dark_theme_switch")
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Language", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("en" to "English", "fr" to "Français", "de" to "Deutsch", "es" to "Español").forEach { (code, label) ->
                        FilterChip(
                            selected = preferences.selectedLanguage == code,
                            onClick = { onSelectLanguage(code) },
                            label = { Text(label) }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = LocalSolexColors.current.cyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Incoming Call Alerts", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(
                        checked = profile?.callNotificationsEnabled ?: true,
                        onCheckedChange = { onToggleNotifications(it, profile?.smsNotificationsEnabled ?: true) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = SolexColors.Violet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Incoming SMS & OTP Alerts", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(
                        checked = profile?.smsNotificationsEnabled ?: true,
                        onCheckedChange = { onToggleNotifications(profile?.callNotificationsEnabled ?: true, it) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = LocalSolexColors.current.cyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Share Display Name on SOLEX Lookups", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Opt in to show your display name when someone looks up your SOLEX number",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = profile?.shareIdentityWithConsent ?: false,
                        onCheckedChange = onToggleIdentityConsent,
                        modifier = Modifier.testTag("directory_consent_switch")
                    )
                }
            }
        }

        // Telecom Backend Endpoint Connection (Strict Real Provider Integration)
        item {
            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = !providerConnected,
                glowAccent = if (providerConnected) SolexColors.SuccessGreen else SolexColors.WarningAmber
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = LocalSolexColors.current.cyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Telecom Backend Connection", style = MaterialTheme.typography.titleMedium)
                    }
                    TelecomStatusBadge(
                        connected = providerConnected,
                        label = if (providerConnected) uiState.telecomConnection.activeProviderId else "INACTIVE"
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = uiState.telecomConnection.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (providerConnected) LocalSolexColors.current.success else LocalSolexColors.current.warning
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Connect SOLEX to your authenticated backend server hosting Twilio or Telnyx carrier credentials and webhook verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = backendUrlInput,
                    onValueChange = { backendUrlInput = it },
                    label = { Text("SOLEX Backend Base URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.backendProbeStatus != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        uiState.backendProbeStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalSolexColors.current.cyanAccent
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onProbeBackend(backendUrlInput) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Connect & Verify Carrier Gateway")
                }
            }
        }

        item {
            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = LocalSolexColors.current.success)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Security & Session", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Active Session: Google SSO (Credential Manager) • UID ${(profile?.userId ?: "active").take(10)}...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { signOutSolex(credentialManager, scope) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Log Out")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = SolexColors.ErrorRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Request Account Deletion", color = SolexColors.ErrorRed)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Request Account Deletion?") },
            text = {
                Text("This marks your account for closure. Financial transactions and telecom compliance audit records are retained per regulatory policy.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onRequestDeletion()
                    }
                ) {
                    Text("Confirm Request", color = SolexColors.ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
