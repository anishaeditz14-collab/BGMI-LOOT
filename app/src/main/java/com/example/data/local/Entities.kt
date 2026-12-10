package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val isOtpVerified: Boolean = true,
    val loginApprovalStatus: String = "APPROVED", // PENDING_ADMIN, APPROVED, REJECTED
    val referralInviteCode: String = "BGMI-PRO",
    val accountStatus: String = "ACTIVE",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_profiles",
    indices = [Index(value = ["bgmiPlayerId"])]
)
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val bgmiIgn: String,
    val bgmiPlayerId: String,
    val avatarUri: String? = null,
    val totalKills: Int = 0,
    val matchesPlayed: Int = 0,
    val winsCount: Int = 0,
    val totalCreditsWon: Long = 0L,
    val verificationStatus: String = "VERIFIED"
)

@Entity(
    tableName = "teams",
    indices = [Index(value = ["inviteCode"], unique = true)]
)
data class TeamEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tag: String,
    val captainUserId: String,
    val mode: String,
    val inviteCode: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "team_members",
    indices = [Index(value = ["teamId", "userId"], unique = true)]
)
data class TeamMemberEntity(
    @PrimaryKey val id: String,
    val teamId: String,
    val userId: String,
    val bgmiIgn: String,
    val bgmiPlayerId: String,
    val role: String,
    val inviteStatus: String,
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "maps")
data class GameMapEntity(
    @PrimaryKey val id: String,
    val name: String,
    val codeName: String,
    val gameVersion: String,
    val perspective: String,
    val maxPlayers: Int,
    val officialRulesSummary: String,
    val isAvailable: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tournaments")
data class TournamentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val matchType: String,
    val mapId: String,
    val mapName: String,
    val entryFeeCredits: Long = 0L,
    val maxSlots: Int = 100,
    val filledSlots: Int = 0,
    val prizePoolCredits: Long = 0L,
    val firstPrizeCredits: Long = 0L,
    val secondPrizeCredits: Long = 0L,
    val thirdPrizeCredits: Long = 0L,
    val killRewardCredits: Long = 0L,
    val otherRewardLabel: String = "MVP Bonus",
    val otherRewardCredits: Long = 0L,
    val killPointsPerKill: Int = 1,
    val placementPointsSpec: String = "1:15,2:12,3:10,4:8,5:6,6:4,7:2,8:1",
    val rulesSummary: String = "",
    val registrationDeadlineMs: Long,
    val matchDateTimeMs: Long,
    val status: String = "UPCOMING",
    val isFreeEntry: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "registrations",
    indices = [
        Index(value = ["tournamentId", "userId"], unique = true),
        Index(value = ["tournamentId"])
    ]
)
data class RegistrationEntity(
    @PrimaryKey val id: String,
    val tournamentId: String,
    val userId: String,
    val teamId: String? = null,
    val teamName: String? = null,
    val bgmiIgn: String,
    val bgmiPlayerId: String,
    val slotNumber: Int,
    val verificationStatus: String = "PENDING",
    val registrationStatus: String = "ACTIVE",
    val entryFeePaidCredits: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "matches",
    indices = [Index(value = ["tournamentId"])]
)
data class MatchEntity(
    @PrimaryKey val id: String,
    val tournamentId: String,
    val matchNumber: Int = 1,
    val mapName: String,
    val roomId: String = "",
    val roomPassword: String = "",
    val isRoomPublished: Boolean = false,
    val scheduledTimeMs: Long,
    val status: String = "SCHEDULED"
)

@Entity(
    tableName = "match_results",
    indices = [Index(value = ["tournamentId", "userId"], unique = true)]
)
data class MatchResultEntity(
    @PrimaryKey val id: String,
    val tournamentId: String,
    val matchId: String,
    val userId: String,
    val teamId: String? = null,
    val bgmiIgn: String,
    val placement: Int,
    val kills: Int,
    val killPoints: Int,
    val placementPoints: Int,
    val totalPoints: Int,
    val screenshotUri: String? = null,
    val verificationStatus: String = "PENDING",
    val rewardAwardedCredits: Long = 0L,
    val submittedAt: Long = System.currentTimeMillis(),
    val verifiedByAdminId: String? = null,
    val verifiedAt: Long? = null
)

@Entity(
    tableName = "leaderboards",
    indices = [Index(value = ["tournamentId", "userId"], unique = true)]
)
data class LeaderboardEntryEntity(
    @PrimaryKey val id: String,
    val tournamentId: String,
    val userId: String,
    val teamId: String? = null,
    val displayName: String,
    val bgmiPlayerId: String,
    val placement: Int,
    val kills: Int,
    val killPoints: Int,
    val placementPoints: Int,
    val totalPoints: Int,
    val prizeCredits: Long = 0L,
    val isWinnerApproved: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_accounts")
data class WalletAccountEntity(
    @PrimaryKey val userId: String,
    val availableBalance: Long = 0L,
    val pendingBalance: Long = 0L,
    val totalDeposited: Long = 0L,
    val totalWithdrawn: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["transactionRef"], unique = true), Index(value = ["userId"])]
)
data class WalletTransactionEntity(
    @PrimaryKey val id: String,
    val transactionRef: String,
    val userId: String,
    val type: String,
    val amount: Long,
    val status: String,
    val paymentMethod: String,
    val upiId: String? = null,
    val utrNumber: String? = null,
    val screenshotUri: String? = null,
    val note: String = "",
    val isSandboxTest: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "withdrawals",
    indices = [Index(value = ["withdrawalRef"], unique = true), Index(value = ["userId"])]
)
data class WithdrawalRequestEntity(
    @PrimaryKey val id: String,
    val withdrawalRef: String,
    val userId: String,
    val amount: Long,
    val upiId: String,
    val status: String,
    val complianceNote: String,
    val reviewedByAdminId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["userId"])]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val playerIgn: String,
    val tournamentId: String? = null,
    val category: String,
    val subject: String,
    val description: String,
    val status: String = "OPEN",
    val adminReply: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_users")
data class AdminUserEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val displayName: String,
    val role: String,
    val canManageMaps: Boolean = true,
    val canManageTournaments: Boolean = true,
    val canPublishRooms: Boolean = true,
    val canVerifyResults: Boolean = true,
    val canApproveComplianceFinance: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorUserId: String,
    val actorRole: String,
    val action: String,
    val targetType: String,
    val targetId: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "platform_config")
data class PlatformConfigEntity(
    @PrimaryKey val id: Int = 1,
    val realMoneyEnabled: Boolean = false,
    val legalReviewApproved: Boolean = false,
    val esportsRegistrationVerified: Boolean = false,
    val regulatoryClearanceApproved: Boolean = false,
    val paymentProviderApproved: Boolean = false,
    val merchantUpiId: String = "rajuearinghelp@fam",
    val merchantDisplayName: String = "BGMI Pro Esports",
    val nonCashTestMode: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
