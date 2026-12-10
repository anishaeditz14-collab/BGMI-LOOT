package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.util.ScoringEngine
import com.example.util.SecurityUtils
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class BgmiProRepository(private val db: BgmiProDatabase) {

    private val userDao = db.userDao()
    private val teamDao = db.teamDao()
    private val mapDao = db.mapDao()
    private val tournamentDao = db.tournamentDao()
    private val registrationDao = db.registrationDao()
    private val matchResultDao = db.matchAndResultDao()
    private val walletDao = db.walletDao()
    private val governanceDao = db.governanceDao()

    suspend fun initialize() {
        DatabaseSeeder.seedIfEmpty(db)
    }

    // Reactive Streams
    fun observeActiveUser(userId: String): Flow<UserEntity?> = userDao.observeUser(userId)
    fun observeActiveProfile(userId: String): Flow<UserProfileEntity?> = userDao.observeProfile(userId)
    fun observeAllUsers(): Flow<List<UserEntity>> = userDao.observeAllUsers()
    fun observeAllProfiles(): Flow<List<UserProfileEntity>> = userDao.observeAllProfiles()

    fun observeAllMaps(): Flow<List<GameMapEntity>> = mapDao.observeAllMaps()
    fun observeAvailableMaps(): Flow<List<GameMapEntity>> = mapDao.observeAvailableMaps()

    fun observeAllTournaments(): Flow<List<TournamentEntity>> = tournamentDao.observeAllTournaments()
    fun observeAllRegistrations(): Flow<List<RegistrationEntity>> = registrationDao.observeAllRegistrations()
    fun observeUserRegistrations(userId: String): Flow<List<RegistrationEntity>> = registrationDao.observeUserRegistrations(userId)

    fun observeAllMatches(): Flow<List<MatchEntity>> = matchResultDao.observeAllMatches()
    fun observeAllResults(): Flow<List<MatchResultEntity>> = matchResultDao.observeAllResults()
    fun observeLeaderboard(tournamentId: String): Flow<List<LeaderboardEntryEntity>> = matchResultDao.observeLeaderboard(tournamentId)

    fun observeUserTeams(userId: String): Flow<List<TeamEntity>> = teamDao.observeUserTeams(userId)
    fun observeAllTeams(): Flow<List<TeamEntity>> = teamDao.observeAllTeams()
    fun observeAllTeamMembers(): Flow<List<TeamMemberEntity>> = teamDao.observeAllTeamMembers()

    fun observeWallet(userId: String): Flow<WalletAccountEntity?> = walletDao.observeWallet(userId)
    fun observeUserTransactions(userId: String): Flow<List<WalletTransactionEntity>> = walletDao.observeUserTransactions(userId)
    fun observeAllTransactions(): Flow<List<WalletTransactionEntity>> = walletDao.observeAllTransactions()
    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestEntity>> = walletDao.observeUserWithdrawals(userId)
    fun observeAllWithdrawals(): Flow<List<WithdrawalRequestEntity>> = walletDao.observeAllWithdrawals()

    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> = governanceDao.observeNotificationsForUser(userId)
    fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>> = governanceDao.observeUserTickets(userId)
    fun observeAllTickets(): Flow<List<SupportTicketEntity>> = governanceDao.observeAllTickets()
    fun observeAdminUsers(): Flow<List<AdminUserEntity>> = governanceDao.observeAdminUsers()
    fun observeAuditLogs(): Flow<List<AuditLogEntity>> = governanceDao.observeAuditLogs()
    fun observePlatformConfig(): Flow<PlatformConfigEntity?> = governanceDao.observePlatformConfig()

    // --- Player Profile & Security ---

    suspend fun updatePlayerBgmiProfile(userId: String, ign: String, bgmiId: String): Result<String> {
        val cleanIgn = ign.trim()
        val cleanId = bgmiId.trim()
        if (cleanIgn.length < 3 || cleanIgn.length > 24) {
            return Result.failure(IllegalArgumentException("BGMI IGN must be between 3 and 24 characters."))
        }
        if (!SecurityUtils.isValidBgmiId(cleanId)) {
            return Result.failure(IllegalArgumentException("BGMI Player ID must be 8-12 numeric digits."))
        }
        return runCatching {
            db.withTransaction {
                val dupCount = userDao.countDuplicateBgmiId(cleanId, userId)
                if (dupCount > 0) {
                    userDao.updateAccountStatus(userId, "FLAGGED_DUPLICATE")
                    governanceDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            actorUserId = userId,
                            actorRole = "FRAUD_GUARD",
                            action = "DUPLICATE_BGMI_ID_BLOCKED",
                            targetType = "USER_PROFILE",
                            targetId = userId,
                            details = "Attempted duplicate BGMI Player ID: $cleanId"
                        )
                    )
                    error("Duplicate BGMI Player ID detected. Account flagged for review.")
                }
                userDao.updateBgmiDetails(userId, cleanIgn, cleanId)
                "BGMI profile updated."
            }
        }
    }

    suspend fun updateAvatarUri(userId: String, uri: String?) {
        userDao.updateAvatarUri(userId, uri)
    }

    suspend fun markOtpVerified(userId: String) {
        userDao.updateOtpVerified(userId, true)
    }

    suspend fun completePhoneOtpLogin(
        phone: String,
        fullName: String,
        bgmiIgn: String,
        bgmiPlayerId: String,
        inviteCodeUsed: String
    ): Result<UserEntity> {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number."))
        }
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val existing = userDao.getUserByPhone(cleanPhone)
                if (existing != null) {
                    userDao.updateOtpVerified(existing.id, true)
                    userDao.getUserById(existing.id) ?: existing
                } else {
                    val cleanName = fullName.trim().ifBlank { "BGMI Player" }
                    val cleanIgn = bgmiIgn.trim().ifBlank { "PLAYER_${cleanPhone.takeLast(4)}" }
                    val cleanBgmiId = bgmiPlayerId.trim().ifBlank { "5${cleanPhone.take(9)}" }
                    if (!SecurityUtils.isValidBgmiId(cleanBgmiId)) {
                        error("BGMI Player ID must be 8-12 numeric digits.")
                    }
                    val newId = "user_${UUID.randomUUID().toString().take(8)}"
                    val refCode = "BGMI-${cleanIgn.take(4).uppercase()}-${cleanPhone.takeLast(3)}"
                    val dupCount = userDao.countDuplicateBgmiId(cleanBgmiId, newId)
                    val newUser = UserEntity(
                        id = newId,
                        fullName = cleanName,
                        email = "${cleanIgn.lowercase()}@bgmipro.in",
                        phone = cleanPhone,
                        passwordHash = SecurityUtils.hashPassword(cleanPhone, newId),
                        isOtpVerified = true,
                        loginApprovalStatus = "PENDING_ADMIN",
                        referralInviteCode = refCode,
                        accountStatus = if (dupCount > 0) "FLAGGED_DUPLICATE" else "ACTIVE",
                        createdAt = now
                    )
                    userDao.insertUser(newUser)
                    userDao.insertProfile(
                        UserProfileEntity(
                            userId = newId,
                            bgmiIgn = cleanIgn,
                            bgmiPlayerId = cleanBgmiId,
                            verificationStatus = if (dupCount > 0) "REJECTED" else "PENDING"
                        )
                    )
                    walletDao.insertWallet(
                        WalletAccountEntity(
                            userId = newId,
                            availableBalance = 0L,
                            pendingBalance = 0L,
                            updatedAt = now
                        )
                    )
                    governanceDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            actorUserId = newId,
                            actorRole = "MEMBER",
                            action = "LOGIN_REQUEST_CREATED",
                            targetType = "USER",
                            targetId = newId,
                            details = "Phone OTP verified ($cleanPhone), invite=${inviteCodeUsed.ifBlank { "NONE" }}. Awaiting Admin approval.",
                            createdAt = now
                        )
                    )
                    newUser
                }
            }
        }
    }

    suspend fun adminApproveLoginRequest(
        targetUserId: String,
        approve: Boolean,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val newStatus = if (approve) "APPROVED" else "REJECTED"
                userDao.updateLoginApprovalStatus(targetUserId, newStatus)
                if (approve) {
                    userDao.updateVerificationStatus(targetUserId, "VERIFIED")
                }
                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = targetUserId,
                        type = "ANNOUNCEMENT",
                        title = "Login Request $newStatus",
                        message = if (approve) {
                            "Admin approved your BGMI Pro login request. You can now join tournaments!"
                        } else {
                            "Your login request was declined by Admin. Contact support for help."
                        },
                        isRead = false,
                        createdAt = now
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "LOGIN_REQUEST_$newStatus",
                        targetType = "USER",
                        targetId = targetUserId,
                        details = "Admin set loginApprovalStatus=$newStatus",
                        createdAt = now
                    )
                )
                "Login request $newStatus."
            }
        }
    }

    // --- Teams & Invitations ---

    suspend fun createTeam(captainUserId: String, name: String, tag: String, mode: String): Result<String> {
        val cleanName = name.trim()
        val cleanTag = tag.trim().uppercase()
        if (cleanName.length < 3) return Result.failure(IllegalArgumentException("Team name must be at least 3 characters."))
        if (cleanTag.length !in 2..5) return Result.failure(IllegalArgumentException("Team tag must be 2-5 characters."))

        return runCatching {
            db.withTransaction {
                val profile = userDao.getProfileById(captainUserId)
                    ?: error("Player profile not found.")
                val teamId = "team_${UUID.randomUUID().toString().take(8)}"
                val inviteCode = "$cleanTag-${(1000..9999).random()}"
                teamDao.insertTeam(
                    TeamEntity(
                        id = teamId,
                        name = cleanName,
                        tag = cleanTag,
                        captainUserId = captainUserId,
                        mode = mode,
                        inviteCode = inviteCode
                    )
                )
                teamDao.insertTeamMember(
                    TeamMemberEntity(
                        id = "tm_${UUID.randomUUID().toString().take(8)}",
                        teamId = teamId,
                        userId = captainUserId,
                        bgmiIgn = profile.bgmiIgn,
                        bgmiPlayerId = profile.bgmiPlayerId,
                        role = "CAPTAIN",
                        inviteStatus = "ACCEPTED"
                    )
                )
                inviteCode
            }
        }
    }

    suspend fun inviteTeammate(teamId: String, inviteeIgn: String, inviteeBgmiId: String): Result<String> {
        val cleanIgn = inviteeIgn.trim()
        val cleanId = inviteeBgmiId.trim()
        if (cleanIgn.length < 2) return Result.failure(IllegalArgumentException("Enter valid teammate IGN."))
        if (!SecurityUtils.isValidBgmiId(cleanId)) return Result.failure(IllegalArgumentException("BGMI ID must be 8-12 digits."))

        return runCatching {
            db.withTransaction {
                val members = teamDao.getMembersForTeam(teamId)
                if (members.size >= 4) error("Squad roster already has maximum 4 members.")
                if (members.any { it.bgmiPlayerId == cleanId }) error("Player with BGMI ID $cleanId is already on this roster.")

                val syntheticUserId = "invited_${cleanId}"
                teamDao.insertTeamMember(
                    TeamMemberEntity(
                        id = "tm_${UUID.randomUUID().toString().take(8)}",
                        teamId = teamId,
                        userId = syntheticUserId,
                        bgmiIgn = cleanIgn,
                        bgmiPlayerId = cleanId,
                        role = "MEMBER",
                        inviteStatus = "INVITED"
                    )
                )
                "Invitation sent to $cleanIgn ($cleanId)."
            }
        }
    }

    suspend fun acceptTeamInvite(memberId: String) {
        teamDao.updateMemberInviteStatus(memberId, "ACCEPTED")
    }

    // --- Tournament Registration & Cancellation ---

    suspend fun joinTournament(tournamentId: String, userId: String, teamId: String?): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val tournament = tournamentDao.getTournamentById(tournamentId) ?: error("Tournament not found.")
                if (tournament.status == "COMPLETED") error("Tournament already completed.")
                if (now > tournament.registrationDeadlineMs) error("Registration deadline has passed.")

                val map = mapDao.getMapById(tournament.mapId)
                if (map != null && !map.isAvailable) error("Map ${map.name} is currently disabled by Admin.")

                val user = userDao.getUserById(userId) ?: error("User account not found.")
                if (user.loginApprovalStatus != "APPROVED") {
                    error("Admin approval required (${user.loginApprovalStatus}) before joining tournaments.")
                }
                if (user.accountStatus != "ACTIVE") error("Account status (${user.accountStatus}) cannot join tournaments.")

                val profile = userDao.getProfileById(userId) ?: error("Complete your BGMI profile first.")
                if (profile.verificationStatus == "REJECTED") error("Profile verification rejected. Contact support.")

                val existingReg = registrationDao.getRegistration(tournamentId, userId)
                if (existingReg != null && existingReg.registrationStatus == "ACTIVE") {
                    error("Duplicate registration blocked: You are already registered in slot #${existingReg.slotNumber}.")
                }

                val config = governanceDao.getPlatformConfig() ?: PlatformConfigEntity()
                if (!tournament.isFreeEntry && tournament.entryFeeCredits > 0L && !config.realMoneyEnabled && !config.nonCashTestMode) {
                    error("Paid entry is disabled by compliance policy.")
                }

                if (tournament.entryFeeCredits > 0L) {
                    val wallet = walletDao.getWallet(userId) ?: error("Wallet not found.")
                    if (wallet.availableBalance < tournament.entryFeeCredits) {
                        error("Insufficient test credits (${wallet.availableBalance} available, ${tournament.entryFeeCredits} required).")
                    }
                    val moved = walletDao.moveAvailableToPending(userId, tournament.entryFeeCredits, now)
                    if (moved == 0) error("Unable to reserve entry credits.")
                    walletDao.finalizeWithdrawalFromPending(userId, tournament.entryFeeCredits, now)
                    walletDao.insertTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            transactionRef = SecurityUtils.generateRef("TXN-FEE"),
                            userId = userId,
                            type = "ENTRY_FEE",
                            amount = tournament.entryFeeCredits,
                            status = "COMPLETED",
                            paymentMethod = "INTERNAL_LEDGER",
                            note = "Entry fee (Test Mode) for ${tournament.name}",
                            isSandboxTest = true,
                            createdAt = now
                        )
                    )
                }

                val updatedSlots = tournamentDao.adjustFilledSlots(tournamentId, 1)
                if (updatedSlots == 0) error("Tournament slots are full (${tournament.maxSlots}/${tournament.maxSlots}).")

                val nextSlot = registrationDao.getMaxSlotNumber(tournamentId) + 1
                val teamLabel = if (teamId != null) {
                    teamDao.getMembersForTeam(teamId).firstOrNull()?.let {
                        "Squad Roster ($teamId)"
                    } ?: "Squad Entry"
                } else {
                    "${tournament.matchType} Entry"
                }

                val regId = existingReg?.id ?: "reg_${UUID.randomUUID().toString().take(8)}"
                registrationDao.insertRegistration(
                    RegistrationEntity(
                        id = regId,
                        tournamentId = tournamentId,
                        userId = userId,
                        teamId = teamId,
                        teamName = teamLabel,
                        bgmiIgn = profile.bgmiIgn,
                        bgmiPlayerId = profile.bgmiPlayerId,
                        slotNumber = existingReg?.slotNumber ?: nextSlot,
                        verificationStatus = if (profile.verificationStatus == "VERIFIED") "APPROVED" else "PENDING",
                        registrationStatus = "ACTIVE",
                        entryFeePaidCredits = tournament.entryFeeCredits,
                        createdAt = now
                    )
                )

                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        type = "REGISTRATION",
                        title = "Joined ${tournament.name}",
                        message = "Slot #$nextSlot confirmed on ${tournament.mapName} (${tournament.matchType}).",
                        isRead = false,
                        createdAt = now
                    )
                )
                "Registered in Slot #$nextSlot!"
            }
        }
    }

    suspend fun cancelRegistration(tournamentId: String, userId: String): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val tournament = tournamentDao.getTournamentById(tournamentId) ?: error("Tournament not found.")
                if (tournament.status != "UPCOMING") error("Cannot cancel once match is Live or Completed.")
                if (now > tournament.registrationDeadlineMs) error("Cancellation window closed after registration deadline.")

                val reg = registrationDao.getRegistration(tournamentId, userId)
                    ?: error("Active registration not found.")
                if (reg.registrationStatus != "ACTIVE") error("Registration already cancelled.")

                registrationDao.updateRegistrationStatus(reg.id, "CANCELLED")
                tournamentDao.adjustFilledSlots(tournamentId, -1)

                if (reg.entryFeePaidCredits > 0L) {
                    walletDao.creditAvailable(userId, reg.entryFeePaidCredits, 0L, now)
                    walletDao.insertTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            transactionRef = SecurityUtils.generateRef("TXN-RFD"),
                            userId = userId,
                            type = "ENTRY_REFUND",
                            amount = reg.entryFeePaidCredits,
                            status = "COMPLETED",
                            paymentMethod = "INTERNAL_LEDGER",
                            note = "Entry refund for cancelled slot in ${tournament.name}",
                            isSandboxTest = true,
                            createdAt = now
                        )
                    )
                }

                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        type = "REGISTRATION",
                        title = "Registration Cancelled",
                        message = "Your slot in ${tournament.name} was cancelled per tournament rules.",
                        isRead = false,
                        createdAt = now
                    )
                )
                "Registration cancelled."
            }
        }
    }

    // --- Match Result Submission & Admin Verification ---

    suspend fun submitMatchResult(
        tournamentId: String,
        userId: String,
        placement: Int,
        kills: Int,
        screenshotUri: String?
    ): Result<String> {
        if (placement < 1 || placement > 100) return Result.failure(IllegalArgumentException("Placement must be between 1 and 100."))
        if (kills < 0 || kills > 50) return Result.failure(IllegalArgumentException("Kills must be between 0 and 50."))

        return runCatching {
            db.withTransaction {
                val tournament = tournamentDao.getTournamentById(tournamentId) ?: error("Tournament not found.")
                val reg = registrationDao.getRegistration(tournamentId, userId)
                    ?: error("You must be registered in this tournament to submit results.")
                if (reg.registrationStatus != "ACTIVE" || reg.verificationStatus != "APPROVED") {
                    error("Only verified active participants can submit match results.")
                }
                val match = matchResultDao.getMatchForTournament(tournamentId) ?: error("Match record missing.")
                val score = ScoringEngine.calculate(
                    placement = placement,
                    kills = kills,
                    killPointsPerKill = tournament.killPointsPerKill,
                    placementPointsSpec = tournament.placementPointsSpec
                )
                matchResultDao.insertMatchResult(
                    MatchResultEntity(
                        id = "res_${tournamentId}_$userId",
                        tournamentId = tournamentId,
                        matchId = match.id,
                        userId = userId,
                        teamId = reg.teamId,
                        bgmiIgn = reg.bgmiIgn,
                        placement = placement,
                        kills = kills,
                        killPoints = score.killPoints,
                        placementPoints = score.placementPoints,
                        totalPoints = score.totalPoints,
                        screenshotUri = screenshotUri,
                        verificationStatus = "PENDING",
                        rewardAwardedCredits = 0L
                    )
                )
                "Result submitted (${score.totalPoints} pts). Awaiting Admin verification before any reward approval."
            }
        }
    }

    suspend fun adminVerifyResultAndLeaderboard(
        resultId: String,
        approved: Boolean,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val res = matchResultDao.getResultById(resultId) ?: error("Match result not found.")
                val tournament = tournamentDao.getTournamentById(res.tournamentId) ?: error("Tournament not found.")
                val profile = userDao.getProfileById(res.userId)
                val status = if (approved) "VERIFIED" else "REJECTED"
                val suggestedPrize = if (approved) {
                    ScoringEngine.calculateSuggestedPrize(
                        placement = res.placement,
                        kills = res.kills,
                        firstPrize = tournament.firstPrizeCredits,
                        secondPrize = tournament.secondPrizeCredits,
                        thirdPrize = tournament.thirdPrizeCredits,
                        killRewardCredits = tournament.killRewardCredits
                    )
                } else 0L

                matchResultDao.updateResultVerification(
                    resultId = res.id,
                    status = status,
                    reward = suggestedPrize,
                    adminId = adminUserId,
                    verifiedAt = now
                )

                if (approved) {
                    matchResultDao.upsertLeaderboardEntry(
                        LeaderboardEntryEntity(
                            id = "lb_${res.tournamentId}_${res.userId}",
                            tournamentId = res.tournamentId,
                            userId = res.userId,
                            teamId = res.teamId,
                            displayName = res.bgmiIgn,
                            bgmiPlayerId = profile?.bgmiPlayerId ?: "0000000000",
                            placement = res.placement,
                            kills = res.kills,
                            killPoints = res.killPoints,
                            placementPoints = res.placementPoints,
                            totalPoints = res.totalPoints,
                            prizeCredits = suggestedPrize,
                            isWinnerApproved = false,
                            updatedAt = now
                        )
                    )
                    userDao.addCareerStats(
                        userId = res.userId,
                        kills = res.kills,
                        winInc = if (res.placement == 1) 1 else 0,
                        prize = 0L
                    )
                }

                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = res.userId,
                        type = "RESULTS_PUBLISHED",
                        title = "Match Result $status",
                        message = "Your ${tournament.name} submission (#${res.placement}, ${res.kills} kills) was marked $status.",
                        isRead = false,
                        createdAt = now
                    )
                )

                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "RESULT_$status",
                        targetType = "MATCH_RESULT",
                        targetId = res.id,
                        details = "${res.bgmiIgn} (#${res.placement}, ${res.kills} kills) in ${tournament.name}",
                        createdAt = now
                    )
                )
                "Result $status."
            }
        }
    }

    suspend fun adminApproveWinnerAndCreditPrize(
        tournamentId: String,
        userId: String,
        prizeCredits: Long,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val tournament = tournamentDao.getTournamentById(tournamentId) ?: error("Tournament not found.")
                val result = matchResultDao.getResultById("res_${tournamentId}_$userId")
                    ?: error("Verified result required before prize approval.")
                if (result.verificationStatus != "VERIFIED") {
                    error("Cannot approve winner prize on unverified result.")
                }

                matchResultDao.approveWinnerEntry(tournamentId, userId, true, prizeCredits, now)

                if (prizeCredits > 0L) {
                    walletDao.creditAvailable(userId, prizeCredits, 0L, now)
                    userDao.addCareerStats(userId, kills = 0, winInc = 0, prize = prizeCredits)
                    walletDao.insertTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            transactionRef = SecurityUtils.generateRef("TXN-PRZ"),
                            userId = userId,
                            type = "PRIZE_CREDIT",
                            amount = prizeCredits,
                            status = "COMPLETED",
                            paymentMethod = "INTERNAL_LEDGER",
                            note = "Approved prize credit (Test Mode) for ${tournament.name}",
                            isSandboxTest = true,
                            createdAt = now
                        )
                    )
                }

                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        type = "WINNER_ANNOUNCEMENT",
                        title = "Winner Prize Approved!",
                        message = "Admin approved $prizeCredits Test Credits for ${tournament.name}.",
                        isRead = false,
                        createdAt = now
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "WINNER_PRIZE_APPROVED",
                        targetType = "LEADERBOARD",
                        targetId = "${tournamentId}_$userId",
                        details = "Approved $prizeCredits test credits to $userId",
                        createdAt = now
                    )
                )
                "Winner approved and credited ($prizeCredits test credits)."
            }
        }
    }

    // --- Wallet, UPI QR Sandbox & Compliance Gate ---

    suspend fun recordTestDepositOrUpiSandbox(
        userId: String,
        amount: Long,
        viaUpiQr: Boolean,
        utrNumber: String? = null,
        screenshotUri: String? = null
    ): Result<String> {
        if (amount <= 0L || amount > 50_000L) {
            return Result.failure(IllegalArgumentException("Amount must be between 1 and 50,000."))
        }
        if (viaUpiQr && screenshotUri.isNullOrBlank() && utrNumber.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Attach a payment screenshot or enter UTR reference for Admin verification."))
        }
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val config = governanceDao.getPlatformConfig() ?: PlatformConfigEntity()
                val ref = SecurityUtils.generateRef(if (viaUpiQr) "TXN-UPI" else "TXN-TST")

                if (viaUpiQr) {
                    val cleanUtr = utrNumber?.trim()?.takeIf { it.isNotBlank() }
                    val status = if (config.realMoneyEnabled) "PENDING_VERIFICATION" else "PENDING_COMPLIANCE"
                    walletDao.insertTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            transactionRef = ref,
                            userId = userId,
                            type = "UPI_SANDBOX_PREVIEW",
                            amount = amount,
                            status = status,
                            paymentMethod = "UPI_QR",
                            upiId = config.merchantUpiId,
                            utrNumber = cleanUtr,
                            screenshotUri = screenshotUri,
                            note = if (config.realMoneyEnabled) {
                                "UPI payment screenshot/UTR submitted to ${config.merchantUpiId} — Awaiting Admin inspection"
                            } else {
                                "UPI QR Proof (${config.merchantUpiId}) submitted for Admin review (Compliance Sandbox)"
                            },
                            isSandboxTest = !config.realMoneyEnabled,
                            createdAt = now
                        )
                    )
                    governanceDao.insertAuditLog(
                        AuditLogEntity(
                            id = UUID.randomUUID().toString(),
                            actorUserId = userId,
                            actorRole = "MEMBER",
                            action = "PAYMENT_PROOF_SUBMITTED",
                            targetType = "TRANSACTION",
                            targetId = ref,
                            details = "Amount=$amount, UPI=${config.merchantUpiId}, UTR=${cleanUtr ?: "NONE"}, hasScreenshot=${!screenshotUri.isNullOrBlank()}",
                            createdAt = now
                        )
                    )
                    "Payment proof $ref submitted! Admin will approve after viewing screenshot."
                } else {
                    walletDao.creditAvailable(userId, amount, amount, now)
                    walletDao.insertTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            transactionRef = ref,
                            userId = userId,
                            type = "TEST_DEPOSIT",
                            amount = amount,
                            status = "COMPLETED",
                            paymentMethod = "NON_CASH_TEST",
                            upiId = null,
                            note = "Non-Cash Test Credits added in Sandbox Mode",
                            isSandboxTest = true,
                            createdAt = now
                        )
                    )
                    "Added $amount Non-Cash Test Credits ($ref)."
                }
            }
        }
    }

    suspend fun adminReviewPaymentProof(
        transactionId: String,
        approve: Boolean,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val txn = walletDao.getTransactionById(transactionId) ?: error("Transaction not found.")
                if (txn.status == "COMPLETED" || txn.status == "REJECTED") {
                    error("Transaction already reviewed (${txn.status}).")
                }
                val newStatus = if (approve) "COMPLETED" else "REJECTED"
                val note = if (approve) {
                    "Screenshot inspected & approved by Admin ($adminRole)"
                } else {
                    "Payment proof rejected by Admin after screenshot review"
                }
                walletDao.updateTransactionStatusById(txn.id, newStatus, note)
                if (approve) {
                    walletDao.creditAvailable(txn.userId, txn.amount, txn.amount, now)
                }
                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = txn.userId,
                        type = "ANNOUNCEMENT",
                        title = "Payment Proof ${if (approve) "Approved" else "Rejected"}",
                        message = if (approve) {
                            "Admin verified your screenshot (${txn.transactionRef}) and added ${txn.amount} credits."
                        } else {
                            "Admin rejected payment proof ${txn.transactionRef}. Please check screenshot/UTR."
                        },
                        isRead = false,
                        createdAt = now
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = if (approve) "PAYMENT_SCREENSHOT_APPROVED" else "PAYMENT_SCREENSHOT_REJECTED",
                        targetType = "TRANSACTION",
                        targetId = txn.transactionRef,
                        details = "Reviewed screenshot for ${txn.amount} credits (user=${txn.userId})",
                        createdAt = now
                    )
                )
                "Payment proof $newStatus."
            }
        }
    }

    suspend fun submitWithdrawalRequest(userId: String, amount: Long, upiId: String): Result<String> {
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Withdrawal amount must be positive."))
        if (!SecurityUtils.isValidUpiId(upiId)) return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g., name@bank)."))

        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val config = governanceDao.getPlatformConfig() ?: PlatformConfigEntity()
                val ref = SecurityUtils.generateRef("WDR")

                if (!config.realMoneyEnabled) {
                    // Strictly compliance-gated: block real-money payout and record compliance-gated status
                    walletDao.insertWithdrawal(
                        WithdrawalRequestEntity(
                            id = UUID.randomUUID().toString(),
                            withdrawalRef = ref,
                            userId = userId,
                            amount = amount,
                            upiId = upiId.trim(),
                            status = "BLOCKED_COMPLIANCE",
                            complianceNote = "Real-money withdrawals disabled by default pending legal, esports & payment-provider clearance.",
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    walletDao.insertTransaction(
                        WalletTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            transactionRef = ref,
                            userId = userId,
                            type = "WITHDRAWAL_REQUEST",
                            amount = amount,
                            status = "BLOCKED_COMPLIANCE",
                            paymentMethod = "UPI_QR",
                            upiId = upiId.trim(),
                            note = "Blocked by Compliance Gate (Real-money payouts disabled)",
                            isSandboxTest = true,
                            createdAt = now
                        )
                    )
                    error("Compliance Gate: Real-money withdrawals are disabled until regulatory & payment-provider approval. Logged reference $ref.")
                }

                val moved = walletDao.moveAvailableToPending(userId, amount, now)
                if (moved == 0) error("Insufficient available balance.")

                walletDao.insertWithdrawal(
                    WithdrawalRequestEntity(
                        id = UUID.randomUUID().toString(),
                        withdrawalRef = ref,
                        userId = userId,
                        amount = amount,
                        upiId = upiId.trim(),
                        status = "PENDING_ADMIN",
                        complianceNote = "Awaiting Finance & Compliance Officer approval.",
                        createdAt = now,
                        updatedAt = now
                    )
                )
                walletDao.insertTransaction(
                    WalletTransactionEntity(
                        id = UUID.randomUUID().toString(),
                        transactionRef = ref,
                        userId = userId,
                        type = "WITHDRAWAL_REQUEST",
                        amount = amount,
                        status = "PENDING_VERIFICATION",
                        paymentMethod = "UPI_QR",
                        upiId = upiId.trim(),
                        note = "Withdrawal queued for Admin review",
                        isSandboxTest = false,
                        createdAt = now
                    )
                )
                "Withdrawal request $ref submitted for review."
            }
        }
    }

    // --- Admin Controls (Maps, Tournaments, Rooms, Users, Compliance, Tickets) ---

    suspend fun adminToggleMap(mapId: String, isAvailable: Boolean, adminUserId: String, adminRole: String) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            mapDao.setMapAvailability(mapId, isAvailable, now)
            governanceDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = adminUserId,
                    actorRole = adminRole,
                    action = if (isAvailable) "MAP_ENABLED" else "MAP_DISABLED",
                    targetType = "MAP",
                    targetId = mapId,
                    details = "Set map availability=$isAvailable",
                    createdAt = now
                )
            )
        }
    }

    suspend fun adminCreateTournament(
        name: String,
        matchType: String,
        map: GameMapEntity,
        maxSlots: Int,
        firstPrize: Long,
        secondPrize: Long,
        thirdPrize: Long,
        killReward: Long,
        entryFee: Long,
        killPointsPerKill: Int,
        rulesSummary: String,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        if (name.trim().length < 4) return Result.failure(IllegalArgumentException("Tournament name too short."))
        if (maxSlots < 4 || maxSlots > 100) return Result.failure(IllegalArgumentException("Slots must be 4-100."))

        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val config = governanceDao.getPlatformConfig() ?: PlatformConfigEntity()
                val enforcedEntryFee = if (config.realMoneyEnabled || config.nonCashTestMode) {
                    entryFee.coerceAtLeast(0L)
                } else {
                    0L
                }
                val id = "tour_${UUID.randomUUID().toString().take(8)}"
                val totalPool = (firstPrize + secondPrize + thirdPrize).coerceAtLeast(firstPrize)

                tournamentDao.insertTournament(
                    TournamentEntity(
                        id = id,
                        name = name.trim(),
                        matchType = matchType,
                        mapId = map.id,
                        mapName = map.name,
                        entryFeeCredits = enforcedEntryFee,
                        maxSlots = maxSlots,
                        filledSlots = 0,
                        prizePoolCredits = totalPool,
                        firstPrizeCredits = firstPrize,
                        secondPrizeCredits = secondPrize,
                        thirdPrizeCredits = thirdPrize,
                        killRewardCredits = killReward,
                        otherRewardLabel = "MVP Bonus",
                        otherRewardCredits = if (enforcedEntryFee == 50L) 25L else 100L,
                        killPointsPerKill = killPointsPerKill,
                        placementPointsSpec = if (matchType == "TDM") "1:20,2:10" else "1:15,2:12,3:10,4:8,5:6,6:4,7:2,8:1",
                        rulesSummary = rulesSummary.ifBlank { map.officialRulesSummary },
                        registrationDeadlineMs = now + 6 * 3_600_000L,
                        matchDateTimeMs = now + 7 * 3_600_000L,
                        status = "UPCOMING",
                        isFreeEntry = enforcedEntryFee == 0L,
                        createdAt = now
                    )
                )
                matchResultDao.insertMatch(
                    MatchEntity(
                        id = "match_${id}",
                        tournamentId = id,
                        matchNumber = 1,
                        mapName = map.name,
                        roomId = "",
                        roomPassword = "",
                        isRoomPublished = false,
                        scheduledTimeMs = now + 7 * 3_600_000L,
                        status = "SCHEDULED"
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "TOURNAMENT_CREATED",
                        targetType = "TOURNAMENT",
                        targetId = id,
                        details = "Created $matchType on ${map.name} ($name, entry=$enforcedEntryFee, 1st=$firstPrize)",
                        createdAt = now
                    )
                )
                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = "ALL",
                        type = "ANNOUNCEMENT",
                        title = "New Tournament: ${name.trim()}",
                        message = "$matchType on ${map.name} (${if (enforcedEntryFee == 0L) "Free Entry" else "$enforcedEntryFee Test CR → $firstPrize CR Win"}) is open for registration!",
                        isRead = false,
                        createdAt = now
                    )
                )
                "Tournament created."
            }
        }
    }

    suspend fun adminUpdateTournamentStatus(
        tournamentId: String,
        newStatus: String,
        adminUserId: String,
        adminRole: String
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            tournamentDao.updateStatus(tournamentId, newStatus)
            governanceDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = adminUserId,
                    actorRole = adminRole,
                    action = "TOURNAMENT_STATUS_$newStatus",
                    targetType = "TOURNAMENT",
                    targetId = tournamentId,
                    details = "Transitioned tournament status to $newStatus",
                    createdAt = now
                )
            )
        }
    }

    suspend fun adminPublishRoom(
        tournamentId: String,
        roomId: String,
        roomPass: String,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        if (roomId.trim().length < 4 || roomPass.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Room ID and Password must be valid."))
        }
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val tournament = tournamentDao.getTournamentById(tournamentId) ?: error("Tournament not found.")
                matchResultDao.publishRoomCredentials(tournamentId, roomId.trim(), roomPass.trim(), true)
                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = "ALL",
                        type = "ROOM_DETAILS",
                        title = "Room Credentials Live: ${tournament.name}",
                        message = "Approved participants can now view Room ID and Password in the Match Room tab.",
                        isRead = false,
                        createdAt = now
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "ROOM_PUBLISHED",
                        targetType = "MATCH",
                        targetId = tournamentId,
                        details = "Published Room ID ${roomId.trim()} for ${tournament.name}",
                        createdAt = now
                    )
                )
                "Room credentials published to verified participants."
            }
        }
    }

    suspend fun adminVerifyRegistration(
        registrationId: String,
        approved: Boolean,
        adminUserId: String,
        adminRole: String
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val reg = registrationDao.getRegistrationById(registrationId) ?: return@withTransaction
            val status = if (approved) "APPROVED" else "REJECTED"
            registrationDao.updateVerificationStatus(registrationId, status)
            governanceDao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = reg.userId,
                    type = "REGISTRATION",
                    title = "Registration $status",
                    message = "Admin marked your slot #${reg.slotNumber} as $status.",
                    isRead = false,
                    createdAt = now
                )
            )
            governanceDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = adminUserId,
                    actorRole = adminRole,
                    action = "REGISTRATION_$status",
                    targetType = "REGISTRATION",
                    targetId = registrationId,
                    details = "Set registration for ${reg.bgmiIgn} to $status",
                    createdAt = now
                )
            )
        }
    }

    suspend fun adminUpdateComplianceAndUpi(
        merchantUpiId: String,
        legalApproved: Boolean,
        esportsRegVerified: Boolean,
        regulatoryApproved: Boolean,
        providerApproved: Boolean,
        enableRealMoney: Boolean,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        if (!SecurityUtils.isValidUpiId(merchantUpiId)) {
            return Result.failure(IllegalArgumentException("Invalid UPI ID format."))
        }
        val allCleared = legalApproved && esportsRegVerified && regulatoryApproved && providerApproved
        if (enableRealMoney && !allCleared) {
            return Result.failure(
                IllegalStateException("Cannot enable real-money operations until all 4 compliance clearances are confirmed.")
            )
        }
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                governanceDao.upsertPlatformConfig(
                    PlatformConfigEntity(
                        id = 1,
                        realMoneyEnabled = enableRealMoney && allCleared,
                        legalReviewApproved = legalApproved,
                        esportsRegistrationVerified = esportsRegVerified,
                        regulatoryClearanceApproved = regulatoryApproved,
                        paymentProviderApproved = providerApproved,
                        merchantUpiId = merchantUpiId.trim(),
                        merchantDisplayName = "BGMI Pro Esports",
                        nonCashTestMode = !(enableRealMoney && allCleared),
                        updatedAt = now
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "COMPLIANCE_CONFIG_UPDATED",
                        targetType = "PLATFORM_CONFIG",
                        targetId = "1",
                        details = "UPI=${merchantUpiId.trim()}, realMoneyEnabled=${enableRealMoney && allCleared}",
                        createdAt = now
                    )
                )
                if (enableRealMoney && allCleared) {
                    "Compliance verified and Merchant UPI (${merchantUpiId.trim()}) enabled."
                } else {
                    "Saved Merchant UPI (${merchantUpiId.trim()}). Real-money remains disabled (Non-Cash Test Mode)."
                }
            }
        }
    }

    suspend fun adminSetUserAccountStatus(
        targetUserId: String,
        status: String,
        adminUserId: String,
        adminRole: String
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            userDao.updateAccountStatus(targetUserId, status)
            governanceDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = adminUserId,
                    actorRole = adminRole,
                    action = "USER_STATUS_$status",
                    targetType = "USER",
                    targetId = targetUserId,
                    details = "Account status changed to $status",
                    createdAt = now
                )
            )
        }
    }

    suspend fun submitSupportTicket(
        userId: String,
        playerIgn: String,
        category: String,
        subject: String,
        description: String
    ): Result<String> {
        if (subject.trim().length < 4 || description.trim().length < 8) {
            return Result.failure(IllegalArgumentException("Please enter a subject and detailed description."))
        }
        return runCatching {
            val now = System.currentTimeMillis()
            governanceDao.insertTicket(
                SupportTicketEntity(
                    id = "tkt_${UUID.randomUUID().toString().take(8)}",
                    userId = userId,
                    playerIgn = playerIgn,
                    category = category,
                    subject = subject.trim(),
                    description = description.trim(),
                    status = "OPEN",
                    createdAt = now,
                    updatedAt = now
                )
            )
            "Support ticket submitted."
        }
    }

    suspend fun adminResolveTicket(
        ticketId: String,
        reply: String,
        adminUserId: String,
        adminRole: String
    ) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            governanceDao.resolveTicket(ticketId, "RESOLVED", reply.trim().ifBlank { "Reviewed and resolved by Admin." }, now)
            governanceDao.insertAuditLog(
                AuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    actorUserId = adminUserId,
                    actorRole = adminRole,
                    action = "TICKET_RESOLVED",
                    targetType = "SUPPORT_TICKET",
                    targetId = ticketId,
                    details = reply.take(80),
                    createdAt = now
                )
            )
        }
    }

    suspend fun markNotificationRead(id: String) = governanceDao.markNotificationRead(id)
    suspend fun markAllNotificationsRead(userId: String) = governanceDao.markAllNotificationsRead(userId)

    suspend fun adminReviewWithdrawal(
        withdrawalId: String,
        approve: Boolean,
        adminUserId: String,
        adminRole: String
    ): Result<String> {
        return runCatching {
            db.withTransaction {
                val now = System.currentTimeMillis()
                val config = governanceDao.getPlatformConfig() ?: PlatformConfigEntity()
                val req = walletDao.getWithdrawalById(withdrawalId) ?: error("Withdrawal request not found.")
                if (approve && !config.realMoneyEnabled) {
                    error("Compliance Gate active: Cannot approve cash payout while realMoneyEnabled is false.")
                }
                val newStatus = if (approve) "APPROVED_TEST" else "REJECTED"
                if (req.status == "PENDING_ADMIN") {
                    if (approve) walletDao.finalizeWithdrawalFromPending(req.userId, req.amount, now)
                    else walletDao.refundPendingToAvailable(req.userId, req.amount, now)
                }
                walletDao.updateWithdrawalStatus(
                    id = req.id,
                    status = newStatus,
                    note = if (approve) "Approved by Finance Compliance" else "Rejected by Compliance Officer",
                    adminId = adminUserId,
                    updatedAt = now
                )
                walletDao.updateTransactionStatusByRef(req.withdrawalRef, newStatus)
                governanceDao.insertNotification(
                    NotificationEntity(
                        id = UUID.randomUUID().toString(),
                        userId = req.userId,
                        type = "WITHDRAWAL_STATUS",
                        title = "Withdrawal ${req.withdrawalRef}: $newStatus",
                        message = "Your withdrawal request for ${req.amount} credits was marked $newStatus.",
                        isRead = false,
                        createdAt = now
                    )
                )
                governanceDao.insertAuditLog(
                    AuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        actorUserId = adminUserId,
                        actorRole = adminRole,
                        action = "WITHDRAWAL_$newStatus",
                        targetType = "WITHDRAWAL",
                        targetId = req.id,
                        details = "Reviewed ${req.withdrawalRef} (${req.amount})",
                        createdAt = now
                    )
                )
                "Withdrawal $newStatus."
            }
        }
    }
}
