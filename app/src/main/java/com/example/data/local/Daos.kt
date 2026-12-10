package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("UPDATE users SET accountStatus = :status WHERE id = :userId")
    suspend fun updateAccountStatus(userId: String, status: String)

    @Query("UPDATE users SET loginApprovalStatus = :approvalStatus WHERE id = :userId")
    suspend fun updateLoginApprovalStatus(userId: String, approvalStatus: String)

    @Query("UPDATE users SET isOtpVerified = :verified WHERE id = :userId")
    suspend fun updateOtpVerified(userId: String, verified: Boolean)

    @Query("SELECT * FROM user_profiles ORDER BY totalCreditsWon DESC")
    fun observeAllProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfileById(userId: String): UserProfileEntity?

    @Query("SELECT COUNT(*) FROM user_profiles WHERE bgmiPlayerId = :bgmiId AND userId != :excludeUserId")
    suspend fun countDuplicateBgmiId(bgmiId: String, excludeUserId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfileEntity)

    @Query("UPDATE user_profiles SET bgmiIgn = :ign, bgmiPlayerId = :bgmiId WHERE userId = :userId")
    suspend fun updateBgmiDetails(userId: String, ign: String, bgmiId: String)

    @Query("UPDATE user_profiles SET avatarUri = :avatarUri WHERE userId = :userId")
    suspend fun updateAvatarUri(userId: String, avatarUri: String?)

    @Query("UPDATE user_profiles SET verificationStatus = :status WHERE userId = :userId")
    suspend fun updateVerificationStatus(userId: String, status: String)

    @Query("UPDATE user_profiles SET totalKills = totalKills + :kills, matchesPlayed = matchesPlayed + 1, winsCount = winsCount + :winInc, totalCreditsWon = totalCreditsWon + :prize WHERE userId = :userId")
    suspend fun addCareerStats(userId: String, kills: Int, winInc: Int, prize: Long)
}

@Dao
interface TeamDao {
    @Query("SELECT * FROM teams ORDER BY createdAt DESC")
    fun observeAllTeams(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM team_members ORDER BY joinedAt ASC")
    fun observeAllTeamMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT * FROM teams WHERE id IN (SELECT teamId FROM team_members WHERE userId = :userId AND inviteStatus = 'ACCEPTED')")
    fun observeUserTeams(userId: String): Flow<List<TeamEntity>>

    @Query("SELECT * FROM team_members WHERE teamId = :teamId ORDER BY joinedAt ASC")
    suspend fun getMembersForTeam(teamId: String): List<TeamMemberEntity>

    @Query("SELECT * FROM teams WHERE inviteCode = :code LIMIT 1")
    suspend fun getTeamByInviteCode(code: String): TeamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: TeamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeamMember(member: TeamMemberEntity)

    @Query("UPDATE team_members SET inviteStatus = :status WHERE id = :memberId")
    suspend fun updateMemberInviteStatus(memberId: String, status: String)
}

@Dao
interface MapDao {
    @Query("SELECT * FROM maps ORDER BY name ASC")
    fun observeAllMaps(): Flow<List<GameMapEntity>>

    @Query("SELECT * FROM maps WHERE isAvailable = 1 ORDER BY name ASC")
    fun observeAvailableMaps(): Flow<List<GameMapEntity>>

    @Query("SELECT * FROM maps WHERE id = :mapId LIMIT 1")
    suspend fun getMapById(mapId: String): GameMapEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaps(maps: List<GameMapEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMap(map: GameMapEntity)

    @Query("UPDATE maps SET isAvailable = :isAvailable, updatedAt = :updatedAt WHERE id = :mapId")
    suspend fun setMapAvailability(mapId: String, isAvailable: Boolean, updatedAt: Long)
}

@Dao
interface TournamentDao {
    @Query("SELECT * FROM tournaments ORDER BY matchDateTimeMs ASC")
    fun observeAllTournaments(): Flow<List<TournamentEntity>>

    @Query("SELECT * FROM tournaments WHERE id = :tournamentId LIMIT 1")
    fun observeTournament(tournamentId: String): Flow<TournamentEntity?>

    @Query("SELECT * FROM tournaments WHERE id = :tournamentId LIMIT 1")
    suspend fun getTournamentById(tournamentId: String): TournamentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournament(tournament: TournamentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTournaments(tournaments: List<TournamentEntity>)

    @Update
    suspend fun updateTournament(tournament: TournamentEntity)

    @Query("UPDATE tournaments SET status = :status WHERE id = :tournamentId")
    suspend fun updateStatus(tournamentId: String, status: String)

    @Query("UPDATE tournaments SET filledSlots = filledSlots + :delta WHERE id = :tournamentId AND filledSlots + :delta >= 0 AND filledSlots + :delta <= maxSlots")
    suspend fun adjustFilledSlots(tournamentId: String, delta: Int): Int
}

@Dao
interface RegistrationDao {
    @Query("SELECT * FROM registrations ORDER BY createdAt DESC")
    fun observeAllRegistrations(): Flow<List<RegistrationEntity>>

    @Query("SELECT * FROM registrations WHERE tournamentId = :tournamentId AND registrationStatus = 'ACTIVE' ORDER BY slotNumber ASC")
    fun observeTournamentRegistrations(tournamentId: String): Flow<List<RegistrationEntity>>

    @Query("SELECT * FROM registrations WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserRegistrations(userId: String): Flow<List<RegistrationEntity>>

    @Query("SELECT * FROM registrations WHERE tournamentId = :tournamentId AND userId = :userId LIMIT 1")
    suspend fun getRegistration(tournamentId: String, userId: String): RegistrationEntity?

    @Query("SELECT * FROM registrations WHERE id = :registrationId LIMIT 1")
    suspend fun getRegistrationById(registrationId: String): RegistrationEntity?

    @Query("SELECT COALESCE(MAX(slotNumber), 0) FROM registrations WHERE tournamentId = :tournamentId")
    suspend fun getMaxSlotNumber(tournamentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRegistration(registration: RegistrationEntity)

    @Query("UPDATE registrations SET registrationStatus = :status WHERE id = :registrationId")
    suspend fun updateRegistrationStatus(registrationId: String, status: String)

    @Query("UPDATE registrations SET verificationStatus = :status WHERE id = :registrationId")
    suspend fun updateVerificationStatus(registrationId: String, status: String)
}

@Dao
interface MatchAndResultDao {
    @Query("SELECT * FROM matches ORDER BY scheduledTimeMs ASC")
    fun observeAllMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE tournamentId = :tournamentId LIMIT 1")
    fun observeMatchForTournament(tournamentId: String): Flow<MatchEntity?>

    @Query("SELECT * FROM matches WHERE tournamentId = :tournamentId LIMIT 1")
    suspend fun getMatchForTournament(tournamentId: String): MatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatches(matches: List<MatchEntity>)

    @Query("UPDATE matches SET roomId = :roomId, roomPassword = :password, isRoomPublished = :published WHERE tournamentId = :tournamentId")
    suspend fun publishRoomCredentials(tournamentId: String, roomId: String, password: String, published: Boolean)

    @Query("SELECT * FROM match_results ORDER BY submittedAt DESC")
    fun observeAllResults(): Flow<List<MatchResultEntity>>

    @Query("SELECT * FROM match_results WHERE tournamentId = :tournamentId ORDER BY totalPoints DESC, kills DESC")
    fun observeTournamentResults(tournamentId: String): Flow<List<MatchResultEntity>>

    @Query("SELECT * FROM match_results WHERE userId = :userId ORDER BY submittedAt DESC")
    fun observeUserResults(userId: String): Flow<List<MatchResultEntity>>

    @Query("SELECT * FROM match_results WHERE id = :resultId LIMIT 1")
    suspend fun getResultById(resultId: String): MatchResultEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchResult(result: MatchResultEntity)

    @Query("UPDATE match_results SET verificationStatus = :status, rewardAwardedCredits = :reward, verifiedByAdminId = :adminId, verifiedAt = :verifiedAt WHERE id = :resultId")
    suspend fun updateResultVerification(resultId: String, status: String, reward: Long, adminId: String, verifiedAt: Long)

    @Query("SELECT * FROM leaderboards WHERE tournamentId = :tournamentId ORDER BY totalPoints DESC, kills DESC, placement ASC")
    fun observeLeaderboard(tournamentId: String): Flow<List<LeaderboardEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeaderboardEntry(entry: LeaderboardEntryEntity)

    @Query("UPDATE leaderboards SET isWinnerApproved = :approved, prizeCredits = :prizeCredits, updatedAt = :updatedAt WHERE tournamentId = :tournamentId AND userId = :userId")
    suspend fun approveWinnerEntry(tournamentId: String, userId: String, approved: Boolean, prizeCredits: Long, updatedAt: Long)
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet_accounts WHERE userId = :userId LIMIT 1")
    fun observeWallet(userId: String): Flow<WalletAccountEntity?>

    @Query("SELECT * FROM wallet_accounts WHERE userId = :userId LIMIT 1")
    suspend fun getWallet(userId: String): WalletAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: WalletAccountEntity)

    @Query("UPDATE wallet_accounts SET availableBalance = availableBalance + :delta, totalDeposited = totalDeposited + :depositInc, updatedAt = :updatedAt WHERE userId = :userId")
    suspend fun creditAvailable(userId: String, delta: Long, depositInc: Long, updatedAt: Long)

    @Query("UPDATE wallet_accounts SET availableBalance = availableBalance - :amount, pendingBalance = pendingBalance + :amount, updatedAt = :updatedAt WHERE userId = :userId AND availableBalance >= :amount")
    suspend fun moveAvailableToPending(userId: String, amount: Long, updatedAt: Long): Int

    @Query("UPDATE wallet_accounts SET pendingBalance = pendingBalance - :amount, totalWithdrawn = totalWithdrawn + :amount, updatedAt = :updatedAt WHERE userId = :userId AND pendingBalance >= :amount")
    suspend fun finalizeWithdrawalFromPending(userId: String, amount: Long, updatedAt: Long): Int

    @Query("UPDATE wallet_accounts SET pendingBalance = pendingBalance - :amount, availableBalance = availableBalance + :amount, updatedAt = :updatedAt WHERE userId = :userId AND pendingBalance >= :amount")
    suspend fun refundPendingToAvailable(userId: String, amount: Long, updatedAt: Long): Int

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserTransactions(userId: String): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY createdAt DESC")
    fun observeAllTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): WalletTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: WalletTransactionEntity)

    @Query("UPDATE transactions SET status = :status, note = :note WHERE id = :id")
    suspend fun updateTransactionStatusById(id: String, status: String, note: String)

    @Query("UPDATE transactions SET status = :status WHERE transactionRef = :ref")
    suspend fun updateTransactionStatusByRef(ref: String, status: String)

    @Query("SELECT * FROM withdrawals WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawals ORDER BY createdAt DESC")
    fun observeAllWithdrawals(): Flow<List<WithdrawalRequestEntity>>

    @Query("SELECT * FROM withdrawals WHERE id = :id LIMIT 1")
    suspend fun getWithdrawalById(id: String): WithdrawalRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawal(withdrawal: WithdrawalRequestEntity)

    @Query("UPDATE withdrawals SET status = :status, complianceNote = :note, reviewedByAdminId = :adminId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateWithdrawalStatus(id: String, status: String, note: String, adminId: String, updatedAt: Long)
}

@Dao
interface GovernanceDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId OR userId = 'ALL' ORDER BY createdAt DESC")
    fun observeNotificationsForUser(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId OR userId = 'ALL'")
    suspend fun markAllNotificationsRead(userId: String)

    @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserTickets(userId: String): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity)

    @Query("UPDATE support_tickets SET status = :status, adminReply = :reply, updatedAt = :updatedAt WHERE id = :id")
    suspend fun resolveTicket(id: String, status: String, reply: String, updatedAt: Long)

    @Query("SELECT * FROM admin_users ORDER BY createdAt ASC")
    fun observeAdminUsers(): Flow<List<AdminUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminUsers(admins: List<AdminUserEntity>)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM platform_config WHERE id = 1 LIMIT 1")
    fun observePlatformConfig(): Flow<PlatformConfigEntity?>

    @Query("SELECT * FROM platform_config WHERE id = 1 LIMIT 1")
    suspend fun getPlatformConfig(): PlatformConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformConfig(config: PlatformConfigEntity)
}
