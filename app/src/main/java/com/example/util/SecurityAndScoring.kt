package com.example.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.max

object SecurityUtils {
    private val random = SecureRandom()

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateOtp(): String = (100000 + random.nextInt(900000)).toString()

    fun generateRef(prefix: String): String {
        val code = (100000 + random.nextInt(899999))
        val suffix = ('A'..'Z').shuffled().take(2).joinToString("")
        return "$prefix-$code$suffix"
    }

    fun isValidBgmiId(bgmiId: String): Boolean {
        val trimmed = bgmiId.trim()
        return trimmed.length in 8..12 && trimmed.all { it.isDigit() }
    }

    fun isValidUpiId(upiId: String): Boolean {
        return Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9.\\-]{2,32}$").matches(upiId.trim())
    }
}

class OtpRateLimiter(
    private val maxAttempts: Int = 5,
    private val windowMs: Long = 60_000L
) {
    private val attempts = mutableListOf<Long>()

    fun allowAttempt(nowMs: Long = System.currentTimeMillis()): Boolean {
        attempts.removeAll { nowMs - it > windowMs }
        if (attempts.size >= maxAttempts) return false
        attempts.add(nowMs)
        return true
    }
}

data class CalculatedScore(
    val killPoints: Int,
    val placementPoints: Int,
    val totalPoints: Int
)

object ScoringEngine {
    fun parsePlacementPointsMap(spec: String): Map<Int, Int> {
        if (spec.isBlank()) return emptyMap()
        return spec.split(",")
            .mapNotNull { entry ->
                val parts = entry.trim().split(":")
                if (parts.size == 2) {
                    val rank = parts[0].trim().toIntOrNull()
                    val pts = parts[1].trim().toIntOrNull()
                    if (rank != null && pts != null) rank to pts else null
                } else null
            }
            .toMap()
    }

    fun calculate(
        placement: Int,
        kills: Int,
        killPointsPerKill: Int,
        placementPointsSpec: String
    ): CalculatedScore {
        val safeKills = max(0, kills)
        val safeKillPer = max(0, killPointsPerKill)
        val table = parsePlacementPointsMap(placementPointsSpec)
        val pPoints = table[placement] ?: 0
        val kPoints = safeKills * safeKillPer
        return CalculatedScore(
            killPoints = kPoints,
            placementPoints = pPoints,
            totalPoints = kPoints + pPoints
        )
    }

    fun calculateSuggestedPrize(
        placement: Int,
        kills: Int,
        firstPrize: Long,
        secondPrize: Long,
        thirdPrize: Long,
        killRewardCredits: Long
    ): Long {
        val rankPrize = when (placement) {
            1 -> firstPrize
            2 -> secondPrize
            3 -> thirdPrize
            else -> 0L
        }
        val killBonus = max(0, kills) * max(0L, killRewardCredits)
        return rankPrize + killBonus
    }
}

object UpiPayloadBuilder {
    fun buildUpiUri(
        upiId: String,
        merchantName: String,
        amountInr: Long? = null,
        transactionNote: String = "BGMI Pro Sandbox"
    ): String {
        val cleanUpi = upiId.trim()
        val encName = URLEncoder.encode(merchantName.trim(), "UTF-8").replace("+", "%20")
        val encNote = URLEncoder.encode(transactionNote.trim(), "UTF-8").replace("+", "%20")
        val amountParam = if (amountInr != null && amountInr > 0L) "&am=$amountInr" else ""
        return "upi://pay?pa=$cleanUpi&pn=$encName&tn=$encNote$amountParam&cu=INR"
    }
}
