package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AngkorBackdrop
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TouchControlsEditorScreen
import com.example.ui.screens.VersionsScreen
import com.example.ui.theme.AngkorClientTheme
import com.example.ui.theme.AngkorTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LauncherViewModel

enum class AngkorTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    VERSIONS("versions", "Versions", Icons.Rounded.Layers, Icons.Outlined.Layers),
    MODS("mods", "Mods", Icons.Rounded.Extension, Icons.Outlined.Extension),
    ACCOUNTS("accounts", "Accounts", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AngkorClientApp(viewModel = viewModel)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        viewModel.onHardwareKeyEvent(event)
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        viewModel.onHardwareMotionEvent(event)
        return super.dispatchGenericMotionEvent(event)
    }
}

@Composable
private fun AngkorClientApp(viewModel: LauncherViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val downloads by viewModel.downloadTasks.collectAsStateWithLifecycle()
    val installedVersions by viewModel.installedVersions.collectAsStateWithLifecycle()
    val installedMods by viewModel.installedMods.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val javaRuntimes by viewModel.javaRuntimes.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val touchButtons by viewModel.touchButtons.collectAsStateWithLifecycle()

    val activeAccount = accounts.firstOrNull { it.isActive } ?: accounts.firstOrNull()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(AngkorTab.HOME) }
    var showTouchEditor by rememberSaveable { mutableStateOf(false) }

    val copyToClipboard: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Angkor Client", text))
        viewModel.showBanner("Copied to clipboard.")
    }

    LaunchedEffect(ui.bannerMessage) {
        val msg = ui.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    AngkorClientTheme(themeMode = settings.themeMode) {
        val c = AngkorTheme.colors
        AngkorBackdrop(modifier = Modifier.fillMaxSize()) {
            if (showTouchEditor) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    TouchControlsEditorScreen(
                        buttons = touchButtons,
                        settings = settings,
                        detectedKeyboards = ui.detectedKeyboards,
                        detectedControllers = ui.detectedControllers,
                        lastInputEvent = ui.lastInputEvent,
                        onScanDevices = viewModel::scanConnectedInputDevices,
                        onSaveButton = viewModel::saveTouchButton,
                        onResetLayout = viewModel::resetTouchLayout,
                        onToggleControlsEnabled = viewModel::updateTouchEnabled,
                        onSensitivityChange = viewModel::updateTouchSensitivity,
                        onBack = { showTouchEditor = false }
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = if (ui.isBannerError) c.danger else c.elevatedSurface,
                                    contentColor = TextPrimary
                                )
                            }
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = c.bgSecondary.copy(alpha = 0.96f),
                                    contentColor = TextPrimary,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    AngkorTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = c.neonAccent,
                                                selectedTextColor = c.neonAccent,
                                                indicatorColor = c.primaryGlow.copy(alpha = 0.25f),
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = c.bgSecondary.copy(alpha = 0.92f),
                                    contentColor = TextPrimary
                                ) {
                                    AngkorTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = c.neonAccent,
                                                selectedTextColor = c.neonAccent,
                                                indicatorColor = c.primaryGlow.copy(alpha = 0.25f),
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary
                                            ),
                                            modifier = Modifier.testTag("rail_${tab.route}")
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
                                    when (currentTab) {
                                        AngkorTab.HOME -> HomeScreen(
                                            ui = ui,
                                            settings = settings,
                                            telemetry = telemetry,
                                            installedVersions = installedVersions,
                                            installedModsCount = installedMods.size,
                                            activeAccount = activeAccount,
                                            downloads = downloads,
                                            formatBytes = viewModel.storage::formatBytes,
                                            onNavigateVersions = { currentTab = AngkorTab.VERSIONS },
                                            onNavigateMods = { currentTab = AngkorTab.MODS },
                                            onNavigateAccounts = { currentTab = AngkorTab.ACCOUNTS },
                                            onNavigateSettings = { currentTab = AngkorTab.SETTINGS },
                                            onOpenTouchEditor = { showTouchEditor = true },
                                            onPlayClick = viewModel::prepareAndInspectLaunch,
                                            onInstallSelectedFromManifest = {
                                                val id = settings.selectedVersionId.ifBlank { ui.manifest?.latest?.release.orEmpty() }
                                                val summary = ui.manifest?.versions?.firstOrNull { it.id == id }
                                                if (summary != null) viewModel.installMinecraftVersion(summary)
                                                else viewModel.showBanner("Refresh the Mojang version list first.", isError = true)
                                            },
                                            onDismissLaunchPlan = viewModel::dismissLaunchPlan,
                                            onCancelDownload = viewModel::cancelDownload,
                                            onClearCompletedDownloads = viewModel::clearCompletedDownloads,
                                            onRefreshNews = viewModel::refreshPatchNotes,
                                            onCopyText = copyToClipboard
                                        )

                                        AngkorTab.VERSIONS -> VersionsScreen(
                                            ui = ui,
                                            selectedVersionId = settings.selectedVersionId,
                                            installedVersions = installedVersions,
                                            formatBytes = viewModel.storage::formatBytes,
                                            onRefreshManifest = viewModel::refreshManifest,
                                            onFilterTabChange = viewModel::setVersionFilterTab,
                                            onSearchChange = viewModel::setVersionSearch,
                                            onSelectVersion = viewModel::selectVersion,
                                            onInstallVersion = { viewModel.installMinecraftVersion(it) },
                                            onDeleteVersion = viewModel::deleteInstalledVersion,
                                            onInspectMetadata = viewModel::inspectVersionMetadata,
                                            onDismissMetadata = viewModel::clearVersionMetadataPreview
                                        )

                                        AngkorTab.MODS -> ModsScreen(
                                            ui = ui,
                                            selectedMcVersion = settings.selectedVersionId.ifBlank { ui.manifest?.latest?.release.orEmpty() },
                                            installedMods = installedMods,
                                            formatBytes = viewModel.storage::formatBytes,
                                            onQueryChange = viewModel::setModQuery,
                                            onSearch = viewModel::searchModrinth,
                                            onTypeTabChange = viewModel::setModTypeTab,
                                            onLoaderChange = viewModel::setModLoaderFilter,
                                            onToggleMcVersionFilter = viewModel::setModMcVersionFilter,
                                            onSortChange = viewModel::setModSortIndex,
                                            onOpenDetail = viewModel::openModDetail,
                                            onCloseDetail = viewModel::closeModDetail,
                                            onInstallVersion = viewModel::installModrinthVersion,
                                            onToggleInstalledMod = viewModel::toggleInstalledMod,
                                            onDeleteInstalledMod = viewModel::deleteInstalledMod
                                        )

                                        AngkorTab.ACCOUNTS -> AccountsScreen(
                                            ui = ui,
                                            accounts = accounts,
                                            configuredMsClientId = settings.microsoftClientId,
                                            onStartMicrosoftLogin = viewModel::startMicrosoftDeviceLogin,
                                            onCancelMicrosoftLogin = viewModel::cancelMicrosoftLogin,
                                            onAddOfflineAccount = viewModel::addOfflineAccount,
                                            onSwitchAccount = viewModel::switchAccount,
                                            onDeleteAccount = viewModel::deleteAccount,
                                            onCopyCode = copyToClipboard
                                        )

                                        AngkorTab.SETTINGS -> SettingsScreen(
                                            ui = ui,
                                            settings = settings,
                                            telemetry = telemetry,
                                            maxRecommendedRamMb = viewModel.telemetryMonitor.recommendedMaxAllocationMb(),
                                            javaRuntimes = javaRuntimes,
                                            logs = logs,
                                            gameRootPath = viewModel.storage.gameRoot.absolutePath,
                                            formatBytes = viewModel.storage::formatBytes,
                                            onThemeChange = viewModel::updateTheme,
                                            onLanguageChange = viewModel::updateLanguage,
                                            onJavaModeChange = viewModel::updateJavaMode,
                                            onRefreshRuntimes = viewModel::refreshRuntimeCatalogFromAdoptium,
                                            onDownloadRuntime = viewModel::downloadRuntimeArchive,
                                            onRemoveRuntime = viewModel::removeRuntimeArchive,
                                            onRamChange = viewModel::updateRamMb,
                                            onResolutionChange = viewModel::updateResolutionScale,
                                            onRenderDistanceChange = viewModel::updateRenderDistance,
                                            onMaxFpsChange = viewModel::updateMaxFps,
                                            onVsyncChange = viewModel::updateVsync,
                                            onFullscreenChange = viewModel::updateFullscreen,
                                            onShowFpsChange = viewModel::updateShowFps,
                                            onGraphicsPresetChange = viewModel::updateGraphicsPreset,
                                            onRendererChange = viewModel::updateRendererBackend,
                                            onDownloadAssetsChange = viewModel::updateDownloadAssets,
                                            onOpenTouchEditor = { showTouchEditor = true },
                                            onRefreshStorage = viewModel::refreshStorageStats,
                                            onOpenFolder = viewModel::openFolder,
                                            onCloseFolder = viewModel::closeFolderBrowser,
                                            onDeleteFile = viewModel::deleteStoredFile,
                                            onClearLogs = viewModel::clearLogs,
                                            onCopyText = copyToClipboard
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
}
