package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.BgmiProUiState
import com.example.ui.FreeTournamentPlan
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminScreen(
    state: BgmiProUiState,
    freePlans: List<FreeTournamentPlan>,
    onSelectAdminRole: (String) -> Unit,
    onCreateFromPlan: (FreeTournamentPlan, String?) -> Unit,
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
    var adminSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Plans", "Logins", "Payments", "Maps & Rooms", "Results", "Logs & Help")

    var planCustomName by remember { mutableStateOf("") }
    var roomTournamentId by remember(state.tournaments) {
        mutableStateOf(state.tournaments.firstOrNull { it.status != "COMPLETED" }?.id ?: "")
    }
    var roomIdInput by remember { mutableStateOf("9024815") }
    var roomPassInput by remember { mutableStateOf("PRO26") }

    // Compliance & Merchant UPI state
    val cfg = state.platformConfig
    var upiInput by remember(cfg.merchantUpiId) { mutableStateOf(cfg.merchantUpiId) }
    var legalChecked by remember(cfg.legalReviewApproved) { mutableStateOf(cfg.legalReviewApproved) }
    var esportsChecked by remember(cfg.esportsRegistrationVerified) { mutableStateOf(cfg.esportsRegistrationVerified) }
    var regChecked by remember(cfg.regulatoryClearanceApproved) { mutableStateOf(cfg.regulatoryClearanceApproved) }
    var providerChecked by remember(cfg.paymentProviderApproved) { mutableStateOf(cfg.paymentProviderApproved) }
    var realMoneyChecked by remember(cfg.realMoneyEnabled) { mutableStateOf(cfg.realMoneyEnabled) }

    var ticketReplyInput by remember { mutableStateOf("") }
    var previewScreenshotUri by remember { mutableStateOf<String?>(null) }

    // Full-screen screenshot inspector dialog so Admin sees the screenshot clearly before approving!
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonPurpleBright)
                Text("ADMIN OPERATIONS CONSOLE", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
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
                    AnalyticsPill("Pay Proofs", "$pendingPayments", NeonCyan)
                    AnalyticsPill("Results", "$pendingResults", NeonPurpleBright)
                    AnalyticsPill("Tickets", "${state.allTickets.count { it.status == "OPEN" }}", CrimsonAlert)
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
            // 0: Admin-Only Free Tournament Plans
            0 -> {
                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("ADMIN-ONLY FREE TOURNAMENT PLANS", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        Text("Only Admins can schedule Free Tournaments using official plans below.", style = MaterialTheme.typography.bodySmall, color = SlateText)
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
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = EmeraldLive) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                            StatusPill(label = "FREE • ${plan.matchType}", color = EmeraldLive)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Slots: ${plan.maxSlots} • 1st: ${plan.firstPrize} • 2nd: ${plan.secondPrize} • Kill: ${plan.killReward}", style = MaterialTheme.typography.bodySmall, color = AmberGold)
                        Text(plan.rules, style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                onCreateFromPlan(plan, planCustomName.takeIf { it.isNotBlank() })
                                planCustomName = ""
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("launch_plan_${plan.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                        ) {
                            Text("Launch Free Tournament Plan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                item {
                    Text("MANAGE TOURNAMENT STATUS", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                }
                items(state.tournaments, key = { it.id }) { t ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall, color = IceWhite)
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

            // 1: Member Login Request Approvals & Users
            1 -> {
                item {
                    Text("MEMBER OTP LOGIN APPROVALS & DUPLICATE CHECKS", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                }
                items(state.allUsers, key = { it.id }) { u ->
                    val prof = state.allProfiles.firstOrNull { it.userId == u.id }
                    val statusColor = when (u.loginApprovalStatus) {
                        "APPROVED" -> EmeraldLive
                        "REJECTED" -> CrimsonAlert
                        else -> AmberGold
                    }
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = statusColor) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(u.fullName, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                                Text("+91 ${u.phone} • OTP: ${if (u.isOtpVerified) "Verified" else "Unverified"}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                Text("IGN: ${prof?.bgmiIgn ?: "-"} • BGMI ID: ${prof?.bgmiPlayerId ?: "-"}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            StatusPill(label = u.loginApprovalStatus, color = statusColor)
                        }
                        if (u.accountStatus != "ACTIVE") {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(label = u.accountStatus, color = CrimsonAlert)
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

            // 2: Payment Proof Screenshot Review, UPI ID Config & Compliance Gate
            2 -> {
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

                // Compliance & Merchant UPI Config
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

                // Withdrawals Review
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

            // 3: Maps & Room Management
            3 -> {
                item {
                    Text("CONFIGURABLE BGMI MAP LIBRARY", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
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

            // 4: Match Results & Winner Prize Approval
            4 -> {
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

            // 5: Tickets & Audit Logs
            5 -> {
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
