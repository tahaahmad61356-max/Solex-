package com.example.feature.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexAmbientBackground
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexErrorBanner
import com.example.core.designsystem.SolexGlassCard
import com.example.core.designsystem.SolexGradientButton
import com.example.core.designsystem.SolexLogoMark
import com.example.core.designsystem.SolexWordmark

private enum class AuthPanelTab(val label: String) {
    SIGN_IN("Sign In"),
    REGISTER("Sign Up"),
    RECOVERY("Recovery & OTP")
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(AuthPanelTab.SIGN_IN) }

    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    fun triggerGoogleSso() {
        isLoading = true
        errorMessage = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        focusedBorderColor = LocalSolexColors.current.cyanAccent,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    SolexAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            SolexLogoMark(size = 76.dp, animated = true)
            Spacer(modifier = Modifier.height(8.dp))
            SolexWordmark(showTagline = false)
            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = when (selectedTab) {
                    AuthPanelTab.SIGN_IN -> "Welcome Back"
                    AuthPanelTab.REGISTER -> "Create SOLEX Account"
                    AuthPanelTab.RECOVERY -> "Recovery & OTP"
                },
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (selectedTab) {
                    AuthPanelTab.SIGN_IN -> "Sign in to continue to your virtual numbers"
                    AuthPanelTab.REGISTER -> "Claim your global virtual number in seconds"
                    AuthPanelTab.RECOVERY -> "Verify identity or restore cloud telecom access"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Sleek pill segmented tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AuthPanelTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(SolexColors.ElectricBlue, SolexColors.Violet))
                                } else {
                                    Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
                                }
                            )
                            .clickable {
                                selectedTab = tab
                                errorMessage = null
                                infoMessage = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) SolexColors.PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (errorMessage != null) {
                SolexErrorBanner(
                    message = errorMessage!!,
                    onDismiss = { errorMessage = null }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (infoMessage != null) {
                Surface(
                    color = SolexColors.ElectricBlue.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SolexColors.NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = infoMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalSolexColors.current.cyanAccent,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            SolexGlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlighted = true
            ) {
                when (selectedTab) {
                    AuthPanelTab.SIGN_IN, AuthPanelTab.REGISTER -> {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            placeholder = { Text("Email or Phone Number") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = LocalSolexColors.current.cyanAccent) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            placeholder = { Text("Password") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = LocalSolexColors.current.cyanAccent) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        SolexGradientButton(
                            text = if (selectedTab == AuthPanelTab.SIGN_IN) "Sign In" else "Create Account",
                            loading = isLoading,
                            testTag = "google_sign_in_button",
                            onClick = {
                                if (emailInput.isNotBlank() && !emailInput.contains("@")) {
                                    errorMessage = "Please enter a valid email address."
                                    return@SolexGradientButton
                                }
                                if (emailInput.isNotBlank() || passwordInput.isNotBlank()) {
                                    infoMessage = "Email/Password sign-in requires enabling the Email/Password provider in Firebase Auth Console. Continuing via Google SSO."
                                }
                                triggerGoogleSso()
                            }
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "  or continue with  ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedButton(
                            onClick = { triggerGoogleSso() },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("email_tab_google_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = LocalSolexColors.current.cyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Google",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    AuthPanelTab.RECOVERY -> {
                        Text(
                            text = "Password reset and SMS OTP challenges require Email/Password auth or a NestJS auth server. Google SSO accounts are secured via Google 2-Step Verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            placeholder = { Text("Account email for recovery") },
                            leadingIcon = { Icon(Icons.Rounded.LockReset, contentDescription = null, tint = LocalSolexColors.current.cyanAccent) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { if (it.length <= 6) otpInput = it },
                            placeholder = { Text("6-digit verification OTP") },
                            leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null, tint = LocalSolexColors.current.cyanAccent) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        SolexGradientButton(
                            text = "Continue via Google Account",
                            icon = Icons.Rounded.AccountCircle,
                            loading = isLoading,
                            onClick = { triggerGoogleSso() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = {
                    selectedTab = if (selectedTab == AuthPanelTab.SIGN_IN) AuthPanelTab.REGISTER else AuthPanelTab.SIGN_IN
                    errorMessage = null
                    infoMessage = null
                }
            ) {
                Text(
                    text = if (selectedTab == AuthPanelTab.SIGN_IN) "Don't have an account? Sign Up" else "Already have an account? Sign In",
                    color = LocalSolexColors.current.cyanAccent,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            SolexGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = LocalSolexColors.current.success
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Telecom Compliance Notice",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Real virtual numbers require an active licensed carrier backend (Twilio / Telnyx). Virtual numbers do not support emergency calls (999/911/112) and third-party OTP acceptance varies by sender.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
