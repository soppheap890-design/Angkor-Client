package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DeviceTelemetry
import com.example.core.DownloadStatus
import com.example.core.DownloadTask
import com.example.core.LaunchPlan
import com.example.data.api.PatchNoteEntry
import com.example.data.local.AccountEntity
import com.example.data.local.InstalledVersionEntity
import com.example.data.local.LauncherSettings
import com.example.ui.components.AngkorBrandMark
import com.example.ui.components.DownloadTaskRow
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonPlayButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.RajdhaniFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LauncherUiState

@Composable
fun HomeScreen(
    ui: LauncherUiState,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    installedVersions: List<InstalledVersionEntity>,
    installedModsCount: Int,
    activeAccount: AccountEntity?,
    downloads: List<DownloadTask>,
    formatBytes: (Long) -> String,
    onNavigateVersions: () -> Unit,
    onNavigateMods: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateSettings: () -> Unit,
    onOpenTouchEditor: () -> Unit,
    onPlayClick: () -> Unit,
    onInstallSelectedFromManifest: () -> Unit,
    onDismissLaunchPlan: () -> Unit,
    onCancelDownload: (String) -> Unit,
    onClearCompletedDownloads: () -> Unit,
    onRefreshNews: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    var showDownloadsDialog by remember { mutableStateOf(false) }

    val selectedVersionId = settings.selectedVersionId.ifBlank {
        ui.manifest?.latest?.release.orEmpty().ifBlank { "Loading…" }
    }
    val isSelectedInstalled = installedVersions.any { it.id == selectedVersionId }
    val activeDownloadCount = downloads.count {
        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.VERIFYING
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AngkorBrandMark(compact = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showDownloadsDialog = true },
                        modifier = Modifier.testTag("download_manager_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (activeDownloadCount > 0) {
                                    Badge(containerColor = c.neonAccent, contentColor = Color(0xFF020812)) {
                                        Text("$activeDownloadCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Rounded.CloudDownload,
                                contentDescription = "Download manager",
                                tint = if (activeDownloadCount > 0) c.neonAccent else TextPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNavigateAccounts)
                            .testTag("home_account_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatarUrl = activeAccount?.let {
                            "https://mc-heads.net/avatar/${it.uuid.replace("-", "")}/96"
                        }
                        if (avatarUrl != null && activeAccount.accountType == "microsoft") {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Player account avatar",
                                contentScale = ContentScale.Crop,
                                error = painterResource(R.drawable.img_avatar_default),
                                placeholder = painterResource(R.drawable.img_avatar_default),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, c.neonAccent, CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_avatar_default),
                                contentDescription = "Player account avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, c.neonAccent, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Hero Banner Card with Character & Angkor Voxel Temple Artwork
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(listOf(c.neonAccent.copy(alpha = 0.8f), c.primaryGlow.copy(alpha = 0.3f)))
                        ),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_angkor),
                    contentDescription = "Angkor voxel temple hero artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x33050812),
                                    Color(0x88050812),
                                    Color(0xEC050812)
                                )
                            )
                        )
                )
                // Top-left live status badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = if (isSelectedInstalled) "READY" else "MC $selectedVersionId",
                        color = if (isSelectedInstalled) c.success else c.neonAccent,
                        icon = if (isSelectedInstalled) Icons.Rounded.CheckCircle else Icons.Rounded.Layers
                    )
                    StatusPill(
                        text = "${telemetry.deviceAbi.uppercase()}",
                        color = Color(0xFFB8D4FF)
                    )
                }
                // Bottom hero details
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = activeAccount?.username ?: "Guest Explorer",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.neonAccent
                    )
                    Text(
                        text = "MINECRAFT JAVA $selectedVersionId",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = RajdhaniFont,
                            fontSize = 26.sp,
                            letterSpacing = 1.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${settings.selectedModLoader.replaceFirstChar { it.uppercase() }} • ${settings.ramAllocationMb} MB RAM • ${settings.rendererBackend.substringBefore(" ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Play Action & Version Selector Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassCard(
                    modifier = Modifier
                        .weight(0.45f)
                        .height(60.dp)
                        .testTag("home_version_selector"),
                    cornerRadius = 18.dp,
                    onClick = onNavigateVersions,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("VERSION", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = selectedVersionId,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = c.neonAccent, modifier = Modifier.size(16.dp))
                    }
                }
                NeonPlayButton(
                    text = if (ui.isPreparingLaunch) "CHECKING…" else if (isSelectedInstalled) "PLAY" else "PREPARE",
                    subtitle = if (isSelectedInstalled) "Inspect & Launch JVM" else "Download $selectedVersionId",
                    enabled = !ui.isPreparingLaunch && ui.isInstallingVersionId == null,
                    onClick = {
                        if (isSelectedInstalled) onPlayClick() else onInstallSelectedFromManifest()
                    },
                    modifier = Modifier
                        .weight(0.55f)
                        .testTag("home_play_button")
                )
            }
            if (isSelectedInstalled.not() && ui.isInstallingVersionId == null && selectedVersionId != "Loading…") {
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onPlayClick, modifier = Modifier.testTag("home_inspect_plan_button")) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp), tint = c.neonAccent)
                        Spacer(Modifier.width(4.dp))
                        Text("Inspect JVM Launch Plan", style = MaterialTheme.typography.labelMedium, color = c.neonAccent)
                    }
                }
            }
        }

        // Live Download Banner if active
        item {
            val active = downloads.firstOrNull {
                it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.VERIFYING
            }
            AnimatedVisibility(visible = active != null) {
                active?.let {
                    DownloadTaskRow(
                        task = it,
                        onCancel = { onCancelDownload(it.id) },
                        formatBytes = formatBytes
                    )
                }
            }
        }

        // Real-Time Performance Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryMetricCard(
                    label = "FPS",
                    value = "${telemetry.fps}",
                    sub = "${telemetry.displayRefreshHz}Hz display",
                    progress = (telemetry.fps / telemetry.displayRefreshHz.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                    icon = Icons.Rounded.Speed,
                    accent = c.neonAccent,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricCard(
                    label = "RAM",
                    value = "${telemetry.ramPercent}%",
                    sub = "${telemetry.ramUsedMb}/${telemetry.ramTotalMb}MB",
                    progress = (telemetry.ramPercent / 100f).coerceIn(0f, 1f),
                    icon = Icons.Rounded.Memory,
                    accent = if (telemetry.ramPercent > 82) c.danger else c.primaryGlow,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricCard(
                    label = "CPU",
                    value = "${telemetry.cpuPercent}%",
                    sub = "${telemetry.cpuCores} cores",
                    progress = (telemetry.cpuPercent / 100f).coerceIn(0f, 1f),
                    icon = Icons.Rounded.Storage,
                    accent = c.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Action Tiles
        item {
            SectionHeader(title = "Quick Controls", subtitle = "Jump into launcher tools")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Extension,
                    title = "Mods",
                    value = "$installedModsCount installed",
                    onClick = onNavigateMods,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Gamepad,
                    title = "Touch UI",
                    value = if (settings.touchControlsEnabled) "Customize" else "Disabled",
                    onClick = onOpenTouchEditor,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Tune,
                    title = "Settings",
                    value = "${settings.maxFps} FPS cap",
                    onClick = onNavigateSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Active Account Summary Card
        item {
            GlassCard(
                onClick = onNavigateAccounts,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.primaryGlow.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = c.neonAccent, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeAccount?.username ?: "No account selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = when (activeAccount?.accountType) {
                                "microsoft" -> "Microsoft Verified • Ready for multiplayer"
                                "offline" -> "Offline Local Profile • Singleplayer / LAN"
                                else -> "Tap to sign in with Microsoft or add offline profile"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    StatusPill(
                        text = activeAccount?.accountType?.uppercase() ?: "ADD",
                        color = if (activeAccount?.accountType == "microsoft") c.success else c.neonAccent
                    )
                }
            }
        }

        // News & Updates (Official Mojang Java Patch Notes)
        item {
            SectionHeader(
                title = "News & Updates",
                subtitle = "Official Minecraft Java Patch Notes",
                trailing = {
                    IconButton(onClick = onRefreshNews) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh news", tint = c.neonAccent)
                    }
                }
            )
        }

        if (ui.isLoadingNews && ui.patchNotes.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = c.neonAccent, strokeWidth = 2.5.dp)
                }
            }
        } else if (ui.patchNotes.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        "Connect to the internet to load official Mojang Java Edition patch notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(ui.patchNotes.take(10), key = { it.id.ifBlank { it.title } }) { entry ->
                        PatchNoteCard(entry)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }

    // Download Manager Dialog
    if (showDownloadsDialog) {
        AlertDialog(
            onDismissRequest = { showDownloadsDialog = false },
            containerColor = c.bgSecondary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Download Manager", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    IconButton(onClick = { showDownloadsDialog = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (downloads.isEmpty()) {
                        Text(
                            "No downloads yet. Install a Minecraft version, Java runtime, or Modrinth mod to see live SHA-1 verified progress here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        downloads.forEach { task ->
                            DownloadTaskRow(
                                task = task,
                                onCancel = { onCancelDownload(task.id) },
                                formatBytes = formatBytes
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onClearCompletedDownloads) {
                    Text("Clear Finished", color = c.neonAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadsDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    // Real Launch Plan & JVM Compatibility Inspector Modal
    ui.activeLaunchPlan?.let { plan ->
        LaunchPlanDialog(
            plan = plan,
            onDismiss = onDismissLaunchPlan,
            onCopy = onCopyText,
            onNavigateSettings = {
                onDismissLaunchPlan()
                onNavigateSettings()
            }
        )
    }
}

@Composable
private fun TelemetryMetricCard(
    label: String,
    value: String,
    sub: String,
    progress: Float,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = RajdhaniFont, fontSize = 22.sp),
            color = TextPrimary,
            maxLines = 1
        )
        Text(
            sub,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = accent,
            trackColor = Color.White.copy(alpha = 0.08f)
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.primaryGlow.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.neonAccent, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PatchNoteCard(entry: PatchNoteEntry) {
    val c = AngkorTheme.colors
    val imgUrl = entry.image?.url?.let {
        if (it.startsWith("http")) it else "https://launchercontent.mojang.com$it"
    }
    GlassCard(
        modifier = Modifier.width(236.dp),
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(0.dp)
    ) {
        if (!imgUrl.isNullOrBlank()) {
            AsyncImage(
                model = imgUrl,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )
        }
        Column(modifier = Modifier.padding(12.dp)) {
            StatusPill(
                text = entry.type.uppercase().ifBlank { "UPDATE" },
                color = if (entry.type.equals("release", true)) c.success else c.neonAccent
            )
            Spacer(Modifier.height(6.dp))
            Text(
                entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                entry.shortText.ifBlank { "Minecraft ${entry.version} patch notes." },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LaunchPlanDialog(
    plan: LaunchPlan,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
    onNavigateSettings: () -> Unit
) {
    val c = AngkorTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.bgSecondary,
        title = {
            Column {
                Text("Launch Readiness • ${plan.versionId}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    "Java ${plan.selectedJavaVersion} (Requires ${plan.requiredJavaVersion}+) • ${plan.classpathEntries.size} classpath entries",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (plan.javaCompatible) c.neonAccent else c.danger
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = c.warning.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, c.warning.copy(alpha = 0.45f))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = c.warning, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(plan.runtimeBridgeNotice, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
                plan.checklist.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (item.passed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (item.passed) c.success else c.warning,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(item.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                HorizontalDivider(color = c.borderSubtle)
                Text("GENERATED JVM COMMAND", style = MaterialTheme.typography.labelSmall, color = c.neonAccent)
                Surface(
                    color = Color(0xFF03060E),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, c.borderSubtle)
                ) {
                    Text(
                        plan.fullCommandPreview,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont, fontSize = 10.sp),
                        color = Color(0xFFB5E3FF),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCopy(plan.fullCommandPreview) },
                colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
            ) {
                Text("Copy Command")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onNavigateSettings) {
                    Text("Runtimes", color = c.neonAccent)
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = TextSecondary)
                }
            }
        }
    )
}
