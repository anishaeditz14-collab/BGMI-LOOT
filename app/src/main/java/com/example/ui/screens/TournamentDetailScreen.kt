package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LeaderboardEntryEntity
import com.example.ui.BgmiProUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailScreen(
    tournamentId: String,
    state: BgmiProUiState,
    leaderboardFlow: Flow<List<LeaderboardEntryEntity>>,
    onBack: () -> Unit,
    onJoin: (teamId: String?) -> Unit,
    onCancel: () -> Unit,
    onSubmitResult: (placement: Int, kills: Int, screenshotUri: String?) -> Unit,
    onCopyToast: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tournament = state.tournaments.firstOrNull { it.id == tournamentId }
    val match = state.matches.firstOrNull { it.tournamentId == tournamentId }
    val myReg = state.userRegistrations.firstOrNull {
        it.tournamentId == tournamentId && it.registrationStatus == "ACTIVE"
    }
    val myResult = state.allResults.firstOrNull {
        it.tournamentId == tournamentId && it.userId == state.activeUserId
    }
    val leaderboard by leaderboardFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTeamId by remember { mutableStateOf<String?>(state.userTeams.firstOrNull()?.id) }
    var placementText by remember { mutableStateOf("1") }
    var killsText by remember { mutableStateOf("5") }
    var screenshotUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) screenshotUri = uri.toString()
    }

    if (tournament == null) {
        Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack), contentAlignment = Alignment.Center) {
            Text("Tournament not found", color = IceWhite)
        }
        return
    }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            TopAppBar(
                title = { Text(tournament.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_to_arena_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CarbonSurface,
                    titleContentColor = IceWhite
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MapThumbnailBanner(mapName = tournament.mapName, height = 148.dp)
            }

            // Overview & Rules
            item {
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(label = tournament.status, color = NeonCyan, isPulsing = tournament.status == "LIVE")
                        StatusPill(label = "${tournament.matchType} • ${tournament.mapName}", color = NeonPurpleBright)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("MATCH SCHEDULE & SCORING", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (tournament.isFreeEntry) "Entry Fee: FREE ENTRY" else "Join Fee: ${tournament.entryFeeCredits} CR → 1st Win: ${tournament.firstPrizeCredits} CR",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tournament.isFreeEntry) EmeraldLive else AmberGold
                    )
                    Text("Match Time: ${formatTimestamp(tournament.matchDateTimeMs)}", style = MaterialTheme.typography.bodyMedium, color = IceWhite)
                    Text("Reg Deadline: ${formatTimestamp(tournament.registrationDeadlineMs)}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    Text("Scoring: ${tournament.killPointsPerKill} pt/kill • Placement ${tournament.placementPointsSpec}", style = MaterialTheme.typography.bodySmall, color = NeonPurpleBright)
                    Spacer(Modifier.height(8.dp))
                    Text(tournament.rulesSummary, style = MaterialTheme.typography.bodySmall, color = IceWhite.copy(alpha = 0.85f))
                }
            }

            // Prize Distribution
            item {
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = AmberGold) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Text("CONFIGURED PRIZE DISTRIBUTION (TEST CREDITS)", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        PrizeCell("1st Place", "${tournament.firstPrizeCredits}")
                        PrizeCell("2nd Place", "${tournament.secondPrizeCredits}")
                        PrizeCell("3rd Place", "${tournament.thirdPrizeCredits}")
                        PrizeCell("Per Kill", "${tournament.killRewardCredits}")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${tournament.otherRewardLabel}: ${tournament.otherRewardCredits} • All prizes require Admin verification before release.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText
                    )
                }
            }

            // Registration / Cancellation Action
            item {
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    if (myReg == null) {
                        Text("REGISTRATION", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Spacer(Modifier.height(6.dp))
                        if (tournament.matchType != "SOLO" && state.userTeams.isNotEmpty()) {
                            Text("Select Squad (optional):", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.userTeams.forEach { team ->
                                    FilterChip(
                                        selected = selectedTeamId == team.id,
                                        onClick = { selectedTeamId = team.id },
                                        label = { Text("${team.tag} • ${team.name}") }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Button(
                            onClick = { onJoin(if (tournament.matchType == "SOLO") null else selectedTeamId) },
                            enabled = tournament.status == "UPCOMING",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("detail_join_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                        ) {
                            Text(
                                text = if (tournament.status == "UPCOMING") "Register & Lock Slot" else "Registration Closed",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Registered Slot #${myReg.slotNumber}", style = MaterialTheme.typography.titleMedium, color = EmeraldLive)
                                Text("IGN: ${myReg.bgmiIgn} • Verification: ${myReg.verificationStatus}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            }
                            if (tournament.status == "UPCOMING") {
                                OutlinedButton(
                                    onClick = onCancel,
                                    border = BorderStroke(1.dp, CrimsonAlert),
                                    modifier = Modifier.testTag("cancel_reg_btn")
                                ) {
                                    Text("Cancel", color = CrimsonAlert)
                                }
                            }
                        }
                    }
                }
            }

            // Room ID & Password (Approved Participants Only)
            item {
                val canViewRoom = myReg != null && myReg.verificationStatus == "APPROVED" && match?.isRoomPublished == true
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = if (canViewRoom) EmeraldLive else TacticalBorder) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = if (canViewRoom) EmeraldLive else SlateText)
                        Text("CUSTOM ROOM CREDENTIALS", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (canViewRoom && match != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ROOM ID: ${match.roomId}", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                Text("PASSWORD: ${match.roomPassword}", style = MaterialTheme.typography.labelLarge, color = NeonPurpleBright)
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "BGMI Room", "Room ID: ${match.roomId} | Pass: ${match.roomPassword}")
                                    onCopyToast("Room ID & Password copied!")
                                },
                                modifier = Modifier.testTag("copy_room_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Room Credentials", tint = NeonCyan)
                            }
                        }
                    } else {
                        Text(
                            text = when {
                                myReg == null -> "Register and receive Admin approval to unlock Room ID & Password."
                                myReg.verificationStatus != "APPROVED" -> "Registration status (${myReg.verificationStatus}) must be Approved to view room credentials."
                                else -> "Room ID and Password will appear here once published by Admin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateText
                        )
                    }
                }
            }

            // Result Submission (For Approved Registered Players)
            if (myReg != null && myReg.verificationStatus == "APPROVED" && tournament.status != "UPCOMING") {
                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                        Text("SUBMIT MATCH RESULT", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Spacer(Modifier.height(4.dp))
                        if (myResult != null) {
                            StatusPill(
                                label = "SUBMISSION: ${myResult.verificationStatus} (${myResult.totalPoints} PTS)",
                                color = if (myResult.verificationStatus == "VERIFIED") EmeraldLive else AmberGold
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = placementText,
                                onValueChange = { placementText = it.filter(Char::isDigit).take(3) },
                                label = { Text("Rank #") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("result_rank_input")
                            )
                            OutlinedTextField(
                                value = killsText,
                                onValueChange = { killsText = it.filter(Char::isDigit).take(2) },
                                label = { Text("Kills") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("result_kills_input")
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (screenshotUri == null) "Attach Proof" else "Proof Attached")
                            }
                            Button(
                                onClick = {
                                    val rank = placementText.toIntOrNull() ?: 1
                                    val kills = killsText.toIntOrNull() ?: 0
                                    onSubmitResult(rank, kills, screenshotUri)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("submit_result_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = IceWhite)
                            ) {
                                Text("Submit Score")
                            }
                        }
                    }
                }
            }

            // Leaderboard & Winner Announcement
            item {
                Text("VERIFIED LEADERBOARD", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
            }
            if (leaderboard.isEmpty()) {
                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Standings will populate once Admin verifies submitted match results.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                }
            } else {
                items(leaderboard, key = { it.id }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (entry.isWinnerApproved) AmberGold.copy(alpha = 0.08f) else TacticalCard,
                        border = BorderStroke(1.dp, if (entry.isWinnerApproved) AmberGold.copy(alpha = 0.6f) else TacticalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("#${entry.placement}", style = MaterialTheme.typography.titleLarge, color = AmberGold)
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                        if (entry.isWinnerApproved) {
                                            Icon(Icons.Default.Verified, contentDescription = "Winner Approved", tint = EmeraldLive, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Text("${entry.kills} Kills • Kill ${entry.killPoints} + Rank ${entry.placementPoints}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${entry.totalPoints} PTS", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                if (entry.prizeCredits > 0L) {
                                    Text(
                                        text = if (entry.isWinnerApproved) "+${entry.prizeCredits} CR" else "Pending: ${entry.prizeCredits}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.isWinnerApproved) EmeraldLive else AmberGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrizeCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = IceWhite)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateText)
    }
}
