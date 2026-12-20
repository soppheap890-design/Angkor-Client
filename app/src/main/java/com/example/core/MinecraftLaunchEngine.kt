package com.example.core

import com.example.data.api.AssetIndexJson
import com.example.data.api.LibraryEntry
import com.example.data.api.VersionMetadata
import com.example.data.local.AccountEntity
import com.example.data.local.LauncherSettings
import java.io.File

data class LaunchChecklistItem(
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class LaunchPlan(
    val versionId: String,
    val mainClass: String,
    val requiredJavaVersion: Int,
    val selectedJavaVersion: Int,
    val javaCompatible: Boolean,
    val jvmArguments: List<String>,
    val gameArguments: List<String>,
    val classpathEntries: List<String>,
    val nativeLibrariesFound: Int,
    val totalLibraries: Int,
    val downloadedLibraries: Int,
    val clientJarExists: Boolean,
    val clientJarPath: String,
    val assetIndexExists: Boolean,
    val checklist: List<LaunchChecklistItem>,
    val fullCommandPreview: String,
    val runtimeBridgeReady: Boolean,
    val runtimeBridgeNotice: String
)

class MinecraftLaunchEngine(
    private val storage: GameStorageManager
) {
    fun evaluateLibraryRules(entry: LibraryEntry): Boolean {
        val rules = entry.rules
        if (rules.isNullOrEmpty()) return true
        var allowed = false
        for (rule in rules) {
            val osName = rule.os?.name?.lowercase()
            // Android runs Linux userland for JVM runtime checks
            val osMatches = osName == null || osName == "linux"
            if (osMatches) {
                allowed = rule.action.equals("allow", ignoreCase = true)
            }
        }
        return allowed
    }

    fun mavenCoordinateToPath(name: String): String {
        val parts = name.split(":")
        if (parts.size < 3) return name.replace(".", "/") + ".jar"
        val groupPath = parts[0].replace(".", "/")
        val artifact = parts[1]
        val version = parts[2]
        val classifier = if (parts.size >= 4) "-${parts[3]}" else ""
        return "$groupPath/$artifact/$version/$artifact-$version$classifier.jar"
    }

    fun detectRequiredJava(metadata: VersionMetadata): Int {
        metadata.javaVersion?.majorVersion?.let { return it }
        // Fallback parsing by Minecraft release ID if old metadata omits javaVersion
        val id = metadata.id
        return when {
            id.startsWith("1.21") || id.startsWith("1.20.5") || id.startsWith("1.20.6") -> 21
            id.startsWith("1.20") || id.startsWith("1.19") || id.startsWith("1.18") -> 17
            id.startsWith("1.17") -> 17
            else -> 8
        }
    }

    fun resolveJavaVersion(requiredJava: Int, selectedMode: String): Pair<Int, Boolean> {
        val selected = when (selectedMode) {
            "17" -> 17
            "21" -> 21
            "25" -> 25
            else -> if (requiredJava < 17) 17 else requiredJava
        }
        // Check compatibility: Minecraft requires JVM >= required version (and modern MC 1.21+ requires >= 21)
        val compatible = selected >= requiredJava
        return selected to compatible
    }

    fun buildLaunchPlan(
        metadata: VersionMetadata,
        settings: LauncherSettings,
        account: AccountEntity?,
        installedRuntimeVersions: Set<Int>,
        assetIndex: AssetIndexJson?
    ): LaunchPlan {
        val requiredJava = detectRequiredJava(metadata)
        val (selectedJava, javaCompatible) = resolveJavaVersion(requiredJava, settings.selectedJavaMode)

        val versionFolder = storage.versionDir(metadata.id)
        val clientJar = File(versionFolder, "${metadata.id}.jar")
        val clientExists = clientJar.exists() && clientJar.length() > 0L

        val applicableLibs = metadata.libraries.filter { evaluateLibraryRules(it) }
        val classpath = mutableListOf<String>()
        var downloadedLibCount = 0
        var nativeLibCount = 0

        applicableLibs.forEach { lib ->
            val artifactPath = lib.downloads?.artifact?.path ?: mavenCoordinateToPath(lib.name)
            val libFile = File(storage.librariesDir, artifactPath)
            if (libFile.exists()) downloadedLibCount++
            if (lib.name.contains("lwjgl", ignoreCase = true) ||
                lib.name.contains("natives", ignoreCase = true)
            ) {
                nativeLibCount++
            }
            classpath.add(libFile.absolutePath)
        }
        classpath.add(clientJar.absolutePath)

        val assetIndexId = metadata.assetIndex?.id ?: metadata.assets
        val assetIndexFile = File(storage.assetIndexesDir, "$assetIndexId.json")
        val assetIndexExists = assetIndexFile.exists()

        val playerName = account?.username ?: "Player"
        val playerUuid = account?.uuid ?: "00000000-0000-3000-8000-000000000000"
        val accessToken = if (account?.accountType == "microsoft") "REDACTED_MS_TOKEN" else "0"
        val userType = if (account?.accountType == "microsoft") "msa" else "legacy"

        val nativesDir = File(versionFolder, "natives")
        val jvmArgs = buildList {
            add("-Xms${(settings.ramAllocationMb / 2).coerceAtLeast(512)}M")
            add("-Xmx${settings.ramAllocationMb}M")
            add("-Djava.library.path=${nativesDir.absolutePath}")
            add("-Dorg.lwjgl.librarypath=${nativesDir.absolutePath}")
            add("-Dminecraft.launcher.brand=ANGKOR_CLIENT")
            add("-Dminecraft.launcher.version=1.0.0")
            add("-Duser.home=${storage.gameRoot.absolutePath}")
            add("-Dorg.lwjgl.opengl.libname=libgl4es_114.so")
            add("-Dfml.ignoreInvalidMinecraftCertificates=true")
            add("-XX:+UseG1GC")
            add("-XX:+UnlockExperimentalVMOptions")
            add("-XX:G1NewSizePercent=20")
            add("-XX:G1ReservePercent=20")
            add("-XX:MaxGCPauseMillis=50")
            if (settings.rendererBackend.contains("Zink", ignoreCase = true)) {
                add("-DLIBGL_ES=3")
                add("-DMESA_GL_VERSION_OVERRIDE=4.3")
            }
            add("-cp")
            add(classpath.joinToString(":"))
        }

        val gameArgs = buildList {
            add("--username"); add(playerName)
            add("--version"); add(metadata.id)
            add("--gameDir"); add(storage.gameRoot.absolutePath)
            add("--assetsDir"); add(storage.assetsDir.absolutePath)
            add("--assetIndex"); add(assetIndexId)
            add("--uuid"); add(playerUuid)
            add("--accessToken"); add(accessToken)
            add("--userType"); add(userType)
            add("--versionType"); add(metadata.type)
            add("--width"); add("1280")
            add("--height"); add("720")
            if (settings.fullscreenEnabled) add("--fullscreen")
        }

        val runtimeReady = installedRuntimeVersions.contains(selectedJava)
        val hasNativeBridge = checkNativeJvmBridgePresent()

        val checklist = listOf(
            LaunchChecklistItem(
                label = "Version Metadata & Main Class",
                passed = metadata.mainClass.isNotBlank(),
                detail = metadata.mainClass.ifBlank { "Missing mainClass" }
            ),
            LaunchChecklistItem(
                label = "Client JAR Downloaded",
                passed = clientExists,
                detail = if (clientExists) storage.formatBytes(clientJar.length()) else "Download version client JAR"
            ),
            LaunchChecklistItem(
                label = "Asset Index Ready",
                passed = assetIndexExists,
                detail = if (assetIndexExists) "$assetIndexId (${assetIndex?.objects?.size ?: 0} objects)" else "Asset index not downloaded"
            ),
            LaunchChecklistItem(
                label = "Java $requiredJava+ Compatibility",
                passed = javaCompatible,
                detail = if (javaCompatible) "Selected Java $selectedJava meets requirement (MC needs $requiredJava+)"
                else "Incompatible: Java $selectedJava < required Java $requiredJava"
            ),
            LaunchChecklistItem(
                label = "Java Runtime Archive",
                passed = runtimeReady,
                detail = if (runtimeReady) "Java $selectedJava runtime metadata/archive registered" else "Install Java $selectedJava in Settings → Java Runtime"
            ),
            LaunchChecklistItem(
                label = "Game Libraries Indexed",
                passed = downloadedLibCount > 0 || applicableLibs.isEmpty(),
                detail = "$downloadedLibCount / ${applicableLibs.size} libraries cached on device"
            ),
            LaunchChecklistItem(
                label = "Player Account",
                passed = account != null,
                detail = account?.let { "${it.username} (${it.accountType.uppercase()})" } ?: "No active account selected"
            ),
            LaunchChecklistItem(
                label = "Android JNI/LWJGL Bridge",
                passed = hasNativeBridge,
                detail = if (hasNativeBridge) "Embedded native JVM/GL4ES bridge detected"
                else "Not bundled in this build (Google Play policy blocks dynamic .so/.dex execution)"
            )
        )

        val preview = buildString {
            appendLine("# ANGKOR CLIENT JVM Launch Plan")
            appendLine("java$selectedJava \\")
            jvmArgs.forEach { arg ->
                if (arg.length > 160) appendLine("  ${arg.take(150)}... [${classpath.size} entries] \\")
                else appendLine("  $arg \\")
            }
            appendLine("  ${metadata.mainClass} \\")
            appendLine("  ${gameArgs.joinToString(" ")}")
        }

        val bridgeNotice = if (hasNativeBridge) {
            "Native runtime bridge ready."
        } else {
            "Your Minecraft ${metadata.id} files, JVM arguments, classpath (${classpath.size} entries), and mods are real and prepared in app-private storage. Launching the desktop JVM in-process requires a locally compiled Android JNI/LWJGL/GL4ES runtime binary (libpojavexec/libgl4es) which is not bundled in this Play-compliant APK, so Angkor Client inspects and validates the real launch plan without faking gameplay."
        }

        return LaunchPlan(
            versionId = metadata.id,
            mainClass = metadata.mainClass,
            requiredJavaVersion = requiredJava,
            selectedJavaVersion = selectedJava,
            javaCompatible = javaCompatible,
            jvmArguments = jvmArgs,
            gameArguments = gameArgs,
            classpathEntries = classpath,
            nativeLibrariesFound = nativeLibCount,
            totalLibraries = applicableLibs.size,
            downloadedLibraries = downloadedLibCount,
            clientJarExists = clientExists,
            clientJarPath = clientJar.absolutePath,
            assetIndexExists = assetIndexExists,
            checklist = checklist,
            fullCommandPreview = preview,
            runtimeBridgeReady = hasNativeBridge,
            runtimeBridgeNotice = bridgeNotice
        )
    }

    private fun checkNativeJvmBridgePresent(): Boolean {
        return try {
            System.loadLibrary("angkor_jvm_bridge")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    fun defaultTouchButtons(): List<com.example.data.local.TouchButtonEntity> = listOf(
        com.example.data.local.TouchButtonEntity("joystick", "MOVE", "WASD", 0.14f, 0.72f, 96f, 0.78f, true),
        com.example.data.local.TouchButtonEntity("jump", "JUMP", "SPACE", 0.88f, 0.78f, 64f, 0.82f, true),
        com.example.data.local.TouchButtonEntity("sneak", "SNEAK", "SHIFT", 0.76f, 0.82f, 54f, 0.76f, true),
        com.example.data.local.TouchButtonEntity("sprint", "SPRINT", "CTRL", 0.16f, 0.44f, 50f, 0.74f, true),
        com.example.data.local.TouchButtonEntity("attack", "ATK", "LMB", 0.86f, 0.56f, 60f, 0.82f, true),
        com.example.data.local.TouchButtonEntity("interact", "USE", "RMB", 0.73f, 0.56f, 56f, 0.80f, true),
        com.example.data.local.TouchButtonEntity("inv", "INV", "E", 0.90f, 0.24f, 48f, 0.75f, true),
        com.example.data.local.TouchButtonEntity("hotbar", "HOTBAR", "1-9", 0.50f, 0.88f, 180f, 0.74f, true)
    )
}
