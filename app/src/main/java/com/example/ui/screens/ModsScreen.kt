package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.api.ModrinthHit
import com.example.data.api.ModrinthProject
import com.example.data.api.ModrinthVersion
import com.example.data.local.InstalledModEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LauncherUiState

@Composable
fun ModsScreen(
    ui: LauncherUiState,
    selectedMcVersion: String,
    installedMods: List<InstalledModEntity>,
    formatBytes: (Long) -> String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onTypeTabChange: (String) -> Unit,
    onLoaderChange: (String) -> Unit,
    onToggleMcVersionFilter: (String) -> Unit,
    onSortChange: (String) -> Unit,
    onOpenDetail: (ModrinthHit) -> Unit,
    onCloseDetail: () -> Unit,
    onInstallVersion: (ModrinthProject, ModrinthVersion) -> Unit,
    onToggleInstalledMod: (InstalledModEntity) -> Unit,
    onDeleteInstalledMod: (InstalledModEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AngkorTheme.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Portal Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_mods_banner),
                    contentDescription = "Mods portal artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE6050812), Color(0x88050812), Color(0x44050812))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp)
                ) {
                    StatusPill(text = "MODRINTH API v2", color = c.neonAccent)
                    Spacer(Modifier.height(6.dp))
                    Text("MOD & PACK HUB", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        "Direct install into game/mods, resourcepacks & shaderpacks",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Content Type Tabs
        item {
            val typeTabs = listOf(
                "mod" to "Mods",
                "modpack" to "Modpacks",
                "resourcepack" to "Resource Packs",
                "shader" to "Shaders",
                "installed" to "Installed (${installedMods.size})"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(typeTabs, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = ui.modTypeTab == key,
                        onClick = { onTypeTabChange(key) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.primaryGlow,
                            selectedLabelColor = Color.White,
                            containerColor = c.glassSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("mods_tab_$key")
                    )
                }
            }
        }

        if (ui.modTypeTab == "installed") {
            if (installedMods.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Extension,
                        title = "No mods installed yet",
                        message = "Browse Modrinth Mods, Resource Packs, or Shaders to install files directly into your game folder.",
                        actionLabel = "Browse Mods",
                        onAction = { onTypeTabChange("mod") }
                    )
                }
            } else {
                items(installedMods, key = { it.id }) { mod ->
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = mod.iconUrl,
                                contentDescription = mod.title,
                                contentScale = ContentScale.Crop,
                                error = painterResource(R.drawable.angkor_icon_fg),
                                placeholder = painterResource(R.drawable.angkor_icon_fg),
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${mod.loader.uppercase()} • MC ${mod.mcVersion} • ${formatBytes(mod.fileSize)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.neonAccent,
                                    maxLines = 1
                                )
                                Text(mod.fileName, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Switch(
                                checked = mod.enabled,
                                onCheckedChange = { onToggleInstalledMod(mod) },
                                colors = SwitchDefaults.colors(checkedTrackColor = c.primaryGlow)
                            )
                            IconButton(onClick = { onDeleteInstalledMod(mod) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete mod", tint = c.danger)
                            }
                        }
                    }
                }
            }
        } else {
            // Search Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = ui.modQuery,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search Sodium, Iris, Fabric API…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                            .weight(1f)
                            .testTag("mods_search_input")
                    )
                    Button(
                        onClick = onSearch,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("mods_search_button")
                    ) {
                        Text("Go")
                    }
                }
            }

            // Loader + Sort + Version Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (ui.modTypeTab == "mod" || ui.modTypeTab == "modpack") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("all" to "All Loaders", "fabric" to "Fabric", "forge" to "Forge", "neoforge" to "NeoForge", "quilt" to "Quilt")) { (key, label) ->
                                FilterChip(
                                    selected = ui.modLoaderFilter == key,
                                    onClick = { onLoaderChange(key) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = c.neonAccent.copy(alpha = 0.25f),
                                        selectedLabelColor = c.neonAccent,
                                        containerColor = c.glassSurface,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            val activeVerFilter = ui.modMcVersionFilter.isNotBlank()
                            FilterChip(
                                selected = activeVerFilter,
                                onClick = {
                                    onToggleMcVersionFilter(if (activeVerFilter) "" else selectedMcVersion)
                                },
                                label = {
                                    Text(
                                        if (activeVerFilter) "MC ${ui.modMcVersionFilter} ×" else "Filter MC $selectedMcVersion",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c.success.copy(alpha = 0.22f),
                                    selectedLabelColor = c.success,
                                    containerColor = c.glassSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                        items(listOf("downloads" to "Most Downloads", "follows" to "Popular", "relevance" to "Relevant", "updated" to "Updated")) { (key, label) ->
                            FilterChip(
                                selected = ui.modSortIndex == key,
                                onClick = { onSortChange(key) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = c.primaryGlow.copy(alpha = 0.35f),
                                    selectedLabelColor = Color.White,
                                    containerColor = c.glassSurface,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            if (ui.isSearchingMods) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.neonAccent)
                    }
                }
            } else if (ui.modError != null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Extension,
                        title = "Modrinth Search Failed",
                        message = ui.modError,
                        actionLabel = "Retry",
                        onAction = onSearch
                    )
                }
            } else if (ui.modResults.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Extension,
                        title = "No projects found",
                        message = "Try a broader query or clear the Minecraft version filter."
                    )
                }
            } else {
                item {
                    SectionHeader(
                        title = "Results",
                        subtitle = "${formatCompactCount(ui.modTotalHits.toLong())} projects available on Modrinth"
                    )
                }
                items(ui.modResults, key = { it.projectId }) { hit ->
                    GlassCard(
                        onClick = { onOpenDetail(hit) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            AsyncImage(
                                model = hit.iconUrl,
                                contentDescription = hit.title,
                                contentScale = ContentScale.Crop,
                                error = painterResource(R.drawable.angkor_icon_fg),
                                placeholder = painterResource(R.drawable.angkor_icon_fg),
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    hit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "by ${hit.author}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.neonAccent,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    hit.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(formatCompactCount(hit.downloads), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(formatCompactCount(hit.follows), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }

    // Mod Detail & Version Installer Dialog
    if (ui.isLoadingProjectDetail || ui.selectedProjectDetail != null) {
        AlertDialog(
            onDismissRequest = onCloseDetail,
            containerColor = c.bgSecondary,
            title = {
                val proj = ui.selectedProjectDetail
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (proj != null) {
                        AsyncImage(
                            model = proj.iconUrl,
                            contentDescription = proj.title,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(proj.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${proj.projectType.uppercase()} • ${formatCompactCount(proj.downloads)} downloads",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.neonAccent
                            )
                        }
                    } else {
                        Text("Loading Mod Details…", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                }
            },
            text = {
                if (ui.isLoadingProjectDetail) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.neonAccent)
                    }
                } else {
                    val proj = ui.selectedProjectDetail!!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(proj.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        if (proj.gallery.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(proj.gallery.take(4)) { img ->
                                    AsyncImage(
                                        model = img.url,
                                        contentDescription = img.title ?: proj.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(190.dp)
                                            .height(106.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                        if (proj.loaders.isNotEmpty()) {
                            Text(
                                "Loaders: ${proj.loaders.joinToString(", ") { it.replaceFirstChar { ch -> ch.uppercase() } }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.neonAccent
                            )
                        }
                        HorizontalDivider(color = c.borderSubtle)
                        Text("AVAILABLE RELEASES (SELECT TO INSTALL)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        ui.selectedProjectVersions.take(15).forEach { ver ->
                            val matchesMc = selectedMcVersion.isBlank() || ver.gameVersions.contains(selectedMcVersion)
                            val primaryFile = ver.files.firstOrNull { it.primary } ?: ver.files.firstOrNull()
                            Surface(
                                color = c.glassSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (matchesMc) c.success.copy(alpha = 0.4f) else c.borderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ver.versionNumber.ifBlank { ver.name },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "MC ${ver.gameVersions.take(3).joinToString(", ")} • ${ver.loaders.joinToString("/")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (matchesMc) c.success else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                if (matchesMc) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                                contentDescription = null,
                                                tint = if (matchesMc) c.success else c.warning,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (matchesMc) "Compatible • ${formatBytes(primaryFile?.size ?: 0L)}"
                                                else "Check MC version • ${formatBytes(primaryFile?.size ?: 0L)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (matchesMc) c.success else c.warning
                                            )
                                        }
                                    }
                                    val downloading = ui.isDownloadingModId == ver.id
                                    Button(
                                        onClick = { onInstallVersion(proj, ver) },
                                        enabled = !downloading && ui.isDownloadingModId == null,
                                        colors = ButtonDefaults.buttonColors(containerColor = c.primaryGlow),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        if (downloading) {
                                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                        } else {
                                            Text("Install", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCloseDetail) {
                    Text("Close", color = c.neonAccent)
                }
            }
        )
    }
}
