package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "installed_versions")
data class InstalledVersionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val releaseTime: String,
    val manifestUrl: String,
    val sha1: String,
    val javaMajorVersion: Int,
    val mainClass: String,
    val clientJarPath: String,
    val clientJarSize: Long,
    val librariesCount: Int,
    val librariesDownloaded: Int,
    val assetsIndexId: String,
    val assetsCount: Int,
    val assetsDownloaded: Int,
    val status: String, // "METADATA_ONLY", "CLIENT_READY", "FULL_READY"
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_mods")
data class InstalledModEntity(
    @PrimaryKey val id: String, // projectId + "_" + versionId
    val projectId: String,
    val versionId: String,
    val title: String,
    val author: String,
    val projectType: String, // mod, modpack, resourcepack, shader
    val loader: String,
    val mcVersion: String,
    val versionNumber: String,
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val iconUrl: String?,
    val enabled: Boolean = true,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val uuid: String,
    val username: String,
    val accountType: String, // "microsoft" or "offline"
    val accessToken: String = "",
    val refreshToken: String = "",
    val skinUrl: String? = null,
    val isActive: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "java_runtimes")
data class JavaRuntimeEntity(
    @PrimaryKey val majorVersion: Int,
    val displayName: String,
    val releaseName: String,
    val architecture: String,
    val archiveName: String,
    val archiveSize: Long,
    val downloadUrl: String,
    val localPath: String,
    val isInstalled: Boolean,
    val isCompatible: Boolean,
    val checksum: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "launcher_logs")
data class LogEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String, // INFO, WARN, ERROR, CRASH, LAUNCH
    val tag: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "touch_buttons")
data class TouchButtonEntity(
    @PrimaryKey val id: String,
    val label: String,
    val keyCode: String,
    val xFraction: Float, // 0f..1f
    val yFraction: Float, // 0f..1f
    val sizeDp: Float,
    val opacity: Float,
    val enabled: Boolean = true
)
