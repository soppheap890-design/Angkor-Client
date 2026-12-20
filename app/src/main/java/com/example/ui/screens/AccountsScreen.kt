package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.api.MsAuthStep
import com.example.data.local.AccountEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LauncherUiState

@Composable
fun AccountsScreen(
    ui: LauncherUiState,
    accounts: List<AccountEntity>,
    configuredMsClientId: String,
    onStartMicrosoftLogin: (String) -> Unit,
    onCancelMicrosoftLogin: () -> Unit,
    onAddOfflineAccount: (String) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    val context = LocalContext.current

    var showOfflineDialog by remember { mutableStateOf(false) }
    var showMsConfigDialog by remember { mutableStateOf(false) }
    var offlineName by remember { mutableStateOf("") }
    var msClientIdInput by remember(configuredMsClientId) { mutableStateOf(configuredMsClientId) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Account Manager",
                subtitle = "Official Microsoft OAuth 2.0 Device Flow & Offline Mode"
            )
        }

        // Security Info & Action Cards
        item {
            GlassCard(glowingBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.primaryGlow.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = c.neonAccent, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Secure Sign-In", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Angkor Client never asks for your Microsoft password. Sign in directly through microsoft.com/link.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showMsConfigDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accounts_ms_login_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Microsoft OAuth")
                    }
                    OutlinedButton(
                        onClick = { showOfflineDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accounts_offline_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.neonAccent)
                        Spacer(Modifier.width(6.dp))
                        Text("Offline Profile", color = TextPrimary)
                    }
                }
            }
        }

        // Live Microsoft OAuth Device Code Step Banner
        ui.msAuthStep?.let { step ->
            item {
                GlassCard(glowingBorder = true) {
                    when (step) {
                        is MsAuthStep.DeviceCodeIssued -> {
                            Text("MICROSOFT DEVICE SIGN-IN", style = MaterialTheme.typography.labelSmall, color = c.neonAccent)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Enter this one-time code on Microsoft's official verification page:",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color(0xFF030711),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, c.neonAccent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        step.userCode,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = JetBrainsMonoFont,
                                            letterSpacing = 4.sp
                                        ),
                                        color = c.neonAccent
                                    )
                                    IconButton(onClick = { onCopyCode(step.userCode) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy device code", tint = TextPrimary)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        onCopyCode(step.userCode)
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(step.verificationUri)))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = c.neonAccent, contentColor = Color(0xFF020812)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Microsoft Link")
                                }
                                OutlinedButton(onClick = onCancelMicrosoftLogin, shape = RoundedCornerShape(12.dp)) {
                                    Text("Cancel", color = TextSecondary)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = c.neonAccent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Waiting for Microsoft authorization…", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        is MsAuthStep.Pending -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = c.neonAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(step.statusText, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                        is MsAuthStep.Error -> {
                            Text("Authentication Error", style = MaterialTheme.typography.titleSmall, color = c.danger)
                            Spacer(Modifier.height(4.dp))
                            Text(step.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = onCancelMicrosoftLogin) {
                                Text("Dismiss", color = c.neonAccent)
                            }
                        }
                        is MsAuthStep.Success -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.success)
                                Spacer(Modifier.width(8.dp))
                                Text("Signed in as ${step.username}!", style = MaterialTheme.typography.titleSmall, color = c.success)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Saved Accounts", subtitle = "${accounts.size} profiles on this device")
        }

        if (accounts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountCircle,
                    title = "No accounts yet",
                    message = "Sign in with a Microsoft account owning Minecraft Java Edition or create an offline profile for local testing.",
                    actionLabel = "Add Offline Profile",
                    onAction = { showOfflineDialog = true }
                )
            }
        } else {
            items(accounts, key = { it.uuid }) { acct ->
                GlassCard(
                    glowingBorder = acct.isActive,
                    onClick = { onSwitchAccount(acct.uuid) },
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val skinAvatarUrl = "https://mc-heads.net/avatar/${acct.uuid.replace("-", "")}/128"
                        if (acct.accountType == "microsoft") {
                            AsyncImage(
                                model = skinAvatarUrl,
                                contentDescription = acct.username,
                                contentScale = ContentScale.Crop,
                                error = painterResource(R.drawable.img_avatar_default),
                                placeholder = painterResource(R.drawable.img_avatar_default),
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.5.dp, if (acct.isActive) c.neonAccent else c.borderSubtle, RoundedCornerShape(14.dp))
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_avatar_default),
                                contentDescription = acct.username,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.5.dp, if (acct.isActive) c.neonAccent else c.borderSubtle, RoundedCornerShape(14.dp))
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(acct.username, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                StatusPill(
                                    text = acct.accountType.uppercase(),
                                    color = if (acct.accountType == "microsoft") c.success else c.neonAccent
                                )
                            }
                            Text(
                                "UUID: ${acct.uuid.take(18)}…",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (acct.isActive) "Active profile" else "Tap to switch active account",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (acct.isActive) c.neonAccent else c.textMuted
                            )
                        }
                        IconButton(onClick = { onDeleteAccount(acct.uuid) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove account", tint = c.danger)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    // Offline Account Dialog
    if (showOfflineDialog) {
        AlertDialog(
            onDismissRequest = { showOfflineDialog = false },
            containerColor = c.bgSecondary,
            title = { Text("Add Offline Account", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Creates a local UUID v3 profile for offline singleplayer or LAN sessions. Online Microsoft servers require a verified Microsoft account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = offlineName,
                        onValueChange = { offlineName = it },
                        label = { Text("Username (3–16 chars)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.neonAccent,
                            unfocusedBorderColor = c.borderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offline_username_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddOfflineAccount(offlineName)
                        offlineName = ""
                        showOfflineDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
                ) {
                    Text("Create Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOfflineDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Microsoft OAuth Azure Client ID Prompt Dialog
    if (showMsConfigDialog) {
        AlertDialog(
            onDismissRequest = { showMsConfigDialog = false },
            containerColor = c.bgSecondary,
            title = { Text("Microsoft OAuth 2.0", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter your Azure Entra Public Client ID (with Mobile & Desktop / Device Code flow enabled) to authenticate directly via login.microsoftonline.com.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = msClientIdInput,
                        onValueChange = { msClientIdInput = it },
                        label = { Text("Azure Application (Client) ID") },
                        placeholder = { Text("00000000-0000-0000-0000-000000000000") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = c.neonAccent,
                            unfocusedBorderColor = c.borderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMsConfigDialog = false
                        onStartMicrosoftLogin(msClientIdInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
                ) {
                    Text("Request Device Code")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMsConfigDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
