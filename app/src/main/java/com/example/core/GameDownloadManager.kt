package com.example.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    VERIFYING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val url: String,
    val destinationPath: String,
    val expectedSha1: String? = null,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val errorMessage: String? = null,
    val speedBytesPerSec: Long = 0L
) {
    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        else if (status == DownloadStatus.COMPLETED) 1f else 0f
}

class GameDownloadManager(
    private val client: OkHttpClient
) {
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val cancelledIds = mutableSetOf<String>()

    fun cancelTask(taskId: String) {
        cancelledIds.add(taskId)
        updateTask(taskId) { it.copy(status = DownloadStatus.CANCELLED) }
    }

    fun clearCompleted() {
        _tasks.update { list ->
            list.filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.VERIFYING }
        }
    }

    suspend fun downloadFile(
        title: String,
        subtitle: String,
        url: String,
        destinationFile: File,
        expectedSha1: String? = null,
        knownSize: Long = 0L
    ): Result<File> = withContext(Dispatchers.IO) {
        val taskId = UUID.randomUUID().toString()
        val task = DownloadTask(
            id = taskId,
            title = title,
            subtitle = subtitle,
            url = url,
            destinationPath = destinationFile.absolutePath,
            expectedSha1 = expectedSha1,
            totalBytes = knownSize,
            status = DownloadStatus.DOWNLOADING
        )
        _tasks.update { listOf(task) + it.take(30) }

        val tempFile = File(destinationFile.parentFile, "${destinationFile.name}.part")
        try {
            destinationFile.parentFile?.mkdirs()

            // Reuse existing verified file if SHA-1 matches
            if (destinationFile.exists() && !expectedSha1.isNullOrBlank()) {
                val existingSha = computeSha1(destinationFile)
                if (existingSha.equals(expectedSha1, ignoreCase = true)) {
                    updateTask(taskId) {
                        it.copy(
                            status = DownloadStatus.COMPLETED,
                            downloadedBytes = destinationFile.length(),
                            totalBytes = destinationFile.length()
                        )
                    }
                    return@withContext Result.success(destinationFile)
                }
            }

            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    error("HTTP ${res.code} downloading $title")
                }
                val body = res.body ?: error("Empty response body")
                val total = if (body.contentLength() > 0L) body.contentLength() else knownSize
                var downloaded = 0L
                val startMs = System.currentTimeMillis()
                var lastUiUpdateMs = 0L
                val digest = if (!expectedSha1.isNullOrBlank()) MessageDigest.getInstance("SHA-1") else null

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (cancelledIds.contains(taskId)) {
                                tempFile.delete()
                                throw CancellationException("Cancelled by user")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest?.update(buffer, 0, read)
                            downloaded += read

                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastUiUpdateMs >= 120L) {
                                val elapsedSec = ((nowMs - startMs) / 1000.0).coerceAtLeast(0.1)
                                updateTask(taskId) {
                                    it.copy(
                                        downloadedBytes = downloaded,
                                        totalBytes = if (total > 0) total else downloaded,
                                        speedBytesPerSec = (downloaded / elapsedSec).toLong()
                                    )
                                }
                                lastUiUpdateMs = nowMs
                            }
                        }
                    }
                }

                if (!expectedSha1.isNullOrBlank() && digest != null) {
                    updateTask(taskId) { it.copy(status = DownloadStatus.VERIFYING) }
                    val actualSha1 = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualSha1.equals(expectedSha1, ignoreCase = true)) {
                        tempFile.delete()
                        error("SHA-1 mismatch (expected ${expectedSha1.take(8)}…, got ${actualSha1.take(8)}…)")
                    }
                }

                if (destinationFile.exists()) destinationFile.delete()
                if (!tempFile.renameTo(destinationFile)) {
                    tempFile.copyTo(destinationFile, overwrite = true)
                    tempFile.delete()
                }

                updateTask(taskId) {
                    it.copy(
                        downloadedBytes = destinationFile.length(),
                        totalBytes = destinationFile.length(),
                        status = DownloadStatus.COMPLETED
                    )
                }
            }
            Result.success(destinationFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            updateTask(taskId) { it.copy(status = DownloadStatus.CANCELLED) }
            Result.failure(e)
        } catch (e: Exception) {
            tempFile.delete()
            updateTask(taskId) {
                it.copy(
                    status = DownloadStatus.FAILED,
                    errorMessage = e.message ?: "Download failed"
                )
            }
            Result.failure(e)
        } finally {
            cancelledIds.remove(taskId)
        }
    }

    private fun updateTask(id: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }

    fun computeSha1(file: File): String {
        val md = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
