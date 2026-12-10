package com.example.data.model

enum class TournamentMode(val label: String, val squadSize: Int) {
    SOLO("Solo", 1),
    DUO("Duo", 2),
    SQUAD("Squad", 4),
    TDM("TDM 4v4", 4)
}

enum class TournamentStatus(val label: String) {
    UPCOMING("Upcoming"),
    LIVE("Live"),
    COMPLETED("Completed")
}

enum class VerificationStatus(val label: String) {
    PENDING("Pending"),
    VERIFIED("Verified"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

enum class RegistrationStatus(val label: String) {
    ACTIVE("Active"),
    CANCELLED("Cancelled")
}

enum class AccountStatus(val label: String) {
    ACTIVE("Active"),
    FLAGGED_DUPLICATE("Flagged Duplicate"),
    SUSPENDED("Suspended")
}

enum class AdminRole(val label: String) {
    SUPER_ADMIN("Super Admin"),
    TOURNAMENT_MOD("Tournament Mod"),
    RESULT_VERIFIER("Result Verifier"),
    FINANCE_COMPLIANCE("Finance & Compliance")
}

enum class TransactionType(val label: String) {
    TEST_DEPOSIT("Test Credit Deposit"),
    UPI_SANDBOX_PREVIEW("UPI QR Sandbox Ref"),
    ENTRY_FEE("Entry Fee"),
    ENTRY_REFUND("Entry Refund"),
    PRIZE_CREDIT("Verified Prize Credit"),
    WITHDRAWAL_REQUEST("Withdrawal Request")
}

enum class PaymentStatus(val label: String) {
    COMPLETED("Completed"),
    PENDING_VERIFICATION("Pending Verification"),
    PENDING_COMPLIANCE("Compliance Gated"),
    APPROVED_TEST("Approved (Test Mode)"),
    REJECTED("Rejected"),
    BLOCKED_COMPLIANCE("Blocked (Compliance)")
}

enum class NotificationType(val label: String) {
    REGISTRATION("Registration"),
    MATCH_REMINDER("Match Reminder"),
    ROOM_DETAILS("Room Details"),
    MATCH_COMPLETED("Match Completed"),
    RESULTS_PUBLISHED("Results Published"),
    WINNER_ANNOUNCEMENT("Winner Announcement"),
    WITHDRAWAL_STATUS("Withdrawal Update"),
    ANNOUNCEMENT("Announcement")
}

enum class TicketCategory(val label: String) {
    DISPUTE("Result Dispute"),
    CHEATING_REPORT("Fair Play Report"),
    ROOM_ISSUE("Room Access Issue"),
    WALLET_QUERY("Wallet / Compliance")
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed")
}
