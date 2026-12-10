package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameMapEntity
import com.example.data.local.RegistrationEntity
import com.example.data.local.TournamentEntity
import com.example.ui.BgmiProUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ArenaScreen(
    state: BgmiProUiState,
    onSelectStatus: (String) -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectMap: (String) -> Unit,
    onOpenTournament: (String) -> Unit,
    onQuickJoin: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredTournaments = state.tournaments.filter { t ->
        val statusOk = state.selectedStatusFilter == "ALL" || t.status == state.selectedStatusFilter
        val modeOk = state.selectedModeFilter == "ALL" || t.matchType == state.selectedModeFilter
        val mapOk = state.selectedMapFilter == "ALL" || t.mapName == state.selectedMapFilter
        statusOk && modeOk && mapOk
    }

    val unreadCount = state.notifications.count { !it.isRead }
    val approvalStatus = state.activeUser?.loginApprovalStatus ?: "APPROVED"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_esports_1796921515279),
                    contentDescription = "BGMI Pro Esports Arena",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianBlack.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.45f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "BGMI PRO",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NeonCyan
                            )
                            Text(
                                text = "ALL MAPS ESPORTS ARENA",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonPurpleBright
                            )
                        }
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = CrimsonAlert) {
                                        Text("$unreadCount", color = IceWhite)
                                    }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(TacticalCard.copy(alpha = 0.85f))
                                    .testTag("arena_notifications_btn")
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = NeonCyan
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = if (state.platformConfig.realMoneyEnabled) "LIVE MODE" else "FREE & TEST MODE",
                            color = if (state.platformConfig.realMoneyEnabled) EmeraldLive else AmberGold
                        )
                        StatusPill(
                            label = "${state.tournaments.count { it.status == "LIVE" }} LIVE NOW",
                            color = EmeraldLive,
                            isPulsing = true
                        )
                    }
                }
            }
        }

        // Login Approval Warning if Pending/Rejected
        if (approvalStatus != "APPROVED") {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = AmberGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberGold)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Account Status: $approvalStatus",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberGold
                        )
                        Text(
                            text = "Your OTP-verified login request is awaiting Admin approval before you can join matches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite
                        )
                    }
                }
            }
        }

        // Map Library Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Text("BGMI OFFICIAL MAPS", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    }
                    Text(
                        text = "${state.maps.count { it.isAvailable }}/${state.maps.size} Active",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateText
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedMapFilter == "ALL",
                            onClick = { onSelectMap("ALL") },
                            label = { Text("All Maps") },
                            modifier = Modifier.testTag("map_filter_all")
                        )
                    }
                    items(state.maps, key = { it.id }) { map ->
                        MapChipCard(
                            map = map,
                            selected = state.selectedMapFilter == map.name,
                            onClick = { onSelectMap(if (state.selectedMapFilter == map.name) "ALL" else map.name) }
                        )
                    }
                }
            }
        }

        // Status & Mode Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statuses = listOf("ALL" to "All", "UPCOMING" to "Upcoming", "LIVE" to "Live", "COMPLETED" to "Completed")
                    items(statuses) { (key, label) ->
                        FilterChip(
                            selected = state.selectedStatusFilter == key,
                            onClick = { onSelectStatus(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("status_filter_$key")
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val modes = listOf("ALL" to "All Modes", "SOLO" to "Solo", "DUO" to "Duo", "SQUAD" to "Squad", "TDM" to "TDM")
                    items(modes) { (key, label) ->
                        FilterChip(
                            selected = state.selectedModeFilter == key,
                            onClick = { onSelectMode(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                                selectedLabelColor = NeonPurpleBright
                            ),
                            modifier = Modifier.testTag("mode_filter_$key")
                        )
                    }
                }
            }
        }

        // Tournament List
        if (filteredTournaments.isEmpty()) {
            item {
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No tournaments match the selected filters.", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Spacer(Modifier.height(4.dp))
                    Text("Adjust filters or ask Admin to launch a Free Tournament Plan.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
            }
        } else {
            items(filteredTournaments, key = { it.id }) { tournament ->
                val userReg = state.userRegistrations.firstOrNull {
                    it.tournamentId == tournament.id && it.registrationStatus == "ACTIVE"
                }
                TournamentCard(
                    tournament = tournament,
                    registration = userReg,
                    onClick = { onOpenTournament(tournament.id) },
                    onQuickJoin = { onQuickJoin(tournament.id) }
                )
            }
        }
    }
}

@Composable
private fun MapChipCard(
    map: GameMapEntity,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = map.isAvailable) { onClick() }
            .testTag("map_chip_${map.name}"),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) NeonCyan.copy(alpha = 0.18f) else TacticalCard,
        border = BorderStroke(
            1.dp,
            when {
                !map.isAvailable -> CrimsonAlert.copy(alpha = 0.3f)
                selected -> NeonCyan
                else -> TacticalBorder
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = map.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (map.isAvailable) IceWhite else SlateText
                )
                Text(
                    text = if (map.isAvailable) "${map.codeName} • ${map.gameVersion}" else "Disabled",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (map.isAvailable) NeonCyan else CrimsonAlert
                )
            }
        }
    }
}

@Composable
private fun TournamentCard(
    tournament: TournamentEntity,
    registration: RegistrationEntity?,
    onClick: () -> Unit,
    onQuickJoin: () -> Unit
) {
    val statusColor = when (tournament.status) {
        "LIVE" -> EmeraldLive
        "COMPLETED" -> SlateText
        else -> NeonCyan
    }
    val progress = if (tournament.maxSlots > 0) {
        tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()
    } else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag("tournament_card_${tournament.id}"),
        shape = RoundedCornerShape(18.dp),
        color = TacticalCard,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                MapThumbnailBanner(mapName = tournament.mapName, height = 104.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = tournament.status,
                        color = statusColor,
                        isPulsing = tournament.status == "LIVE"
                    )
                    StatusPill(
                        label = "${tournament.matchType} • ${tournament.mapName}",
                        color = NeonPurpleBright
                    )
                }
                if (registration != null) {
                    StatusPill(
                        label = "SLOT #${registration.slotNumber} (${registration.verificationStatus})",
                        color = EmeraldLive,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tournament.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = SlateText, modifier = Modifier.size(14.dp))
                        Text(
                            text = formatTimestamp(tournament.matchDateTimeMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateText
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (tournament.isFreeEntry) "FREE ENTRY" else "JOIN ${tournament.entryFeeCredits} CR",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tournament.isFreeEntry) EmeraldLive else NeonCyan
                    )
                    Text(
                        text = if (!tournament.isFreeEntry && tournament.firstPrizeCredits > tournament.entryFeeCredits) {
                            "Profit/Win: ${tournament.firstPrizeCredits} CR"
                        } else {
                            "Pool: ${tournament.prizePoolCredits} Credits"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold
                    )
                }
            }

            // Slots Progress
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${tournament.filledSlots}/${tournament.maxSlots} Slots Filled",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(15.dp))
                        Text(
                            text = "1st: ${tournament.firstPrizeCredits} • Kill: ${tournament.killRewardCredits}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = statusColor,
                    trackColor = TacticalBorder
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("details_btn_${tournament.id}"),
                    border = BorderStroke(1.dp, TacticalBorder)
                ) {
                    Text("Match Hub", color = IceWhite)
                }
                if (tournament.status == "UPCOMING" && registration == null) {
                    Button(
                        onClick = onQuickJoin,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("join_btn_${tournament.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Join Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
