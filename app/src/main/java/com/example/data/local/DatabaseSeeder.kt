package com.example.data.local

import androidx.room.withTransaction
import com.example.util.SecurityUtils
import kotlinx.coroutines.flow.first

object DatabaseSeeder {

    const val ACTIVE_USER_ID = "user_player_01"

    suspend fun seedIfEmpty(db: BgmiProDatabase) {
        val existingMaps = db.mapDao().observeAllMaps().first()
        if (existingMaps.isNotEmpty()) return

        val now = System.currentTimeMillis()
        val hour = 3_600_000L

        db.withTransaction {
            // 1. Platform Config (Compliance-Gated by Default)
            db.governanceDao().upsertPlatformConfig(
                PlatformConfigEntity(
                    id = 1,
                    realMoneyEnabled = false,
                    legalReviewApproved = false,
                    esportsRegistrationVerified = false,
                    regulatoryClearanceApproved = false,
                    paymentProviderApproved = false,
                    merchantUpiId = "rajuearinghelp@fam",
                    merchantDisplayName = "BGMI Pro Esports",
                    nonCashTestMode = true,
                    updatedAt = now
                )
            )

            // 2. Game Maps (All 6 BGMI Official Maps)
            val maps = listOf(
                GameMapEntity(
                    id = "map_erangel",
                    name = "Erangel",
                    codeName = "ER-8X8",
                    gameVersion = "BGMI 3.5",
                    perspective = "TPP / FPP",
                    maxPlayers = 100,
                    officialRulesSummary = "8x8 km classic battleground. Standard esports blue-zone pacing, 2x AR spawn, no flare guns.",
                    isAvailable = true,
                    updatedAt = now
                ),
                GameMapEntity(
                    id = "map_miramar",
                    name = "Miramar",
                    codeName = "MR-8X8",
                    gameVersion = "BGMI 3.5",
                    perspective = "TPP / FPP",
                    maxPlayers = 100,
                    officialRulesSummary = "8x8 km desert canyon. Long-range sniper meta, vehicle priority, official scrims zone timings.",
                    isAvailable = true,
                    updatedAt = now
                ),
                GameMapEntity(
                    id = "map_sanhok",
                    name = "Sanhok",
                    codeName = "SH-4X4",
                    gameVersion = "BGMI 3.5",
                    perspective = "TPP",
                    maxPlayers = 100,
                    officialRulesSummary = "4x4 km rainforest map. High-tempo close-quarters rotations and aggressive drop points.",
                    isAvailable = true,
                    updatedAt = now
                ),
                GameMapEntity(
                    id = "map_vikendi",
                    name = "Vikendi",
                    codeName = "VK-6X6",
                    gameVersion = "BGMI 3.5",
                    perspective = "TPP / FPP",
                    maxPlayers = 100,
                    officialRulesSummary = "6x6 km snow map. Thermal scope disabled in competitive lobbies, balanced SMG/AR loot.",
                    isAvailable = true,
                    updatedAt = now
                ),
                GameMapEntity(
                    id = "map_livik",
                    name = "Livik",
                    codeName = "LV-2X2",
                    gameVersion = "BGMI 3.5",
                    perspective = "TPP",
                    maxPlayers = 52,
                    officialRulesSummary = "2x2 km fast-action Nordic arena. 15-minute blitz matches ideal for Solo & Duo qualifiers.",
                    isAvailable = true,
                    updatedAt = now
                ),
                GameMapEntity(
                    id = "map_rondo",
                    name = "Rondo",
                    codeName = "RN-8X8",
                    gameVersion = "BGMI 3.5",
                    perspective = "TPP / FPP",
                    maxPlayers = 100,
                    officialRulesSummary = "8x8 km modern tactical metropolis & bamboo valleys. Configured for 2026 seasonal rotation.",
                    isAvailable = true,
                    updatedAt = now
                )
            )
            db.mapDao().insertMaps(maps)

            // 3. Users & Profiles
            val users = listOf(
                UserEntity(
                    id = ACTIVE_USER_ID,
                    fullName = "Aarav Sharma",
                    email = "aarav.op@bgmipro.in",
                    phone = "9876543210",
                    passwordHash = SecurityUtils.hashPassword("Esports@2026", ACTIVE_USER_ID),
                    isOtpVerified = true,
                    loginApprovalStatus = "APPROVED",
                    referralInviteCode = "BGMI-AARAV01",
                    accountStatus = "ACTIVE",
                    createdAt = now - 20 * 24 * hour
                ),
                UserEntity(
                    id = "user_player_02",
                    fullName = "Kabir Verma",
                    email = "kabir.igl@bgmipro.in",
                    phone = "9765432109",
                    passwordHash = SecurityUtils.hashPassword("Pass#123", "user_player_02"),
                    isOtpVerified = true,
                    loginApprovalStatus = "APPROVED",
                    referralInviteCode = "BGMI-KABIR02",
                    accountStatus = "ACTIVE",
                    createdAt = now - 15 * 24 * hour
                ),
                UserEntity(
                    id = "user_player_03",
                    fullName = "Rohan Nair",
                    email = "rohan.fragger@bgmipro.in",
                    phone = "9654321098",
                    passwordHash = SecurityUtils.hashPassword("Pass#123", "user_player_03"),
                    isOtpVerified = true,
                    loginApprovalStatus = "APPROVED",
                    referralInviteCode = "BGMI-ROHAN03",
                    accountStatus = "ACTIVE",
                    createdAt = now - 10 * 24 * hour
                ),
                UserEntity(
                    id = "user_player_04",
                    fullName = "Zoya Khan",
                    email = "zoya.sniper@bgmipro.in",
                    phone = "9543210987",
                    passwordHash = SecurityUtils.hashPassword("Pass#123", "user_player_04"),
                    isOtpVerified = true,
                    loginApprovalStatus = "PENDING_ADMIN",
                    referralInviteCode = "BGMI-ZOYA04",
                    accountStatus = "ACTIVE",
                    createdAt = now - 5 * 24 * hour
                )
            )
            users.forEach { db.userDao().insertUser(it) }

            val profiles = listOf(
                UserProfileEntity(
                    userId = ACTIVE_USER_ID,
                    bgmiIgn = "SHADOW_OP",
                    bgmiPlayerId = "5184920374",
                    avatarUri = null,
                    totalKills = 148,
                    matchesPlayed = 24,
                    winsCount = 5,
                    totalCreditsWon = 2400L,
                    verificationStatus = "VERIFIED"
                ),
                UserProfileEntity(
                    userId = "user_player_02",
                    bgmiIgn = "NOVA_IGL",
                    bgmiPlayerId = "5390184721",
                    totalKills = 192,
                    matchesPlayed = 29,
                    winsCount = 7,
                    totalCreditsWon = 3800L,
                    verificationStatus = "VERIFIED"
                ),
                UserProfileEntity(
                    userId = "user_player_03",
                    bgmiIgn = "KRAKEN_99",
                    bgmiPlayerId = "5411298340",
                    totalKills = 165,
                    matchesPlayed = 26,
                    winsCount = 4,
                    totalCreditsWon = 1900L,
                    verificationStatus = "VERIFIED"
                ),
                UserProfileEntity(
                    userId = "user_player_04",
                    bgmiIgn = "VALKYRIE_Z",
                    bgmiPlayerId = "5520918473",
                    totalKills = 88,
                    matchesPlayed = 15,
                    winsCount = 2,
                    totalCreditsWon = 900L,
                    verificationStatus = "PENDING"
                )
            )
            profiles.forEach { db.userDao().insertProfile(it) }

            // 4. Squad Team & Roster
            val teamId = "team_phantom_01"
            db.teamDao().insertTeam(
                TeamEntity(
                    id = teamId,
                    name = "Team Phantom",
                    tag = "PHNT",
                    captainUserId = ACTIVE_USER_ID,
                    mode = "SQUAD",
                    inviteCode = "PHNT-4092",
                    createdAt = now - 10 * 24 * hour
                )
            )
            db.teamDao().insertTeamMember(
                TeamMemberEntity(
                    id = "tm_01",
                    teamId = teamId,
                    userId = ACTIVE_USER_ID,
                    bgmiIgn = "SHADOW_OP",
                    bgmiPlayerId = "5184920374",
                    role = "CAPTAIN",
                    inviteStatus = "ACCEPTED",
                    joinedAt = now - 10 * 24 * hour
                )
            )
            db.teamDao().insertTeamMember(
                TeamMemberEntity(
                    id = "tm_02",
                    teamId = teamId,
                    userId = "user_player_02",
                    bgmiIgn = "NOVA_IGL",
                    bgmiPlayerId = "5390184721",
                    role = "MEMBER",
                    inviteStatus = "ACCEPTED",
                    joinedAt = now - 9 * 24 * hour
                )
            )
            db.teamDao().insertTeamMember(
                TeamMemberEntity(
                    id = "tm_03",
                    teamId = teamId,
                    userId = "user_player_03",
                    bgmiIgn = "KRAKEN_99",
                    bgmiPlayerId = "5411298340",
                    role = "MEMBER",
                    inviteStatus = "INVITED",
                    joinedAt = now - 2 * hour
                )
            )

            // 5. Tournaments (Upcoming, Live, Completed — Free Entry Test Mode by Default)
            val tournaments = listOf(
                TournamentEntity(
                    id = "tour_erangel_pro",
                    name = "Erangel Pro Scrims S4",
                    matchType = "SQUAD",
                    mapId = "map_erangel",
                    mapName = "Erangel",
                    entryFeeCredits = 0L,
                    maxSlots = 25,
                    filledSlots = 18,
                    prizePoolCredits = 5000L,
                    firstPrizeCredits = 2500L,
                    secondPrizeCredits = 1200L,
                    thirdPrizeCredits = 700L,
                    killRewardCredits = 25L,
                    otherRewardLabel = "Clutch MVP Award",
                    otherRewardCredits = 200L,
                    killPointsPerKill = 1,
                    placementPointsSpec = "1:15,2:12,3:10,4:8,5:6,6:4,7:2,8:1",
                    rulesSummary = "TPP Squad • 1 pt/kill • Top 8 placement points • Level 30+ BGMI ID required • Emulator & teaming strictly banned.",
                    registrationDeadlineMs = now + 4 * hour,
                    matchDateTimeMs = now + 5 * hour,
                    status = "UPCOMING",
                    isFreeEntry = true,
                    createdAt = now - 48 * hour
                ),
                TournamentEntity(
                    id = "tour_livik_blitz",
                    name = "Livik Midnight Blitz",
                    matchType = "SOLO",
                    mapId = "map_livik",
                    mapName = "Livik",
                    entryFeeCredits = 0L,
                    maxSlots = 52,
                    filledSlots = 44,
                    prizePoolCredits = 2000L,
                    firstPrizeCredits = 1000L,
                    secondPrizeCredits = 500L,
                    thirdPrizeCredits = 250L,
                    killRewardCredits = 20L,
                    otherRewardLabel = "First Blood Bonus",
                    otherRewardCredits = 100L,
                    killPointsPerKill = 2,
                    placementPointsSpec = "1:12,2:9,3:7,4:5,5:3",
                    rulesSummary = "Fast 15-min Solo blitz • 2 pts/kill • Room credentials unlock 15 mins prior for verified players.",
                    registrationDeadlineMs = now - 30 * 60_000L,
                    matchDateTimeMs = now + 15 * 60_000L,
                    status = "LIVE",
                    isFreeEntry = true,
                    createdAt = now - 36 * hour
                ),
                TournamentEntity(
                    id = "tour_rondo_duo",
                    name = "Rondo Neon Duo Cup",
                    matchType = "DUO",
                    mapId = "map_rondo",
                    mapName = "Rondo",
                    entryFeeCredits = 0L,
                    maxSlots = 50,
                    filledSlots = 31,
                    prizePoolCredits = 3500L,
                    firstPrizeCredits = 1800L,
                    secondPrizeCredits = 900L,
                    thirdPrizeCredits = 450L,
                    killRewardCredits = 25L,
                    otherRewardLabel = "Top Fragger Duo",
                    otherRewardCredits = 150L,
                    killPointsPerKill = 1,
                    placementPointsSpec = "1:15,2:12,3:10,4:8,5:6,6:4,7:2,8:1",
                    rulesSummary = "Duo FPP/TPP rotation on Rondo 8x8 • Screenshot verification required within 20 mins of match finish.",
                    registrationDeadlineMs = now + 18 * hour,
                    matchDateTimeMs = now + 20 * hour,
                    status = "UPCOMING",
                    isFreeEntry = true,
                    createdAt = now - 24 * hour
                ),
                TournamentEntity(
                    id = "tour_miramar_masters",
                    name = "Miramar Canyon Masters",
                    matchType = "SQUAD",
                    mapId = "map_miramar",
                    mapName = "Miramar",
                    entryFeeCredits = 0L,
                    maxSlots = 25,
                    filledSlots = 25,
                    prizePoolCredits = 4000L,
                    firstPrizeCredits = 2000L,
                    secondPrizeCredits = 1000L,
                    thirdPrizeCredits = 500L,
                    killRewardCredits = 20L,
                    otherRewardLabel = "Sniper Ace",
                    otherRewardCredits = 200L,
                    killPointsPerKill = 1,
                    placementPointsSpec = "1:15,2:12,3:10,4:8,5:6,6:4,7:2,8:1",
                    rulesSummary = "Completed official Miramar scrims • Verified standings and approved non-cash prize credits.",
                    registrationDeadlineMs = now - 26 * hour,
                    matchDateTimeMs = now - 24 * hour,
                    status = "COMPLETED",
                    isFreeEntry = true,
                    createdAt = now - 72 * hour
                )
            )
            db.tournamentDao().insertTournaments(tournaments)

            // 6. Matches (with Room details published for Live tournament)
            val matches = listOf(
                MatchEntity(
                    id = "match_erangel_01",
                    tournamentId = "tour_erangel_pro",
                    matchNumber = 1,
                    mapName = "Erangel",
                    roomId = "",
                    roomPassword = "",
                    isRoomPublished = false,
                    scheduledTimeMs = now + 5 * hour,
                    status = "SCHEDULED"
                ),
                MatchEntity(
                    id = "match_livik_01",
                    tournamentId = "tour_livik_blitz",
                    matchNumber = 1,
                    mapName = "Livik",
                    roomId = "8492014",
                    roomPassword = "BGMI35",
                    isRoomPublished = true,
                    scheduledTimeMs = now + 15 * 60_000L,
                    status = "LIVE"
                ),
                MatchEntity(
                    id = "match_rondo_01",
                    tournamentId = "tour_rondo_duo",
                    matchNumber = 1,
                    mapName = "Rondo",
                    roomId = "",
                    roomPassword = "",
                    isRoomPublished = false,
                    scheduledTimeMs = now + 20 * hour,
                    status = "SCHEDULED"
                ),
                MatchEntity(
                    id = "match_miramar_01",
                    tournamentId = "tour_miramar_masters",
                    matchNumber = 1,
                    mapName = "Miramar",
                    roomId = "7710293",
                    roomPassword = "CANYON",
                    isRoomPublished = true,
                    scheduledTimeMs = now - 24 * hour,
                    status = "COMPLETED"
                )
            )
            db.matchAndResultDao().insertMatches(matches)

            // 7. Registrations (Player is approved in Livik Live + Miramar Completed)
            db.registrationDao().insertRegistration(
                RegistrationEntity(
                    id = "reg_livik_p1",
                    tournamentId = "tour_livik_blitz",
                    userId = ACTIVE_USER_ID,
                    teamId = null,
                    teamName = "Solo Entry",
                    bgmiIgn = "SHADOW_OP",
                    bgmiPlayerId = "5184920374",
                    slotNumber = 12,
                    verificationStatus = "APPROVED",
                    registrationStatus = "ACTIVE",
                    entryFeePaidCredits = 0L,
                    createdAt = now - 3 * hour
                )
            )
            db.registrationDao().insertRegistration(
                RegistrationEntity(
                    id = "reg_miramar_p1",
                    tournamentId = "tour_miramar_masters",
                    userId = ACTIVE_USER_ID,
                    teamId = teamId,
                    teamName = "Team Phantom",
                    bgmiIgn = "SHADOW_OP",
                    bgmiPlayerId = "5184920374",
                    slotNumber = 4,
                    verificationStatus = "APPROVED",
                    registrationStatus = "ACTIVE",
                    entryFeePaidCredits = 0L,
                    createdAt = now - 30 * hour
                )
            )
            db.registrationDao().insertRegistration(
                RegistrationEntity(
                    id = "reg_erangel_p2",
                    tournamentId = "tour_erangel_pro",
                    userId = "user_player_02",
                    teamId = null,
                    teamName = "Nova Squad",
                    bgmiIgn = "NOVA_IGL",
                    bgmiPlayerId = "5390184721",
                    slotNumber = 7,
                    verificationStatus = "PENDING",
                    registrationStatus = "ACTIVE",
                    entryFeePaidCredits = 0L,
                    createdAt = now - 2 * hour
                )
            )

            // 8. Completed Match Results & Verified Leaderboard for Miramar Masters
            val miramarResults = listOf(
                MatchResultEntity(
                    id = "res_mir_02",
                    tournamentId = "tour_miramar_masters",
                    matchId = "match_miramar_01",
                    userId = "user_player_02",
                    teamId = null,
                    bgmiIgn = "NOVA_IGL",
                    placement = 1,
                    kills = 9,
                    killPoints = 9,
                    placementPoints = 15,
                    totalPoints = 24,
                    verificationStatus = "VERIFIED",
                    rewardAwardedCredits = 2180L,
                    submittedAt = now - 23 * hour,
                    verifiedByAdminId = "admin_01",
                    verifiedAt = now - 22 * hour
                ),
                MatchResultEntity(
                    id = "res_mir_01",
                    tournamentId = "tour_miramar_masters",
                    matchId = "match_miramar_01",
                    userId = ACTIVE_USER_ID,
                    teamId = teamId,
                    bgmiIgn = "SHADOW_OP",
                    placement = 2,
                    kills = 7,
                    killPoints = 7,
                    placementPoints = 12,
                    totalPoints = 19,
                    verificationStatus = "VERIFIED",
                    rewardAwardedCredits = 1140L,
                    submittedAt = now - 23 * hour,
                    verifiedByAdminId = "admin_01",
                    verifiedAt = now - 22 * hour
                ),
                MatchResultEntity(
                    id = "res_mir_03",
                    tournamentId = "tour_miramar_masters",
                    matchId = "match_miramar_01",
                    userId = "user_player_03",
                    teamId = null,
                    bgmiIgn = "KRAKEN_99",
                    placement = 3,
                    kills = 5,
                    killPoints = 5,
                    placementPoints = 10,
                    totalPoints = 15,
                    verificationStatus = "VERIFIED",
                    rewardAwardedCredits = 600L,
                    submittedAt = now - 23 * hour,
                    verifiedByAdminId = "admin_01",
                    verifiedAt = now - 22 * hour
                )
            )
            miramarResults.forEach { db.matchAndResultDao().insertMatchResult(it) }

            miramarResults.forEach { r ->
                val bgmiId = profiles.firstOrNull { it.userId == r.userId }?.bgmiPlayerId ?: "5000000000"
                db.matchAndResultDao().upsertLeaderboardEntry(
                    LeaderboardEntryEntity(
                        id = "lb_${r.tournamentId}_${r.userId}",
                        tournamentId = r.tournamentId,
                        userId = r.userId,
                        teamId = r.teamId,
                        displayName = r.bgmiIgn,
                        bgmiPlayerId = bgmiId,
                        placement = r.placement,
                        kills = r.kills,
                        killPoints = r.killPoints,
                        placementPoints = r.placementPoints,
                        totalPoints = r.totalPoints,
                        prizeCredits = r.rewardAwardedCredits,
                        isWinnerApproved = true,
                        updatedAt = now - 22 * hour
                    )
                )
            }

            // 9. Wallet Account & History (Non-Cash Test Credits)
            db.walletDao().insertWallet(
                WalletAccountEntity(
                    userId = ACTIVE_USER_ID,
                    availableBalance = 1250L,
                    pendingBalance = 0L,
                    totalDeposited = 500L,
                    totalWithdrawn = 0L,
                    updatedAt = now - 2 * hour
                )
            )
            db.walletDao().insertTransaction(
                WalletTransactionEntity(
                    id = "txn_01",
                    transactionRef = "TXN-TEST-901241",
                    userId = ACTIVE_USER_ID,
                    type = "PRIZE_CREDIT",
                    amount = 1140L,
                    status = "COMPLETED",
                    paymentMethod = "INTERNAL_LEDGER",
                    upiId = null,
                    note = "Miramar Canyon Masters #2 Verified Prize (Test Credits)",
                    isSandboxTest = true,
                    createdAt = now - 22 * hour
                )
            )
            db.walletDao().insertTransaction(
                WalletTransactionEntity(
                    id = "txn_02",
                    transactionRef = "TXN-UPI-772104",
                    userId = ACTIVE_USER_ID,
                    type = "UPI_SANDBOX_PREVIEW",
                    amount = 110L,
                    status = "PENDING_COMPLIANCE",
                    paymentMethod = "UPI_QR",
                    upiId = "rajuearinghelp@fam",
                    note = "UPI QR Sandbox Preview (Real-money collection disabled until compliance clearance)",
                    isSandboxTest = true,
                    createdAt = now - 6 * hour
                )
            )

            // 10. Notifications
            val notifications = listOf(
                NotificationEntity(
                    id = "notif_01",
                    userId = ACTIVE_USER_ID,
                    type = "ROOM_DETAILS",
                    title = "Room ID Published: Livik Midnight Blitz",
                    message = "Your registration is approved! Room ID 8492014 is now unlocked in the tournament sheet.",
                    isRead = false,
                    createdAt = now - 20 * 60_000L
                ),
                NotificationEntity(
                    id = "notif_02",
                    userId = ACTIVE_USER_ID,
                    type = "WINNER_ANNOUNCEMENT",
                    title = "Miramar Canyon Masters Results Finalized",
                    message = "SHADOW_OP placed #2 with 7 kills (19 pts). 1,140 Test Credits credited after Admin verification.",
                    isRead = false,
                    createdAt = now - 22 * hour
                ),
                NotificationEntity(
                    id = "notif_03",
                    userId = "ALL",
                    type = "ANNOUNCEMENT",
                    title = "BGMI 3.5 Rondo Map Rotation Live",
                    message = "Rondo 8x8 is now enabled in the official tournament map pool. Free-entry qualifiers open daily.",
                    isRead = true,
                    createdAt = now - 40 * hour
                )
            )
            notifications.forEach { db.governanceDao().insertNotification(it) }

            // 11. Support Ticket
            db.governanceDao().insertTicket(
                SupportTicketEntity(
                    id = "tkt_01",
                    userId = "user_player_04",
                    playerIgn = "VALKYRIE_Z",
                    tournamentId = "tour_miramar_masters",
                    category = "DISPUTE",
                    subject = "Kill count review for Match #1",
                    description = "Submitted match screenshot showing 4 eliminations during final circle.",
                    status = "OPEN",
                    adminReply = null,
                    createdAt = now - 12 * hour,
                    updatedAt = now - 12 * hour
                )
            )

            // 12. Admin RBAC & Audit Logs
            db.governanceDao().insertAdminUsers(
                listOf(
                    AdminUserEntity(
                        id = "admin_01",
                        userId = ACTIVE_USER_ID,
                        displayName = "Aarav (Lead Ops)",
                        role = "SUPER_ADMIN",
                        canManageMaps = true,
                        canManageTournaments = true,
                        canPublishRooms = true,
                        canVerifyResults = true,
                        canApproveComplianceFinance = true,
                        isActive = true,
                        createdAt = now - 30 * 24 * hour
                    ),
                    AdminUserEntity(
                        id = "admin_02",
                        userId = "user_player_02",
                        displayName = "Kabir (Tournament Mod)",
                        role = "TOURNAMENT_MOD",
                        canManageMaps = true,
                        canManageTournaments = true,
                        canPublishRooms = true,
                        canVerifyResults = true,
                        canApproveComplianceFinance = false,
                        isActive = true,
                        createdAt = now - 20 * 24 * hour
                    ),
                    AdminUserEntity(
                        id = "admin_03",
                        userId = "user_player_03",
                        displayName = "Rohan (Compliance Officer)",
                        role = "FINANCE_COMPLIANCE",
                        canManageMaps = false,
                        canManageTournaments = false,
                        canPublishRooms = false,
                        canVerifyResults = false,
                        canApproveComplianceFinance = true,
                        isActive = true,
                        createdAt = now - 15 * 24 * hour
                    )
                )
            )

            db.governanceDao().insertAuditLog(
                AuditLogEntity(
                    id = "aud_01",
                    actorUserId = ACTIVE_USER_ID,
                    actorRole = "SUPER_ADMIN",
                    action = "ROOM_PUBLISHED",
                    targetType = "MATCH",
                    targetId = "match_livik_01",
                    details = "Published Room ID 8492014 for Livik Midnight Blitz",
                    createdAt = now - 20 * 60_000L
                )
            )
            db.governanceDao().insertAuditLog(
                AuditLogEntity(
                    id = "aud_02",
                    actorUserId = "admin_03",
                    actorRole = "FINANCE_COMPLIANCE",
                    action = "COMPLIANCE_LOCK_VERIFIED",
                    targetType = "PLATFORM_CONFIG",
                    targetId = "1",
                    details = "Real-money deposits/withdrawals locked (Non-Cash Test Mode active; Merchant UPI configured: rajuearinghelp@fam)",
                    createdAt = now - 6 * hour
                )
            )
        }
    }
}
