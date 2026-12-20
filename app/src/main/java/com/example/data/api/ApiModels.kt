package com.example.data.api

import com.squareup.moshi.Json

data class MojangManifest(
    val latest: LatestVersions = LatestVersions(),
    val versions: List<VersionSummary> = emptyList()
)

data class LatestVersions(
    val release: String = "",
    val snapshot: String = ""
)

data class VersionSummary(
    val id: String = "",
    val type: String = "",
    val url: String = "",
    val time: String = "",
    val releaseTime: String = "",
    val sha1: String = "",
    val complianceLevel: Int = 0
)

data class VersionMetadata(
    val id: String = "",
    val type: String = "",
    val mainClass: String = "",
    val minimumLauncherVersion: Int = 0,
    val releaseTime: String = "",
    val assets: String = "",
    val assetIndex: AssetIndexRef? = null,
    val downloads: VersionDownloads? = null,
    val javaVersion: JavaVersionRef? = null,
    val libraries: List<LibraryEntry> = emptyList(),
    val arguments: ArgumentsBlock? = null,
    val minecraftArguments: String? = null
)

data class AssetIndexRef(
    val id: String = "",
    val sha1: String = "",
    val size: Long = 0L,
    val totalSize: Long = 0L,
    val url: String = ""
)

data class VersionDownloads(
    val client: DownloadArtifact? = null,
    val server: DownloadArtifact? = null,
    @param:Json(name = "client_mappings") val clientMappings: DownloadArtifact? = null
)

data class DownloadArtifact(
    val sha1: String = "",
    val size: Long = 0L,
    val url: String = "",
    val path: String? = null
)

data class JavaVersionRef(
    val component: String = "",
    val majorVersion: Int = 8
)

data class LibraryEntry(
    val name: String = "",
    val downloads: LibraryDownloads? = null,
    val rules: List<LibraryRule>? = null,
    val url: String? = null
)

data class LibraryDownloads(
    val artifact: DownloadArtifact? = null,
    val classifiers: Map<String, DownloadArtifact>? = null
)

data class LibraryRule(
    val action: String = "allow",
    val os: OsRule? = null
)

data class OsRule(
    val name: String? = null,
    val arch: String? = null
)

data class ArgumentsBlock(
    val game: List<Any>? = null,
    val jvm: List<Any>? = null
)

data class AssetIndexJson(
    val objects: Map<String, AssetObject> = emptyMap()
)

data class AssetObject(
    val hash: String = "",
    val size: Long = 0L
)

// Mojang Java Patch Notes (Official Launcher Content API)
data class JavaPatchNotesResponse(
    val version: Int = 1,
    val entries: List<PatchNoteEntry> = emptyList()
)

data class PatchNoteEntry(
    val id: String = "",
    val title: String = "",
    val version: String = "",
    val type: String = "",
    val image: PatchNoteImage? = null,
    val shortText: String = "",
    val date: String = ""
)

data class PatchNoteImage(
    val title: String = "",
    val url: String = ""
)

// Modrinth API v2 Models
data class ModrinthSearchResponse(
    val hits: List<ModrinthHit> = emptyList(),
    val offset: Int = 0,
    val limit: Int = 20,
    @param:Json(name = "total_hits") val totalHits: Int = 0
)

data class ModrinthHit(
    @param:Json(name = "project_id") val projectId: String = "",
    @param:Json(name = "project_type") val projectType: String = "mod",
    val slug: String = "",
    val author: String = "",
    val title: String = "",
    val description: String = "",
    val categories: List<String> = emptyList(),
    val versions: List<String> = emptyList(),
    val downloads: Long = 0L,
    val follows: Long = 0L,
    @param:Json(name = "icon_url") val iconUrl: String? = null,
    @param:Json(name = "date_created") val dateCreated: String = "",
    @param:Json(name = "date_modified") val dateModified: String = "",
    @param:Json(name = "latest_version") val latestVersion: String = "",
    @param:Json(name = "gallery") val gallery: List<String> = emptyList()
)

data class ModrinthProject(
    val id: String = "",
    val slug: String = "",
    @param:Json(name = "project_type") val projectType: String = "mod",
    val title: String = "",
    val description: String = "",
    val body: String = "",
    val categories: List<String> = emptyList(),
    val loaders: List<String> = emptyList(),
    @param:Json(name = "game_versions") val gameVersions: List<String> = emptyList(),
    val downloads: Long = 0L,
    val followers: Long = 0L,
    @param:Json(name = "icon_url") val iconUrl: String? = null,
    @param:Json(name = "source_url") val sourceUrl: String? = null,
    @param:Json(name = "wiki_url") val wikiUrl: String? = null,
    val gallery: List<ModrinthGalleryImage> = emptyList()
)

data class ModrinthGalleryImage(
    val url: String = "",
    val featured: Boolean = false,
    val title: String? = null,
    val description: String? = null
)

data class ModrinthVersion(
    val id: String = "",
    @param:Json(name = "project_id") val projectId: String = "",
    val name: String = "",
    @param:Json(name = "version_number") val versionNumber: String = "",
    @param:Json(name = "version_type") val versionType: String = "release",
    @param:Json(name = "game_versions") val gameVersions: List<String> = emptyList(),
    val loaders: List<String> = emptyList(),
    val changelog: String? = null,
    @param:Json(name = "date_published") val datePublished: String = "",
    val downloads: Long = 0L,
    val files: List<ModrinthFile> = emptyList()
)

data class ModrinthFile(
    val url: String = "",
    val filename: String = "",
    val primary: Boolean = false,
    val size: Long = 0L,
    val hashes: Map<String, String> = emptyMap()
)

// Adoptium API v3 (Java Runtime metadata lookup)
data class AdoptiumAsset(
    val binary: AdoptiumBinary? = null,
    @param:Json(name = "release_name") val releaseName: String = "",
    @param:Json(name = "release_link") val releaseLink: String = "",
    val version: AdoptiumVersion? = null
)

data class AdoptiumBinary(
    val architecture: String = "",
    @param:Json(name = "image_type") val imageType: String = "",
    val os: String = "",
    @param:Json(name = "package") val pkg: AdoptiumPackage? = null
)

data class AdoptiumPackage(
    val checksum: String = "",
    val link: String = "",
    val name: String = "",
    val size: Long = 0L
)

data class AdoptiumVersion(
    val major: Int = 0,
    val minor: Int = 0,
    val security: Int = 0,
    val semver: String = ""
)

// Microsoft OAuth Device Code / Xbox / Minecraft Services
data class MsDeviceCodeResponse(
    @param:Json(name = "user_code") val userCode: String = "",
    @param:Json(name = "device_code") val deviceCode: String = "",
    @param:Json(name = "verification_uri") val verificationUri: String = "https://www.microsoft.com/link",
    @param:Json(name = "expires_in") val expiresIn: Int = 900,
    val interval: Int = 5,
    val message: String = ""
)

data class MsTokenResponse(
    @param:Json(name = "access_token") val accessToken: String = "",
    @param:Json(name = "refresh_token") val refreshToken: String = "",
    @param:Json(name = "expires_in") val expiresIn: Int = 3600,
    val error: String? = null,
    @param:Json(name = "error_description") val errorDescription: String? = null
)

data class XboxAuthResponse(
    @param:Json(name = "Token") val token: String = "",
    @param:Json(name = "DisplayClaims") val displayClaims: XboxDisplayClaims? = null
)

data class XboxDisplayClaims(
    val xui: List<XboxXui> = emptyList()
)

data class XboxXui(
    val uhs: String = ""
)

data class MinecraftLoginResponse(
    @param:Json(name = "access_token") val accessToken: String = "",
    @param:Json(name = "expires_in") val expiresIn: Int = 86400
)

data class MinecraftProfileResponse(
    val id: String = "",
    val name: String = "",
    val skins: List<MinecraftSkin> = emptyList()
)

data class MinecraftSkin(
    val id: String = "",
    val state: String = "",
    val url: String = "",
    val variant: String = "CLASSIC"
)
