package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.BgmiProUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.UpiPayloadBuilder

@Composable
fun WalletScreen(
    state: BgmiProUiState,
    onSubmitPaymentProof: (amount: Long, viaUpiQr: Boolean, utrNumber: String?, screenshotUri: String?) -> Unit,
    onRequestWithdrawal: (amount: Long, upiId: String) -> Unit,
    onCopiedToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val wallet = state.wallet
    val config = state.platformConfig

    var amountInput by remember { mutableStateOf("100") }
    var utrInput by remember { mutableStateOf("") }
    var paymentScreenshotUri by remember { mutableStateOf<String?>(null) }

    var withdrawAmountInput by remember { mutableStateOf("200") }
    var withdrawUpiInput by remember { mutableStateOf("") }
    var paymentMethodTab by remember { mutableIntStateOf(0) } // 0=FamApp QR, 1=Dynamic Amount QR, 2=UPI ID
    var historyTab by remember { mutableIntStateOf(0) } // 0=All, 1=Deposits/UPI, 2=Withdrawals

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            paymentScreenshotUri = uri.toString()
        }
    }

    val amountVal = amountInput.toLongOrNull() ?: 100L
    val upiUri = remember(config.merchantUpiId, config.merchantDisplayName, amountVal) {
        UpiPayloadBuilder.buildUpiUri(
            upiId = config.merchantUpiId,
            merchantName = config.merchantDisplayName,
            amountInr = amountVal,
            transactionNote = if (config.realMoneyEnabled) "BGMI Pro Wallet" else "BGMI Pro Sandbox Test"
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
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = NeonCyan)
                Text("WALLET & UPI PAYMENT GATEWAY", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
            }
        }

        // Mandatory Compliance Notice
        item {
            ComplianceLockBanner(realMoneyEnabled = config.realMoneyEnabled)
        }

        // Balance Summary Card
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (config.realMoneyEnabled) "WALLET BALANCE" else "NON-CASH TEST CREDITS",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("${wallet?.availableBalance ?: 0L}", style = MaterialTheme.typography.displaySmall, color = IceWhite)
                        Text("Available Balance", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${wallet?.pendingBalance ?: 0L}", style = MaterialTheme.typography.headlineMedium, color = AmberGold)
                        Text("Pending Balance", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = TacticalBorder)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Added: ${wallet?.totalDeposited ?: 0L}", style = MaterialTheme.typography.labelMedium, color = EmeraldLive)
                    Text("Total Withdrawn: ${wallet?.totalWithdrawn ?: 0L}", style = MaterialTheme.typography.labelMedium, color = NeonPurpleBright)
                }
            }
        }

        // UPI Payment Methods (FamApp QR, Dynamic QR & UPI ID) + Screenshot Proof Submission
        item {
            val isDefaultFamUpi = config.merchantUpiId.equals("rajuearinghelp@fam", ignoreCase = true)
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = NeonPurple) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Payment, contentDescription = null, tint = NeonCyan)
                    Text("PAYMENT METHODS • UPI & QR", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (config.realMoneyEnabled) {
                        "Pay via FamApp QR or UPI ID below and upload your screenshot. Admin will add credits after inspecting your screenshot."
                    } else {
                        "UPI QR & ID Preview (Compliance Sandbox): Scan/copy UPI details & upload payment screenshot + UTR for Admin inspection."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = paymentMethodTab == 0,
                        onClick = { paymentMethodTab = 0 },
                        leadingIcon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("FamApp QR") },
                        modifier = Modifier.testTag("payment_method_fam_qr_chip")
                    )
                    FilterChip(
                        selected = paymentMethodTab == 1,
                        onClick = { paymentMethodTab = 1 },
                        leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Amount QR") },
                        modifier = Modifier.testTag("payment_method_dynamic_qr_chip")
                    )
                    FilterChip(
                        selected = paymentMethodTab == 2,
                        onClick = { paymentMethodTab = 2 },
                        label = { Text("UPI ID") },
                        modifier = Modifier.testTag("payment_method_upi_id_chip")
                    )
                }
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (paymentMethodTab) {
                        0 -> {
                            if (isDefaultFamUpi) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.6f)),
                                    color = CarbonSurface
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_upi_qr_fam),
                                        contentDescription = "FamApp UPI QR code for ${config.merchantUpiId}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(210.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .testTag("fam_upi_qr_image")
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "FamApp Verified Merchant QR • GPay / PhonePe / Paytm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGold
                                )
                            } else {
                                UpiQrCodeCanvas(upiUri = upiUri, qrSize = 186.dp)
                            }
                        }
                        1 -> {
                            UpiQrCodeCanvas(upiUri = upiUri, qrSize = 186.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Dynamic QR encoded for $amountVal Credits",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                        else -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = CarbonSurface,
                                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("DIRECT UPI TRANSFER", style = MaterialTheme.typography.labelSmall, color = SlateText)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Pay directly to ${config.merchantUpiId} via FamApp, Google Pay, PhonePe, or Paytm and attach the payment screenshot below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IceWhite
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = config.merchantUpiId,
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                modifier = Modifier.testTag("merchant_upi_id_text")
                            )
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "UPI ID", config.merchantUpiId)
                                    onCopiedToast("UPI ID ${config.merchantUpiId} copied!")
                                },
                                modifier = Modifier.size(48.dp).testTag("copy_upi_id_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI ID", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (config.realMoneyEnabled) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)))
                                }.onFailure {
                                    onCopiedToast("No UPI app found. Copy ${config.merchantUpiId} or scan QR.")
                                }
                            } else {
                                onCopiedToast("Compliance Sandbox active: external UPI launch disabled until regulatory approval. Copy ${config.merchantUpiId} & submit proof for Admin review.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_upi_app_btn"),
                        border = BorderStroke(1.dp, if (config.realMoneyEnabled) EmeraldLive else AmberGold.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = if (config.realMoneyEnabled) EmeraldLive else AmberGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (config.realMoneyEnabled) "Pay via UPI App ($amountVal)" else "Open UPI App (Compliance Gated)",
                            color = if (config.realMoneyEnabled) EmeraldLive else AmberGold
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter(Char::isDigit).take(5) },
                        label = { Text("Amount / Credits") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("deposit_amount_input")
                    )
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.take(24) },
                        label = { Text("UTR / Ref No.") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("deposit_utr_input")
                    )
                }

                Spacer(Modifier.height(10.dp))
                if (paymentScreenshotUri != null) {
                    AsyncImage(
                        model = paymentScreenshotUri,
                        contentDescription = "Selected payment screenshot preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_payment_screenshot_btn"),
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (paymentScreenshotUri == null) "Attach Screenshot" else "Change Screenshot", color = NeonCyan)
                    }
                    Button(
                        onClick = {
                            onSubmitPaymentProof(
                                amountInput.toLongOrNull() ?: 0L,
                                true,
                                utrInput,
                                paymentScreenshotUri
                            )
                            utrInput = ""
                            paymentScreenshotUri = null
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("submit_upi_proof_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = IceWhite)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Submit for Approval")
                    }
                }

                if (!config.realMoneyEnabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onSubmitPaymentProof(amountInput.toLongOrNull() ?: 100L, false, null, null) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_test_credits_btn"),
                        border = BorderStroke(1.dp, EmeraldLive.copy(alpha = 0.6f))
                    ) {
                        Text("Instant Non-Cash Test Credits (+${amountInput.ifBlank { "100" }})", color = EmeraldLive)
                    }
                }
            }
        }

        // Withdrawal Request (Compliance Gated)
        item {
            NeonSurfaceCard(modifier = Modifier.fillMaxWidth(), accentColor = if (config.realMoneyEnabled) NeonCyan else AmberGold) {
                Text("WITHDRAWAL REQUEST", style = MaterialTheme.typography.titleMedium, color = IceWhite)
                Text(
                    text = if (config.realMoneyEnabled) {
                        "Submit UPI withdrawal for Finance & Compliance review."
                    } else {
                        "Disabled by Compliance Gate until legal & payment-provider approval. Requests are blocked & logged."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = withdrawAmountInput,
                        onValueChange = { withdrawAmountInput = it.filter(Char::isDigit).take(5) },
                        label = { Text("Amount") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = withdrawUpiInput,
                        onValueChange = { withdrawUpiInput = it },
                        label = { Text("Your UPI ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onRequestWithdrawal(withdrawAmountInput.toLongOrNull() ?: 0L, withdrawUpiInput) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("request_withdrawal_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (config.realMoneyEnabled) NeonCyan else TacticalCardElevated,
                        contentColor = if (config.realMoneyEnabled) ObsidianBlack else AmberGold
                    )
                ) {
                    Text(if (config.realMoneyEnabled) "Submit Withdrawal Request" else "Test Compliance Withdrawal Gate")
                }
            }
        }

        // Tabbed History
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All Txns", "Deposits & UPI", "Withdrawals").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = historyTab == idx,
                        onClick = { historyTab = idx },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (historyTab == 2) {
            if (state.userWithdrawals.isEmpty()) {
                item {
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No withdrawal requests yet.", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                }
            } else {
                items(state.userWithdrawals, key = { it.id }) { w ->
                    NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(w.withdrawalRef, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            StatusPill(
                                label = w.status,
                                color = if (w.status.contains("APPROVED")) EmeraldLive else AmberGold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Amount: ${w.amount} • UPI: ${w.upiId}", style = MaterialTheme.typography.bodyMedium, color = IceWhite)
                        Text(w.complianceNote, style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Text(formatTimestamp(w.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateText)
                    }
                }
            }
        } else {
            val txns = if (historyTab == 1) {
                state.userTransactions.filter { it.type == "TEST_DEPOSIT" || it.type == "UPI_SANDBOX_PREVIEW" }
            } else {
                state.userTransactions
            }
            items(txns, key = { it.id }) { txn ->
                val statusColor = when (txn.status) {
                    "COMPLETED" -> EmeraldLive
                    "REJECTED", "BLOCKED_COMPLIANCE" -> CrimsonAlert
                    else -> AmberGold
                }
                NeonSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(txn.transactionRef, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        StatusPill(label = txn.status, color = statusColor)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${txn.type} • ${txn.amount} Credits (${txn.paymentMethod})", style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    if (!txn.upiId.isNullOrBlank()) {
                        Text("Merchant UPI: ${txn.upiId}${if (!txn.utrNumber.isNullOrBlank()) " • UTR: ${txn.utrNumber}" else ""}", style = MaterialTheme.typography.labelSmall, color = NeonPurpleBright)
                    }
                    if (!txn.screenshotUri.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        AsyncImage(
                            model = txn.screenshotUri,
                            contentDescription = "Uploaded payment proof",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(txn.note, style = MaterialTheme.typography.bodySmall, color = SlateText)
                    Text(formatTimestamp(txn.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateText)
                }
            }
        }
    }
}
