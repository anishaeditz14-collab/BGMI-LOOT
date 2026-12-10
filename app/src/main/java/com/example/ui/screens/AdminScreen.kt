package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AdminUserEntity
import com.example.data.local.GameMapEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TeamMemberEntity
import com.example.ui.BgmiProUiState
import com.example.ui.FreeTournamentPlan
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminScreen(
    state: BgmiProUiState,
    freePlans: List<FreeTournamentPlan>,
    onAdminLogin: (AdminUserEntity, String) -> Unit,
    onAdminLogout: () -> Unit,
    onSelectAdminRole: (String) -> Unit,
    onCreateFromPlan: (FreeTournamentPlan, String?) -> Unit,
    onCreateCustomTournament: (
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
    ) -> Unit,
    onToggleMap: (mapId: String, available: Boolean) -> Unit,
    onUpdateTournamentStatus: (id: String, status: String) -> Unit,
    onPublishRoom: (tournamentId: String, roomId: String, pass: String) -> Unit,
    onVerifyRegistration: (regId: String, approved: Boolean) -> Unit,
    onApproveLoginRequest: (userId: String, approved: Boolean) -> Unit,
    onSetUserStatus: (userId: String, status: String) -> Unit,
    onReviewPaymentProof: (txnId: String, approved: Boolean) -> Unit,
    onReviewWithdrawal: (withdrawalId: String, approved: Boolean) -> Unit,
    onUpdateComplianceAndUpi: (String, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onVerifyResult: (resultId: String, approved: Boolean) -> Unit,
    onApproveWinner: (tournamentId: String, userId: String, prize: Long) -> Unit,
    onResolveTicket: (ticketId: String, reply: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isAdminAuthenticated) {
        AdminLoginGate(
            state = state,
            onAdminLogin = onAdminLogin,
            modifier = modifier
        )
        return
    }

    var adminSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Plans", "Logins", "Teams", "Payments", "Maps & Rooms", "Results", "Logs & Help")

    var planCustomName by remember { mutableStateOf("") }
    var customTitle by remember { mutableStateOf("") }
    var customMode by remember { mutableStateOf("TDM") }
    var customMapId by remember(state.maps) {
        mutableStateOf(state.maps.firstOrNull { it.id == "map_tdm_warehouse" }?.id ?: state.maps.firstOrNull()?.id ?: "")
    }
    var customEntryInput by remember { mutableStateOf("50") }
    var customPrizeInput by remember { mutableStateOf("150") }
    var customSlotsInput by remember { mutableStateOf("16") }

    var roomTournamentId by remember(state.tournaments) {
        mutableStateOf(state.tournaments.firstOrNull { it.status != "COMPLETED" }?.id ?: "")
    }
    var roomIdInput by remember { mutableStateOf("9024815") }
    var roomPassInput by remember { mutableStateOf("PRO26") }

    val cfg = state.platformConfig
    var upiInput by remember(cfg.merchantUpiId) { mutableStateOf(cfg.merchantUpiId) }
    var legalChecked by remember(cfg.legalReviewApproved) { mutableStateOf(cfg.legalReviewApproved) }
    var esportsChecked by remember(cfg.esportsRegistrationVerified) { mutableStateOf(cfg.esportsRegistrationVerified) }
    var regChecked by remember(cfg.regulatoryClearanceApproved) { mutableStateOf(cfg.regulatoryClearanceApproved) }
    var providerChecked by remember(cfg.paymentProviderApproved) { mutableStateOf(cfg.paymentProviderApproved) }
    var realMoneyChecked by remember(cfg.realMoneyEnabled) { mutableStateOf(cfg.realMoneyEnabled) }

    var ticketReplyInput by remember { mutableStateOf("") }
    var previewScreenshotUri by remember { mutableStateOf<String?>(null) }

    val loggedInAdmin = state.adminUsers.firstOrNull { it.id == state.loggedInAdminId }
        ?: state.adminUsers.firstOrNull()

    if (previewScreenshotUri != null) {
        AlertDialog(
            onDismissRequest = { previewScreenshotUri = null },
            title = { Text("Payment Screenshot Inspection") },
            text = {
                AsyncImage(
                    model = previewScreenshotUri,
                    contentDescription = "Full payment screenshot preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                TextButton(onClick = { previewScreenshotUri = null }) {
                    Text("Done Inspecting", color = NeonCyan)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonPurpleBright)
                    Column {
                        Text("ADMIN OPERATIONS CONSOLE", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                        if (loggedInAdmin != null) {
                            Text("Signed in: ${loggedInAdmin.displayName}", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onAdminLogout,
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("admin_logout_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Admin Sign Out", tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Logout", color = CrimsonAlert)
                }
            }
        }

        // RBAC Role Selector + Analytics
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                Text("ACTIVE ADMIN RBAC ROLE", style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val roles = listOf("SUPER_ADMIN", "TOURNAMENT_MOD", "RESULT_VERIFIER", "FINANCE_COMPLIANCE")
                    items(roles) { role ->
                        FilterChip(
                            selected = state.selectedAdminRole == role,
                            onClick = { onSelectAdminRole(role) },
                            label = { Text(role.replace("_", " ")) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                val pendingLogins = state.allUsers.count { it.loginApprovalStatus == "PENDING_ADMIN" }
                val pendingPayments = state.allTransactions.count { it.type == "UPI_SANDBOX_PREVIEW" && (it.status == "PENDING_COMPLIANCE" || it.status == "PENDING_VERIFICATION") }
                val pendingResults = state.allResults.count { it.verificationStatus == "PENDING" }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AnalyticsPill("Logins", "$pendingLogins", AmberGold)
                    AnalyticsPill("Teams", "${state.allTeams.size}", EmeraldLive)
                    AnalyticsPill("Pay Proofs", "$pendingPayments", NeonCyan)
                    AnalyticsPill("Results", "$pendingResults", NeonPurpleBright)
                }
            }
        }

        // Logged-in Admin's Full Team ("Pura Team") Card
        if (loggedInAdmin != null) {
            item {
                val adminTeams = findTeamsForUser(loggedInAdmin.userId, state.allTeams, state.allTeamMembers)
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonCyan) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Text("ADMIN LOGIN • YOUR FULL TEAM (PURA TEAM)", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                    }
                    Spacer(Modifier.height(6.dp))
                    if (adminTeams.isEmpty()) {
                        Text("No squad linked to ${loggedInAdmin.displayName}. View all squads in the Teams tab.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    } else {
                        adminTeams.forEach { team ->
                            TeamRosterBlock(
                                team = team,
                                members = state.allTeamMembers.filter { it.teamId == team.id },
                                allUsers = state.allUsers
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // Admin Section Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.indices.toList()) { idx ->
                    FilterChip(
                        selected = adminSection == idx,
                        onClick = { adminSection = idx },
                        label = { Text(sections[idx]) },
                        modifier = Modifier.testTag("admin_tab_${sections[idx]}")
                    )
                }
            }
        }

        when (adminSection) {
            // 0: Admin Tournament Plans (Free Plans + 50->150 TDM/All-Maps + Custom Builder)
            0 -> {
                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("ADMIN TOURNAMENT PLANS (50→150 & FREE)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        Text("Launch 50→150 TDM / All-Maps Starter Tiers or Admin-only Free Tournaments.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = planCustomName,
                            onValueChange = { planCustomName = it },
                            label = { Text("Custom Title Override (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(freePlans, key = { it.id }) { plan ->
                    val isStarter50 = plan.entryFee > 0L
                    NeonSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = if (isStarter50) AmberGold else EmeraldLive
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, color = IceWhite, modifier = Modifier.weight(1f))
                            StatusPill(
                                label = if (isStarter50) "${plan.entryFee}→${plan.firstPrize} • ${plan.matchType}" else "FREE • ${plan.matchType}",
                                color = if (isStarter50) AmberGold else EmeraldLive
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isStarter50) {
                                "Join: ${plan.entryFee} CR • 1st Profit: ${plan.firstPrize} CR • Slots: ${plan.maxSlots} • Kill: +${plan.killReward}"
                            } else {
                                "Slots: ${plan.maxSlots} • 1st: ${plan.firstPrize} • 2nd: ${plan.secondPrize} • Kill: ${plan.killReward}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGold
                        )
                        Text(plan.rules, style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onCreateFromPlan(plan, planCustomName.takeIf { it.isNotBlank() })
                                planCustomName = ""
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("launch_plan_${plan.id}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isStarter50) AmberGold else NeonCyan,
                                contentColor = ObsidianBlack
                            )
                        ) {
                            Text(if (isStarter50) "Launch ${plan.entryFee}→${plan.firstPrize} Match" else "Launch Free Tournament Plan", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Custom TDM / All Maps Match Builder
                item {
                    val selectedMap = state.maps.firstOrNull { it.id == customMapId } ?: state.maps.firstOrNull()
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                        Text("CUSTOM TDM & ALL-MAPS BUILDER", style = MaterialTheme.typography.titleMedium, color = NeonPurpleBright)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Match Name (e.g. TDM Warehouse 50→150)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_tour_title_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Select Mode:", style = MaterialTheme.typography.labelSmall, color = SlateText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("TDM", "SQUAD", "DUO", "SOLO").forEach { m ->
                                FilterChip(
                                    selected = customMode == m,
                                    onClick = { customMode = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Select Map (All Maps & TDM):", style = MaterialTheme.typography.labelSmall, color = SlateText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.maps.filter { it.isAvailable }, key = { it.id }) { m ->
                                FilterChip(
                                    selected = customMapId == m.id,
                                    onClick = { customMapId = m.id },
                                    label = { Text(m.name) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customEntryInput,
                                onValueChange = { customEntryInput = it.filter(Char::isDigit).take(4) },
                                label = { Text("Join Fee") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customPrizeInput,
                                onValueChange = { customPrizeInput = it.filter(Char::isDigit).take(5) },
                                label = { Text("1st Profit") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customSlotsInput,
                                onValueChange = { customSlotsInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("Slots") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (selectedMap != null) {
                                    val fee = customEntryInput.toLongOrNull() ?: 50L
                                    val prize = customPrizeInput.toLongOrNull() ?: 150L
                                    val slots = (customSlotsInput.toIntOrNull() ?: 16).coerceIn(4, 100)
                                    val title = customTitle.ifBlank { "${selectedMap.name} $customMode (${fee}→$prize)" }
                                    onCreateCustomTournament(
                                        title,
                                        customMode,
                                        selectedMap,
                                        slots,
                                        prize,
                                        0L,
                                        0L,
                                        5L,
                                        fee,
                                        1,
                                        "Admin Custom Match • Join $fee CR → Win $prize CR on ${selectedMap.name} ($customMode)."
                                    )
                                    customTitle = ""
                                }
                            },
                            enabled = selectedMap != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_custom_tour_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = IceWhite)
                        ) {
                            Text("Create Custom Match", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    Text("MANAGE TOURNAMENT STATUS", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                }
                items(state.tournaments, key = { it.id }) { t ->
                    val regCount = state.allRegistrations.count { it.tournamentId == t.id && it.registrationStatus == "ACTIVE" }
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                Text("${t.matchType} • ${t.mapName} • $regCount active players", style = MaterialTheme.typography.labelSmall, color = SlateText)
                            }
                            StatusPill(label = t.status, color = NeonCyan)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("UPCOMING", "LIVE", "COMPLETED").forEach { st ->
                                OutlinedButton(
                                    onClick = { onUpdateTournamentStatus(t.id, st) },
                                    modifier = Modifier.weight(1f),
                                    enabled = t.status != st
                                ) {
                                    Text(st.take(4), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // 1: Member Login Approvals + Full Team ("Pura Team") Inspection
            1 -> {
                item {
                    Text("MEMBER OTP LOGIN APPROVALS & FULL TEAMS", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    Text("Each login card shows the member's full squad roster & BGMI IDs.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
                items(state.allUsers, key = { it.id }) { u ->
                    val prof = state.allProfiles.firstOrNull { it.userId == u.id }
                    val userTeams = findTeamsForUser(u.id, state.allTeams, state.allTeamMembers)
                    val joinedCount = state.allRegistrations.count { it.userId == u.id && it.registrationStatus == "ACTIVE" }
                    val statusColor = when (u.loginApprovalStatus) {
                        "APPROVED" -> EmeraldLive
                        "REJECTED" -> CrimsonAlert
                        else -> AmberGold
                    }
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = statusColor) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullName, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                Text("+91 ${u.phone} • OTP: ${if (u.isOtpVerified) "Verified" else "Unverified"}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                Text("IGN: ${prof?.bgmiIgn ?: "-"} • BGMI ID: ${prof?.bgmiPlayerId ?: "-"} • Matches: $joinedCount", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            StatusPill(label = u.loginApprovalStatus, color = statusColor)
                        }
                        if (u.accountStatus != "ACTIVE") {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(label = u.accountStatus, color = CrimsonAlert)
                        }

                        Spacer(Modifier.height(8.dp))
                        if (userTeams.isEmpty()) {
                            Text("Team: Solo Player (No Squad Created)", style = MaterialTheme.typography.labelSmall, color = SlateText)
                        } else {
                            userTeams.forEach { team ->
                                TeamRosterBlock(
                                    team = team,
                                    members = state.allTeamMembers.filter { it.teamId == team.id },
                                    allUsers = state.allUsers
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApproveLoginRequest(u.id, true) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("approve_login_${u.id}"),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive, contentColor = ObsidianBlack)
                            ) {
                                Text("Approve Login")
                            }
                            OutlinedButton(
                                onClick = { onApproveLoginRequest(u.id, false) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, CrimsonAlert)
                            ) {
                                Text("Reject", color = CrimsonAlert)
                            }
                            OutlinedButton(
                                onClick = { onSetUserStatus(u.id, if (u.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (u.accountStatus == "ACTIVE") "Ban" else "Unban")
                            }
                        }
                    }
                }
            }

            // 2: All Platform Teams & Full Squad Rosters
            2 -> {
                item {
                    Text("ALL PLATFORM TEAMS & FULL ROSTERS (${state.allTeams.size})", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    Text("Complete roster inspection for every Squad, Duo & TDM team.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
                if (state.allTeams.isEmpty()) {
                    item {
                        NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No teams created yet.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        }
                    }
                } else {
                    items(state.allTeams, key = { it.id }) { team ->
                        val members = state.allTeamMembers.filter { it.teamId == team.id }
                        val captain = state.allUsers.firstOrNull { it.id == team.captainUserId }
                        val teamRegs = state.allRegistrations.filter { it.teamId == team.id && it.registrationStatus == "ACTIVE" }
                        NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("[${team.tag}] ${team.name}", style = MaterialTheme.typography.titleLarge, color = IceWhite)
                                    Text("Captain: ${captain?.fullName ?: team.captainUserId} • Invite: ${team.inviteCode}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                                StatusPill(label = "${team.mode} • ${members.size} PLY", color = NeonPurpleBright)
                            }
                            Spacer(Modifier.height(8.dp))
                            TeamRosterBlock(team = team, members = members, allUsers = state.allUsers)
                            if (teamRegs.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Registered in ${teamRegs.size} tournament(s): ${teamRegs.joinToString { "#${it.slotNumber} (${it.tournamentId})" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldLive
                                )
                            }
                        }
                    }
                }
            }

            // 3: Payment Proof Screenshot Review, UPI ID Config & Compliance Gate
            3 -> {
                item {
                    Text("PAYMENT SCREENSHOT APPROVAL QUEUE", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    Text("Inspect uploaded payment screenshot & UTR before approving wallet credit.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
                val paymentProofs = state.allTransactions.filter { it.paymentMethod == "UPI_QR" && it.type != "WITHDRAWAL_REQUEST" }
                items(paymentProofs, key = { it.id }) { txn ->
                    val user = state.allUsers.firstOrNull { it.id == txn.userId }
                    val isPending = txn.status == "PENDING_COMPLIANCE" || txn.status == "PENDING_VERIFICATION"
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = if (isPending) AmberGold else EmeraldLive) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${txn.transactionRef} • ${txn.amount} CR", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                            StatusPill(label = txn.status, color = if (txn.status == "COMPLETED") EmeraldLive else if (txn.status == "REJECTED") CrimsonAlert else AmberGold)
                        }
                        Text("Member: ${user?.fullName ?: txn.userId} • UPI: ${txn.upiId ?: "-"}", style = MaterialTheme.typography.bodySmall, color = IceWhite)
                        if (!txn.utrNumber.isNullOrBlank()) {
                            Text("UTR / Ref: ${txn.utrNumber}", style = MaterialTheme.typography.labelMedium, color = NeonPurpleBright)
                        }
                        if (!txn.screenshotUri.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            AsyncImage(
                                model = txn.screenshotUri,
                                contentDescription = "Payment proof thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp))
                            )
                            TextButton(onClick = { previewScreenshotUri = txn.screenshotUri }) {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Inspect Full Screenshot", color = NeonCyan)
                            }
                        } else {
                            Text("No image attached (UTR text only).", style = MaterialTheme.typography.labelSmall, color = SlateText)
                        }
                        if (isPending) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewPaymentProof(txn.id, true) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("approve_payment_${txn.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive, contentColor = ObsidianBlack)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve & Add")
                                }
                                OutlinedButton(
                                    onClick = { onReviewPaymentProof(txn.id, false) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    border = BorderStroke(1.dp, CrimsonAlert)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject", color = CrimsonAlert)
                                }
                            }
                        }
                    }
                }

                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = AmberGold) {
                        Text("MERCHANT UPI & COMPLIANCE GATE", style = MaterialTheme.typography.titleMedium, color = AmberGold)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = upiInput,
                            onValueChange = { upiInput = it },
                            label = { Text("Receiving Merchant UPI ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_upi_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        ComplianceCheckbox("Legal Review Approved", legalChecked) { legalChecked = it }
                        ComplianceCheckbox("Esports Recognition / Registration Verified", esportsChecked) { esportsChecked = it }
                        ComplianceCheckbox("Regulatory Clearance Approved", regChecked) { regChecked = it }
                        ComplianceCheckbox("Payment Provider Approval Confirmed", providerChecked) { providerChecked = it }
                        ComplianceCheckbox("Enable Real-Money Payments (Requires all 4 above)", realMoneyChecked) { realMoneyChecked = it }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onUpdateComplianceAndUpi(upiInput, legalChecked, esportsChecked, regChecked, providerChecked, realMoneyChecked)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_compliance_upi_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                        ) {
                            Text("Save UPI & Compliance Config", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(state.allWithdrawals, key = { it.id }) { w ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${w.withdrawalRef} • ${w.amount}", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            StatusPill(label = w.status, color = AmberGold)
                        }
                        Text("UPI: ${w.upiId}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        if (w.status == "PENDING_ADMIN") {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onReviewWithdrawal(w.id, true) }, modifier = Modifier.weight(1f)) {
                                    Text("Approve")
                                }
                                OutlinedButton(onClick = { onReviewWithdrawal(w.id, false) }, modifier = Modifier.weight(1f)) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }

            // 4: Maps (All Maps + TDM) & Room Management
            4 -> {
                item {
                    Text("CONFIGURABLE BGMI & TDM MAP LIBRARY", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                }
                items(state.maps, key = { it.id }) { map ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${map.name} (${map.codeName})", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                Text("${map.gameVersion} • ${map.perspective} • Max ${map.maxPlayers}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            }
                            Switch(
                                checked = map.isAvailable,
                                onCheckedChange = { onToggleMap(map.id, it) },
                                modifier = Modifier.testTag("toggle_map_${map.id}")
                            )
                        }
                    }
                }

                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                        Text("PUBLISH MATCH ROOM CREDENTIALS", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.tournaments.filter { it.status != "COMPLETED" }, key = { it.id }) { t ->
                                FilterChip(
                                    selected = roomTournamentId == t.id,
                                    onClick = { roomTournamentId = t.id },
                                    label = { Text(t.name) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = roomIdInput,
                                onValueChange = { roomIdInput = it },
                                label = { Text("Room ID") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = roomPassInput,
                                onValueChange = { roomPassInput = it },
                                label = { Text("Password") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onPublishRoom(roomTournamentId, roomIdInput, roomPassInput) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Publish Room to Approved Players")
                        }
                    }
                }

                item {
                    Text("REGISTRATION VERIFICATION", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                }
                items(state.allRegistrations.filter { it.registrationStatus == "ACTIVE" }, key = { it.id }) { reg ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Slot #${reg.slotNumber} • ${reg.bgmiIgn}", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                Text("BGMI ID: ${reg.bgmiPlayerId} • Tour: ${reg.tournamentId}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            }
                            StatusPill(label = reg.verificationStatus, color = if (reg.verificationStatus == "APPROVED") EmeraldLive else AmberGold)
                        }
                        if (reg.verificationStatus == "PENDING") {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onVerifyRegistration(reg.id, true) }, modifier = Modifier.weight(1f)) {
                                    Text("Approve Slot")
                                }
                                OutlinedButton(onClick = { onVerifyRegistration(reg.id, false) }, modifier = Modifier.weight(1f)) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }

            // 5: Match Results & Winner Prize Approval
            5 -> {
                item {
                    Text("RESULT VERIFICATION & WINNER APPROVAL", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                }
                items(state.allResults, key = { it.id }) { res ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${res.bgmiIgn} • Rank #${res.placement} (${res.kills} Kills)", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            StatusPill(label = res.verificationStatus, color = if (res.verificationStatus == "VERIFIED") EmeraldLive else AmberGold)
                        }
                        Text("Points: ${res.totalPoints} • Suggested Prize: ${res.rewardAwardedCredits} CR", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(Modifier.height(8.dp))
                        if (res.verificationStatus == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onVerifyResult(res.id, true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive, contentColor = ObsidianBlack)
                                ) {
                                    Text("Verify Result")
                                }
                                OutlinedButton(onClick = { onVerifyResult(res.id, false) }, modifier = Modifier.weight(1f)) {
                                    Text("Reject", color = CrimsonAlert)
                                }
                            }
                        } else if (res.verificationStatus == "VERIFIED") {
                            Button(
                                onClick = { onApproveWinner(res.tournamentId, res.userId, res.rewardAwardedCredits) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBlack)
                            ) {
                                Text("Approve & Credit Winner (${res.rewardAwardedCredits} Test CR)")
                            }
                        }
                    }
                }
            }

            // 6: Tickets & Audit Logs
            6 -> {
                item {
                    Text("SUPPORT TICKETS & COMPLAINTS", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                }
                items(state.allTickets, key = { it.id }) { t ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t.playerIgn} • ${t.category}", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                            StatusPill(label = t.status, color = if (t.status == "RESOLVED") EmeraldLive else CrimsonAlert)
                        }
                        Text(t.subject, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                        Text(t.description, style = MaterialTheme.typography.bodySmall, color = SlateText)
                        if (t.status != "RESOLVED") {
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = ticketReplyInput,
                                onValueChange = { ticketReplyInput = it },
                                label = { Text("Admin Resolution Note") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onResolveTicket(t.id, ticketReplyInput)
                                    ticketReplyInput = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Mark Resolved")
                            }
                        }
                    }
                }

                item {
                    Text("ADMIN AUDIT LOGS", style = MaterialTheme.typography.titleMedium, color = NeonPurpleBright)
                }
                items(state.auditLogs, key = { it.id }) { log ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, TacticalBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${log.action} (${log.actorRole})", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                                Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateText)
                            }
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLoginGate(
    state: BgmiProUiState,
    onAdminLogin: (AdminUserEntity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAdminId by remember(state.adminUsers) {
        mutableStateOf(state.adminUsers.firstOrNull()?.id ?: "")
    }
    var passcodeInput by remember { mutableStateOf("") }
    val selectedAdmin = state.adminUsers.firstOrNull { it.id == selectedAdminId } ?: state.adminUsers.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                Column {
                    Text("ADMIN LOGIN PORTAL", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    Text("Sign in to manage plans, approvals & inspect full teams", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
            }
        }

        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                Text("SELECT ADMIN ACCOUNT", style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                Spacer(Modifier.height(8.dp))
                state.adminUsers.forEach { admin ->
                    val isSelected = admin.id == selectedAdmin?.id
                    val adminTeams = findTeamsForUser(admin.userId, state.allTeams, state.allTeamMembers)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedAdminId = admin.id }
                            .testTag("select_admin_${admin.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) NeonPurple.copy(alpha = 0.2f) else CarbonSurface,
                        border = BorderStroke(1.dp, if (isSelected) NeonCyan else TacticalBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(admin.displayName, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                StatusPill(label = admin.role.replace("_", " "), color = if (isSelected) NeonCyan else SlateText)
                            }
                            if (adminTeams.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Full Team Linked: ${adminTeams.joinToString { "[${it.tag}] ${it.name}" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldLive
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = passcodeInput,
                    onValueChange = { passcodeInput = it },
                    label = { Text("Admin Passcode (ADMIN2026 or leave blank for quick login)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_passcode_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (selectedAdmin != null) {
                            onAdminLogin(selectedAdmin, passcodeInput)
                        }
                    },
                    enabled = selectedAdmin != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_login_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Admin Login & View Full Team", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Preview of the selected Admin's full team even on the login gate
        if (selectedAdmin != null) {
            val previewTeams = findTeamsForUser(selectedAdmin.userId, state.allTeams, state.allTeamMembers)
            if (previewTeams.isNotEmpty()) {
                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = EmeraldLive) {
                        Text("LINKED TEAM PREVIEW (${selectedAdmin.displayName})", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                        Spacer(Modifier.height(6.dp))
                        previewTeams.forEach { team ->
                            TeamRosterBlock(
                                team = team,
                                members = state.allTeamMembers.filter { it.teamId == team.id },
                                allUsers = state.allUsers
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun findTeamsForUser(
    userId: String,
    allTeams: List<TeamEntity>,
    allMembers: List<TeamMemberEntity>
): List<TeamEntity> {
    val memberTeamIds = allMembers.filter { it.userId == userId }.map { it.teamId }.toSet()
    return allTeams.filter { it.captainUserId == userId || it.id in memberTeamIds }
}

@Composable
private fun TeamRosterBlock(
    team: TeamEntity,
    members: List<TeamMemberEntity>,
    allUsers: List<com.example.data.local.UserEntity>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, TacticalBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("[${team.tag}] ${team.name} • ${team.mode}", style = MaterialTheme.typography.labelLarge, color = NeonPurpleBright)
                Text("Code: ${team.inviteCode}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
            }
            members.forEach { member ->
                val linkedUser = allUsers.firstOrNull { it.id == member.userId }
                val approvalTag = linkedUser?.loginApprovalStatus ?: "INVITED"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "• ${member.bgmiIgn} (${member.role}) • ID: ${member.bgmiPlayerId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = IceWhite
                    )
                    Text(
                        text = "${member.inviteStatus} / $approvalTag",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (member.inviteStatus == "ACCEPTED" && approvalTag == "APPROVED") EmeraldLive else AmberGold
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsPill(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateText)
    }
}

@Composable
private fun ComplianceCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, color = IceWhite)
    }
}
