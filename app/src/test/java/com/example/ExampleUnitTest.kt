package com.example

import com.example.util.OtpRateLimiter
import com.example.util.QrCodeGenerator
import com.example.util.ScoringEngine
import com.example.util.SecurityUtils
import com.example.util.UpiPayloadBuilder
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun scoringEngine_calculatesKillAndPlacementPointsCorrectly() {
        val score = ScoringEngine.calculate(
            placement = 2,
            kills = 7,
            killPointsPerKill = 1,
            placementPointsSpec = "1:15,2:12,3:10,4:8"
        )
        assertEquals(7, score.killPoints)
        assertEquals(12, score.placementPoints)
        assertEquals(19, score.totalPoints)

        val prize = ScoringEngine.calculateSuggestedPrize(
            placement = 2,
            kills = 7,
            firstPrize = 2000L,
            secondPrize = 1000L,
            thirdPrize = 500L,
            killRewardCredits = 20L
        )
        assertEquals(1140L, prize)
    }

    @Test
    fun upiBuilder_andQrGenerator_produceValidUpiQrMatrix() {
        assertTrue(SecurityUtils.isValidUpiId("rajuearinghelp@fam"))
        assertFalse(SecurityUtils.isValidUpiId("invalid-upi"))

        val uri = UpiPayloadBuilder.buildUpiUri(
            upiId = "rajuearinghelp@fam",
            merchantName = "BGMI Pro Esports",
            amountInr = 100L
        )
        assertTrue(uri.startsWith("upi://pay?pa=rajuearinghelp@fam"))
        assertTrue(uri.contains("&am=100&cu=INR"))

        val matrix = QrCodeGenerator.encode(uri)
        assertTrue(matrix.size >= 21)
        assertEquals(matrix.size * matrix.size, matrix.modules.size)
        // Finder pattern top-left corner module is always dark
        assertTrue(matrix[0, 0])
    }

    @Test
    fun securityUtils_otpRateLimiterAndPasswordHash() {
        val hash1 = SecurityUtils.hashPassword("Esports@2026", "salt1")
        val hash2 = SecurityUtils.hashPassword("Esports@2026", "salt1")
        val hash3 = SecurityUtils.hashPassword("Esports@2026", "salt2")
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hash3)

        val limiter = OtpRateLimiter(maxAttempts = 3, windowMs = 60_000L)
        assertTrue(limiter.allowAttempt(1000L))
        assertTrue(limiter.allowAttempt(2000L))
        assertTrue(limiter.allowAttempt(3000L))
        assertFalse(limiter.allowAttempt(4000L))
        assertTrue(limiter.allowAttempt(62_000L))
    }

    @Test
    fun tdmMode_andStarter50To150Tier_validateCorrectly() {
        val modes = com.example.data.model.TournamentMode.entries.map { it.name }
        assertTrue(modes.contains("TDM"))
        assertTrue(modes.contains("SQUAD"))
        assertTrue(modes.contains("DUO"))
        assertTrue(modes.contains("SOLO"))

        val tdmFirstPrize = ScoringEngine.calculateSuggestedPrize(
            placement = 1,
            kills = 0,
            firstPrize = 150L,
            secondPrize = 0L,
            thirdPrize = 0L,
            killRewardCredits = 5L
        )
        assertEquals(150L, tdmFirstPrize)
    }
}
