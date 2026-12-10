package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BgmiProViewModel
import com.example.ui.MainTab
import com.example.ui.screens.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BgmiProTheme {
                BgmiProApp()
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(MainTab.ARENA, "Arena", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    NavItem(MainTab.SQUADS, "Squads", Icons.Filled.Groups, Icons.Outlined.Groups),
    NavItem(MainTab.WALLET, "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavItem(MainTab.PLAYER, "Player", Icons.Filled.Person, Icons.Outlined.Person),
    NavItem(MainTab.ADMIN, "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
)

@Composable
fun BgmiProApp(viewModel: BgmiProViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNotifications by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearFeedback()
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = NeonCyan)
                Text("Initializing BGMI Pro Arena...", style = MaterialTheme.typography.titleMedium, color = IceWhite)
            }
        }
        return
    }

    if (!state.otpSession.isLoggedIn) {
        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                PhoneOtpLoginScreen(
                    state = state,
                    onRequestOtp = { viewModel.requestPhoneOtp(it) },
                    onVerifyOtp = { otp, name, ign, bgmiId, invite ->
                        viewModel.verifyOtpAndLogin(otp, name, ign, bgmiId, invite)
                    },
                    onUseApprovedAccount = { viewModel.switchAccount(it) }
                )
            }
        }
        return
    }

    if (showNotifications) {
        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                NotificationsScreen(
                    state = state,
                    onBack = { showNotifications = false },
                    onMarkRead = { viewModel.markNotificationRead(it) },
                    onMarkAllRead = { viewModel.markAllNotificationsRead() }
                )
            }
        }
        return
    }

    val selectedTourId = state.selectedTournamentId
    if (selectedTourId != null) {
        val leaderboardFlow = remember(selectedTourId) { viewModel.observeLeaderboard(selectedTourId) }
        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                TournamentDetailScreen(
                    tournamentId = selectedTourId,
                    state = state,
                    leaderboardFlow = leaderboardFlow,
                    onBack = { viewModel.openTournamentDetail(null) },
                    onJoin = { teamId -> viewModel.joinTournament(selectedTourId, teamId) },
                    onCancel = { viewModel.cancelRegistration(selectedTourId) },
                    onSubmitResult = { rank, kills, uri -> viewModel.submitMatchResult(selectedTourId, rank, kills, uri) },
                    onCopyToast = { msg -> viewModel.showToast(msg) }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        contentColor = IceWhite
                    ) {
                        navItems.forEach { item ->
                            val selected = state.selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.18f),
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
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
                if (useRail) {
                    NavigationRail(containerColor = CarbonSurface) {
                        navItems.forEach { item ->
                            val selected = state.selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.18f),
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.selectedTab) {
                        MainTab.ARENA -> ArenaScreen(
                            state = state,
                            onSelectStatus = { viewModel.setStatusFilter(it) },
                            onSelectMode = { viewModel.setModeFilter(it) },
                            onSelectMap = { viewModel.setMapFilter(it) },
                            onOpenTournament = { viewModel.openTournamentDetail(it) },
                            onQuickJoin = { id -> viewModel.joinTournament(id, state.userTeams.firstOrNull()?.id) },
                            onOpenNotifications = { showNotifications = true }
                        )
                        MainTab.SQUADS -> SquadsScreen(
                            state = state,
                            onCreateTeam = { name, tag, mode -> viewModel.createTeam(name, tag, mode) },
                            onInviteTeammate = { teamId, ign, bgmiId -> viewModel.inviteTeammate(teamId, ign, bgmiId) },
                            onAcceptInvite = { viewModel.acceptTeamInvite(it) },
                            onCopiedToast = { viewModel.showToast(it) }
                        )
                        MainTab.WALLET -> WalletScreen(
                            state = state,
                            onSubmitPaymentProof = { amount, viaUpi, utr, uri ->
                                viewModel.submitTestDepositOrUpiPreview(amount, viaUpi, utr, uri)
                            },
                            onRequestWithdrawal = { amount, upi -> viewModel.submitWithdrawalRequest(amount, upi) },
                            onCopiedToast = { viewModel.showToast(it) }
                        )
                        MainTab.PLAYER -> PlayerDashboardScreen(
                            state = state,
                            onUpdateBgmiProfile = { ign, id -> viewModel.updateBgmiProfile(ign, id) },
                            onUpdateAvatar = { viewModel.updateAvatarUri(it) },
                            onSubmitTicket = { cat, sub, desc -> viewModel.submitSupportTicket(cat, sub, desc) },
                            onSwitchToOtpLogin = { viewModel.switchToOtpLoginScreen() },
                            onSwitchAccount = { viewModel.switchAccount(it) },
                            onOpenNotifications = { showNotifications = true },
                            onCopiedToast = { viewModel.showToast(it) }
                        )
                        MainTab.ADMIN -> AdminScreen(
                            state = state,
                            freePlans = viewModel.freeTournamentPlans,
                            onAdminLogin = { admin, pass -> viewModel.adminLogin(admin, pass) },
                            onAdminLogout = { viewModel.adminLogout() },
                            onSelectAdminRole = { viewModel.selectAdminRole(it) },
                            onCreateFromPlan = { plan, name -> viewModel.adminCreateFreeTournamentFromPlan(plan, name) },
                            onCreateCustomTournament = { name, type, map, slots, p1, p2, p3, kr, fee, kp, rules ->
                                viewModel.adminCreateCustomTournament(name, type, map, slots, p1, p2, p3, kr, fee, kp, rules)
                            },
                            onToggleMap = { mapId, avail -> viewModel.adminToggleMap(mapId, avail) },
                            onUpdateTournamentStatus = { id, status -> viewModel.adminUpdateTournamentStatus(id, status) },
                            onPublishRoom = { id, rId, rPass -> viewModel.adminPublishRoom(id, rId, rPass) },
                            onVerifyRegistration = { regId, ok -> viewModel.adminVerifyRegistration(regId, ok) },
                            onApproveLoginRequest = { uid, ok -> viewModel.adminApproveLoginRequest(uid, ok) },
                            onSetUserStatus = { uid, status -> viewModel.adminSetUserAccountStatus(uid, status) },
                            onReviewPaymentProof = { txnId, ok -> viewModel.adminReviewPaymentProof(txnId, ok) },
                            onReviewWithdrawal = { wId, ok -> viewModel.adminReviewWithdrawal(wId, ok) },
                            onUpdateComplianceAndUpi = { upi, l, e, r, p, rm ->
                                viewModel.adminUpdateComplianceAndUpi(upi, l, e, r, p, rm)
                            },
                            onVerifyResult = { resId, ok -> viewModel.adminVerifyResult(resId, ok) },
                            onApproveWinner = { tId, uId, prize -> viewModel.adminApproveWinner(tId, uId, prize) },
                            onResolveTicket = { tId, reply -> viewModel.adminResolveTicket(tId, reply) }
                        )
                    }
                }
            }
        }
    }
}
