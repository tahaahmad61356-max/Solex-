package com.example.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.designsystem.JetBrainsMonoFontFamily
import com.example.core.designsystem.LocalSolexColors
import com.example.core.designsystem.SolexAmbientBackground
import com.example.core.designsystem.SolexColors
import com.example.core.designsystem.SolexErrorBanner
import com.example.core.designsystem.SolexLogoMark
import com.example.core.designsystem.formatCents
import com.example.feature.admin.AdminDashboardScreen
import com.example.feature.calling.ActiveCallOverlay
import com.example.feature.calling.CallingScreen
import com.example.feature.dashboard.DashboardScreen
import com.example.feature.lookup.NumberIdentityLookupScreen
import com.example.feature.messaging.MessagingScreen
import com.example.feature.numbers.MarketplaceScreen
import com.example.feature.numbers.NumberProfilePortalScreen
import com.example.feature.profile.ProfileSettingsScreen
import com.example.feature.subscriptions.SubscriptionsScreen
import com.example.feature.support.SupportScreen
import com.example.feature.wallet.WalletScreen

object SolexRoutes {
    const val DASHBOARD = "dashboard"
    const val MARKETPLACE = "marketplace"
    const val NUMBER_PORTAL = "number_portal/{numberId}"
    const val CALLS = "calls"
    const val MESSAGES = "messages"
    const val WALLET = "wallet"
    const val SUBSCRIPTIONS = "subscriptions"
    const val IDENTITY_LOOKUP = "identity_lookup?phone={phone}"
    const val PROFILE = "profile"
    const val SUPPORT = "support"
    const val ADMIN = "admin"

    fun numberPortal(numberId: String): String = "number_portal/$numberId"
    fun identityLookup(phone: String = ""): String = "identity_lookup?phone=${android.net.Uri.encode(phone)}"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolexAuthenticatedShell(
    viewModel: SolexViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: SolexRoutes.DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val unreadMessagesCount = remember(uiState.messages, uiState.conversations) {
        maxOf(
            uiState.messages.count { it.unread },
            uiState.conversations.sumOf { it.unreadCount }.toInt()
        )
    }

    val navItems = remember {
        listOf(
            NavDestinationItem(SolexRoutes.DASHBOARD, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavDestinationItem(SolexRoutes.MARKETPLACE, "Numbers", Icons.Rounded.Public, Icons.Outlined.Public, "nav_numbers"),
            NavDestinationItem(SolexRoutes.CALLS, "Calls", Icons.Rounded.Call, Icons.Outlined.Call, "nav_calls"),
            NavDestinationItem(SolexRoutes.MESSAGES, "Messages", Icons.Rounded.Message, Icons.Outlined.Message, "nav_messages"),
            NavDestinationItem(SolexRoutes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openNumberPortal(numberId: String) {
        navController.navigate(SolexRoutes.numberPortal(numberId))
    }

    val wordmarkTitle = buildAnnotatedString {
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
            append("SOLE")
        }
        withStyle(
            SpanStyle(
                brush = Brush.linearGradient(listOf(SolexColors.NeonCyan, SolexColors.Violet)),
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic
            )
        ) {
            append("X")
        }
    }

    SolexAmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SolexLogoMark(size = 30.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = wordmarkTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.sp)
                                    )
                                }
                            },
                            actions = {
                                Surface(
                                    color = SolexColors.ElectricBlue.copy(alpha = 0.16f),
                                    contentColor = LocalSolexColors.current.cyanAccent,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .border(
                                            1.dp,
                                            LocalSolexColors.current.cyanAccent.copy(alpha = 0.35f),
                                            RoundedCornerShape(50)
                                        )
                                        .clip(RoundedCornerShape(50))
                                        .clickable { navigateTopLevel(SolexRoutes.WALLET) }
                                        .testTag("topbar_wallet_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = "Wallet",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = formatCents(uiState.profile?.walletBalanceCents ?: 0L),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    }
                                }
                                if (uiState.isAdmin) {
                                    IconButton(
                                        onClick = { navigateTopLevel(SolexRoutes.ADMIN) },
                                        modifier = Modifier.testTag("topbar_admin_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.AdminPanelSettings,
                                            contentDescription = "Admin Dashboard",
                                            tint = SolexColors.Violet
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent
                            )
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                },
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentRoute == item.route ||
                                        (item.route == SolexRoutes.MARKETPLACE && currentRoute == SolexRoutes.NUMBER_PORTAL)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(item.route) },
                                        modifier = Modifier.testTag(item.testTag),
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = LocalSolexColors.current.cyanAccent,
                                            selectedTextColor = LocalSolexColors.current.cyanAccent,
                                            indicatorColor = SolexColors.ElectricBlue.copy(alpha = 0.22f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        icon = {
                                            val iconVector = if (selected) item.selectedIcon else item.unselectedIcon
                                            if (item.route == SolexRoutes.MESSAGES && unreadMessagesCount > 0) {
                                                BadgedBox(badge = { Badge { Text("$unreadMessagesCount") } }) {
                                                    Icon(iconVector, contentDescription = item.label)
                                                }
                                            } else {
                                                Icon(iconVector, contentDescription = item.label)
                                            }
                                        },
                                        label = { Text(item.label, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                            NavigationRailItem(
                                selected = currentRoute == SolexRoutes.WALLET,
                                onClick = { navigateTopLevel(SolexRoutes.WALLET) },
                                icon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = "Wallet") },
                                label = { Text("Wallet") }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            if (uiState.errorMessage != null) {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    SolexErrorBanner(
                                        message = uiState.errorMessage!!,
                                        onDismiss = { viewModel.clearError() }
                                    )
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = SolexRoutes.DASHBOARD,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(SolexRoutes.DASHBOARD) {
                                    DashboardScreen(
                                        uiState = uiState,
                                        onNavigateMarketplace = { navigateTopLevel(SolexRoutes.MARKETPLACE) },
                                        onOpenNumberPortal = { openNumberPortal(it) },
                                        onNavigateCalls = { navigateTopLevel(SolexRoutes.CALLS) },
                                        onNavigateMessages = { navigateTopLevel(SolexRoutes.MESSAGES) },
                                        onNavigateWallet = { navigateTopLevel(SolexRoutes.WALLET) },
                                        onNavigateSubscriptions = { navigateTopLevel(SolexRoutes.SUBSCRIPTIONS) },
                                        onNavigateLookup = { navController.navigate(SolexRoutes.identityLookup()) },
                                        onNavigateSupport = { navigateTopLevel(SolexRoutes.SUPPORT) },
                                        onNavigateAdmin = { navigateTopLevel(SolexRoutes.ADMIN) },
                                        onMarkNotificationsRead = { viewModel.markAllNotificationsRead() }
                                    )
                                }
                                composable(SolexRoutes.MARKETPLACE) {
                                    MarketplaceScreen(
                                        uiState = uiState,
                                        onSearchAvailableNumbers = { countryIso, type ->
                                            viewModel.searchAvailableNumbers(countryIso, type)
                                        },
                                        onPurchaseNumber = { viewModel.purchaseNumber(it) },
                                        onOpenNumberPortal = { openNumberPortal(it) },
                                        onSetActiveNumber = { viewModel.setActiveNumber(it) }
                                    )
                                }
                                composable(
                                    route = SolexRoutes.NUMBER_PORTAL,
                                    arguments = listOf(navArgument("numberId") { type = NavType.StringType })
                                ) { entry ->
                                    val numId = entry.arguments?.getString("numberId").orEmpty()
                                    NumberProfilePortalScreen(
                                        numberId = numId,
                                        uiState = uiState,
                                        onBack = { navController.popBackStack() },
                                        onRefreshPortal = { id, markRead -> viewModel.refreshNumberPortal(id, markRead) },
                                        onClearPortalSnapshot = { viewModel.clearActivePortalSnapshot() },
                                        onSetActiveNumber = { viewModel.setActiveNumber(it) },
                                        onUpdateNumberRouting = { id, v, s, vm, f, fn ->
                                            viewModel.updateNumberRouting(id, v, s, vm, f, fn)
                                        },
                                        onRenewNumber = { viewModel.renewNumber(it) },
                                        onReleaseNumber = {
                                            viewModel.releaseNumber(it)
                                            navController.popBackStack()
                                        },
                                        onSendSms = { nId, to, body ->
                                            viewModel.sendSms(
                                                numberIdOverride = nId,
                                                conversationId = null,
                                                remoteNumber = to,
                                                contactName = to,
                                                body = body
                                            )
                                        }
                                    )
                                }
                                composable(SolexRoutes.CALLS) {
                                    CallingScreen(
                                        uiState = uiState,
                                        onPlaceCall = { num, name -> viewModel.startOutgoingCall(num, name) },
                                        onLookupNumber = { phone -> navController.navigate(SolexRoutes.identityLookup(phone)) }
                                    )
                                }
                                composable(SolexRoutes.MESSAGES) {
                                    MessagingScreen(
                                        uiState = uiState,
                                        onSendSms = { convId, remote, contact, body ->
                                            viewModel.sendSms(null, convId, remote, contact, body)
                                        },
                                        onMarkConversationRead = { viewModel.markConversationRead(it) },
                                        onOpenNumberPortal = { openNumberPortal(it) }
                                    )
                                }
                                composable(SolexRoutes.WALLET) {
                                    WalletScreen(uiState = uiState)
                                }
                                composable(SolexRoutes.SUBSCRIPTIONS) {
                                    SubscriptionsScreen(
                                        uiState = uiState,
                                        onSubscribe = { plan, cycle -> viewModel.subscribeToPlan(plan, cycle) },
                                        onCancelSubscription = { viewModel.cancelSubscription() }
                                    )
                                }
                                composable(
                                    route = SolexRoutes.IDENTITY_LOOKUP,
                                    arguments = listOf(navArgument("phone") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    })
                                ) { entry ->
                                    val initialPhone = entry.arguments?.getString("phone").orEmpty()
                                    NumberIdentityLookupScreen(
                                        uiState = uiState,
                                        initialPhoneNumber = initialPhone,
                                        onBack = { navController.popBackStack() },
                                        onSearch = { viewModel.performNumberIdentityLookup(it) }
                                    )
                                }
                                composable(SolexRoutes.PROFILE) {
                                    ProfileSettingsScreen(
                                        uiState = uiState,
                                        preferences = preferences,
                                        onUpdateDisplayName = { viewModel.updateProfileDisplayName(it) },
                                        onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                                        onSelectLanguage = { viewModel.setLanguage(it) },
                                        onToggleNotifications = { calls, sms -> viewModel.toggleNotifications(calls, sms) },
                                        onToggleIdentityConsent = { viewModel.toggleIdentityLookupConsent(it) },
                                        onNavigateLookup = { navController.navigate(SolexRoutes.identityLookup()) },
                                        onProbeBackend = { viewModel.probeCustomBackend(it) },
                                        onRequestDeletion = { viewModel.requestAccountDeletion() },
                                        onNavigateSupport = { navigateTopLevel(SolexRoutes.SUPPORT) },
                                        onNavigateAdmin = { navigateTopLevel(SolexRoutes.ADMIN) }
                                    )
                                }
                                composable(SolexRoutes.SUPPORT) {
                                    SupportScreen(
                                        uiState = uiState,
                                        onSubmitTicket = { sub, cat, msg -> viewModel.submitSupportTicket(sub, cat, msg) }
                                    )
                                }
                                composable(SolexRoutes.ADMIN) {
                                    AdminDashboardScreen(
                                        uiState = uiState,
                                        onToggleCountry = { c, enabled -> viewModel.adminToggleCountry(c, enabled) },
                                        onUpdateCountryPricing = { id, b, c, s -> viewModel.adminUpdateCountryPricing(id, b, c, s) },
                                        onUpdatePlanPricing = { id, m, a -> viewModel.adminUpdatePlanPricing(id, m, a) },
                                        onToggleUserSuspension = { u, sus -> viewModel.adminToggleUserSuspension(u, sus) },
                                        onIssueCredit = { u, cents, reason -> viewModel.adminIssueCreditAdjustment(u, cents, reason) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.activeCall.inCall) {
            ActiveCallOverlay(
                callState = uiState.activeCall,
                onToggleMute = { viewModel.toggleMute() },
                onToggleSpeaker = { viewModel.toggleSpeaker() },
                onToggleHold = { viewModel.toggleHold() },
                onEndCall = { viewModel.dismissActiveCallUi() }
            )
        }
    }
}
