package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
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
import com.example.data.local.DatabaseSeeder
import com.example.ui.BgmiProUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun PhoneOtpLoginScreen(
    state: BgmiProUiState,
    onRequestOtp: (phone: String) -> Unit,
    onVerifyOtp: (otp: String, fullName: String, bgmiIgn: String, bgmiId: String, inviteCode: String) -> Unit,
    onUseApprovedAccount: (String) -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var bgmiIgn by remember { mutableStateOf("") }
    var bgmiId by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    val otpSession = state.otpSession

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(32.dp))
                Column {
                    Text("BGMI PRO", style = MaterialTheme.typography.displaySmall, color = NeonCyan)
                    Text("MEMBER MOBILE OTP LOGIN", style = MaterialTheme.typography.labelMedium, color = NeonPurpleBright)
                }
            }
        }

        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("VERIFY YOUR MOBILE NUMBER", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Text(
                    "Any member can sign in using their 10-digit mobile number & OTP. New member logins require Admin approval before entering matches.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter(Char::isDigit).take(10) },
                    label = { Text("10-Digit Mobile Number") },
                    prefix = { Text("+91 ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("otp_phone_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onRequestOtp(phone) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("request_otp_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Send 6-Digit OTP", fontWeight = FontWeight.Bold)
                }

                if (otpSession.otpMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldLive.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldLive)
                    ) {
                        Text(
                            text = otpSession.otpMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldLive,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        if (otpSession.pendingOtpCode != null) {
            item {
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                    Text("COMPLETE OTP & BGMI DETAILS", style = MaterialTheme.typography.titleMedium, color = NeonPurpleBright)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { otpInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("Enter 6-Digit OTP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("otp_code_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name (New Members)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bgmiIgn,
                            onValueChange = { bgmiIgn = it },
                            label = { Text("BGMI IGN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = bgmiId,
                            onValueChange = { bgmiId = it.filter(Char::isDigit).take(12) },
                            label = { Text("BGMI Player ID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it.uppercase() },
                        label = { Text("App Invite Code (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onVerifyOtp(otpInput, fullName, bgmiIgn, bgmiId, inviteCode) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("verify_otp_login_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = IceWhite)
                    ) {
                        Text("Verify OTP & Submit Login Request", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onUseApprovedAccount(DatabaseSeeder.ACTIVE_USER_ID) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("demo_approved_login_btn"),
                border = BorderStroke(1.dp, TacticalBorder)
            ) {
                Text("Return to Verified Account (SHADOW_OP)", color = NeonCyan)
            }
        }
    }
}

@Composable
fun PlayerDashboardScreen(
    state: BgmiProUiState,
    onUpdateBgmiProfile: (ign: String, bgmiId: String) -> Unit,
    onUpdateAvatar: (String?) -> Unit,
    onSubmitTicket: (category: String, subject: String, desc: String) -> Unit,
    onSwitchToOtpLogin: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onCopiedToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = state.activeUser
    val profile = state.activeProfile

    var ignInput by remember(profile?.bgmiIgn) { mutableStateOf(profile?.bgmiIgn ?: "") }
    var bgmiIdInput by remember(profile?.bgmiPlayerId) { mutableStateOf(profile?.bgmiPlayerId ?: "") }

    var ticketCategory by remember { mutableStateOf("DISPUTE") }
    var ticketSubject by remember { mutableStateOf("") }
    var ticketDesc by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUpdateAvatar(uri.toString())
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CarbonSurface)
                            .border(2.dp, NeonCyan, CircleShape)
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("player_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile?.avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.avatarUri,
                                contentDescription = "Player Profile Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = "Default Avatar", tint = NeonCyan, modifier = Modifier.size(36.dp))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(NeonPurple),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Change Avatar", tint = IceWhite, modifier = Modifier.size(13.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(user?.fullName ?: "Player", style = MaterialTheme.typography.titleLarge, color = IceWhite)
                        Text("IGN: ${profile?.bgmiIgn ?: "-"} • ID: ${profile?.bgmiPlayerId ?: "-"}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        Text("Mobile: +91 ${user?.phone ?: "-"}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                label = "LOGIN: ${user?.loginApprovalStatus ?: "PENDING"}",
                                color = if (user?.loginApprovalStatus == "APPROVED") EmeraldLive else AmberGold
                            )
                            StatusPill(
                                label = if (user?.isOtpVerified == true) "OTP OK" else "OTP REQ",
                                color = NeonPurpleBright
                            )
                        }
                    }
                }
            }
        }

        // Career Stats
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("KILLS", "${profile?.totalKills ?: 0}", NeonCyan, Modifier.weight(1f))
                StatBox("MATCHES", "${profile?.matchesPlayed ?: 0}", NeonPurpleBright, Modifier.weight(1f))
                StatBox("WINS", "${profile?.winsCount ?: 0}", EmeraldLive, Modifier.weight(1f))
                StatBox("PRIZES", "${profile?.totalCreditsWon ?: 0}", AmberGold, Modifier.weight(1f))
            }
        }

        // Invite Link
        item {
            InviteShareCard(
                inviteCode = user?.referralInviteCode ?: "BGMI-PRO",
                onCopied = onCopiedToast
            )
        }

        // Mobile OTP Login & Quick Account Switcher
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = NeonCyan)
                        Text("SESSION & PHONE OTP LOGIN", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    }
                    TextButton(onClick = onOpenNotifications) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Alerts (${state.notifications.count { !it.isRead }})", color = NeonCyan)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onSwitchToOtpLogin,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_phone_otp_login_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = IceWhite)
                ) {
                    Text("Login / Register Another Number via OTP", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Quick Switch Registered Profiles:", style = MaterialTheme.typography.labelSmall, color = SlateText)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.allUsers.take(4).forEach { u ->
                        FilterChip(
                            selected = u.id == state.activeUserId,
                            onClick = { onSwitchAccount(u.id) },
                            label = { Text("${u.fullName.substringBefore(" ")} (${u.loginApprovalStatus.take(4)})") }
                        )
                    }
                }
            }
        }

        // BGMI Profile Update
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("BGMI REGISTRATION DETAILS", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ignInput,
                        onValueChange = { ignInput = it },
                        label = { Text("BGMI IGN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("profile_ign_input")
                    )
                    OutlinedTextField(
                        value = bgmiIdInput,
                        onValueChange = { bgmiIdInput = it.filter(Char::isDigit).take(12) },
                        label = { Text("BGMI Player ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("profile_bgmi_id_input")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onUpdateBgmiProfile(ignInput, bgmiIdInput) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_bgmi_profile_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Update BGMI Details", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Joined Tournaments & Match History
        item {
            Text("JOINED TOURNAMENTS (${state.userRegistrations.size})", style = MaterialTheme.typography.titleMedium, color = IceWhite)
        }
        items(state.userRegistrations, key = { it.id }) { reg ->
            val tour = state.tournaments.firstOrNull { it.id == reg.tournamentId }
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tour?.name ?: reg.tournamentId, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    StatusPill(
                        label = "${reg.registrationStatus} • ${reg.verificationStatus}",
                        color = if (reg.verificationStatus == "APPROVED") EmeraldLive else AmberGold
                    )
                }
                Text("Slot #${reg.slotNumber} • ${reg.teamName ?: "Solo"} • ${formatTimestamp(reg.createdAt)}", style = MaterialTheme.typography.bodySmall, color = SlateText)
            }
        }

        // Support Ticket Submission
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = NeonPurpleBright)
                    Text("PLAYER SUPPORT & DISPUTES", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DISPUTE", "CHEATING_REPORT", "WALLET_QUERY").forEach { cat ->
                        FilterChip(
                            selected = ticketCategory == cat,
                            onClick = { ticketCategory = cat },
                            label = { Text(cat.substringBefore("_")) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = ticketSubject,
                    onValueChange = { ticketSubject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = ticketDesc,
                    onValueChange = { ticketDesc = it },
                    label = { Text("Describe issue or match ID") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSubmitTicket(ticketCategory, ticketSubject, ticketDesc)
                        ticketSubject = ""
                        ticketDesc = ""
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Submit Support Ticket")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    state: BgmiProUiState,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                },
                actions = {
                    TextButton(onClick = onMarkAllRead) {
                        Text("Mark All Read", color = NeonCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CarbonSurface, titleContentColor = IceWhite)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.notifications, key = { it.id }) { notif ->
                NeonSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMarkRead(notif.id) },
                    accentColor = if (notif.isRead) TacticalBorder else NeonCyan
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(label = notif.type, color = if (notif.isRead) SlateText else NeonCyan)
                        Text(formatTimestamp(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateText)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TacticalCard,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateText)
        }
    }
}
