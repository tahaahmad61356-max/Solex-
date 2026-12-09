package com.example.feature.lookup

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexStatusChip
import com.example.core.model.CountryFlagCatalog
import com.example.core.model.LookupVerificationStatus
import com.example.core.model.NumberLookupResult
import com.example.navigation.SolexMainUiState

@Composable
fun NumberIdentityLookupScreen(
    uiState: SolexMainUiState,
    initialPhoneNumber: String = "",
    onBack: () -> Unit,
    onSearch: (String) -> Unit
) {
    var phoneInput by remember { mutableStateOf(initialPhoneNumber) }

    LaunchedEffect(initialPhoneNumber) {
        if (initialPhoneNumber.isNotBlank()) {
            phoneInput = initialPhoneNumber
        }
    }

    val liveCountryMatch = remember(phoneInput) {
        CountryFlagCatalog.detectFromPhoneInput(phoneInput)
    }

    val lookupResult = uiState.lookupResult

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("lookup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = LocalSolexColors.current.cyanAccent
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Number Identity Lookup",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Lawful caller & consented SOLEX directory verification",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Search input card with real-time country identification
        item {
            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = true,
                glowAccent = SolexColors.ElectricBlue
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PersonSearch,
                            contentDescription = null,
                            tint = LocalSolexColors.current.cyanAccent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enter Phone Number", style = MaterialTheme.typography.titleMedium)
                    }

                    // Live auto-detected Country Flag + Dialing Code pill
                    Surface(
                        color = if (liveCountryMatch != null) {
                            SolexColors.ElectricBlue.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (liveCountryMatch != null) {
                                LocalSolexColors.current.cyanAccent.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.testTag("lookup_detected_country_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = liveCountryMatch?.flagEmoji ?: "🌐",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (liveCountryMatch != null) {
                                    "${liveCountryMatch.isoCode} ${liveCountryMatch.dialCode}"
                                } else {
                                    "Country Auto"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (liveCountryMatch != null) {
                                    LocalSolexColors.current.cyanAccent
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("International Phone Number (with country code)") },
                    placeholder = { Text("e.g. +CountryCode Number (+44...)") },
                    singleLine = true,
                    leadingIcon = {
                        Text(
                            text = liveCountryMatch?.flagEmoji ?: "🌐",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (phoneInput.isNotBlank() && !uiState.lookupLoading) {
                                onSearch(phoneInput)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lookup_phone_input")
                )

                if (liveCountryMatch != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Detected Region: ${liveCountryMatch.flagEmoji} ${liveCountryMatch.name} (${liveCountryMatch.dialCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalSolexColors.current.cyanAccent
                    )
                }

                // Quick test chips for the signed-in user's own active numbers
                val activeOwned = remember(uiState.numbers) {
                    uiState.numbers.filter { it.status == "ACTIVE" || it.status == "INACTIVE" }
                }
                if (activeOwned.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Your Active SOLEX Numbers",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeOwned, key = { it.id }) { num ->
                            AssistChip(
                                onClick = { phoneInput = num.e164Number },
                                label = {
                                    Text(
                                        "${num.resolvedFlag()} ${num.e164Number}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SolexGradientButton(
                    text = "Search",
                    icon = Icons.Rounded.Search,
                    enabled = phoneInput.trim().length >= 5 && !uiState.lookupLoading,
                    loading = uiState.lookupLoading,
                    testTag = "lookup_search_button",
                    onClick = { onSearch(phoneInput) }
                )
            }
        }

        // Lookup Result Profile Card
        if (lookupResult != null) {
            item {
                LookupResultProfileCard(result = lookupResult)
            }
        }

        // Privacy & Lawfulness Disclosure Card
        item {
            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowAccent = SolexColors.Violet
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = SolexColors.Violet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Privacy & Source Integrity", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Legal names are never claimed without an authorized or verified source.\n" +
                        "• Public caller-name (CNAM) listings are explicitly labeled as unverified.\n" +
                        "• SOLEX account holder names appear only with user consent or authorized account permissions.\n" +
                        "• SOLEX never accesses private SIM registration or government identity databases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LookupResultProfileCard(result: NumberLookupResult) {
    val (statusAccent, statusIcon) = when (result.verificationStatus) {
        LookupVerificationStatus.VERIFIED_ORGANIZATION -> SolexColors.SuccessGreen to Icons.Rounded.VerifiedUser
        LookupVerificationStatus.CONSENTED_SOLEX_PROFILE -> SolexColors.NeonCyan to Icons.Rounded.GppGood
        LookupVerificationStatus.AUTHORIZED_SOLEX_HOLDER -> SolexColors.Violet to Icons.Rounded.VerifiedUser
        LookupVerificationStatus.UNVERIFIED_CALLER_NAME -> SolexColors.WarningAmber to Icons.Rounded.Warning
        LookupVerificationStatus.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant to Icons.Rounded.Info
    }

    SolexGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lookup_result_card"),
        highlighted = true,
        glowAccent = statusAccent
    ) {
        // Top Identity Profile Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    statusAccent.copy(alpha = 0.25f),
                                    SolexColors.ElectricBlue.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .border(1.5.dp, statusAccent.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = result.countryFlag,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = result.phoneNumber,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(result.countryName)
                            if (result.dialCode.isNotBlank()) {
                                append(" (${result.dialCode})")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (result.isSolexNumber) {
                SolexStatusChip("SOLEX", SolexColors.NeonCyan)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Explicit Verification Status Banner
        Surface(
            color = statusAccent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = result.verificationStatus.label,
                    tint = statusAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = result.verificationStatus.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusAccent
                    )
                    Text(
                        text = when (result.verificationStatus) {
                            LookupVerificationStatus.VERIFIED_ORGANIZATION ->
                                "Verified business caller registration returned by carrier lookup."
                            LookupVerificationStatus.CONSENTED_SOLEX_PROFILE ->
                                "SOLEX account holder explicitly consented to public directory display."
                            LookupVerificationStatus.AUTHORIZED_SOLEX_HOLDER ->
                                "Visible only to authorized SOLEX account holder or compliance administrator."
                            LookupVerificationStatus.UNVERIFIED_CALLER_NAME ->
                                "Public CNAM caller listing only — unverified and not proof of legal identity."
                            LookupVerificationStatus.UNAVAILABLE ->
                                result.unavailableMessage
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        LookupFieldRow(
            label = "Phone Number",
            value = result.phoneNumber,
            monospace = true
        )
        LookupFieldRow(
            label = "Country & Dialing Code",
            value = "${result.countryFlag} ${result.countryName}${if (result.dialCode.isNotBlank()) " (${result.dialCode})" else ""}"
        )

        if (result.verifiedBusinessName.isNotBlank()) {
            LookupFieldRow(
                label = "Verified Business / Organization",
                value = result.verifiedBusinessName,
                valueColor = LocalSolexColors.current.success,
                highlightIcon = Icons.Rounded.Business
            )
        }

        if (result.publicCallerIdentity.isNotBlank()) {
            LookupFieldRow(
                label = "Publicly Listed Caller Identity (Unverified)",
                value = result.publicCallerIdentity,
                valueColor = LocalSolexColors.current.warning
            )
        }

        if (result.consentedProfileName.isNotBlank()) {
            LookupFieldRow(
                label = "User-Provided Profile Name (Consented)",
                value = result.consentedProfileName,
                valueColor = LocalSolexColors.current.cyanAccent
            )
        } else if (result.solexDisplayName.isNotBlank()) {
            LookupFieldRow(
                label = "SOLEX Registered Holder Display Name",
                value = result.solexDisplayName,
                valueColor = SolexColors.Violet
            )
        }

        if (result.verificationStatus == LookupVerificationStatus.UNAVAILABLE) {
            LookupFieldRow(
                label = "Owner Identity",
                value = result.unavailableMessage,
                valueColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (result.carrierName.isNotBlank() || result.lineType.isNotBlank()) {
            val carrierText = listOfNotNull(
                result.carrierName.takeIf { it.isNotBlank() },
                result.lineType.takeIf { it.isNotBlank() }?.uppercase()
            ).joinToString(" • ")
            LookupFieldRow(
                label = "Network / Line Type",
                value = carrierText
            )
        }

        LookupFieldRow(
            label = "Identity Verification Status",
            value = if (result.verificationStatus.isVerified) {
                "Verified — ${result.verificationStatus.label}"
            } else {
                result.verificationStatus.label
            },
            valueColor = statusAccent
        )

        LookupFieldRow(
            label = "Source of Identity Information",
            value = result.identitySource
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = result.privacyNotice,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LookupFieldRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    monospace: Boolean = false,
    highlightIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (highlightIcon != null) {
                Icon(
                    imageVector = highlightIcon,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = value,
                style = if (monospace) {
                    MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                fontWeight = FontWeight.Medium,
                color = valueColor
            )
        }
    }
}
