package com.example.feature.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.designsystem.formatCents
import com.example.core.model.CountryConfig
import com.example.core.model.TelecomProviderType
import com.example.core.model.UserProfile
import com.example.core.telecom.TelecomMessages
import com.example.navigation.SolexMainUiState

@Composable
fun AdminDashboardScreen(
    uiState: SolexMainUiState,
    onToggleCountry: (CountryConfig, Boolean) -> Unit,
    onUpdateCountryPricing: (countryId: String, baseCents: Long, callCents: Long, smsCents: Long) -> Unit,
    onUpdatePlanPricing: (planId: String, monthlyCents: Long, annualCents: Long) -> Unit,
    onToggleUserSuspension: (UserProfile, Boolean) -> Unit,
    onIssueCredit: (UserProfile, Long, String) -> Unit
) {
    if (!uiState.isAdmin) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            SolexEmptyState(
                icon = Icons.Rounded.AdminPanelSettings,
                title = "Administrator Authorization Required",
                subtitle = "Global telecom administration, pricing controls, and customer moderation are restricted to authorized admin accounts."
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Countries & Pricing", "Live Inventory", "Plans & Providers", "Customers", "Audit Logs")
    val providerConnected = uiState.telecomConnection.providerConnected

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            contentColor = LocalSolexColors.current.cyanAccent
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val activeSubs = uiState.adminUsers.count { it.subscriptionTier == "PREMIUM" && it.subscriptionStatus == "ACTIVE" }
                val totalWallet = uiState.adminUsers.sumOf { it.walletBalanceCents }
                val ownedNumbersCount = uiState.adminUsers.count { it.activeNumberE164.isNotBlank() }
                val availableNumbers = uiState.inventory.count { it.available }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SOLEX Admin Panel", style = MaterialTheme.typography.headlineMedium)
                            TelecomStatusBadge(
                                connected = providerConnected,
                                label = if (providerConnected) uiState.telecomConnection.activeProviderId else "OFFLINE"
                            )
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("Total Users", "${uiState.adminUsers.size}", SolexColors.NeonCyan, Modifier.weight(1f))
                            StatCard("Assigned Lines", "$ownedNumbersCount", SolexColors.SuccessGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("Customer Wallets", formatCents(totalWallet), SolexColors.Violet, Modifier.weight(1f))
                            StatCard("Pro Subs / Stock", "$activeSubs / $availableNumbers", SolexColors.ElectricBlue, Modifier.weight(1f))
                        }
                    }

                    item {
                        SolexGlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = SolexColors.NeonCyan) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Network & Provisioning Analytics", style = MaterialTheme.typography.titleMedium)
                                SolexStatusChip("${uiState.auditLogs.size} Events", SolexColors.NeonCyan)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            AdminActivityChart(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                points = listOf(
                                    0.22f,
                                    0.38f,
                                    0.32f,
                                    0.56f,
                                    0.48f,
                                    0.72f,
                                    (0.55f + (uiState.auditLogs.size.coerceAtMost(20) * 0.02f)).coerceAtMost(0.95f)
                                )
                            )
                        }
                    }

                    item {
                        SolexGlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = SolexColors.Violet) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.GppGood, contentDescription = null, tint = LocalSolexColors.current.success)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Compliance & Carrier Controls", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Enabled countries: ${uiState.countries.count { it.enabled }} / ${uiState.countries.size} • Audit events recorded: ${uiState.auditLogs.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.countries, key = { it.isoCode }) { country ->
                        var monthlyCentsInput by remember(country.monthlyBasePriceCents) {
                            mutableStateOf(country.monthlyBasePriceCents.toString())
                        }
                        var callCentsInput by remember(country.callRatePerMinCents) {
                            mutableStateOf(country.callRatePerMinCents.toString())
                        }
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${country.flagEmoji} ${country.name} (${country.dialCode})", style = MaterialTheme.typography.titleMedium)
                                    Text(country.regulatoryStatus, style = MaterialTheme.typography.bodySmall, color = LocalSolexColors.current.cyanAccent)
                                }
                                Switch(
                                    checked = country.enabled,
                                    onCheckedChange = { onToggleCountry(country, it) }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = monthlyCentsInput,
                                    onValueChange = { monthlyCentsInput = it.filter(Char::isDigit) },
                                    label = { Text("Base (cents)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = callCentsInput,
                                    onValueChange = { callCentsInput = it.filter(Char::isDigit) },
                                    label = { Text("Call/min (cents)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onUpdateCountryPricing(
                                        country.id.ifBlank { country.isoCode },
                                        monthlyCentsInput.toLongOrNull() ?: country.monthlyBasePriceCents,
                                        callCentsInput.toLongOrNull() ?: country.callRatePerMinCents,
                                        country.smsRateCents
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Country Pricing")
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!providerConnected) {
                        item {
                            SolexEmptyState(
                                icon = Icons.Rounded.Public,
                                title = TelecomMessages.SERVICE_NOT_ACTIVATED,
                                subtitle = "Fake or manual test inventory injection is disabled. Connect Twilio or Telnyx credentials on your SOLEX backend to list live carrier numbers."
                            )
                        }
                    } else if (uiState.inventory.isEmpty()) {
                        item {
                            SolexEmptyState(
                                icon = Icons.Rounded.Public,
                                title = TelecomMessages.NO_NUMBERS_AVAILABLE,
                                subtitle = "The connected carrier currently returned zero available numbers for the active country filter."
                            )
                        }
                    } else {
                        items(uiState.inventory, key = { it.id }) { item ->
                            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${item.resolvedFlag()} ${item.e164Number}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                                        Text("${item.countryName} • ${item.numberType} • ${item.providerId} • ${formatCents(item.monthlyPriceCents)}/mo", style = MaterialTheme.typography.bodySmall)
                                    }
                                    SolexStatusChip("VERIFIED", SolexColors.SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Text("Subscription Plans", style = MaterialTheme.typography.titleLarge) }
                    items(uiState.plans, key = { it.id }) { plan ->
                        var monthlyInput by remember(plan.monthlyPriceCents) { mutableStateOf(plan.monthlyPriceCents.toString()) }
                        var annualInput by remember(plan.annualPriceCents) { mutableStateOf(plan.annualPriceCents.toString()) }
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${plan.name} (${plan.tier})", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = monthlyInput,
                                    onValueChange = { monthlyInput = it.filter(Char::isDigit) },
                                    label = { Text("Monthly (c)") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = annualInput,
                                    onValueChange = { annualInput = it.filter(Char::isDigit) },
                                    label = { Text("Annual (c)") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onUpdatePlanPricing(
                                        plan.id,
                                        monthlyInput.toLongOrNull() ?: plan.monthlyPriceCents,
                                        annualInput.toLongOrNull() ?: plan.annualPriceCents
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Update Plan Pricing")
                            }
                        }
                    }
                    item { Text("Carrier Provider Adapters", style = MaterialTheme.typography.titleLarge) }
                    items(TelecomProviderType.entries) { provider ->
                        val active = providerConnected && uiState.telecomConnection.activeProviderId == provider.name
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(provider.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                SolexStatusChip(
                                    label = if (active) "CONNECTED" else "NOT CONFIGURED",
                                    color = if (active) SolexColors.SuccessGreen else SolexColors.MutedGrey
                                )
                            }
                        }
                    }
                }
            }

            4 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.adminUsers, key = { it.userId }) { user ->
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "Balance: ${formatCents(user.walletBalanceCents)} • Plan: ${user.subscriptionTier}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                SolexStatusChip(
                                    user.accountStatus,
                                    if (user.accountStatus == "ACTIVE") SolexColors.SuccessGreen else SolexColors.ErrorRed
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onIssueCredit(user, 500L, "Admin billing credit adjustment") },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Credit +$5")
                                }
                                val suspended = user.accountStatus == "SUSPENDED"
                                OutlinedButton(
                                    onClick = { onToggleUserSuspension(user, !suspended) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (suspended) "Unsuspend" else "Suspend",
                                        color = if (suspended) LocalSolexColors.current.success else SolexColors.ErrorRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.auditLogs, key = { it.id }) { log ->
                        SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(log.action, style = MaterialTheme.typography.titleSmall, color = LocalSolexColors.current.cyanAccent)
                            Text("${log.actorEmail} -> ${log.targetPath}", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    SolexGlassCard(modifier = modifier, glowAccent = accent) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun AdminActivityChart(
    modifier: Modifier = Modifier,
    points: List<Float>
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val stepX = w / (points.size - 1).toFloat()

        listOf(0.25f, 0.5f, 0.75f).forEach { yFactor ->
            drawLine(
                color = SolexColors.SurfaceBorderDark.copy(alpha = 0.6f),
                start = Offset(0f, h * yFactor),
                end = Offset(w, h * yFactor),
                strokeWidth = 1.dp.toPx()
            )
        }

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { i, v ->
            val x = i * stepX
            val y = h - (v.coerceIn(0.05f, 0.95f) * (h * 0.85f)) - (h * 0.05f)
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (i - 1) * stepX
                val prevY = h - (points[i - 1].coerceIn(0.05f, 0.95f) * (h * 0.85f)) - (h * 0.05f)
                val cx = (prevX + x) / 2f
                linePath.cubicTo(cx, prevY, cx, y, x, y)
                fillPath.cubicTo(cx, prevY, cx, y, x, y)
            }
            if (i == points.lastIndex) {
                fillPath.lineTo(x, h)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    SolexColors.NeonCyan.copy(alpha = 0.35f),
                    SolexColors.ElectricBlue.copy(alpha = 0.12f),
                    Color.Transparent
                )
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                colors = listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue, SolexColors.Violet)
            ),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEachIndexed { i, v ->
            val x = i * stepX
            val y = h - (v.coerceIn(0.05f, 0.95f) * (h * 0.85f)) - (h * 0.05f)
            drawCircle(
                color = SolexColors.NeonCyan,
                radius = 4.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
