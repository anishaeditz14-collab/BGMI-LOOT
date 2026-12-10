package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.*
import com.example.util.QrCodeGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@DrawableRes
fun mapDrawableForName(mapName: String): Int {
    return when (mapName.lowercase()) {
        "erangel" -> R.drawable.img_map_erangel_1796921516258
        "miramar" -> R.drawable.img_map_miramar_1796921517449
        "livik" -> R.drawable.img_map_livik_1796921518361
        else -> R.drawable.img_hero_esports_1796921515279
    }
}

fun formatTimestamp(ms: Long): String {
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return sdf.format(Date(ms))
}

fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
}

fun shareTextIntent(context: Context, title: String, body: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

@Composable
fun NeonSurfaceCard(
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = TacticalCard,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.45f), NeonPurple.copy(alpha = 0.25f))
            )
        ),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    isPulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val dotColor by if (isPulsing) {
        infiniteTransition.animateColor(
            initialValue = color,
            targetValue = color.copy(alpha = 0.3f),
            animationSpec = infiniteRepeatable(
                animation = tween(750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotColor"
        )
    } else {
        remember { mutableStateOf(color) }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isPulsing) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun MapThumbnailBanner(
    mapName: String,
    modifier: Modifier = Modifier,
    height: Dp = 112.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
    ) {
        Image(
            painter = painterResource(id = mapDrawableForName(mapName)),
            contentDescription = "$mapName map banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                    )
                )
        )
    }
}

@Composable
fun UpiQrCodeCanvas(
    upiUri: String,
    modifier: Modifier = Modifier,
    qrSize: Dp = 188.dp
) {
    val matrix = remember(upiUri) { QrCodeGenerator.encode(upiUri) }
    Box(
        modifier = modifier
            .size(qrSize)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(2.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val moduleSize = size.width / matrix.size.toFloat()
            for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                    if (matrix[x, y]) {
                        drawRect(
                            color = Color(0xFF06080F),
                            topLeft = Offset(x * moduleSize, y * moduleSize),
                            size = Size(moduleSize + 0.5f, moduleSize + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ComplianceLockBanner(
    realMoneyEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (realMoneyEnabled) EmeraldLive else AmberGold
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (realMoneyEnabled) Icons.Outlined.VerifiedUser else Icons.Default.Lock,
                contentDescription = "Compliance Status",
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (realMoneyEnabled) {
                        "Compliance Cleared — Live Mode Active"
                    } else {
                        "Compliance Gate: Non-Cash Test & Free-Entry Mode"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = color
                )
                Text(
                    text = if (realMoneyEnabled) {
                        "Legal, esports registration, regulatory, and payment provider approvals are verified."
                    } else {
                        "Real-money deposits, paid entries, cash prizes, and withdrawals are disabled by default until legal review, esports registration, regulatory clearance, and payment-provider approval."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IceWhite.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun InviteShareCard(
    inviteCode: String,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val inviteUrl = "https://bgmipro.esports/join?ref=$inviteCode"
    NeonSurfaceCard(modifier = modifier.fillMaxWidth(), accentColor = NeonPurple) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("APP INVITE LINK", style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = inviteUrl,
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        copyToClipboard(context, "BGMI Pro Invite Link", inviteUrl)
                        onCopied("Invite link copied!")
                    },
                    modifier = Modifier.testTag("copy_invite_link_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Invite Link", tint = NeonCyan)
                }
                IconButton(
                    onClick = {
                        shareTextIntent(
                            context,
                            "Join BGMI Pro Esports",
                            "Join me on BGMI Pro — All Maps Esports Tournaments (Solo/Duo/Squad)! Use my invite link: $inviteUrl (Code: $inviteCode)"
                        )
                    },
                    modifier = Modifier.testTag("share_invite_link_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share Invite Link", tint = NeonPurpleBright)
                }
            }
        }
    }
}
