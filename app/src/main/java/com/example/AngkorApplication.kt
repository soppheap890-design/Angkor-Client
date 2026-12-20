package com.example

import android.app.Application
import com.example.core.DeviceTelemetryMonitor
import com.example.core.GameDownloadManager
import com.example.core.GameStorageManager
import com.example.core.MinecraftLaunchEngine
import com.example.data.api.AdoptiumApiService
import com.example.data.api.MicrosoftAuthService
import com.example.data.api.ModrinthApiService
import com.example.data.api.MojangApiService
import com.example.data.local.AngkorDatabase
import com.example.data.local.LauncherPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val storage = GameStorageManager(application).apply { initializeGameDirectories() }
    val database = AngkorDatabase.getInstance(application)
    val dao = database.angkorDao()
    val preferences = LauncherPreferences(application)
    val telemetry = DeviceTelemetryMonitor(application)

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "AngkorClient/1.0.0 (Android; PheapKhmer)")
                .build()
            chain.proceed(req)
        }
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://api.modrinth.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val mojangApi: MojangApiService = retrofit.create(MojangApiService::class.java)
    val modrinthApi: ModrinthApiService = retrofit.create(ModrinthApiService::class.java)
    val adoptiumApi: AdoptiumApiService = retrofit.create(AdoptiumApiService::class.java)
    val microsoftAuth = MicrosoftAuthService(okHttpClient, moshi)
    val downloadManager = GameDownloadManager(okHttpClient)
    val launchEngine = MinecraftLaunchEngine(storage)
}

class AngkorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.telemetry.start()
    }
}
