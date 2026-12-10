package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BgmiProDatabase
import com.example.data.local.DatabaseSeeder
import com.example.data.repository.BgmiProRepository
import com.example.ui.theme.BgmiProTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: BgmiProDatabase
    private lateinit var repo: BgmiProRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BgmiProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = BgmiProRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_andSeededMapsAndComplianceDefaults() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("BGMI Pro", context.getString(R.string.app_name))

        repo.initialize()
        val maps = repo.observeAllMaps().first()
        assertEquals(6, maps.size)
        assertTrue(maps.any { it.name == "Erangel" })
        assertTrue(maps.any { it.name == "Rondo" })

        val cfg = repo.observePlatformConfig().first()!!
        assertFalse(cfg.realMoneyEnabled)
        assertEquals("rajuearinghelp@fam", cfg.merchantUpiId)
    }

    @Test
    fun duplicateRegistration_andComplianceWithdrawalGate_areEnforced() = runTest {
        repo.initialize()

        // First join succeeds on Upcoming Erangel tournament
        val firstJoin = repo.joinTournament("tour_erangel_pro", DatabaseSeeder.ACTIVE_USER_ID, null)
        assertTrue(firstJoin.isSuccess)

        // Duplicate join is strictly blocked
        val duplicateJoin = repo.joinTournament("tour_erangel_pro", DatabaseSeeder.ACTIVE_USER_ID, null)
        assertTrue(duplicateJoin.isFailure)

        // Real-money withdrawal is blocked when realMoneyEnabled == false
        val withdrawal = repo.submitWithdrawalRequest(DatabaseSeeder.ACTIVE_USER_ID, 200L, "player@upi")
        assertTrue(withdrawal.isFailure)
    }

    @Test
    fun paymentScreenshotProof_andPhoneOtpLoginApproval_workEndToEnd() = runTest {
        repo.initialize()

        // 1. Phone OTP signup creates PENDING_ADMIN user who cannot join until Admin approves
        val user = repo.completePhoneOtpLogin(
            phone = "9123456789",
            fullName = "Arjun Rao",
            bgmiIgn = "ARJUN_PRO",
            bgmiPlayerId = "5987654321",
            inviteCodeUsed = "BGMI-AARAV01"
        ).getOrThrow()
        assertEquals("PENDING_ADMIN", user.loginApprovalStatus)

        val blockedJoin = repo.joinTournament("tour_erangel_pro", user.id, null)
        assertTrue(blockedJoin.isFailure)

        // Admin approves login request
        val approveLogin = repo.adminApproveLoginRequest(user.id, true, DatabaseSeeder.ACTIVE_USER_ID, "SUPER_ADMIN")
        assertTrue(approveLogin.isSuccess)

        val allowedJoin = repo.joinTournament("tour_erangel_pro", user.id, null)
        assertTrue(allowedJoin.isSuccess)

        // 2. Payment proof submission does not credit wallet until Admin reviews screenshot
        val walletBefore = repo.observeWallet(user.id).first()!!.availableBalance
        val proofRes = repo.recordTestDepositOrUpiSandbox(
            userId = user.id,
            amount = 300L,
            viaUpiQr = true,
            utrNumber = "UTR44991122",
            screenshotUri = "content://media/picker/payment_proof.jpg"
        )
        assertTrue(proofRes.isSuccess)
        assertEquals(walletBefore, repo.observeWallet(user.id).first()!!.availableBalance)

        val pendingTxn = repo.observeUserTransactions(user.id).first().first()
        val reviewRes = repo.adminReviewPaymentProof(pendingTxn.id, true, DatabaseSeeder.ACTIVE_USER_ID, "SUPER_ADMIN")
        assertTrue(reviewRes.isSuccess)
        assertEquals(walletBefore + 300L, repo.observeWallet(user.id).first()!!.availableBalance)
    }

    @Test
    fun bgmiProApp_rendersArenaAndNavigationTabs() {
        composeTestRule.setContent {
            BgmiProTheme {
                BgmiProApp()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("BGMI PRO").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_wallet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_admin").assertIsDisplayed()
    }
}
