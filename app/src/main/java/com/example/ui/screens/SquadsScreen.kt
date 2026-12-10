package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.BgmiProUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun SquadsScreen(
    state: BgmiProUiState,
    onCreateTeam: (name: String, tag: String, mode: String) -> Unit,
    onInviteTeammate: (teamId: String, ign: String, bgmiId: String) -> Unit,
    onAcceptInvite: (memberId: String) -> Unit,
    onCopiedToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var teamName by remember { mutableStateOf("") }
    var teamTag by remember { mutableStateOf("") }
    var teamMode by remember { mutableStateOf("SQUAD") }

    var inviteIgn by remember { mutableStateOf("") }
    var inviteBgmiId by remember { mutableStateOf("") }
    var activeInviteTeamId by remember { mutableStateOf<String?>(null) }

    val userReferralCode = state.activeUser?.referralInviteCode ?: "BGMI-PRO"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = NeonCyan)
                Text("SQUAD ROSTERS & INVITE LINKS", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
            }
        }

        // App-wide invite link
        item {
            InviteShareCard(inviteCode = userReferralCode, onCopied = onCopiedToast)
        }

        // Create Team Form
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text("CREATE NEW SQUAD / DUO", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { teamName = it },
                        label = { Text("Squad Name") },
                        singleLine = true,
                        modifier = Modifier.weight(2f).testTag("create_team_name_input")
                    )
                    OutlinedTextField(
                        value = teamTag,
                        onValueChange = { teamTag = it.take(5).uppercase() },
                        label = { Text("Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("create_team_tag_input")
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DUO", "SQUAD", "TDM").forEach { mode ->
                        FilterChip(
                            selected = teamMode == mode,
                            onClick = { teamMode = mode },
                            label = { Text(mode) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onCreateTeam(teamName, teamTag, teamMode)
                        teamName = ""
                        teamTag = ""
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_team_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Team & Generate Invite Code", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Teams List
        if (state.userTeams.isEmpty()) {
            item {
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No active squad rosters yet.", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text("Create a Duo or Squad above to invite teammates and enter Squad tournaments.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
            }
        } else {
            items(state.userTeams, key = { it.id }) { team ->
                val members = state.allTeamMembers.filter { it.teamId == team.id }
                val squadLink = "https://bgmipro.esports/squad?code=${team.inviteCode}"

                NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("[${team.tag}] ${team.name}", style = MaterialTheme.typography.titleLarge, color = IceWhite)
                            Text("Mode: ${team.mode} • Code: ${team.inviteCode}", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        }
                        Row {
                            IconButton(onClick = {
                                copyToClipboard(context, "Squad Invite Link", squadLink)
                                onCopiedToast("Squad link copied!")
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Squad Link", tint = NeonCyan)
                            }
                            IconButton(onClick = {
                                shareTextIntent(
                                    context,
                                    "Join ${team.name} on BGMI Pro",
                                    "Join my BGMI Pro ${team.mode} squad [${team.tag}] ${team.name}! Invite Link: $squadLink"
                                )
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share Squad Invite", tint = NeonPurpleBright)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    members.forEach { member ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonSurface,
                            border = BorderStroke(1.dp, TacticalBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${member.bgmiIgn} (${member.role})", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                                    Text("BGMI ID: ${member.bgmiPlayerId}", style = MaterialTheme.typography.labelSmall, color = SlateText)
                                }
                                if (member.inviteStatus == "INVITED") {
                                    TextButton(onClick = { onAcceptInvite(member.id) }) {
                                        Text("Accept", color = EmeraldLive)
                                    }
                                } else {
                                    StatusPill(label = member.inviteStatus, color = EmeraldLive)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (activeInviteTeamId == team.id) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = inviteIgn,
                                    onValueChange = { inviteIgn = it },
                                    label = { Text("Teammate IGN") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = inviteBgmiId,
                                    onValueChange = { inviteBgmiId = it.filter(Char::isDigit).take(12) },
                                    label = { Text("BGMI ID") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { activeInviteTeamId = null },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Close")
                                }
                                Button(
                                    onClick = {
                                        onInviteTeammate(team.id, inviteIgn, inviteBgmiId)
                                        inviteIgn = ""
                                        inviteBgmiId = ""
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = IceWhite)
                                ) {
                                    Text("Send Invite")
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { activeInviteTeamId = team.id },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Invite Teammate by BGMI ID", color = NeonCyan)
                        }
                    }
                }
            }
        }
    }
}
