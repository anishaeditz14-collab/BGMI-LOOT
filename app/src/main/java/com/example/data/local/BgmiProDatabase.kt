package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        UserProfileEntity::class,
        TeamEntity::class,
        TeamMemberEntity::class,
        GameMapEntity::class,
        TournamentEntity::class,
        RegistrationEntity::class,
        MatchEntity::class,
        MatchResultEntity::class,
        LeaderboardEntryEntity::class,
        WalletAccountEntity::class,
        WalletTransactionEntity::class,
        WithdrawalRequestEntity::class,
        NotificationEntity::class,
        SupportTicketEntity::class,
        AdminUserEntity::class,
        AuditLogEntity::class,
        PlatformConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BgmiProDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun teamDao(): TeamDao
    abstract fun mapDao(): MapDao
    abstract fun tournamentDao(): TournamentDao
    abstract fun registrationDao(): RegistrationDao
    abstract fun matchAndResultDao(): MatchAndResultDao
    abstract fun walletDao(): WalletDao
    abstract fun governanceDao(): GovernanceDao

    companion object {
        @Volatile
        private var INSTANCE: BgmiProDatabase? = null

        fun getInstance(context: Context): BgmiProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BgmiProDatabase::class.java,
                    "bgmi_pro_esports.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
