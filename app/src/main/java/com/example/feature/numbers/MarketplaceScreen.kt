package com.example.feature.numbers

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.designsystem.formatCents
import com.example.core.model.InventoryNumber
import com.example.core.model.VirtualNumber
import com.example.core.telecom.TelecomMessages
import com.example.navigation.SolexMainUiState

@Composable
fun MarketplaceScreen(
    uiState: SolexMainUiState,
    onSearchAvailableNumbers: (countryIso: String, numberType: String) -> Unit,
    onPurchaseNumber: (InventoryNumber) -> Unit,
    onOpenNumberPortal: (String) -> Unit,
    onSetActiveNumber: (VirtualNumber) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCountryIso by remember { mutableStateOf("GB") }
    var selectedNumberType by remember { mutableStateOf("ALL") }
    var selectedInventoryId by remember { mutableStateOf<String?>(null) }
    var copiedNumberLabel by remember { mutableStateOf<String?>(null) }

    val countryFlags = remember(uiState.countries) {
        uiState.countries.associate { it.isoCode to it.flagEmoji }
    }
    val providerConnected = uiState.telecomConnection.providerConnected

    Column(modifier = Modifier.fillMaxSize()) {
        // Pill Segmented Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(0 to "Available Numbers", 1 to "My Numbers (${uiState.numbers.size})").forEach { (idx, title) ->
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
            val filteredCountries = remember(uiState.countries, searchQuery) {
                uiState.countries.filter { c ->
                    searchQuery.isBlank() ||
                        c.name.contains(searchQuery, ignoreCase = true) ||
                        c.dialCode.contains(searchQuery, ignoreCase = true) ||
                        c.isoCode.contains(searchQuery, ignoreCase = true)
                }
            }
            val availableInventory = remember(uiState.inventory, uiState.countries, selectedCountryIso, selectedNumberType, searchQuery) {
                val enabledCountryIsos = uiState.countries.filter { it.enabled }.map { it.isoCode }.toSet()
                uiState.inventory.filter { num ->
                    num.available &&
                        num.providerNumberSid.isNotBlank() &&
                        num.countryIso in enabledCountryIsos &&
                        (selectedCountryIso == "ALL" || num.countryIso == selectedCountryIso) &&
                        (selectedNumberType == "ALL" || num.numberType == selectedNumberType) &&
                        (searchQuery.isBlank() ||
                            num.countryName.contains(searchQuery, ignoreCase = true) ||
                            num.e164Number.contains(searchQuery, ignoreCase = true) ||
                            num.cityRegion.contains(searchQuery, ignoreCase = true))
                }
            }

            val selectedItem = availableInventory.firstOrNull { it.id == selectedInventoryId }
                ?: availableInventory.firstOrNull()

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Global Number Marketplace", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Live carrier inventory • UK (+44) launch & worldwide",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TelecomStatusBadge(
                                    connected = providerConnected,
                                    label = if (providerConnected) uiState.telecomConnection.activeProviderId else "OFFLINE"
                                )
                                IconButton(
                                    onClick = { onSearchAvailableNumbers(selectedCountryIso, selectedNumberType) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Refresh carrier inventory",
                                        tint = LocalSolexColors.current.cyanAccent
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search country, dial code (+44, +92), or city...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LocalSolexColors.current.cyanAccent) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                focusedBorderColor = LocalSolexColors.current.cyanAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("marketplace_search_input")
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredCountries) { country ->
                                FilterChip(
                                    selected = selectedCountryIso == country.isoCode,
                                    onClick = {
                                        selectedCountryIso = country.isoCode
                                        onSearchAvailableNumbers(country.isoCode, selectedNumberType)
                                    },
                                    label = {
                                        Text("${country.flagEmoji} ${country.isoCode} (${country.dialCode})${if (!country.enabled) " [Off]" else ""}")
                                    }
                                )
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("ALL", "MOBILE", "LOCAL", "TOLL_FREE")) { type ->
                                FilterChip(
                                    selected = selectedNumberType == type,
                                    onClick = {
                                        selectedNumberType = type
                                        onSearchAvailableNumbers(selectedCountryIso, type)
                                    },
                                    label = { Text(type.replace("_", " ")) }
                                )
                            }
                        }
                    }

                    val focusedCountry = uiState.countries.firstOrNull { it.isoCode == selectedCountryIso }
                    if (focusedCountry != null) {
                        item {
                            SolexGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                glowAccent = if (focusedCountry.enabled) SolexColors.NeonCyan else SolexColors.ErrorRed
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.GppGood, contentDescription = null, tint = LocalSolexColors.current.cyanAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${focusedCountry.flagEmoji} ${focusedCountry.name} (${focusedCountry.dialCode})", style = MaterialTheme.typography.titleSmall)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(focusedCountry.complianceSummary, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${focusedCountry.emergencyDisclaimer} ${focusedCountry.thirdPartyDisclaimer}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (uiState.loadingInventory) {
                        item {
                            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Querying live telecom provider inventory...")
                                }
                            }
                        }
                    } else if (!providerConnected) {
                        item {
                            SolexEmptyState(
                                icon = Icons.Rounded.Public,
                                title = TelecomMessages.SERVICE_NOT_ACTIVATED,
                                subtitle = "Configure a live SOLEX backend server with Twilio or Telnyx credentials in Profile to search and activate real virtual numbers."
                            )
                        }
                    } else if (availableInventory.isEmpty()) {
                        item {
                            SolexEmptyState(
                                icon = Icons.Rounded.Public,
                                title = TelecomMessages.NO_NUMBERS_AVAILABLE,
                                subtitle = "The connected carrier currently returned zero matching numbers for $selectedCountryIso ($selectedNumberType)."
                            )
                        }
                    } else {
                        items(availableInventory, key = { it.id }) { item ->
                            val isSelected = selectedItem?.id == item.id
                            val flag = item.resolvedFlag().ifBlank { countryFlags[item.countryIso] ?: "🌐" }

                            SolexGlassCard(
                                modifier = Modifier.fillMaxWidth().testTag("buy_number_${item.id}"),
                                highlighted = isSelected,
                                glowAccent = if (isSelected) SolexColors.Violet else LocalSolexColors.current.cardBorder,
                                onClick = { selectedInventoryId = item.id }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) SolexColors.ElectricBlue.copy(alpha = 0.28f)
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) SolexColors.NeonCyan else MaterialTheme.colorScheme.outline,
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = flag, style = MaterialTheme.typography.titleLarge)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = item.e164Number,
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${item.countryName} (${item.dialCode}) • ${item.numberType} • ${item.providerId}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (item.voiceSupported) SolexStatusChip("VOICE", SolexColors.SuccessGreen)
                                                if (item.smsSupported) SolexStatusChip("SMS", SolexColors.Violet)
                                            }
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${formatCents(item.monthlyPriceCents)}/mo",
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) LocalSolexColors.current.cyanAccent else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            Brush.linearGradient(listOf(SolexColors.NeonCyan, SolexColors.Violet))
                                                        } else {
                                                            Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline))
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = SolexColors.PureWhite,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedItem != null && providerConnected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        SolexGradientButton(
                            text = "Activate ${selectedItem.e164Number}",
                            enabled = !uiState.busy,
                            loading = uiState.busy,
                            testTag = "marketplace_confirm_purchase_button",
                            onClick = { onPurchaseNumber(selectedItem) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (copiedNumberLabel != null) {
                    item {
                        Text(
                            text = copiedNumberLabel!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalSolexColors.current.success
                        )
                    }
                }

                if (uiState.numbers.isEmpty()) {
                    item {
                        SolexEmptyState(
                            icon = Icons.Rounded.SimCard,
                            title = if (providerConnected) "No Active Virtual Numbers" else TelecomMessages.SERVICE_NOT_ACTIVATED,
                            subtitle = if (providerConnected) {
                                "Activate a verified virtual number from the Marketplace to access its dedicated Number Profile & OTP Portal."
                            } else {
                                "Connect a licensed telecom provider backend in Profile to provision real virtual phone numbers."
                            },
                            actionLabel = "View Marketplace",
                            onAction = { selectedTab = 0 }
                        )
                    }
                } else {
                    items(uiState.numbers, key = { it.id }) { number ->
                        val isActiveLine = uiState.profile?.activeNumberId == number.id
                        val flag = number.resolvedFlag()
                        val unreadForNumber = remember(uiState.messages, number.id) {
                            uiState.messages.count { it.numberId == number.id && it.unread }
                        }
                        SolexGlassCard(
                            modifier = Modifier.fillMaxWidth().testTag("my_number_card_${number.id}"),
                            highlighted = isActiveLine,
                            glowAccent = if (isActiveLine) SolexColors.NeonCyan else LocalSolexColors.current.cardBorder,
                            onClick = { onOpenNumberPortal(number.id) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(flag, style = MaterialTheme.typography.headlineMedium)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = number.e164Number,
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                        Text(
                                            text = "${number.countryName} (${number.resolvedDialCode()}) • ${number.numberType}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${number.providerId} • Expires ${number.renewalDateLabel.ifBlank { number.expiresAtIso.take(10) }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LocalSolexColors.current.cyanAccent
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (unreadForNumber > 0) {
                                        Badge { Text("$unreadForNumber") }
                                    }
                                    SolexStatusChip(
                                        label = number.status,
                                        color = if (number.status == "ACTIVE") SolexColors.SuccessGreen else SolexColors.WarningAmber
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(number.e164Number))
                                        copiedNumberLabel = "Copied ${number.e164Number}"
                                    },
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy number", modifier = Modifier.size(16.dp))
                                }
                                if (number.status == "ACTIVE" && !isActiveLine) {
                                    OutlinedButton(
                                        onClick = { onSetActiveNumber(number) },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Set Active", maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenNumberPortal(number.id) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).testTag("open_portal_${number.id}")
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("OTP Portal", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
