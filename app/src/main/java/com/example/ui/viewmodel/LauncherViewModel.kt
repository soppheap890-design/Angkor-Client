package com.example.ui.viewmodel

import android.app.Application
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AngkorApplication
import com.example.core.DeviceTelemetry
import com.example.core.DownloadTask
import com.example.core.LaunchPlan
import com.example.core.StorageFolderStat
import com.example.core.StoredFileItem
import com.example.data.api.ModrinthHit
import com.example.data.api.ModrinthProject
import com.example.data.api.ModrinthVersion
import com.example.data.api.MojangManifest
import com.example.data.api.MsAuthStep
import com.example.data.api.PatchNoteEntry
import com.example.data.api.VersionMetadata
import com.example.data.api.VersionSummary
import com.example.data.local.AccountEntity
import com.example.data.local.GraphicsPreset
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstalledVersionEntity
import com.example.data.local.JavaRuntimeEntity
import com.example.data.local.LauncherSettings
import com.example.data.local.LauncherThemeMode
import com.example.data.local.LogEntryEntity
import com.example.data.local.TouchButtonEntity
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InputEventRecord(
    val source: String,
    val label: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LauncherUiState(
    val isLoadingManifest: Boolean = false,
    val manifestError: String? = null,
    val manifest: MojangManifest? = null,
    val patchNotes: List<PatchNoteEntry> = emptyList(),
    val isLoadingNews: Boolean = false,
    val versionFilterTab: String = "release", // all, release, snapshot, old
    val versionSearch: String = "",
    val selectedMetadataPreview: VersionMetadata? = null,
    val isFetchingMetadata: Boolean = false,
    val isInstallingVersionId: String? = null,

    // Modrinth state
    val modQuery: String = "",
    val modTypeTab: String = "mod", // mod, modpack, resourcepack, shader, installed
    val modLoaderFilter: String = "fabric", // all, fabric, forge, neoforge, quilt
    val modMcVersionFilter: String = "",
    val modSortIndex: String = "downloads", // relevance, downloads, follows, updated
    val modResults: List<ModrinthHit> = emptyList(),
    val modTotalHits: Int = 0,
    val isSearchingMods: Boolean = false,
    val modError: String? = null,
    val selectedProjectDetail: ModrinthProject? = null,
    val selectedProjectVersions: List<ModrinthVersion> = emptyList(),
    val isLoadingProjectDetail: Boolean = false,
    val isDownloadingModId: String? = null,

    // Microsoft OAuth flow
    val msAuthStep: MsAuthStep? = null,
    val isAuthenticating: Boolean = false,

    // Java Runtime lookup
    val isCheckingRuntimes: Boolean = false,
    val runtimeStatusMessage: String? = null,

    // Storage browser
    val folderStats: List<StorageFolderStat> = emptyList(),
    val browsingFolder: String? = null,
    val folderFiles: List<StoredFileItem> = emptyList(),

    // Launch plan & inspector
    val activeLaunchPlan: LaunchPlan? = null,
    val isPreparingLaunch: Boolean = false,

    // Transient UI toast/banner
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,

    // Hardware input detection
    val lastInputEvent: InputEventRecord? = null,
    val detectedKeyboards: Int = 0,
    val detectedControllers: Int = 0
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AngkorApplication).container
    val storage = container.storage
    val telemetryMonitor = container.telemetry

    private val _ui = MutableStateFlow(LauncherUiState())
    val ui: StateFlow<LauncherUiState> = _ui.asStateFlow()

    val settings: StateFlow<LauncherSettings> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val telemetry: StateFlow<DeviceTelemetry> = container.telemetry.telemetry
        .stateIn(viewModelScope, SharingStarted.Eagerly, container.telemetry.telemetry.value)

    val downloadTasks: StateFlow<List<DownloadTask>> = container.downloadManager.tasks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val installedVersions: StateFlow<List<InstalledVersionEntity>> =
        container.dao.observeInstalledVersions()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val installedMods: StateFlow<List<InstalledModEntity>> =
        container.dao.observeInstalledMods()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val accounts: StateFlow<List<AccountEntity>> =
        container.dao.observeAccounts()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val javaRuntimes: StateFlow<List<JavaRuntimeEntity>> =
        container.dao.observeRuntimes()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val logs: StateFlow<List<LogEntryEntity>> =
        container.dao.observeLogs()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val touchButtons: StateFlow<List<TouchButtonEntity>> =
        container.dao.observeTouchButtons()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var authPollJob: Job? = null

    init {
        viewModelScope.launch {
            seedDefaultsIfNeeded()
            refreshManifest()
            refreshPatchNotes()
            refreshStorageStats()
            searchModrinth()
            refreshRuntimeCatalogFromAdoptium()
        }
    }

    private suspend fun seedDefaultsIfNeeded() {
        if (container.dao.countTouchButtons() == 0) {
            container.dao.upsertTouchButtons(container.launchEngine.defaultTouchButtons())
        }
        val existingRuntimes = container.dao.observeRuntimes().first()
        if (existingRuntimes.isEmpty()) {
            val arch = container.telemetry.telemetry.value.deviceAbi
            val defaults = listOf(17, 21, 25).map { major ->
                JavaRuntimeEntity(
                    majorVersion = major,
                    displayName = "Temurin OpenJDK $major",
                    releaseName = "Not checked yet",
                    architecture = mapAbiToAdoptiumArch(arch),
                    archiveName = "jre-$major-linux-${mapAbiToAdoptiumArch(arch)}.tar.gz",
                    archiveSize = 0L,
                    downloadUrl = "",
                    localPath = File(storage.runtimesDir, "java$major").absolutePath,
                    isInstalled = false,
                    isCompatible = isArchSupportedForJvm(arch)
                )
            }
            defaults.forEach { container.dao.upsertRuntime(it) }
        }
        logInfo("BOOT", "ANGKOR CLIENT initialized. Game root: ${storage.gameRoot.absolutePath}")
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _ui.update { it.copy(bannerMessage = message, isBannerError = isError) }
    }

    fun dismissBanner() {
        _ui.update { it.copy(bannerMessage = null) }
    }

    // --- Logging ---
    fun log(level: String, tag: String, message: String) {
        viewModelScope.launch {
            val entry = LogEntryEntity(level = level, tag = tag, message = message)
            container.dao.insertLog(entry)
            val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.timestamp))
            storage.writeLogToFile("[$ts] [$level/$tag] $message")
        }
    }

    private fun logInfo(tag: String, msg: String) = log("INFO", tag, msg)
    private fun logWarn(tag: String, msg: String) = log("WARN", tag, msg)
    private fun logError(tag: String, msg: String) = log("ERROR", tag, msg)

    fun clearLogs() {
        viewModelScope.launch {
            container.dao.clearLogs()
            logInfo("LOGS", "Cleared launcher log buffer.")
        }
    }

    // --- Mojang Manifest & Patch Notes ---
    fun refreshManifest() {
        viewModelScope.launch {
            _ui.update { it.copy(isLoadingManifest = true, manifestError = null) }
            try {
                val manifest = container.mojangApi.getVersionManifest()
                _ui.update {
                    it.copy(
                        isLoadingManifest = false,
                        manifest = manifest
                    )
                }
                if (settings.value.selectedVersionId.isBlank() && manifest.latest.release.isNotBlank()) {
                    container.preferences.updateSelectedVersion(manifest.latest.release)
                }
                logInfo(
                    "MOJANG",
                    "Loaded ${manifest.versions.size} versions (latest release: ${manifest.latest.release}, snapshot: ${manifest.latest.snapshot})."
                )
            } catch (e: Exception) {
                val msg = e.message ?: "Failed to fetch Mojang version manifest"
                _ui.update { it.copy(isLoadingManifest = false, manifestError = msg) }
                logError("MOJANG", msg)
            }
        }
    }

    fun refreshPatchNotes() {
        viewModelScope.launch {
            _ui.update { it.copy(isLoadingNews = true) }
            try {
                val res = container.mojangApi.getJavaPatchNotes()
                _ui.update {
                    it.copy(
                        isLoadingNews = false,
                        patchNotes = res.entries.take(15)
                    )
                }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoadingNews = false) }
                logWarn("NEWS", "Could not fetch Mojang patch notes: ${e.message}")
            }
        }
    }

    fun setVersionFilterTab(tab: String) {
        _ui.update { it.copy(versionFilterTab = tab) }
    }

    fun setVersionSearch(query: String) {
        _ui.update { it.copy(versionSearch = query) }
    }

    fun selectVersion(versionId: String) {
        viewModelScope.launch {
            container.preferences.updateSelectedVersion(versionId)
            _ui.update { it.copy(modMcVersionFilter = versionId) }
            showBanner("Selected Minecraft $versionId")
            logInfo("VERSION", "Active version switched to $versionId")
        }
    }

    fun inspectVersionMetadata(summary: VersionSummary) {
        viewModelScope.launch {
            _ui.update { it.copy(isFetchingMetadata = true) }
            try {
                val meta = container.mojangApi.getVersionMetadata(summary.url)
                _ui.update { it.copy(isFetchingMetadata = false, selectedMetadataPreview = meta) }
            } catch (e: Exception) {
                _ui.update { it.copy(isFetchingMetadata = false) }
                showBanner("Metadata error: ${e.message}", isError = true)
                logError("VERSION", "Failed fetching metadata for ${summary.id}: ${e.message}")
            }
        }
    }

    fun clearVersionMetadataPreview() {
        _ui.update { it.copy(selectedMetadataPreview = null) }
    }

    fun installMinecraftVersion(summary: VersionSummary, downloadCoreLibraries: Boolean = true) {
        viewModelScope.launch {
            _ui.update { it.copy(isInstallingVersionId = summary.id) }
            logInfo("INSTALL", "Starting install pipeline for Minecraft ${summary.id}…")
            try {
                val metadata = container.mojangApi.getVersionMetadata(summary.url)
                val vDir = storage.versionDir(summary.id)

                // Save metadata JSON locally
                withContext(Dispatchers.IO) {
                    val jsonString = container.moshi.adapter(VersionMetadata::class.java).toJson(metadata)
                    File(vDir, "${summary.id}.json").writeText(jsonString)
                }

                // Download official client JAR
                val clientArtifact = metadata.downloads?.client
                    ?: error("Mojang metadata for ${summary.id} has no client JAR URL")
                val clientFile = File(vDir, "${summary.id}.jar")
                val clientRes = container.downloadManager.downloadFile(
                    title = "Minecraft ${summary.id} Client",
                    subtitle = "Official Mojang client.jar",
                    url = clientArtifact.url,
                    destinationFile = clientFile,
                    expectedSha1 = clientArtifact.sha1.ifBlank { null },
                    knownSize = clientArtifact.size
                )
                clientRes.getOrThrow()

                // Download Asset Index JSON
                var assetIndexCount = 0
                val assetRef = metadata.assetIndex
                if (assetRef != null && assetRef.url.isNotBlank()) {
                    val indexFile = File(storage.assetIndexesDir, "${assetRef.id}.json")
                    val idxRes = container.downloadManager.downloadFile(
                        title = "Asset Index ${assetRef.id}",
                        subtitle = "Index metadata for sounds/textures",
                        url = assetRef.url,
                        destinationFile = indexFile,
                        expectedSha1 = assetRef.sha1.ifBlank { null },
                        knownSize = assetRef.size
                    )
                    idxRes.getOrNull()?.let { f ->
                        runCatching {
                            val parsedIdx = container.moshi.adapter(
                                com.example.data.api.AssetIndexJson::class.java
                            ).fromJson(f.readText())
                            assetIndexCount = parsedIdx?.objects?.size ?: 0
                        }
                    }
                }

                // Download compatible libraries (first batch of core Maven JARs or all if small)
                val applicableLibs = metadata.libraries.filter {
                    container.launchEngine.evaluateLibraryRules(it)
                }
                var downloadedLibs = 0
                if (downloadCoreLibraries) {
                    val libTargets = applicableLibs.mapNotNull { lib ->
                        val art = lib.downloads?.artifact
                        if (art != null && art.url.isNotBlank()) {
                            val relPath = art.path ?: container.launchEngine.mavenCoordinateToPath(lib.name)
                            Triple(lib.name, art, File(storage.librariesDir, relPath))
                        } else null
                    }
                    // Download up to 16 critical libraries automatically during initial install so mobile bandwidth stays respectful
                    // Users can trigger full verification/sync anytime.
                    val cap = if (settings.value.downloadAssetsWithVersion) libTargets.size else libTargets.size.coerceAtMost(12)
                    libTargets.take(cap).forEach { (name, art, target) ->
                        val r = container.downloadManager.downloadFile(
                            title = name.substringAfter(":").substringBefore(":"),
                            subtitle = "Library • ${summary.id}",
                            url = art.url,
                            destinationFile = target,
                            expectedSha1 = art.sha1.ifBlank { null },
                            knownSize = art.size
                        )
                        if (r.isSuccess) downloadedLibs++
                    }
                }

                val javaReq = container.launchEngine.detectRequiredJava(metadata)
                container.dao.upsertVersion(
                    InstalledVersionEntity(
                        id = summary.id,
                        type = summary.type,
                        releaseTime = summary.releaseTime,
                        manifestUrl = summary.url,
                        sha1 = clientArtifact.sha1,
                        javaMajorVersion = javaReq,
                        mainClass = metadata.mainClass,
                        clientJarPath = clientFile.absolutePath,
                        clientJarSize = clientFile.length(),
                        librariesCount = applicableLibs.size,
                        librariesDownloaded = downloadedLibs,
                        assetsIndexId = assetRef?.id ?: metadata.assets,
                        assetsCount = assetIndexCount,
                        assetsDownloaded = 0,
                        status = if (downloadedLibs >= applicableLibs.size) "FULL_READY" else "CLIENT_READY"
                    )
                )
                container.preferences.updateSelectedVersion(summary.id)
                refreshStorageStats()
                showBanner("Installed Minecraft ${summary.id} ($downloadedLibs/${applicableLibs.size} libs)")
                logInfo(
                    "INSTALL",
                    "Completed Minecraft ${summary.id} install: client=${storage.formatBytes(clientFile.length())}, libs=$downloadedLibs/${applicableLibs.size}, java=$javaReq+"
                )
            } catch (e: Exception) {
                val msg = e.message ?: "Failed installing ${summary.id}"
                showBanner("Install error: $msg", isError = true)
                logError("INSTALL", "Minecraft ${summary.id} failed: $msg")
            } finally {
                _ui.update { it.copy(isInstallingVersionId = null) }
            }
        }
    }

    fun deleteInstalledVersion(versionId: String) {
        viewModelScope.launch {
            storage.deleteVersionFiles(versionId)
            container.dao.deleteVersion(versionId)
            refreshStorageStats()
            showBanner("Deleted Minecraft $versionId")
            logInfo("VERSION", "Deleted installed version $versionId")
        }
    }

    // --- Launch Engine ---
    fun prepareAndInspectLaunch() {
        viewModelScope.launch {
            val selectedId = settings.value.selectedVersionId
            if (selectedId.isBlank()) {
                showBanner("Select a Minecraft version first.", isError = true)
                return@launch
            }
            _ui.update { it.copy(isPreparingLaunch = true) }
            try {
                val summary = _ui.value.manifest?.versions?.firstOrNull { it.id == selectedId }
                val localMetaFile = File(storage.versionDir(selectedId), "$selectedId.json")
                val metadata = withContext(Dispatchers.IO) {
                    if (localMetaFile.exists()) {
                        container.moshi.adapter(VersionMetadata::class.java)
                            .fromJson(localMetaFile.readText())
                    } else null
                } ?: if (summary != null) {
                    container.mojangApi.getVersionMetadata(summary.url)
                } else {
                    error("Metadata unavailable for $selectedId. Refresh Versions list.")
                }

                val assetId = metadata.assetIndex?.id ?: metadata.assets
                val idxFile = File(storage.assetIndexesDir, "$assetId.json")
                val assetIdx = withContext(Dispatchers.IO) {
                    if (idxFile.exists()) {
                        runCatching {
                            container.moshi.adapter(com.example.data.api.AssetIndexJson::class.java)
                                .fromJson(idxFile.readText())
                        }.getOrNull()
                    } else null
                }

                val activeAccount = accounts.value.firstOrNull { it.isActive } ?: accounts.value.firstOrNull()
                val installedRtVersions = javaRuntimes.value.filter { it.isInstalled }.map { it.majorVersion }.toSet()

                val plan = container.launchEngine.buildLaunchPlan(
                    metadata = metadata,
                    settings = settings.value,
                    account = activeAccount,
                    installedRuntimeVersions = installedRtVersions,
                    assetIndex = assetIdx
                )
                _ui.update { it.copy(activeLaunchPlan = plan, isPreparingLaunch = false) }
                log(
                    if (plan.javaCompatible) "LAUNCH" else "WARN",
                    "ENGINE",
                    "Generated launch plan for MC ${plan.versionId} | Java ${plan.selectedJavaVersion} (req ${plan.requiredJavaVersion}+) | Libs ${plan.downloadedLibraries}/${plan.totalLibraries} | Classpath ${plan.classpathEntries.size}"
                )
            } catch (e: Exception) {
                _ui.update { it.copy(isPreparingLaunch = false) }
                showBanner("Launch prep failed: ${e.message}", isError = true)
                logError("ENGINE", "Launch prep error: ${e.message}")
            }
        }
    }

    fun dismissLaunchPlan() {
        _ui.update { it.copy(activeLaunchPlan = null) }
    }

    // --- Modrinth API v2 ---
    fun setModQuery(q: String) {
        _ui.update { it.copy(modQuery = q) }
    }

    fun setModTypeTab(type: String) {
        _ui.update { it.copy(modTypeTab = type) }
        if (type != "installed") searchModrinth()
    }

    fun setModLoaderFilter(loader: String) {
        _ui.update { it.copy(modLoaderFilter = loader) }
        viewModelScope.launch { container.preferences.updateSelectedLoader(loader) }
        searchModrinth()
    }

    fun setModMcVersionFilter(ver: String) {
        _ui.update { it.copy(modMcVersionFilter = ver) }
        searchModrinth()
    }

    fun setModSortIndex(sort: String) {
        _ui.update { it.copy(modSortIndex = sort) }
        searchModrinth()
    }

    fun searchModrinth() {
        val state = _ui.value
        if (state.modTypeTab == "installed") return
        viewModelScope.launch {
            _ui.update { it.copy(isSearchingMods = true, modError = null) }
            try {
                val facetsArray = JSONArray()
                // Project type facet
                facetsArray.put(JSONArray().put("project_type:${state.modTypeTab}"))
                // Mod loader facet (only applies to mods & modpacks)
                if ((state.modTypeTab == "mod" || state.modTypeTab == "modpack") &&
                    state.modLoaderFilter != "all"
                ) {
                    facetsArray.put(JSONArray().put("categories:${state.modLoaderFilter}"))
                }
                // Optional MC version facet
                if (state.modMcVersionFilter.isNotBlank()) {
                    facetsArray.put(JSONArray().put("versions:${state.modMcVersionFilter}"))
                }

                val res = container.modrinthApi.searchProjects(
                    query = state.modQuery.trim(),
                    facets = facetsArray.toString(),
                    index = state.modSortIndex,
                    limit = 24
                )
                _ui.update {
                    it.copy(
                        isSearchingMods = false,
                        modResults = res.hits,
                        modTotalHits = res.totalHits
                    )
                }
            } catch (e: Exception) {
                val msg = e.message ?: "Modrinth search error"
                _ui.update { it.copy(isSearchingMods = false, modError = msg) }
                logError("MODRINTH", msg)
            }
        }
    }

    fun openModDetail(hit: ModrinthHit) {
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    isLoadingProjectDetail = true,
                    selectedProjectDetail = null,
                    selectedProjectVersions = emptyList()
                )
            }
            try {
                val proj = container.modrinthApi.getProject(hit.projectId)
                val versions = container.modrinthApi.getProjectVersions(
                    idOrSlug = hit.projectId,
                    loaders = null,
                    gameVersions = null
                )
                _ui.update {
                    it.copy(
                        isLoadingProjectDetail = false,
                        selectedProjectDetail = proj,
                        selectedProjectVersions = versions.take(30)
                    )
                }
            } catch (e: Exception) {
                _ui.update { it.copy(isLoadingProjectDetail = false) }
                showBanner("Failed loading mod details: ${e.message}", isError = true)
            }
        }
    }

    fun closeModDetail() {
        _ui.update {
            it.copy(
                selectedProjectDetail = null,
                selectedProjectVersions = emptyList()
            )
        }
    }

    fun installModrinthVersion(project: ModrinthProject, version: ModrinthVersion) {
        viewModelScope.launch {
            val file = version.files.firstOrNull { it.primary } ?: version.files.firstOrNull()
            if (file == null) {
                showBanner("No downloadable file found for ${version.versionNumber}.", isError = true)
                return@launch
            }
            val selectedMc = settings.value.selectedVersionId
            if (selectedMc.isNotBlank() &&
                version.gameVersions.isNotEmpty() &&
                !version.gameVersions.contains(selectedMc)
            ) {
                logWarn(
                    "MODRINTH",
                    "Compatibility warning: ${project.title} ${version.versionNumber} targets ${version.gameVersions.take(3)}, active MC is $selectedMc"
                )
            }

            _ui.update { it.copy(isDownloadingModId = version.id) }
            try {
                val destDir = storage.targetDirForProjectType(project.projectType)
                val safeName = storage.sanitizeFileName(file.filename)
                val destFile = File(destDir, safeName)
                val res = container.downloadManager.downloadFile(
                    title = project.title,
                    subtitle = "${version.versionNumber} • ${project.projectType}",
                    url = file.url,
                    destinationFile = destFile,
                    expectedSha1 = file.hashes["sha1"],
                    knownSize = file.size
                )
                res.getOrThrow()

                container.dao.upsertMod(
                    InstalledModEntity(
                        id = "${project.id}_${version.id}",
                        projectId = project.id,
                        versionId = version.id,
                        title = project.title,
                        author = "",
                        projectType = project.projectType,
                        loader = version.loaders.firstOrNull() ?: project.loaders.firstOrNull() ?: "vanilla",
                        mcVersion = version.gameVersions.firstOrNull() ?: selectedMc,
                        versionNumber = version.versionNumber,
                        fileName = safeName,
                        filePath = destFile.absolutePath,
                        fileSize = destFile.length(),
                        iconUrl = project.iconUrl,
                        enabled = true
                    )
                )
                refreshStorageStats()
                showBanner("Installed ${project.title} → ${destDir.name}/")
                logInfo("MODRINTH", "Installed $safeName (${storage.formatBytes(destFile.length())}) into ${destDir.name}/")
            } catch (e: Exception) {
                showBanner("Download failed: ${e.message}", isError = true)
                logError("MODRINTH", "Install failed for ${project.title}: ${e.message}")
            } finally {
                _ui.update { it.copy(isDownloadingModId = null) }
            }
        }
    }

    fun toggleInstalledMod(mod: InstalledModEntity) {
        viewModelScope.launch {
            val newEnabled = !mod.enabled
            val currentFile = File(mod.filePath)
            val newPath = if (currentFile.exists()) {
                val targetName = if (newEnabled) {
                    currentFile.name.removeSuffix(".disabled")
                } else {
                    if (currentFile.name.endsWith(".disabled")) currentFile.name else "${currentFile.name}.disabled"
                }
                val renamed = File(currentFile.parentFile, targetName)
                if (currentFile.renameTo(renamed)) renamed.absolutePath else currentFile.absolutePath
            } else mod.filePath

            container.dao.upsertMod(
                mod.copy(
                    enabled = newEnabled,
                    filePath = newPath,
                    fileName = File(newPath).name
                )
            )
            logInfo("MODS", "${if (newEnabled) "Enabled" else "Disabled"} ${mod.title}")
        }
    }

    fun deleteInstalledMod(mod: InstalledModEntity) {
        viewModelScope.launch {
            storage.deleteFileSafely(mod.filePath)
            container.dao.deleteMod(mod.id)
            refreshStorageStats()
            showBanner("Removed ${mod.title}")
            logInfo("MODS", "Deleted ${mod.title} (${mod.fileName})")
        }
    }

    // --- Accounts (Microsoft OAuth Device Code & Offline Mode) ---
    fun addOfflineAccount(usernameInput: String) {
        val clean = usernameInput.trim().replace(Regex("[^a-zA-Z0-9_]"), "")
        if (clean.length < 3 || clean.length > 16) {
            showBanner("Offline username must be 3–16 alphanumeric characters.", isError = true)
            return
        }
        viewModelScope.launch {
            val uuid = container.microsoftAuth.generateOfflineUuid(clean)
            container.dao.clearActiveAccount()
            container.dao.upsertAccount(
                AccountEntity(
                    uuid = uuid,
                    username = clean,
                    accountType = "offline",
                    isActive = true
                )
            )
            showBanner("Offline account '$clean' added & selected.")
            logInfo("ACCOUNT", "Created offline account '$clean' ($uuid)")
        }
    }

    fun startMicrosoftDeviceLogin(clientIdOverride: String? = null) {
        authPollJob?.cancel()
        viewModelScope.launch {
            val clientId = (clientIdOverride ?: settings.value.microsoftClientId).trim()
            if (clientId.isNotBlank()) {
                container.preferences.updateMicrosoftClientId(clientId)
            }
            _ui.update { it.copy(isAuthenticating = true, msAuthStep = MsAuthStep.Pending("Requesting device code from Microsoft…")) }
            val result = container.microsoftAuth.requestDeviceCode(clientId)
            result.fold(
                onSuccess = { issued ->
                    _ui.update { it.copy(msAuthStep = issued, isAuthenticating = true) }
                    logInfo("AUTH", "Microsoft OAuth device code issued (expires in ${issued.expiresIn}s).")
                    pollMicrosoftLogin(clientId, issued)
                },
                onFailure = { err ->
                    _ui.update {
                        it.copy(
                            isAuthenticating = false,
                            msAuthStep = MsAuthStep.Error(err.message ?: "Failed to start Microsoft OAuth.")
                        )
                    }
                    logError("AUTH", "Microsoft device code request failed: ${err.message}")
                }
            )
        }
    }

    private fun pollMicrosoftLogin(clientId: String, issued: MsAuthStep.DeviceCodeIssued) {
        authPollJob = viewModelScope.launch {
            val deadlineMs = System.currentTimeMillis() + issued.expiresIn * 1000L
            while (System.currentTimeMillis() < deadlineMs) {
                delay(issued.intervalSeconds * 1000L)
                when (val step = container.microsoftAuth.pollTokenOnce(clientId, issued.deviceCode)) {
                    is MsAuthStep.Success -> {
                        container.dao.clearActiveAccount()
                        container.dao.upsertAccount(
                            AccountEntity(
                                uuid = step.uuid,
                                username = step.username,
                                accountType = "microsoft",
                                accessToken = step.accessToken,
                                refreshToken = step.refreshToken,
                                skinUrl = step.skinUrl,
                                isActive = true
                            )
                        )
                        _ui.update { it.copy(isAuthenticating = false, msAuthStep = step) }
                        showBanner("Signed in as ${step.username}")
                        logInfo("AUTH", "Microsoft account authenticated: ${step.username}")
                        return@launch
                    }
                    is MsAuthStep.Error -> {
                        _ui.update { it.copy(isAuthenticating = false, msAuthStep = step) }
                        logError("AUTH", step.message)
                        return@launch
                    }
                    is MsAuthStep.Pending -> {
                        // Keep displaying the device code so user can read it while polling
                        _ui.update { it.copy(msAuthStep = issued) }
                    }
                    else -> Unit
                }
            }
            _ui.update {
                it.copy(
                    isAuthenticating = false,
                    msAuthStep = MsAuthStep.Error("Sign-in code expired. Please retry.")
                )
            }
        }
    }

    fun cancelMicrosoftLogin() {
        authPollJob?.cancel()
        _ui.update { it.copy(isAuthenticating = false, msAuthStep = null) }
    }

    fun switchAccount(uuid: String) {
        viewModelScope.launch {
            container.dao.switchActiveAccount(uuid)
            val chosen = accounts.value.firstOrNull { it.uuid == uuid }
            if (chosen != null) showBanner("Switched to ${chosen.username}")
        }
    }

    fun deleteAccount(uuid: String) {
        viewModelScope.launch {
            container.dao.deleteAccount(uuid)
            showBanner("Account removed.")
            logInfo("ACCOUNT", "Removed account $uuid")
        }
    }

    // --- Java Runtime Manager (Adoptium API v3) ---
    fun refreshRuntimeCatalogFromAdoptium() {
        viewModelScope.launch {
            _ui.update { it.copy(isCheckingRuntimes = true, runtimeStatusMessage = null) }
            val abi = telemetry.value.deviceAbi
            val adoptArch = mapAbiToAdoptiumArch(abi)
            val compatible = isArchSupportedForJvm(abi)
            var foundCount = 0

            listOf(17, 21, 25).forEach { major ->
                try {
                    val assets = container.adoptiumApi.getLatestRuntimeAssets(
                        featureVersion = major,
                        architecture = adoptArch
                    )
                    val best = assets.firstOrNull { it.binary?.pkg != null }
                    val pkg = best?.binary?.pkg
                    val localDir = File(storage.runtimesDir, "java$major")
                    val archiveFile = File(localDir, pkg?.name ?: "jre-$major.tar.gz")
                    container.dao.upsertRuntime(
                        JavaRuntimeEntity(
                            majorVersion = major,
                            displayName = "Eclipse Temurin JRE $major",
                            releaseName = best?.releaseName ?: "Unavailable for $adoptArch",
                            architecture = adoptArch,
                            archiveName = pkg?.name ?: "jre-$major-$adoptArch.tar.gz",
                            archiveSize = pkg?.size ?: 0L,
                            downloadUrl = pkg?.link ?: "",
                            localPath = archiveFile.absolutePath,
                            isInstalled = archiveFile.exists() && archiveFile.length() > 0L,
                            isCompatible = compatible && pkg != null,
                            checksum = pkg?.checksum ?: ""
                        )
                    )
                    if (pkg != null) foundCount++
                } catch (e: Exception) {
                    logWarn("JAVA", "Adoptium lookup failed for Java $major ($adoptArch): ${e.message}")
                }
            }
            _ui.update {
                it.copy(
                    isCheckingRuntimes = false,
                    runtimeStatusMessage = "Device ABI: $abi ($adoptArch) • $foundCount/3 runtimes resolved from Adoptium"
                )
            }
        }
    }

    fun downloadRuntimeArchive(runtime: JavaRuntimeEntity) {
        if (runtime.downloadUrl.isBlank()) {
            showBanner("No download URL available for Java ${runtime.majorVersion}. Refresh first.", isError = true)
            return
        }
        viewModelScope.launch {
            val dest = File(runtime.localPath)
            val res = container.downloadManager.downloadFile(
                title = runtime.displayName,
                subtitle = "${runtime.releaseName} (${runtime.architecture})",
                url = runtime.downloadUrl,
                destinationFile = dest,
                knownSize = runtime.archiveSize
            )
            res.fold(
                onSuccess = { f ->
                    container.dao.upsertRuntime(runtime.copy(isInstalled = true, archiveSize = f.length()))
                    refreshStorageStats()
                    showBanner("Downloaded ${runtime.displayName} archive.")
                    logInfo("JAVA", "Cached ${runtime.archiveName} (${storage.formatBytes(f.length())})")
                },
                onFailure = { e ->
                    showBanner("Runtime download failed: ${e.message}", isError = true)
                    logError("JAVA", "Failed downloading Java ${runtime.majorVersion}: ${e.message}")
                }
            )
        }
    }

    fun removeRuntimeArchive(runtime: JavaRuntimeEntity) {
        viewModelScope.launch {
            storage.deleteFileSafely(runtime.localPath)
            container.dao.upsertRuntime(runtime.copy(isInstalled = false))
            refreshStorageStats()
            showBanner("Removed Java ${runtime.majorVersion} archive.")
        }
    }

    private fun mapAbiToAdoptiumArch(abi: String): String = when {
        abi.contains("arm64", true) -> "aarch64"
        abi.contains("armeabi", true) -> "arm"
        abi.contains("x86_64", true) -> "x64"
        abi.contains("x86", true) -> "x86"
        else -> "aarch64"
    }

    private fun isArchSupportedForJvm(abi: String): Boolean =
        abi.contains("arm64", true) || abi.contains("x86_64", true) || abi.contains("arm", true)

    // --- Storage Browser ---
    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = storage.getFolderStats()
            _ui.update { it.copy(folderStats = stats) }
        }
    }

    fun openFolder(folderName: String) {
        viewModelScope.launch {
            val files = storage.listFilesInFolder(folderName)
            _ui.update { it.copy(browsingFolder = folderName, folderFiles = files) }
        }
    }

    fun closeFolderBrowser() {
        _ui.update { it.copy(browsingFolder = null, folderFiles = emptyList()) }
    }

    fun deleteStoredFile(item: StoredFileItem) {
        viewModelScope.launch {
            storage.deleteFileSafely(item.absolutePath)
            _ui.value.browsingFolder?.let { openFolder(it) }
            refreshStorageStats()
            showBanner("Deleted ${item.name}")
        }
    }

    // --- Downloads ---
    fun cancelDownload(taskId: String) = container.downloadManager.cancelTask(taskId)
    fun clearCompletedDownloads() = container.downloadManager.clearCompleted()

    // --- Settings ---
    fun updateTheme(mode: LauncherThemeMode) = viewModelScope.launch { container.preferences.updateTheme(mode) }
    fun updateLanguage(lang: String) = viewModelScope.launch { container.preferences.updateLanguage(lang) }
    fun updateJavaMode(mode: String) = viewModelScope.launch { container.preferences.updateSelectedJava(mode) }
    fun updateRamMb(mb: Int) = viewModelScope.launch { container.preferences.updateRamMb(mb) }
    fun updateResolutionScale(scale: Int) = viewModelScope.launch { container.preferences.updateResolutionScale(scale) }
    fun updateRenderDistance(chunks: Int) = viewModelScope.launch { container.preferences.updateRenderDistance(chunks) }
    fun updateMaxFps(fps: Int) = viewModelScope.launch { container.preferences.updateMaxFps(fps) }
    fun updateVsync(enabled: Boolean) = viewModelScope.launch { container.preferences.updateVsync(enabled) }
    fun updateFullscreen(enabled: Boolean) = viewModelScope.launch { container.preferences.updateFullscreen(enabled) }
    fun updateShowFps(enabled: Boolean) = viewModelScope.launch { container.preferences.updateShowFps(enabled) }
    fun updateGraphicsPreset(preset: GraphicsPreset) = viewModelScope.launch { container.preferences.updateGraphicsPreset(preset) }
    fun updateTouchEnabled(enabled: Boolean) = viewModelScope.launch { container.preferences.updateTouchEnabled(enabled) }
    fun updateTouchSensitivity(value: Float) = viewModelScope.launch { container.preferences.updateTouchSensitivity(value) }
    fun updateTouchOpacity(value: Float) = viewModelScope.launch { container.preferences.updateTouchOpacity(value) }
    fun updateDownloadAssets(enabled: Boolean) = viewModelScope.launch { container.preferences.updateDownloadAssets(enabled) }
    fun updateMicrosoftClientId(id: String) = viewModelScope.launch { container.preferences.updateMicrosoftClientId(id) }
    fun updateRendererBackend(renderer: String) = viewModelScope.launch { container.preferences.updateRendererBackend(renderer) }

    // --- Touch Controls Customization ---
    fun saveTouchButton(button: TouchButtonEntity) {
        viewModelScope.launch { container.dao.upsertTouchButton(button) }
    }

    fun resetTouchLayout() {
        viewModelScope.launch {
            container.dao.clearTouchButtons()
            container.dao.upsertTouchButtons(container.launchEngine.defaultTouchButtons())
            showBanner("Touch control layout reset to default.")
        }
    }

    // --- Hardware Input Events (Keyboard / Mouse / Gamepad) ---
    fun onHardwareKeyEvent(event: KeyEvent) {
        val dev = event.device ?: return
        val source = when {
            (dev.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD -> "Gamepad"
            (dev.sources and android.view.InputDevice.SOURCE_KEYBOARD) == android.view.InputDevice.SOURCE_KEYBOARD -> "Keyboard"
            else -> "Input"
        }
        val keyName = KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
        _ui.update { it.copy(lastInputEvent = InputEventRecord(source, "$keyName (${if (event.action == KeyEvent.ACTION_DOWN) "DOWN" else "UP"})")) }
    }

    fun onHardwareMotionEvent(event: MotionEvent) {
        val source = when {
            (event.source and android.view.InputDevice.SOURCE_MOUSE) == android.view.InputDevice.SOURCE_MOUSE -> "Mouse"
            (event.source and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK -> "Controller"
            else -> return
        }
        val detail = if (source == "Mouse") {
            "X=${"%.0f".format(event.x)} Y=${"%.0f".format(event.y)}"
        } else {
            "LX=${"%.2f".format(event.getAxisValue(MotionEvent.AXIS_X))} LY=${"%.2f".format(event.getAxisValue(MotionEvent.AXIS_Y))}"
        }
        _ui.update { it.copy(lastInputEvent = InputEventRecord(source, detail)) }
    }

    fun scanConnectedInputDevices() {
        var kb = 0
        var gp = 0
        android.view.InputDevice.getDeviceIds().forEach { id ->
            val d = android.view.InputDevice.getDevice(id) ?: return@forEach
            if (!d.isVirtual && (d.sources and android.view.InputDevice.SOURCE_KEYBOARD) == android.view.InputDevice.SOURCE_KEYBOARD &&
                d.keyboardType == android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC
            ) kb++
            if ((d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD ||
                (d.sources and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK
            ) gp++
        }
        _ui.update { it.copy(detectedKeyboards = kb, detectedControllers = gp) }
    }
}
