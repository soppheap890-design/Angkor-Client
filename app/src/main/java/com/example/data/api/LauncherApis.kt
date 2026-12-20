package com.example.data.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface MojangApiService {
    @GET("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")
    suspend fun getVersionManifest(): MojangManifest

    @GET
    suspend fun getVersionMetadata(@Url url: String): VersionMetadata

    @GET
    suspend fun getAssetIndex(@Url url: String): AssetIndexJson

    @GET("https://launchercontent.mojang.com/v2/javaPatchNotes.json")
    suspend fun getJavaPatchNotes(): JavaPatchNotesResponse
}

interface ModrinthApiService {
    @GET("https://api.modrinth.com/v2/search")
    suspend fun searchProjects(
        @Query("query") query: String,
        @Query("facets") facets: String? = null,
        @Query("index") index: String = "relevance",
        @Query("limit") limit: Int = 25,
        @Query("offset") offset: Int = 0
    ): ModrinthSearchResponse

    @GET("https://api.modrinth.com/v2/project/{id}")
    suspend fun getProject(@Path("id") idOrSlug: String): ModrinthProject

    @GET("https://api.modrinth.com/v2/project/{id}/version")
    suspend fun getProjectVersions(
        @Path("id") idOrSlug: String,
        @Query("loaders") loaders: String? = null,
        @Query("game_versions") gameVersions: String? = null
    ): List<ModrinthVersion>
}

interface AdoptiumApiService {
    @GET("https://api.adoptium.net/v3/assets/latest/{featureVersion}/hotspot")
    suspend fun getLatestRuntimeAssets(
        @Path("featureVersion") featureVersion: Int,
        @Query("architecture") architecture: String,
        @Query("os") os: String = "linux",
        @Query("image_type") imageType: String = "jre",
        @Query("vendor") vendor: String = "eclipse"
    ): List<AdoptiumAsset>
}
