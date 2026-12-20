package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Choreographer
import android.view.WindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.roundToInt

data class DeviceTelemetry(
    val fps: Int = 60,
    val displayRefreshHz: Int = 60,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val ramAvailMb: Long = 0L,
    val ramPercent: Int = 0,
    val jvmHeapUsedMb: Long = 0L,
    val jvmHeapMaxMb: Long = 0L,
    val cpuPercent: Int = 0,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val deviceAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
    val supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val storageFreeGb: Double = 0.0,
    val storageTotalGb: Double = 0.0,
    val isLowMemory: Boolean = false
)

class DeviceTelemetryMonitor(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activityManager =
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    private val _telemetry = MutableStateFlow(sampleInitial())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    @Volatile
    private var frameCount = 0
    @Volatile
    private var lastFpsTimestampNs = 0L
    @Volatile
    private var measuredFps = 60
    @Volatile
    private var choreographerRunning = false

    private var lastCpuTotal = 0L
    private var lastCpuIdle = 0L
    private var lastProcCpuTimeMs = 0L
    private var lastWallTimeMs = System.currentTimeMillis()

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!choreographerRunning) return
            if (lastFpsTimestampNs == 0L) {
                lastFpsTimestampNs = frameTimeNanos
            }
            frameCount++
            val elapsedNs = frameTimeNanos - lastFpsTimestampNs
            if (elapsedNs >= 500_000_000L) { // sample every 0.5s
                val fpsNow = (frameCount * 1_000_000_000.0 / elapsedNs).roundToInt()
                    .coerceIn(1, 240)
                measuredFps = fpsNow
                frameCount = 0
                lastFpsTimestampNs = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun sampleInitial(): DeviceTelemetry {
        val mem = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(mem)
        val totalMb = mem.totalMem / (1024L * 1024L)
        val availMb = mem.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        val storage = readStorageStats()
        return DeviceTelemetry(
            fps = readDisplayRefreshRate(),
            displayRefreshHz = readDisplayRefreshRate(),
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            ramAvailMb = availMb,
            ramPercent = if (totalMb > 0) ((usedMb * 100f) / totalMb).roundToInt() else 0,
            storageFreeGb = storage.first,
            storageTotalGb = storage.second,
            isLowMemory = mem.lowMemory
        )
    }

    fun start() {
        startFpsMonitoring()
        scope.launch {
            while (isActive) {
                _telemetry.value = sampleNow()
                delay(1500L)
            }
        }
    }

    fun startFpsMonitoring() {
        if (choreographerRunning) return
        choreographerRunning = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stopFpsMonitoring() {
        choreographerRunning = false
    }

    private fun sampleNow(): DeviceTelemetry {
        val mem = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(mem)
        val totalMb = mem.totalMem / (1024L * 1024L)
        val availMb = mem.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val rt = Runtime.getRuntime()
        val heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        val heapMaxMb = rt.maxMemory() / (1024L * 1024L)

        val cpuPct = readCpuUsagePercent()
        val storage = readStorageStats()
        val refresh = readDisplayRefreshRate()

        return DeviceTelemetry(
            fps = measuredFps.coerceAtLeast(1),
            displayRefreshHz = refresh,
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            ramAvailMb = availMb,
            ramPercent = if (totalMb > 0) ((usedMb * 100f) / totalMb).roundToInt() else 0,
            jvmHeapUsedMb = heapUsedMb,
            jvmHeapMaxMb = heapMaxMb,
            cpuPercent = cpuPct,
            cpuCores = rt.availableProcessors(),
            storageFreeGb = storage.first,
            storageTotalGb = storage.second,
            isLowMemory = mem.lowMemory
        )
    }

    private fun readCpuUsagePercent(): Int {
        // First try /proc/stat (works on older Android), fallback to app process /proc/self/stat
        try {
            RandomAccessFile("/proc/stat", "r").use { reader ->
                val line = reader.readLine()
                if (line != null && line.startsWith("cpu ")) {
                    val tokens = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                    if (tokens.size >= 4) {
                        val idle = tokens[3] + (tokens.getOrNull(4) ?: 0L)
                        val total = tokens.sum()
                        val dTotal = total - lastCpuTotal
                        val dIdle = idle - lastCpuIdle
                        lastCpuTotal = total
                        lastCpuIdle = idle
                        if (dTotal > 0L) {
                            return (((dTotal - dIdle) * 100.0) / dTotal).roundToInt().coerceIn(0, 100)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // SELinux restricts /proc/stat on Android 8+; measure app CPU time ratio via /proc/self/stat
        }

        return try {
            val statText = File("/proc/self/stat").readText()
            val afterParen = statText.substringAfterLast(')')
            val fields = afterParen.trim().split(Regex("\\s+"))
            // utime = 11, stime = 12 (0-indexed after comm)
            val utime = fields.getOrNull(11)?.toLongOrNull() ?: 0L
            val stime = fields.getOrNull(12)?.toLongOrNull() ?: 0L
            val procTicks = utime + stime
            val nowMs = System.currentTimeMillis()
            val dtMs = (nowMs - lastWallTimeMs).coerceAtLeast(1L)
            val dpTicks = (procTicks - lastProcCpuTimeMs).coerceAtLeast(0L)
            lastWallTimeMs = nowMs
            lastProcCpuTimeMs = procTicks
            // Linux USER_HZ is typically 100 ticks/sec => 10ms per tick
            val procMs = dpTicks * 10L
            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            ((procMs * 100.0) / (dtMs * cores)).roundToInt().coerceIn(0, 100)
        } catch (_: Exception) {
            0
        }
    }

    private fun readStorageStats(): Pair<Double, Double> {
        return try {
            val path = context.getExternalFilesDir(null) ?: Environment.getDataDirectory()
            val stat = StatFs(path.absolutePath)
            val free = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val total = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            free to total
        } catch (_: Exception) {
            0.0 to 0.0
        }
    }

    @Suppress("DEPRECATION")
    private fun readDisplayRefreshRate(): Int {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.defaultDisplay.refreshRate.roundToInt().coerceIn(30, 240)
        } catch (_: Exception) {
            60
        }
    }

    fun recommendedMaxAllocationMb(): Int {
        val total = _telemetry.value.ramTotalMb.toInt()
        if (total <= 0) return 4096
        // Recommend leaving headroom for Android OS
        return ((total * 0.65).toInt() / 256 * 256).coerceIn(1024, 8192)
    }
}
