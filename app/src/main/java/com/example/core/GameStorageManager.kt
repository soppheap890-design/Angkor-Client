package com.example.core

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StorageFolderStat(
    val name: String,
    val description: String,
    val absolutePath: String,
    val fileCount: Int,
    val sizeBytes: Long
)

data class StoredFileItem(
    val name: String,
    val relativePath: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long
)

class GameStorageManager(private val context: Context) {
    val gameRoot: File by lazy {
        val ext = context.getExternalFilesDir("game")
        val root = ext ?: File(context.filesDir, "game")
        if (!root.exists()) root.mkdirs()
        root
    }

    val modsDir: File get() = ensureDir("mods")
    val resourcePacksDir: File get() = ensureDir("resourcepacks")
    val shaderPacksDir: File get() = ensureDir("shaderpacks")
    val savesDir: File get() = ensureDir("saves")
    val versionsDir: File get() = ensureDir("versions")
    val librariesDir: File get() = ensureDir("libraries")
    val assetsDir: File get() = ensureDir("assets")
    val assetIndexesDir: File get() = ensureDir("assets/indexes")
    val assetObjectsDir: File get() = ensureDir("assets/objects")
    val screenshotsDir: File get() = ensureDir("screenshots")
    val logsDir: File get() = ensureDir("logs")
    val runtimesDir: File get() = ensureDir("runtimes")
    val modpacksDir: File get() = ensureDir("modpacks")

    private val managedFolders = listOf(
        "mods" to "Installed Fabric/Forge/NeoForge/Quilt JAR mods",
        "resourcepacks" to "Texture and resource packs (.zip)",
        "shaderpacks" to "Shader packs (.zip)",
        "modpacks" to "Downloaded Modrinth modpacks (.mrpack)",
        "saves" to "Minecraft world save folders",
        "versions" to "Downloaded client JARs and metadata JSON",
        "libraries" to "Maven game libraries and native descriptors",
        "assets" to "Asset indexes and hashed game assets",
        "runtimes" to "Java 17 / 21 / 25 runtime archives & manifests",
        "screenshots" to "In-game screenshots",
        "logs" to "Launcher & game diagnostic logs"
    )

    fun initializeGameDirectories() {
        managedFolders.forEach { (name, _) ->
            ensureDir(name)
        }
        ensureDir("assets/indexes")
        ensureDir("assets/objects")
    }

    fun ensureDir(relative: String): File {
        val dir = File(gameRoot, relative)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun targetDirForProjectType(projectType: String): File = when (projectType.lowercase()) {
        "mod" -> modsDir
        "resourcepack" -> resourcePacksDir
        "shader" -> shaderPacksDir
        "modpack" -> modpacksDir
        else -> modsDir
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return cleaned.ifBlank { "download.bin" }
    }

    fun versionDir(versionId: String): File {
        val safeId = sanitizeFileName(versionId)
        val dir = File(versionsDir, safeId)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun getFolderStats(): List<StorageFolderStat> = withContext(Dispatchers.IO) {
        initializeGameDirectories()
        managedFolders.map { (name, desc) ->
            val dir = File(gameRoot, name)
            val (count, bytes) = computeDirStats(dir)
            StorageFolderStat(
                name = name,
                description = desc,
                absolutePath = dir.absolutePath,
                fileCount = count,
                sizeBytes = bytes
            )
        }
    }

    suspend fun listFilesInFolder(folderName: String): List<StoredFileItem> =
        withContext(Dispatchers.IO) {
            val safeRoot = gameRoot.canonicalFile
            val target = File(safeRoot, folderName).canonicalFile
            if (!target.path.startsWith(safeRoot.path) || !target.exists()) return@withContext emptyList()
            target.listFiles()?.sortedWith(
                compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() }
            )?.map { file ->
                StoredFileItem(
                    name = file.name,
                    relativePath = file.relativeTo(safeRoot).path,
                    absolutePath = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) computeDirStats(file).second else file.length(),
                    lastModified = file.lastModified()
                )
            } ?: emptyList()
        }

    suspend fun deleteFileSafely(absolutePath: String): Boolean = withContext(Dispatchers.IO) {
        val safeRoot = gameRoot.canonicalFile
        val target = File(absolutePath).canonicalFile
        if (!target.path.startsWith(safeRoot.path) || target == safeRoot) return@withContext false
        if (target.isDirectory) target.deleteRecursively() else target.delete()
    }

    suspend fun deleteVersionFiles(versionId: String): Boolean = withContext(Dispatchers.IO) {
        val dir = File(versionsDir, sanitizeFileName(versionId))
        if (dir.exists()) dir.deleteRecursively() else true
    }

    suspend fun writeLogToFile(line: String) = withContext(Dispatchers.IO) {
        runCatching {
            val logFile = File(logsDir, "angkor_launcher.log")
            logFile.appendText(line + "\n")
        }
    }

    private fun computeDirStats(dir: File): Pair<Int, Long> {
        if (!dir.exists()) return 0 to 0L
        var count = 0
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) {
                count++
                total += f.length()
            }
        }
        return count to total
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024) return "%.1f MB".format(mb)
        val gb = mb / 1024.0
        return "%.2f GB".format(gb)
    }
}
