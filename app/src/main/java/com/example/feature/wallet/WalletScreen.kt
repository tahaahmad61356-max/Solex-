package com.example.feature.wallet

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexStatusChip
import com.example.core.designsystem.TelecomStatusBadge
import com.example.core.designsystem.formatCents
import com.example.navigation.SolexMainUiState

@Composable
fun WalletScreen(
    uiState: SolexMainUiState
) {
    var txFilter by remember { mutableStateOf("ALL") }
    val profile = uiState.profile
    val providerConnected = uiState.telecomConnection.providerConnected

    val filteredTransactions = remember(uiState.transactions, txFilter) {
        when (txFilter) {
            "TOP_UP" -> uiState.transactions.filter { it.txType == "TOP_UP" }
            "USAGE" -> uiState.transactions.filter { it.txType in listOf("CALL_CHARGE", "SMS_CHARGE", "NUMBER_PURCHASE", "SUBSCRIPTION") }
            "REFUND" -> uiState.transactions.filter { it.txType == "REFUND" }
            else -> uiState.transactions
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wallet & Billing", style = MaterialTheme.typography.headlineMedium)
                TelecomStatusBadge(
                    connected = providerConnected,
                    label = if (providerConnected) "BILLING READY" else "NOT ACTIVATED"
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = SolexColors.ElectricBlue.copy(alpha = 0.45f),
                        spotColor = SolexColors.NeonCyan.copy(alpha = 0.35f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SolexColors.BalanceCardStart, SolexColors.BalanceCardEnd)
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(SolexColors.NeonCyan.copy(alpha = 0.55f), SolexColors.Violet.copy(alpha = 0.55f))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(vertical = 22.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = SolexColors.NeonCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Verified Balance",
                            style = MaterialTheme.typography.titleMedium,
                            color = SolexColors.SubtleTextDark
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = formatCents(profile?.walletBalanceCents ?: 0L),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SolexColors.PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Live top-ups require backend payment processor activation (Stripe or Google Play Billing). Simulated top-ups are disabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolexColors.SubtleTextDark,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            Text("Transaction Ledger", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "TOP_UP" to "Credits", "USAGE" to "Charges", "REFUND" to "Adjustments").forEach { (key, label) ->
                    FilterChip(
                        selected = txFilter == key,
                        onClick = { txFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item {
                SolexEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No Billing Transactions",
                    subtitle = "Verified carrier usage charges, number activations, and billing adjustments will appear in this immutable ledger."
                )
            }
        } else {
            items(filteredTransactions, key = { it.id }) { tx ->
                SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "${tx.txType} • ${tx.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            val isCredit = tx.amountCents >= 0
                            Text(
                                text = (if (isCredit) "+" else "") + formatCents(tx.amountCents),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (isCredit) LocalSolexColors.current.success else MaterialTheme.colorScheme.onSurface
                            )
                            if (tx.txType == "REFUND") {
                                SolexStatusChip("CREDIT", SolexColors.NeonCyan)
                            }
                        }
                    }
                }
            }
        }

        item {
            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = LocalSolexColors.current.success)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "PCI-DSS Safe: SOLEX never collects or stores payment card details directly on-device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
