package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DeviceTelemetry
import com.example.core.StoredFileItem
import com.example.data.local.GraphicsPreset
import com.example.data.local.JavaRuntimeEntity
import com.example.data.local.LauncherSettings
import com.example.data.local.LauncherThemeMode
import com.example.data.local.LogEntryEntity
import com.example.ui.components.AngkorBrandMark
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LauncherUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    ui: LauncherUiState,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    maxRecommendedRamMb: Int,
    javaRuntimes: List<JavaRuntimeEntity>,
    logs: List<LogEntryEntity>,
    gameRootPath: String,
    formatBytes: (Long) -> String,
    onThemeChange: (LauncherThemeMode) -> Unit,
    onLanguageChange: (String) -> Unit,
    onJavaModeChange: (String) -> Unit,
    onRefreshRuntimes: () -> Unit,
    onDownloadRuntime: (JavaRuntimeEntity) -> Unit,
    onRemoveRuntime: (JavaRuntimeEntity) -> Unit,
    onRamChange: (Int) -> Unit,
    onResolutionChange: (Int) -> Unit,
    onRenderDistanceChange: (Int) -> Unit,
    onMaxFpsChange: (Int) -> Unit,
    onVsyncChange: (Boolean) -> Unit,
    onFullscreenChange: (Boolean) -> Unit,
    onShowFpsChange: (Boolean) -> Unit,
    onGraphicsPresetChange: (GraphicsPreset) -> Unit,
    onRendererChange: (String) -> Unit,
    onDownloadAssetsChange: (Boolean) -> Unit,
    onOpenTouchEditor: () -> Unit,
    onRefreshStorage: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onCloseFolder: () -> Unit,
    onDeleteFile: (StoredFileItem) -> Unit,
    onClearLogs: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    var showLogsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = "Settings & Engine", subtitle = "Appearance, Java runtimes, performance & storage")
        }

        // Appearance Theme Picker
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = c.neonAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("Appearance Theme", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LauncherThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onThemeChange(mode) }
                                .testTag("theme_chip_${mode.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) c.primaryGlow.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.04f),
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) c.neonAccent else c.borderSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(mode.label.substringBefore(" "), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text(mode.label.substringAfter(" "), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Language", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("English", "ខ្មែរ (Khmer)", "Bahasa", "Tiếng Việt", "Español")) { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.primaryGlow,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.04f),
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        // Java Runtime Manager (17 / 21 / 25 + Adoptium API)
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = c.neonAccent)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Java Runtime Manager", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Arch: ${telemetry.deviceAbi} • ${telemetry.androidVersion}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onRefreshRuntimes) {
                        if (ui.isCheckingRuntimes) {
                            CircularProgressIndicator(color = c.neonAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh runtimes", tint = c.neonAccent)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Active Runtime Policy", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("auto" to "Auto", "17" to "Java 17", "21" to "Java 21", "25" to "Java 25").forEach { (key, label) ->
                        FilterChip(
                            selected = settings.selectedJavaMode == key,
                            onClick = { onJavaModeChange(key) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.primaryGlow,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.04f),
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                ui.runtimeStatusMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = c.neonAccent)
                }
                Spacer(Modifier.height(8.dp))
                javaRuntimes.forEach { rt ->
                    Surface(
                        color = Color.White.copy(alpha = 0.04f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (rt.isInstalled) c.success.copy(alpha = 0.4f) else c.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(rt.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    StatusPill(
                                        text = if (rt.isInstalled) "CACHED" else if (rt.isCompatible) "COMPAT" else "N/A",
                                        color = if (rt.isInstalled) c.success else if (rt.isCompatible) c.neonAccent else c.warning
                                    )
                                }
                                Text(
                                    "${rt.releaseName} • ${rt.architecture} • ${if (rt.archiveSize > 0) formatBytes(rt.archiveSize) else "size pending"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (rt.isInstalled) {
                                IconButton(onClick = { onRemoveRuntime(rt) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete runtime", tint = c.danger)
                                }
                            } else {
                                IconButton(
                                    onClick = { onDownloadRuntime(rt) },
                                    enabled = rt.downloadUrl.isNotBlank()
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = "Download runtime", tint = if (rt.downloadUrl.isNotBlank()) c.neonAccent else c.textMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Performance & Graphics Settings
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = c.neonAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("Performance & Graphics", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))

                SliderSettingRow(
                    label = "RAM Allocation",
                    valueText = "${settings.ramAllocationMb} MB (Device ${telemetry.ramTotalMb} MB)",
                    value = settings.ramAllocationMb.toFloat(),
                    range = 512f..maxRecommendedRamMb.coerceAtLeast(1024).toFloat(),
                    step = 256,
                    onValueChange = { onRamChange(it.toInt()) }
                )
                SliderSettingRow(
                    label = "Resolution Scale",
                    valueText = "${settings.resolutionScale}%",
                    value = settings.resolutionScale.toFloat(),
                    range = 50f..100f,
                    step = 5,
                    onValueChange = { onResolutionChange(it.toInt()) }
                )
                SliderSettingRow(
                    label = "Render Distance",
                    valueText = "${settings.renderDistance} chunks",
                    value = settings.renderDistance.toFloat(),
                    range = 2f..24f,
                    step = 1,
                    onValueChange = { onRenderDistanceChange(it.toInt()) }
                )
                SliderSettingRow(
                    label = "Max Frame Rate",
                    valueText = if (settings.maxFps >= 120) "120 FPS (Max)" else "${settings.maxFps} FPS",
                    value = settings.maxFps.toFloat(),
                    range = 30f..120f,
                    step = 10,
                    onValueChange = { onMaxFpsChange(it.toInt()) }
                )

                Spacer(Modifier.height(6.dp))
                Text("Graphics Preset", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.graphicsPreset == preset,
                            onClick = { onGraphicsPresetChange(preset) },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.primaryGlow,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.04f),
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Renderer Backend", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("GL4ES (OpenGL ES 3.x)", "Zink (Vulkan)", "MobileGLUES", "ANGLE")) { backend ->
                        FilterChip(
                            selected = settings.rendererBackend == backend,
                            onClick = { onRendererChange(backend) },
                            label = { Text(backend, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.neonAccent.copy(alpha = 0.24f),
                                selectedLabelColor = c.neonAccent,
                                containerColor = Color.White.copy(alpha = 0.04f),
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                ToggleSettingRow("VSync", "Sync frame pacing to ${telemetry.displayRefreshHz}Hz display", settings.vsyncEnabled, onVsyncChange)
                ToggleSettingRow("Fullscreen Immersive", "Hide system bars during gameplay", settings.fullscreenEnabled, onFullscreenChange)
                ToggleSettingRow("Show Live FPS Counter", "Track real Choreographer frame rate", settings.showFpsCounter, onShowFpsChange)
                ToggleSettingRow("Download All Libraries", "Fetch complete Maven library set on install", settings.downloadAssetsWithVersion, onDownloadAssetsChange)
            }
        }

        // Touch Controls Studio Entry
        item {
            GlassCard(onClick = onOpenTouchEditor, glowingBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.primaryGlow.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Gamepad, contentDescription = null, tint = c.neonAccent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mobile Touch Controls Studio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Drag, resize & tune virtual joystick, jump, sneak, sprint, attack, hotbar & gamepad/keyboard mapping.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Storage Management & App-Private Directory Browser
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = c.neonAccent)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Storage Management", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Free: ${"%.1f".format(telemetry.storageFreeGb)} GB / ${"%.1f".format(telemetry.storageTotalGb)} GB",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onRefreshStorage) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh storage", tint = c.neonAccent)
                    }
                }
                Text(
                    gameRootPath,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont, fontSize = 9.5.sp),
                    color = c.textMuted,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                HorizontalDivider(color = c.borderSubtle, modifier = Modifier.padding(vertical = 6.dp))
                ui.folderStats.forEach { stat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenFolder(stat.name) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.neonAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${stat.name}/", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(stat.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatBytes(stat.sizeBytes), style = MaterialTheme.typography.labelSmall, color = c.neonAccent)
                            Text("${stat.fileCount} files", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                    }
                }
            }
        }

        // Logs & Crash Diagnostics Entry
        item {
            GlassCard(onClick = { showLogsDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = c.warning)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Game Logs & Crash Reports", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${logs.size} diagnostic entries recorded", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    StatusPill(text = "VIEW", color = c.neonAccent)
                }
            }
        }

        // About Angkor Client
        item {
            GlassCard(glowingBorder = true) {
                AngkorBrandMark()
                Spacer(Modifier.height(10.dp))
                Text(
                    "ANGKOR CLIENT v1.0.0 — Original Android Minecraft Java Edition launcher inspired by MojoLauncher with official Mojang Manifest v2, Modrinth API v2, Adoptium OpenJDK runtime lookup, Microsoft OAuth 2.0 device login, and real hardware telemetry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Device: ${telemetry.deviceModel} • ${telemetry.androidVersion}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textMuted
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // Folder File Browser Dialog
    ui.browsingFolder?.let { folderName ->
        AlertDialog(
            onDismissRequest = onCloseFolder,
            containerColor = c.bgSecondary,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("game/$folderName/", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    IconButton(onClick = onCloseFolder) {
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
                    if (ui.folderFiles.isEmpty()) {
                        Text("This folder is empty.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        ui.folderFiles.forEach { file ->
                            Surface(
                                color = Color.White.copy(alpha = 0.04f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (file.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                                        contentDescription = null,
                                        tint = c.neonAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(formatBytes(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    IconButton(onClick = { onDeleteFile(file) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete file", tint = c.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCloseFolder) { Text("Done", color = c.neonAccent) }
            }
        )
    }

    // Logs & Crash Viewer Dialog
    if (showLogsDialog) {
        val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            containerColor = c.bgSecondary,
            title = { Text("Launcher & Engine Logs", style = MaterialTheme.typography.headlineMedium, color = TextPrimary) },
            text = {
                Surface(
                    color = Color(0xFF02060E),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, c.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Text("No logs recorded.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        } else {
                            logs.forEach { entry ->
                                val tint = when (entry.level) {
                                    "ERROR", "CRASH" -> c.danger
                                    "WARN" -> c.warning
                                    "LAUNCH" -> c.success
                                    else -> Color(0xFF9AD8FF)
                                }
                                Text(
                                    "[${fmt.format(Date(entry.timestamp))}] [${entry.level}/${entry.tag}] ${entry.message}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFont, fontSize = 9.5.sp),
                                    color = tint
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val allText = logs.joinToString("\n") {
                            "[${fmt.format(Date(it.timestamp))}] [${it.level}/${it.tag}] ${it.message}"
                        }
                        onCopyText(allText)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
                ) {
                    Text("Copy Logs")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onClearLogs) { Text("Clear", color = c.danger) }
                    TextButton(onClick = { showLogsDialog = false }) { Text("Close", color = TextSecondary) }
                }
            }
        )
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Int,
    onValueChange: (Float) -> Unit
) {
    val c = AngkorTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = c.neonAccent)
        }
        Slider(
            value = value.coerceIn(range),
            onValueChange = { raw ->
                val snapped = (kotlin.math.round(raw / step) * step).coerceIn(range.start, range.endInclusive)
                onValueChange(snapped)
            },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = c.neonAccent,
                activeTrackColor = c.primaryGlow,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
            )
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = AngkorTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = c.primaryGlow, checkedThumbColor = Color.White)
        )
    }
}
