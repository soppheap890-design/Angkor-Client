package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.api.VersionSummary
import com.example.data.local.InstalledVersionEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LauncherUiState

@Composable
fun VersionsScreen(
    ui: LauncherUiState,
    selectedVersionId: String,
    installedVersions: List<InstalledVersionEntity>,
    formatBytes: (Long) -> String,
    onRefreshManifest: () -> Unit,
    onFilterTabChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectVersion: (String) -> Unit,
    onInstallVersion: (VersionSummary) -> Unit,
    onDeleteVersion: (String) -> Unit,
    onInspectMetadata: (VersionSummary) -> Unit,
    onDismissMetadata: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors
    val installedMap = remember(installedVersions) { installedVersions.associateBy { it.id } }

    val filteredVersions = remember(ui.manifest, ui.versionFilterTab, ui.versionSearch, installedMap) {
        val list = ui.manifest?.versions.orEmpty()
        list.filter { v ->
            val tabMatch = when (ui.versionFilterTab) {
                "installed" -> installedMap.containsKey(v.id)
                "release" -> v.type == "release"
                "snapshot" -> v.type == "snapshot"
                "old" -> v.type == "old_beta" || v.type == "old_alpha"
                else -> true
            }
            val searchMatch = ui.versionSearch.isBlank() || v.id.contains(ui.versionSearch.trim(), ignoreCase = true)
            tabMatch && searchMatch
        }.take(160) // Smooth scrolling over all versions (search reaches all 1,000+)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Version Manager",
                subtitle = ui.manifest?.let {
                    "${it.versions.size} official Mojang builds • Latest ${it.latest.release}"
                } ?: "Official Mojang version manifest v2",
                trailing = {
                    IconButton(onClick = onRefreshManifest, modifier = Modifier.testTag("versions_refresh_btn")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh manifest", tint = c.neonAccent)
                    }
                }
            )
        }

        // Highlight Cards: Latest Release & Latest Snapshot
        ui.manifest?.let { manifest ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HighlightVersionCard(
                        badge = "LATEST RELEASE",
                        versionId = manifest.latest.release,
                        accent = c.success,
                        isSelected = selectedVersionId == manifest.latest.release,
                        isInstalled = installedMap.containsKey(manifest.latest.release),
                        onClick = { onSelectVersion(manifest.latest.release) },
                        modifier = Modifier.weight(1f)
                    )
                    HighlightVersionCard(
                        badge = "LATEST SNAPSHOT",
                        versionId = manifest.latest.snapshot,
                        accent = c.neonAccent,
                        isSelected = selectedVersionId == manifest.latest.snapshot,
                        isInstalled = installedMap.containsKey(manifest.latest.snapshot),
                        onClick = { onSelectVersion(manifest.latest.snapshot) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = ui.versionSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search any Minecraft version (e.g. 1.21.4, 1.12.2, b1.7.3)…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = c.neonAccent) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.neonAccent,
                    unfocusedBorderColor = c.borderSubtle,
                    focusedContainerColor = c.glassSurface,
                    unfocusedContainerColor = c.glassSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("versions_search_input")
            )
        }

        // Filter Chips
        item {
            val tabs = listOf(
                "release" to "Releases",
                "snapshot" to "Snapshots",
                "old" to "Old Beta/Alpha",
                "installed" to "Installed (${installedVersions.size})",
                "all" to "All"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = ui.versionFilterTab == key,
                        onClick = { onFilterTabChange(key) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.primaryGlow,
                            selectedLabelColor = Color.White,
                            containerColor = c.glassSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("version_tab_$key")
                    )
                }
            }
        }

        if (ui.isLoadingManifest && ui.manifest == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.neonAccent)
                }
            }
        } else if (ui.manifestError != null && ui.manifest == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Layers,
                    title = "Manifest Unavailable",
                    message = ui.manifestError,
                    actionLabel = "Retry",
                    onAction = onRefreshManifest
                )
            }
        } else if (filteredVersions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Layers,
                    title = "No matching versions",
                    message = "Try clearing your search or switching tabs."
                )
            }
        } else {
            items(filteredVersions, key = { it.id }) { summary ->
                val installed = installedMap[summary.id]
                val isSelected = selectedVersionId == summary.id
                val isInstalling = ui.isInstallingVersionId == summary.id
                GlassCard(
                    glowingBorder = isSelected,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(13.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    summary.id,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                StatusPill(
                                    text = summary.type.replace("_", " ").uppercase(),
                                    color = when (summary.type) {
                                        "release" -> c.success
                                        "snapshot" -> c.neonAccent
                                        else -> c.warning
                                    }
                                )
                                if (isSelected) {
                                    StatusPill(text = "ACTIVE", color = c.primaryGlow, icon = Icons.Rounded.CheckCircle)
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (installed != null) {
                                    "Installed • ${formatBytes(installed.clientJarSize)} • Java ${installed.javaMajorVersion}+ • ${installed.librariesDownloaded}/${installed.librariesCount} libs"
                                } else {
                                    "Released ${summary.releaseTime.take(10)} • SHA1 ${summary.sha1.take(8)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { onInspectMetadata(summary) }) {
                            Icon(Icons.Rounded.Info, contentDescription = "Version metadata", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSelectVersion(summary.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isSelected) "Selected" else "Select", color = if (isSelected) c.neonAccent else TextPrimary)
                        }
                        Button(
                            onClick = { onInstallVersion(summary) },
                            enabled = !isInstalling && ui.isInstallingVersionId == null,
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow)
                        ) {
                            if (isInstalling) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Installing…")
                            } else {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (installed != null) "Update" else "Install")
                            }
                        }
                        if (installed != null) {
                            IconButton(onClick = { onDeleteVersion(summary.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete version", tint = c.danger)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    // Metadata Detail Dialog
    ui.selectedMetadataPreview?.let { meta ->
        AlertDialog(
            onDismissRequest = onDismissMetadata,
            containerColor = c.bgSecondary,
            title = {
                Text("Minecraft ${meta.id} Metadata", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaLine("Type", meta.type.uppercase())
                    MetaLine("Main Class", meta.mainClass)
                    MetaLine("Required Java", "Java ${meta.javaVersion?.majorVersion ?: 8}+")
                    MetaLine("Client JAR Size", formatBytes(meta.downloads?.client?.size ?: 0L))
                    MetaLine("Client SHA-1", meta.downloads?.client?.sha1?.take(16).orEmpty() + "…")
                    MetaLine("Asset Index", "${meta.assetIndex?.id ?: meta.assets} (${formatBytes(meta.assetIndex?.totalSize ?: 0L)} total assets)")
                    MetaLine("Libraries Declared", "${meta.libraries.size} entries")
                    MetaLine("Release Date", meta.releaseTime.take(19).replace("T", " "))
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissMetadata) {
                    Text("Close", color = c.neonAccent)
                }
            }
        )
    }
}

@Composable
private fun HighlightVersionCard(
    badge: String,
    versionId: String,
    accent: Color,
    isSelected: Boolean,
    isInstalled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        glowingBorder = isSelected,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(badge, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        Text(
            versionId,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            if (isInstalled) "Installed locally" else "Tap to select",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}
