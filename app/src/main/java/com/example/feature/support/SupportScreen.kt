package com.example.feature.support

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexEmptyState
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexSectionHeader
import com.example.core.designsystem.SolexStatusChip
import com.example.navigation.SolexMainUiState

private data class FaqEntry(val question: String, val answer: String)

@Composable
fun SupportScreen(
    uiState: SolexMainUiState,
    onSubmitTicket: (subject: String, category: String, message: String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("NUMBERS") }
    var message by remember { mutableStateOf("") }

    val faqs = remember {
        listOf(
            FaqEntry(
                "How do real virtual numbers get activated?",
                "Connect a SOLEX telecom backend configured with licensed carrier credentials (Twilio or Telnyx). Only provider-confirmed numbers with a carrier SID are shown or activated."
            ),
            FaqEntry(
                "Do virtual numbers work for WhatsApp, banks, or OTPs?",
                "No telecom platform can guarantee third-party OTP or app verification on virtual numbers. Delivery depends on each third-party service's policies."
            ),
            FaqEntry(
                "Can I dial 999, 911, or 112 emergency services?",
                "No. SOLEX virtual numbers are not a replacement for a licensed mobile network operator and do not support emergency calling."
            ),
            FaqEntry(
                "Why is the United Kingdom our launch market?",
                "SOLEX prioritizes UK (+44) coverage first with transparent Ofcom-aligned compliance workflows before enabling additional countries."
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Customer Support & Help", style = MaterialTheme.typography.headlineMedium)
        }

        item {
            SolexGlassCard(modifier = Modifier.fillMaxWidth(), glowAccent = SolexColors.ElectricBlue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = LocalSolexColors.current.cyanAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Support Ticket", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("NUMBERS", "CALLING", "SMS", "BILLING", "COMPLIANCE")) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Describe your issue or compliance question") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                SolexGradientButton(
                    text = "Submit Ticket",
                    testTag = "support_submit_ticket_button",
                    onClick = {
                        onSubmitTicket(subject, category, message)
                        if (subject.trim().length >= 3 && message.trim().length >= 5) {
                            subject = ""
                            message = ""
                        }
                    }
                )
            }
        }

        item {
            SolexSectionHeader(title = "My Support Tickets (${uiState.tickets.size})")
        }

        if (uiState.tickets.isEmpty()) {
            item {
                SolexEmptyState(
                    icon = Icons.Rounded.SupportAgent,
                    title = "No Tickets Submitted",
                    subtitle = "Submit a ticket above for billing, number provisioning, or compliance assistance."
                )
            }
        } else {
            items(uiState.tickets, key = { it.id }) { ticket ->
                SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ticket.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        SolexStatusChip(
                            label = ticket.status,
                            color = when (ticket.status) {
                                "RESOLVED" -> SolexColors.SuccessGreen
                                "IN_PROGRESS" -> SolexColors.NeonCyan
                                else -> SolexColors.WarningAmber
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${ticket.category} • ${ticket.message}", style = MaterialTheme.typography.bodySmall)
                    if (ticket.adminReply.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Admin Reply: ${ticket.adminReply}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalSolexColors.current.cyanAccent
                        )
                    }
                }
            }
        }

        item {
            SolexSectionHeader(title = "Help Center & FAQs")
        }

        items(faqs) { faq ->
            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = LocalSolexColors.current.cyanAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(faq.question, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    faq.answer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
