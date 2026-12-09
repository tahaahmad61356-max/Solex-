package com.example.feature.subscriptions

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.designsystem.formatCents
import com.example.core.model.SubscriptionPlan
import com.example.navigation.SolexMainUiState

@Composable
fun SubscriptionsScreen(
    uiState: SolexMainUiState,
    onSubscribe: (SubscriptionPlan, String) -> Unit,
    onCancelSubscription: () -> Unit
) {
    var billingCycle by remember { mutableStateOf(uiState.profile?.billingCycle ?: "MONTHLY") }
    val currentTier = uiState.profile?.subscriptionTier ?: "FREE"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Subscription Plans", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Plan tiers & multi-number allowances",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TelecomStatusBadge(
                    connected = uiState.telecomConnection.providerConnected,
                    label = if (uiState.telecomConnection.providerConnected) "LIVE PLANS" else "PLANS"
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = billingCycle == "MONTHLY",
                    onClick = { billingCycle = "MONTHLY" },
                    label = { Text("Monthly Billing") }
                )
                FilterChip(
                    selected = billingCycle == "ANNUAL",
                    onClick = { billingCycle = "ANNUAL" },
                    label = { Text("Annual Billing (Save)") }
                )
            }
        }

        items(uiState.plans.filter { it.active }, key = { it.id }) { plan ->
            val isCurrent = plan.tier == currentTier
            val priceCents = if (billingCycle == "ANNUAL") plan.annualPriceCents else plan.monthlyPriceCents
            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                glowAccent = if (plan.tier == "PREMIUM") SolexColors.Violet else SolexColors.ElectricBlue
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = if (plan.tier == "PREMIUM") SolexColors.Violet else SolexColors.NeonCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(plan.name, style = MaterialTheme.typography.titleLarge)
                    }
                    if (isCurrent) {
                        SolexStatusChip("CURRENT PLAN", SolexColors.SuccessGreen)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    plan.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (priceCents == 0L) "Free" else formatCents(priceCents),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                    if (priceCents > 0L) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (billingCycle == "ANNUAL") "/ year" else "/ month",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Includes ${plan.includedMinutes} mins • ${plan.includedSms} SMS • Up to ${plan.maxNumbers} virtual number(s)",
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalSolexColors.current.cyanAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                plan.features.forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = LocalSolexColors.current.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(feature, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (isCurrent && plan.tier == "PREMIUM") {
                    OutlinedButton(
                        onClick = onCancelSubscription,
                        modifier = Modifier.fillMaxWidth().testTag("cancel_subscription_button")
                    ) {
                        Text("Cancel & Downgrade to Free", color = SolexColors.ErrorRed)
                    }
                } else if (!isCurrent) {
                    SolexGradientButton(
                        text = if (plan.tier == "PREMIUM") "Upgrade to ${plan.name}" else "Switch to ${plan.name}",
                        testTag = "subscribe_plan_${plan.tier}",
                        onClick = { onSubscribe(plan, billingCycle) }
                    )
                }
            }
        }
    }
}
