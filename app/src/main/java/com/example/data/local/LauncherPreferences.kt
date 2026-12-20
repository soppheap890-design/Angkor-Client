package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.angkorDataStore by preferencesDataStore(name = "angkor_launcher_prefs")

enum class LauncherThemeMode(val id: String, val label: String) {
    BLUE("blue", "Angkor Blue"),
    BLACK("black", "Obsidian Black"),
    NEON("neon", "Neon Cyber");

    companion object {
        fun fromId(id: String): LauncherThemeMode =
            entries.firstOrNull { it.id == id } ?: BLUE
    }
}

enum class GraphicsPreset(val id: String, val label: String) {
    FAST("fast", "Fast"),
    FANCY("fancy", "Fancy"),
    FABULOUS("fabulous", "Fabulous");

    companion object {
        fun fromId(id: String): GraphicsPreset =
            entries.firstOrNull { it.id == id } ?: FANCY
    }
}

data class LauncherSettings(
    val themeMode: LauncherThemeMode = LauncherThemeMode.BLUE,
    val language: String = "English",
    val selectedVersionId: String = "",
    val selectedModLoader: String = "fabric",
    val selectedJavaMode: String = "auto", // "auto", "17", "21", "25"
    val ramAllocationMb: Int = 2048,
    val resolutionScale: Int = 85,
    val renderDistance: Int = 8,
    val maxFps: Int = 60,
    val vsyncEnabled: Boolean = true,
    val fullscreenEnabled: Boolean = true,
    val showFpsCounter: Boolean = true,
    val graphicsPreset: GraphicsPreset = GraphicsPreset.FANCY,
    val touchControlsEnabled: Boolean = true,
    val touchSensitivity: Float = 1.0f,
    val touchOpacity: Float = 0.78f,
    val downloadAssetsWithVersion: Boolean = true,
    val microsoftClientId: String = "",
    val rendererBackend: String = "GL4ES (OpenGL ES 3.x)"
)

class LauncherPreferences(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SELECTED_VERSION = stringPreferencesKey("selected_version_id")
        val SELECTED_LOADER = stringPreferencesKey("selected_mod_loader")
        val SELECTED_JAVA = stringPreferencesKey("selected_java_mode")
        val RAM_MB = intPreferencesKey("ram_allocation_mb")
        val RESOLUTION_SCALE = intPreferencesKey("resolution_scale")
        val RENDER_DISTANCE = intPreferencesKey("render_distance")
        val MAX_FPS = intPreferencesKey("max_fps")
        val VSYNC = booleanPreferencesKey("vsync_enabled")
        val FULLSCREEN = booleanPreferencesKey("fullscreen_enabled")
        val SHOW_FPS = booleanPreferencesKey("show_fps_counter")
        val GRAPHICS_PRESET = stringPreferencesKey("graphics_preset")
        val TOUCH_ENABLED = booleanPreferencesKey("touch_controls_enabled")
        val TOUCH_SENSITIVITY = floatPreferencesKey("touch_sensitivity")
        val TOUCH_OPACITY = floatPreferencesKey("touch_opacity")
        val DOWNLOAD_ASSETS = booleanPreferencesKey("download_assets_with_version")
        val MS_CLIENT_ID = stringPreferencesKey("microsoft_client_id")
        val RENDERER = stringPreferencesKey("renderer_backend")
    }

    val settings: Flow<LauncherSettings> = context.angkorDataStore.data.map { p ->
        LauncherSettings(
            themeMode = LauncherThemeMode.fromId(p[Keys.THEME] ?: "blue"),
            language = p[Keys.LANGUAGE] ?: "English",
            selectedVersionId = p[Keys.SELECTED_VERSION] ?: "",
            selectedModLoader = p[Keys.SELECTED_LOADER] ?: "fabric",
            selectedJavaMode = p[Keys.SELECTED_JAVA] ?: "auto",
            ramAllocationMb = p[Keys.RAM_MB] ?: 2048,
            resolutionScale = p[Keys.RESOLUTION_SCALE] ?: 85,
            renderDistance = p[Keys.RENDER_DISTANCE] ?: 8,
            maxFps = p[Keys.MAX_FPS] ?: 60,
            vsyncEnabled = p[Keys.VSYNC] ?: true,
            fullscreenEnabled = p[Keys.FULLSCREEN] ?: true,
            showFpsCounter = p[Keys.SHOW_FPS] ?: true,
            graphicsPreset = GraphicsPreset.fromId(p[Keys.GRAPHICS_PRESET] ?: "fancy"),
            touchControlsEnabled = p[Keys.TOUCH_ENABLED] ?: true,
            touchSensitivity = p[Keys.TOUCH_SENSITIVITY] ?: 1.0f,
            touchOpacity = p[Keys.TOUCH_OPACITY] ?: 0.78f,
            downloadAssetsWithVersion = p[Keys.DOWNLOAD_ASSETS] ?: true,
            microsoftClientId = p[Keys.MS_CLIENT_ID] ?: "",
            rendererBackend = p[Keys.RENDERER] ?: "GL4ES (OpenGL ES 3.x)"
        )
    }

    suspend fun updateTheme(mode: LauncherThemeMode) = context.angkorDataStore.edit {
        it[Keys.THEME] = mode.id
    }

    suspend fun updateLanguage(language: String) = context.angkorDataStore.edit {
        it[Keys.LANGUAGE] = language
    }

    suspend fun updateSelectedVersion(versionId: String) = context.angkorDataStore.edit {
        it[Keys.SELECTED_VERSION] = versionId
    }

    suspend fun updateSelectedLoader(loader: String) = context.angkorDataStore.edit {
        it[Keys.SELECTED_LOADER] = loader
    }

    suspend fun updateSelectedJava(mode: String) = context.angkorDataStore.edit {
        it[Keys.SELECTED_JAVA] = mode
    }

    suspend fun updateRamMb(mb: Int) = context.angkorDataStore.edit {
        it[Keys.RAM_MB] = mb
    }

    suspend fun updateResolutionScale(scale: Int) = context.angkorDataStore.edit {
        it[Keys.RESOLUTION_SCALE] = scale
    }

    suspend fun updateRenderDistance(chunks: Int) = context.angkorDataStore.edit {
        it[Keys.RENDER_DISTANCE] = chunks
    }

    suspend fun updateMaxFps(fps: Int) = context.angkorDataStore.edit {
        it[Keys.MAX_FPS] = fps
    }

    suspend fun updateVsync(enabled: Boolean) = context.angkorDataStore.edit {
        it[Keys.VSYNC] = enabled
    }

    suspend fun updateFullscreen(enabled: Boolean) = context.angkorDataStore.edit {
        it[Keys.FULLSCREEN] = enabled
    }

    suspend fun updateShowFps(enabled: Boolean) = context.angkorDataStore.edit {
        it[Keys.SHOW_FPS] = enabled
    }

    suspend fun updateGraphicsPreset(preset: GraphicsPreset) = context.angkorDataStore.edit {
        it[Keys.GRAPHICS_PRESET] = preset.id
    }

    suspend fun updateTouchEnabled(enabled: Boolean) = context.angkorDataStore.edit {
        it[Keys.TOUCH_ENABLED] = enabled
    }

    suspend fun updateTouchSensitivity(value: Float) = context.angkorDataStore.edit {
        it[Keys.TOUCH_SENSITIVITY] = value
    }

    suspend fun updateTouchOpacity(value: Float) = context.angkorDataStore.edit {
        it[Keys.TOUCH_OPACITY] = value
    }

    suspend fun updateDownloadAssets(enabled: Boolean) = context.angkorDataStore.edit {
        it[Keys.DOWNLOAD_ASSETS] = enabled
    }

    suspend fun updateMicrosoftClientId(clientId: String) = context.angkorDataStore.edit {
        it[Keys.MS_CLIENT_ID] = clientId.trim()
    }

    suspend fun updateRendererBackend(renderer: String) = context.angkorDataStore.edit {
        it[Keys.RENDERER] = renderer
    }
}
