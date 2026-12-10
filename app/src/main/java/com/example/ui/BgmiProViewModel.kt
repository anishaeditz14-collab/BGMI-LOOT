package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.BgmiProRepository
import com.example.util.OtpRateLimiter
import com.example.util.SecurityUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class MainTab {
    ARENA,
    SQUADS,
    WALLET,
    PLAYER,
    ADMIN
}

data class FreeTournamentPlan(
    val id: String,
    val title: String,
    val matchType: String,
    val mapId: String,
    val maxSlots: Int,
    val entryFee: Long = 0L,
    val firstPrize: Long,
    val secondPrize: Long,
    val thirdPrize: Long,
    val killReward: Long,
    val killPoints: Int,
    val rules: String
)

data class OtpSessionState(
    val isLoggedIn: Boolean = true,
    val pendingOtpCode: String? = null,
    val pendingPhone: String = "",
    val otpMessage: String? = null
)

data class BgmiProUiState(
    val isLoading: Boolean = true,
    val activeUserId: String = DatabaseSeeder.ACTIVE_USER_ID,
    val activeUser: UserEntity? = null,
    val activeProfile: UserProfileEntity? = null,
    val allUsers: List<UserEntity> = emptyList(),
    val allProfiles: List<UserProfileEntity> = emptyList(),
    val maps: List<GameMapEntity> = emptyList(),
    val tournaments: List<TournamentEntity> = emptyList(),
    val matches: List<MatchEntity> = emptyList(),
    val userRegistrations: List<RegistrationEntity> = emptyList(),
    val allRegistrations: List<RegistrationEntity> = emptyList(),
    val allResults: List<MatchResultEntity> = emptyList(),
    val userTeams: List<TeamEntity> = emptyList(),
    val allTeams: List<TeamEntity> = emptyList(),
    val allTeamMembers: List<TeamMemberEntity> = emptyList(),
    val wallet: WalletAccountEntity? = null,
    val userTransactions: List<WalletTransactionEntity> = emptyList(),
    val allTransactions: List<WalletTransactionEntity> = emptyList(),
    val userWithdrawals: List<WithdrawalRequestEntity> = emptyList(),
    val allWithdrawals: List<WithdrawalRequestEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val userTickets: List<SupportTicketEntity> = emptyList(),
    val allTickets: List<SupportTicketEntity> = emptyList(),
    val adminUsers: List<AdminUserEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val platformConfig: PlatformConfigEntity = PlatformConfigEntity(),
    val isAdminAuthenticated: Boolean = false,
    val loggedInAdminId: String? = null,
    val selectedAdminRole: String = "SUPER_ADMIN",
    val otpSession: OtpSessionState = OtpSessionState(),
    val selectedTab: MainTab = MainTab.ARENA,
    val selectedTournamentId: String? = null,
    val selectedStatusFilter: String = "ALL",
    val selectedModeFilter: String = "ALL",
    val selectedMapFilter: String = "ALL",
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class BgmiProViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: BgmiProRepository = BgmiProRepository(BgmiProDatabase.getInstance(application))
) : AndroidViewModel(application) {

    private val otpRateLimiter = OtpRateLimiter()
    private val activeUserIdFlow = MutableStateFlow(DatabaseSeeder.ACTIVE_USER_ID)
    private val uiControlFlow = MutableStateFlow(UiControls())

    private data class UiControls(
        val isLoading: Boolean = true,
        val isAdminAuthenticated: Boolean = false,
        val loggedInAdminId: String? = null,
        val selectedAdminRole: String = "SUPER_ADMIN",
        val otpSession: OtpSessionState = OtpSessionState(),
        val selectedTab: MainTab = MainTab.ARENA,
        val selectedTournamentId: String? = null,
        val selectedStatusFilter: String = "ALL",
        val selectedModeFilter: String = "ALL",
        val selectedMapFilter: String = "ALL",
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false
    )

    val freeTournamentPlans: List<FreeTournamentPlan> = listOf(
        FreeTournamentPlan(
            id = "plan_tdm_50_150",
            title = "TDM 4v4 Starter (50 → 150)",
            matchType = "TDM",
            mapId = "map_tdm_warehouse",
            maxSlots = 16,
            entryFee = 50L,
            firstPrize = 150L,
            secondPrize = 0L,
            thirdPrize = 0L,
            killReward = 5L,
            killPoints = 1,
            rules = "Admin Plan: Join 50 CR → Profit/Win 150 CR (Non-Cash Test Tier) • Warehouse 4v4 TDM • First to 40 kills."
        ),
        FreeTournamentPlan(
            id = "plan_allmaps_50_150",
            title = "All Maps TDM Rush (50 → 150)",
            matchType = "TDM",
            mapId = "map_all_maps",
            maxSlots = 20,
            entryFee = 50L,
            firstPrize = 150L,
            secondPrize = 0L,
            thirdPrize = 0L,
            killReward = 5L,
            killPoints = 1,
            rules = "Admin Plan: All Maps + TDM Rotation • Join 50 CR → Win 150 CR • Admin screenshot verification."
        ),
        FreeTournamentPlan(
            id = "plan_daily_erangel",
            title = "Daily Free Erangel Scrims",
            matchType = "SQUAD",
            mapId = "map_erangel",
            maxSlots = 25,
            entryFee = 0L,
            firstPrize = 2000L,
            secondPrize = 1000L,
            thirdPrize = 500L,
            killReward = 20L,
            killPoints = 1,
            rules = "Admin Plan: Daily Free Squad Scrims • 1 pt/kill • Top 8 placement points • Level 30+ BGMI ID."
        ),
        FreeTournamentPlan(
            id = "plan_livik_blitz",
            title = "Midnight Blitz Solo Free",
            matchType = "SOLO",
            mapId = "map_livik",
            maxSlots = 52,
            entryFee = 0L,
            firstPrize = 1000L,
            secondPrize = 500L,
            thirdPrize = 250L,
            killReward = 15L,
            killPoints = 2,
            rules = "Admin Plan: 15-min Free Solo Qualifier on Livik • 2 pts/kill • Room opens 15 min prior."
        ),
        FreeTournamentPlan(
            id = "plan_rondo_duo",
            title = "Weekend Rondo Duo Free Cup",
            matchType = "DUO",
            mapId = "map_rondo",
            maxSlots = 50,
            entryFee = 0L,
            firstPrize = 1500L,
            secondPrize = 800L,
            thirdPrize = 400L,
            killReward = 20L,
            killPoints = 1,
            rules = "Admin Plan: Weekend Free Duo Cup on Rondo • Screenshot verification required."
        ),
        FreeTournamentPlan(
            id = "plan_sanhok_drop",
            title = "Sanhok Hot-Drop Free Classic",
            matchType = "SQUAD",
            mapId = "map_sanhok",
            maxSlots = 25,
            entryFee = 0L,
            firstPrize = 1800L,
            secondPrize = 900L,
            thirdPrize = 450L,
            killReward = 25L,
            killPoints = 2,
            rules = "Admin Plan: High-aggro Free Squad classic on Sanhok 4x4."
        )
    )

    private val userScopedFlow = activeUserIdFlow.flatMapLatest { uid ->
        combine(
            repository.observeActiveUser(uid),
            repository.observeActiveProfile(uid),
            repository.observeUserRegistrations(uid),
            repository.observeUserTeams(uid),
            repository.observeWallet(uid),
            repository.observeUserTransactions(uid),
            repository.observeUserWithdrawals(uid),
            repository.observeNotifications(uid),
            repository.observeUserTickets(uid)
        ) { arr ->
            UserScopedBundle(
                user = arr[0] as UserEntity?,
                profile = arr[1] as UserProfileEntity?,
                registrations = @Suppress("UNCHECKED_CAST") (arr[2] as List<RegistrationEntity>),
                teams = @Suppress("UNCHECKED_CAST") (arr[3] as List<TeamEntity>),
                wallet = arr[4] as WalletAccountEntity?,
                transactions = @Suppress("UNCHECKED_CAST") (arr[5] as List<WalletTransactionEntity>),
                withdrawals = @Suppress("UNCHECKED_CAST") (arr[6] as List<WithdrawalRequestEntity>),
                notifications = @Suppress("UNCHECKED_CAST") (arr[7] as List<NotificationEntity>),
                tickets = @Suppress("UNCHECKED_CAST") (arr[8] as List<SupportTicketEntity>)
            )
        }
    }

    private val globalDataFlow = combine(
        repository.observeAllMaps(),
        repository.observeAllTournaments(),
        repository.observeAllMatches(),
        repository.observeAllRegistrations(),
        repository.observeAllResults(),
        repository.observeAllTeams(),
        repository.observeAllTeamMembers(),
        repository.observeAllUsers(),
        repository.observeAllProfiles(),
        repository.observeAllTransactions(),
        repository.observeAllWithdrawals(),
        repository.observeAllTickets(),
        repository.observeAdminUsers(),
        repository.observeAuditLogs(),
        repository.observePlatformConfig()
    ) { arr ->
        GlobalBundle(
            maps = @Suppress("UNCHECKED_CAST") (arr[0] as List<GameMapEntity>),
            tournaments = @Suppress("UNCHECKED_CAST") (arr[1] as List<TournamentEntity>),
            matches = @Suppress("UNCHECKED_CAST") (arr[2] as List<MatchEntity>),
            allRegistrations = @Suppress("UNCHECKED_CAST") (arr[3] as List<RegistrationEntity>),
            allResults = @Suppress("UNCHECKED_CAST") (arr[4] as List<MatchResultEntity>),
            allTeams = @Suppress("UNCHECKED_CAST") (arr[5] as List<TeamEntity>),
            allTeamMembers = @Suppress("UNCHECKED_CAST") (arr[6] as List<TeamMemberEntity>),
            allUsers = @Suppress("UNCHECKED_CAST") (arr[7] as List<UserEntity>),
            allProfiles = @Suppress("UNCHECKED_CAST") (arr[8] as List<UserProfileEntity>),
            allTransactions = @Suppress("UNCHECKED_CAST") (arr[9] as List<WalletTransactionEntity>),
            allWithdrawals = @Suppress("UNCHECKED_CAST") (arr[10] as List<WithdrawalRequestEntity>),
            allTickets = @Suppress("UNCHECKED_CAST") (arr[11] as List<SupportTicketEntity>),
            adminUsers = @Suppress("UNCHECKED_CAST") (arr[12] as List<AdminUserEntity>),
            auditLogs = @Suppress("UNCHECKED_CAST") (arr[13] as List<AuditLogEntity>),
            platformConfig = (arr[14] as PlatformConfigEntity?) ?: PlatformConfigEntity()
        )
    }

    val uiState: StateFlow<BgmiProUiState> = combine(
        activeUserIdFlow,
        userScopedFlow,
        globalDataFlow,
        uiControlFlow
    ) { uid, scoped, global, ctrl ->
        BgmiProUiState(
            isLoading = ctrl.isLoading,
            activeUserId = uid,
            activeUser = scoped.user,
            activeProfile = scoped.profile,
            allUsers = global.allUsers,
            allProfiles = global.allProfiles,
            maps = global.maps,
            tournaments = global.tournaments,
            matches = global.matches,
            userRegistrations = scoped.registrations,
            allRegistrations = global.allRegistrations,
            allResults = global.allResults,
            userTeams = scoped.teams,
            allTeams = global.allTeams,
            allTeamMembers = global.allTeamMembers,
            wallet = scoped.wallet,
            userTransactions = scoped.transactions,
            allTransactions = global.allTransactions,
            userWithdrawals = scoped.withdrawals,
            allWithdrawals = global.allWithdrawals,
            notifications = scoped.notifications,
            userTickets = scoped.tickets,
            allTickets = global.allTickets,
            adminUsers = global.adminUsers,
            auditLogs = global.auditLogs,
            platformConfig = global.platformConfig,
            isAdminAuthenticated = ctrl.isAdminAuthenticated,
            loggedInAdminId = ctrl.loggedInAdminId,
            selectedAdminRole = ctrl.selectedAdminRole,
            otpSession = ctrl.otpSession,
            selectedTab = ctrl.selectedTab,
            selectedTournamentId = ctrl.selectedTournamentId,
            selectedStatusFilter = ctrl.selectedStatusFilter,
            selectedModeFilter = ctrl.selectedModeFilter,
            selectedMapFilter = ctrl.selectedMapFilter,
            feedbackMessage = ctrl.feedbackMessage,
            isErrorFeedback = ctrl.isErrorFeedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BgmiProUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            repository.initialize()
            uiControlFlow.update { it.copy(isLoading = false) }
        }
    }

    fun observeLeaderboard(tournamentId: String): Flow<List<LeaderboardEntryEntity>> =
        repository.observeLeaderboard(tournamentId)

    // --- Navigation & Filters ---

    fun selectTab(tab: MainTab) {
        uiControlFlow.update { it.copy(selectedTab = tab, selectedTournamentId = null) }
    }

    fun openTournamentDetail(tournamentId: String?) {
        uiControlFlow.update { it.copy(selectedTournamentId = tournamentId) }
    }

    fun setStatusFilter(status: String) {
        uiControlFlow.update { it.copy(selectedStatusFilter = status) }
    }

    fun setModeFilter(mode: String) {
        uiControlFlow.update { it.copy(selectedModeFilter = mode) }
    }

    fun setMapFilter(mapName: String) {
        uiControlFlow.update { it.copy(selectedMapFilter = mapName) }
    }

    fun selectAdminRole(role: String) {
        uiControlFlow.update { it.copy(selectedAdminRole = role) }
    }

    fun adminLogin(adminUser: AdminUserEntity, passcode: String) {
        val clean = passcode.trim()
        if (clean.isNotEmpty() && clean != "ADMIN2026" && clean != "1234") {
            showMessage("Invalid Admin passcode. Use ADMIN2026 for verified Admin access.", isError = true)
            return
        }
        uiControlFlow.update {
            it.copy(
                isAdminAuthenticated = true,
                loggedInAdminId = adminUser.id,
                selectedAdminRole = adminUser.role,
                feedbackMessage = "Admin Login verified: ${adminUser.displayName} (${adminUser.role})",
                isErrorFeedback = false
            )
        }
    }

    fun adminLogout() {
        uiControlFlow.update {
            it.copy(
                isAdminAuthenticated = false,
                loggedInAdminId = null,
                feedbackMessage = "Signed out of Admin session.",
                isErrorFeedback = false
            )
        }
    }

    fun clearFeedback() {
        uiControlFlow.update { it.copy(feedbackMessage = null, isErrorFeedback = false) }
    }

    fun showToast(msg: String) {
        showMessage(msg, isError = false)
    }

    private fun showFeedback(res: Result<String>) {
        res.onSuccess { msg ->
            uiControlFlow.update { it.copy(feedbackMessage = msg, isErrorFeedback = false) }
        }.onFailure { err ->
            uiControlFlow.update { it.copy(feedbackMessage = err.message ?: "Operation failed", isErrorFeedback = true) }
        }
    }

    private fun showMessage(msg: String, isError: Boolean = false) {
        uiControlFlow.update { it.copy(feedbackMessage = msg, isErrorFeedback = isError) }
    }

    // --- Phone OTP Authentication & Account Switching ---

    fun switchToOtpLoginScreen() {
        uiControlFlow.update {
            it.copy(
                otpSession = OtpSessionState(isLoggedIn = false, pendingOtpCode = null, pendingPhone = "", otpMessage = null)
            )
        }
    }

    fun requestPhoneOtp(phone: String) {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length != 10) {
            showMessage("Enter a valid 10-digit mobile number.", isError = true)
            return
        }
        if (!otpRateLimiter.allowAttempt()) {
            showMessage("Rate limit reached. Wait 60 seconds before requesting another OTP.", isError = true)
            return
        }
        val code = SecurityUtils.generateOtp()
        uiControlFlow.update {
            it.copy(
                otpSession = OtpSessionState(
                    isLoggedIn = false,
                    pendingOtpCode = code,
                    pendingPhone = cleanPhone,
                    otpMessage = "Sandbox OTP for +91 $cleanPhone: $code"
                )
            )
        }
    }

    fun verifyOtpAndLogin(
        enteredOtp: String,
        fullName: String,
        bgmiIgn: String,
        bgmiPlayerId: String,
        inviteCodeUsed: String
    ) {
        val session = uiControlFlow.value.otpSession
        if (session.pendingOtpCode == null || enteredOtp.trim() != session.pendingOtpCode) {
            showMessage("Invalid OTP code. Please check and retry.", isError = true)
            return
        }
        viewModelScope.launch {
            val result = repository.completePhoneOtpLogin(
                phone = session.pendingPhone,
                fullName = fullName,
                bgmiIgn = bgmiIgn,
                bgmiPlayerId = bgmiPlayerId,
                inviteCodeUsed = inviteCodeUsed
            )
            result.onSuccess { user ->
                activeUserIdFlow.value = user.id
                uiControlFlow.update {
                    it.copy(
                        otpSession = OtpSessionState(isLoggedIn = true),
                        selectedTab = MainTab.ARENA,
                        feedbackMessage = if (user.loginApprovalStatus == "APPROVED") {
                            "Signed in as ${user.fullName} (Approved)"
                        } else {
                            "OTP Verified! Login request submitted for Admin Approval."
                        },
                        isErrorFeedback = false
                    )
                }
            }.onFailure { err ->
                showMessage(err.message ?: "OTP login failed", isError = true)
            }
        }
    }

    fun switchAccount(userId: String) {
        activeUserIdFlow.value = userId
        uiControlFlow.update {
            it.copy(otpSession = OtpSessionState(isLoggedIn = true))
        }
        showMessage("Switched active session.")
    }

    // --- Player Actions ---

    fun joinTournament(tournamentId: String, teamId: String?) {
        viewModelScope.launch {
            showFeedback(repository.joinTournament(tournamentId, activeUserIdFlow.value, teamId))
        }
    }

    fun cancelRegistration(tournamentId: String) {
        viewModelScope.launch {
            showFeedback(repository.cancelRegistration(tournamentId, activeUserIdFlow.value))
        }
    }

    fun submitMatchResult(tournamentId: String, placement: Int, kills: Int, screenshotUri: String?) {
        viewModelScope.launch {
            showFeedback(
                repository.submitMatchResult(
                    tournamentId = tournamentId,
                    userId = activeUserIdFlow.value,
                    placement = placement,
                    kills = kills,
                    screenshotUri = screenshotUri
                )
            )
        }
    }

    fun createTeam(name: String, tag: String, mode: String) {
        viewModelScope.launch {
            val res = repository.createTeam(activeUserIdFlow.value, name, tag, mode)
            res.onSuccess { code ->
                showMessage("Squad created! Invite Code: $code")
            }.onFailure { err ->
                showMessage(err.message ?: "Failed to create squad", isError = true)
            }
        }
    }

    fun inviteTeammate(teamId: String, ign: String, bgmiId: String) {
        viewModelScope.launch {
            showFeedback(repository.inviteTeammate(teamId, ign, bgmiId))
        }
    }

    fun acceptTeamInvite(memberId: String) {
        viewModelScope.launch {
            repository.acceptTeamInvite(memberId)
            showMessage("Squad invitation accepted!")
        }
    }

    fun updateBgmiProfile(ign: String, bgmiId: String) {
        viewModelScope.launch {
            showFeedback(repository.updatePlayerBgmiProfile(activeUserIdFlow.value, ign, bgmiId))
        }
    }

    fun updateAvatarUri(uri: String?) {
        viewModelScope.launch {
            repository.updateAvatarUri(activeUserIdFlow.value, uri)
            showMessage("Profile photo updated!")
        }
    }

    fun submitTestDepositOrUpiPreview(
        amount: Long,
        viaUpiQr: Boolean,
        utrNumber: String? = null,
        screenshotUri: String? = null
    ) {
        viewModelScope.launch {
            showFeedback(
                repository.recordTestDepositOrUpiSandbox(
                    userId = activeUserIdFlow.value,
                    amount = amount,
                    viaUpiQr = viaUpiQr,
                    utrNumber = utrNumber,
                    screenshotUri = screenshotUri
                )
            )
        }
    }

    fun adminReviewPaymentProof(transactionId: String, approve: Boolean) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "FINANCE_COMPLIANCE") {
            showMessage("Payment approval requires Super Admin or Finance Compliance.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(
                repository.adminReviewPaymentProof(
                    transactionId = transactionId,
                    approve = approve,
                    adminUserId = activeUserIdFlow.value,
                    adminRole = role
                )
            )
        }
    }

    fun submitWithdrawalRequest(amount: Long, upiId: String) {
        viewModelScope.launch {
            showFeedback(repository.submitWithdrawalRequest(activeUserIdFlow.value, amount, upiId))
        }
    }

    fun submitSupportTicket(category: String, subject: String, description: String) {
        viewModelScope.launch {
            val ign = uiState.value.activeProfile?.bgmiIgn ?: "PLAYER"
            showFeedback(
                repository.submitSupportTicket(
                    userId = activeUserIdFlow.value,
                    playerIgn = ign,
                    category = category,
                    subject = subject,
                    description = description
                )
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead(activeUserIdFlow.value) }
    }

    // --- Admin Actions (RBAC-Enforced) ---

    private fun currentAdminRole(): String = uiControlFlow.value.selectedAdminRole

    fun adminToggleMap(mapId: String, isAvailable: Boolean) {
        val role = currentAdminRole()
        if (role == "FINANCE_COMPLIANCE" || role == "RESULT_VERIFIER") {
            showMessage("Role $role lacks Map Management permission.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.adminToggleMap(mapId, isAvailable, activeUserIdFlow.value, role)
            showMessage("Map availability updated.")
        }
    }

    fun adminCreateFreeTournamentFromPlan(plan: FreeTournamentPlan, customName: String?) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "TOURNAMENT_MOD") {
            showMessage("Only Super Admin or Tournament Mod can launch tournaments.", isError = true)
            return
        }
        val map = uiState.value.maps.firstOrNull { it.id == plan.mapId && it.isAvailable }
            ?: uiState.value.maps.firstOrNull { it.isAvailable }
        if (map == null) {
            showMessage("Enable at least one map before creating a tournament.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(
                repository.adminCreateTournament(
                    name = customName?.takeIf { it.isNotBlank() } ?: plan.title,
                    matchType = plan.matchType,
                    map = map,
                    maxSlots = plan.maxSlots,
                    firstPrize = plan.firstPrize,
                    secondPrize = plan.secondPrize,
                    thirdPrize = plan.thirdPrize,
                    killReward = plan.killReward,
                    entryFee = plan.entryFee,
                    killPointsPerKill = plan.killPoints,
                    rulesSummary = plan.rules,
                    adminUserId = activeUserIdFlow.value,
                    adminRole = role
                )
            )
        }
    }

    fun adminCreateCustomTournament(
        name: String,
        matchType: String,
        map: GameMapEntity,
        maxSlots: Int,
        firstPrize: Long,
        secondPrize: Long,
        thirdPrize: Long,
        killReward: Long,
        entryFee: Long,
        killPoints: Int,
        rules: String
    ) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "TOURNAMENT_MOD") {
            showMessage("Only Super Admin or Tournament Mod can create tournaments.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(
                repository.adminCreateTournament(
                    name = name,
                    matchType = matchType,
                    map = map,
                    maxSlots = maxSlots,
                    firstPrize = firstPrize,
                    secondPrize = secondPrize,
                    thirdPrize = thirdPrize,
                    killReward = killReward,
                    entryFee = entryFee,
                    killPointsPerKill = killPoints,
                    rulesSummary = rules,
                    adminUserId = activeUserIdFlow.value,
                    adminRole = role
                )
            )
        }
    }

    fun adminUpdateTournamentStatus(tournamentId: String, status: String) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "TOURNAMENT_MOD") {
            showMessage("Permission denied for role $role.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.adminUpdateTournamentStatus(tournamentId, status, activeUserIdFlow.value, role)
            showMessage("Tournament status set to $status.")
        }
    }

    fun adminPublishRoom(tournamentId: String, roomId: String, roomPass: String) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "TOURNAMENT_MOD") {
            showMessage("Permission denied for role $role.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(repository.adminPublishRoom(tournamentId, roomId, roomPass, activeUserIdFlow.value, role))
        }
    }

    fun adminApproveLoginRequest(targetUserId: String, approve: Boolean) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "TOURNAMENT_MOD") {
            showMessage("Only Super Admin or Tournament Mod can approve login requests.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(repository.adminApproveLoginRequest(targetUserId, approve, activeUserIdFlow.value, role))
        }
    }

    fun adminVerifyRegistration(regId: String, approved: Boolean) {
        val role = currentAdminRole()
        viewModelScope.launch {
            repository.adminVerifyRegistration(regId, approved, activeUserIdFlow.value, role)
            showMessage("Registration verification updated.")
        }
    }

    fun adminVerifyResult(resultId: String, approved: Boolean) {
        val role = currentAdminRole()
        if (role == "FINANCE_COMPLIANCE") {
            showMessage("Finance role cannot verify match gameplay results.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(repository.adminVerifyResultAndLeaderboard(resultId, approved, activeUserIdFlow.value, role))
        }
    }

    fun adminApproveWinner(tournamentId: String, userId: String, prizeCredits: Long) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "FINANCE_COMPLIANCE") {
            showMessage("Winner prize approval requires Super Admin or Finance Compliance.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(
                repository.adminApproveWinnerAndCreditPrize(
                    tournamentId = tournamentId,
                    userId = userId,
                    prizeCredits = prizeCredits,
                    adminUserId = activeUserIdFlow.value,
                    adminRole = role
                )
            )
        }
    }

    fun adminUpdateComplianceAndUpi(
        merchantUpiId: String,
        legalApproved: Boolean,
        esportsRegVerified: Boolean,
        regulatoryApproved: Boolean,
        providerApproved: Boolean,
        enableRealMoney: Boolean
    ) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "FINANCE_COMPLIANCE") {
            showMessage("Compliance settings require Super Admin or Finance Compliance.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(
                repository.adminUpdateComplianceAndUpi(
                    merchantUpiId = merchantUpiId,
                    legalApproved = legalApproved,
                    esportsRegVerified = esportsRegVerified,
                    regulatoryApproved = regulatoryApproved,
                    providerApproved = providerApproved,
                    enableRealMoney = enableRealMoney,
                    adminUserId = activeUserIdFlow.value,
                    adminRole = role
                )
            )
        }
    }

    fun adminReviewWithdrawal(withdrawalId: String, approve: Boolean) {
        val role = currentAdminRole()
        if (role != "SUPER_ADMIN" && role != "FINANCE_COMPLIANCE") {
            showMessage("Withdrawal review requires Super Admin or Finance Compliance.", isError = true)
            return
        }
        viewModelScope.launch {
            showFeedback(repository.adminReviewWithdrawal(withdrawalId, approve, activeUserIdFlow.value, role))
        }
    }

    fun adminSetUserAccountStatus(targetUserId: String, status: String) {
        viewModelScope.launch {
            repository.adminSetUserAccountStatus(targetUserId, status, activeUserIdFlow.value, currentAdminRole())
            showMessage("User account status set to $status.")
        }
    }

    fun adminResolveTicket(ticketId: String, reply: String) {
        viewModelScope.launch {
            repository.adminResolveTicket(ticketId, reply, activeUserIdFlow.value, currentAdminRole())
            showMessage("Ticket resolved.")
        }
    }

    private data class UserScopedBundle(
        val user: UserEntity?,
        val profile: UserProfileEntity?,
        val registrations: List<RegistrationEntity>,
        val teams: List<TeamEntity>,
        val wallet: WalletAccountEntity?,
        val transactions: List<WalletTransactionEntity>,
        val withdrawals: List<WithdrawalRequestEntity>,
        val notifications: List<NotificationEntity>,
        val tickets: List<SupportTicketEntity>
    )

    private data class GlobalBundle(
        val maps: List<GameMapEntity>,
        val tournaments: List<TournamentEntity>,
        val matches: List<MatchEntity>,
        val allRegistrations: List<RegistrationEntity>,
        val allResults: List<MatchResultEntity>,
        val allTeams: List<TeamEntity>,
        val allTeamMembers: List<TeamMemberEntity>,
        val allUsers: List<UserEntity>,
        val allProfiles: List<UserProfileEntity>,
        val allTransactions: List<WalletTransactionEntity>,
        val allWithdrawals: List<WithdrawalRequestEntity>,
        val allTickets: List<SupportTicketEntity>,
        val adminUsers: List<AdminUserEntity>,
        val auditLogs: List<AuditLogEntity>,
        val platformConfig: PlatformConfigEntity
    )
}
