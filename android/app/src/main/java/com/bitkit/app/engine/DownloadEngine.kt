package com.bitkit.app.engine

import com.bitkit.app.data.AnalyzedMedia
import com.bitkit.app.data.BitKitRepository
import com.bitkit.app.data.CookieStore
import com.bitkit.app.data.DownloadMode
import com.bitkit.app.data.DownloadOptions
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class DownloadProgressUpdate(
    val percent: Float,
    val speed: String,
    val eta: String,
    val postprocessing: Boolean
)

data class DownloadResult(
    val outputPath: String,
    val publicUri: String,
    val fileName: String,
    val fileSizeBytes: Long
)

class DownloadEngine(
    private val engineManager: EngineManager,
    private val repository: BitKitRepository,
    private val cookieStore: CookieStore
) {
    private val speedRegex = Regex("""at\s+([0-9.]+[KMGTP]?i?B/s)""", RegexOption.IGNORE_CASE)

    private fun attachJsRuntime(req: YoutubeDLRequest) {
        val qjs = engineManager.quickJsBinary()
        if (qjs != null) {
            req.addOption("--js-runtimes", "quickjs:${qjs.absolutePath}")
            req.addOption("--remote-components", "ejs:github")
        }
    }

    private fun attachCookies(req: YoutubeDLRequest) {
        val file = cookieStore.activeCookiesFile()
        if (file != null) {
            req.addOption("--cookies", file.absolutePath)
        }
    }

    suspend fun analyzeUrl(url: String): Result<AnalyzedMedia> = withContext(Dispatchers.IO) {
        runCatching {
            engineManager.ensureInitialized().getOrThrow()
            val req = YoutubeDLRequest(url.trim()).apply {
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--no-update")
                addOption("--socket-timeout", "20")
                attachJsRuntime(this)
                attachCookies(this)
            }
            val info = YoutubeDL.getInstance().getInfo(req)
            val heights = info.formats
                ?.filter { it.height > 0 && it.vcodec != "none" }
                ?.map { it.height }
                ?.distinct()
                ?.sortedDescending()
                ?.take(8)
                ?: emptyList()

            AnalyzedMedia(
                url = url.trim(),
                title = info.title?.ifBlank { info.fulltitle } ?: url.trim(),
                uploader = info.uploader.orEmpty(),
                durationSec = info.duration.toLong().coerceAtLeast(0L),
                thumbnail = info.thumbnail.orEmpty(),
                availableHeights = heights,
                formatCount = info.formats?.size ?: 0
            )
        }.recoverCatching { err ->
            throw IllegalStateException(cleanError(err.message))
        }
    }

    private fun buildDownloadRequest(
        options: DownloadOptions,
        tempJobDir: File,
        fallbackClients: Boolean,
        includeCookies: Boolean
    ): YoutubeDLRequest = YoutubeDLRequest(options.url.trim()).apply {
        addOption("--no-playlist")
        addOption("--no-mtime")
        addOption("--no-warnings")
        addOption("--no-update")
        addOption("--newline")
        addOption("--retries", "3")
        addOption("--fragment-retries", "3")
        addOption("-o", "${tempJobDir.absolutePath}/%(title).110s.%(ext)s")
        attachJsRuntime(this)
        if (includeCookies) {
            attachCookies(this)
        }

        if (fallbackClients) {
            addOption("--rm-cache-dir")
            val clients = if (includeCookies) "tv,mweb,web_safari" else "android_vr,tv,mweb"
            addOption("--extractor-args", "youtube:player_client=$clients")
        }

        if (options.mode == DownloadMode.AUDIO) {
            addOption("-x")
            addOption("--audio-format", options.audioFormat)
            when (options.audioBitrate) {
                "best" -> addOption("--audio-quality", "0")
                "320" -> addOption("--audio-quality", "320K")
                "192" -> addOption("--audio-quality", "192K")
                "128" -> addOption("--audio-quality", "128K")
                "64" -> addOption("--audio-quality", "64K")
                else -> addOption("--audio-quality", "0")
            }
            if (options.embedThumbnail && options.audioFormat in listOf("mp3", "m4a", "opus", "flac")) {
                addOption("--embed-thumbnail")
            }
        } else {
            val fmt = if (options.qualityHeight != null) {
                "bestvideo[height<=${options.qualityHeight}]+bestaudio/best[height<=${options.qualityHeight}]/best"
            } else {
                "bestvideo+bestaudio/best"
            }
            addOption("-f", fmt)
            addOption("--merge-output-format", options.videoFormat)
            if (options.embedThumbnail && options.videoFormat in listOf("mp4", "mkv")) {
                addOption("--embed-thumbnail")
            }
        }

        if (options.embedMetadata) {
            addOption("--add-metadata")
        }

        if (options.trimStart.isNotBlank() || options.trimEnd.isNotBlank()) {
            val start = options.trimStart.ifBlank { "0" }
            val end = options.trimEnd.ifBlank { "inf" }
            addOption("--download-sections", "*$start-$end")
            addOption("--force-keyframes-at-cuts")
        }

        if (options.useAria2c) {
            addOption("--downloader", "libaria2c.so")
            addOption("--external-downloader-args", "aria2c:-x 8 -k 1M")
        }
    }

    suspend fun download(
        jobId: String,
        options: DownloadOptions,
        onProgress: (DownloadProgressUpdate) -> Unit
    ): Result<DownloadResult> = withContext(Dispatchers.IO) {
        val tempJobDir = File(repository.workDir("dl"), jobId)
        tempJobDir.mkdirs()

        fun executeOnce(fallbackClients: Boolean, includeCookies: Boolean) {
            val req = buildDownloadRequest(options, tempJobDir, fallbackClients, includeCookies)
            YoutubeDL.getInstance().execute(req, jobId) { progress, etaInSec, line ->
                val isPost = line.contains("[Merger]") ||
                    line.contains("[ExtractAudio]") ||
                    line.contains("[EmbedThumbnail]") ||
                    line.contains("[Metadata]") ||
                    line.contains("[Fixup")
                val speed = speedRegex.find(line)?.groupValues?.getOrNull(1).orEmpty()
                val etaStr = if (etaInSec > 0) formatEta(etaInSec) else ""
                val pct = when {
                    isPost -> 96f
                    progress >= 0f -> (progress * 0.94f).coerceIn(0f, 94f)
                    else -> -1f
                }
                if (pct >= 0f) {
                    onProgress(DownloadProgressUpdate(pct, speed, etaStr, isPost))
                }
            }
        }

        try {
            engineManager.ensureInitialized().getOrThrow()

            try {
                executeOnce(fallbackClients = false, includeCookies = true)
            } catch (firstErr: Exception) {
                val msg = firstErr.message.orEmpty()
                val needsAuth = msg.contains("Sign in", ignoreCase = true) ||
                    msg.contains("login", ignoreCase = true) ||
                    msg.contains("age", ignoreCase = true)
                val shouldRetry = msg.contains("403", ignoreCase = true) ||
                    msg.contains("SABR", ignoreCase = true) ||
                    needsAuth
                if (shouldRetry) {
                    // Clean partial files & retry with alternative YouTube clients
                    // If blocked by 403/SABR (not auth), omit cookies so android_vr can bypass account PO-token locks
                    tempJobDir.listFiles()?.forEach { it.delete() }
                    executeOnce(fallbackClients = true, includeCookies = needsAuth)
                } else {
                    throw firstErr
                }
            }

            val outputFile = tempJobDir.listFiles()
                ?.filter {
                    it.isFile &&
                        !it.name.endsWith(".part") &&
                        !it.name.endsWith(".ytdl") &&
                        !it.name.endsWith(".webp") &&
                        !it.name.endsWith(".jpg")
                }
                ?.maxByOrNull { it.length() }
                ?: tempJobDir.listFiles()?.filter { it.isFile }?.maxByOrNull { it.length() }
                ?: error("Downloaded file not found")

            val sizeBytes = outputFile.length()
            val (displayPath, publicUri) = repository.exportToPublicDownloads(
                sourceFile = outputFile,
                preferredName = outputFile.name,
                folder = options.saveFolder
            )

            Result.success(
                DownloadResult(
                    outputPath = displayPath,
                    publicUri = publicUri,
                    fileName = outputFile.name,
                    fileSizeBytes = sizeBytes
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(cleanError(e.message)))
        } finally {
            tempJobDir.deleteRecursively()
        }
    }

    fun cancel(jobId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(jobId) }
    }

    private fun formatEta(seconds: Long): String {
        val m = seconds / 60
        val s = seconds % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }

    companion object {
        /**
         * Strips noisy yt-dlp WARNING blocks so UI toasts only display the actual root ERROR.
         */
        fun cleanError(raw: String?): String {
            if (raw.isNullOrBlank()) return "Download error"
            val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val errorLine = lines.lastOrNull { it.startsWith("ERROR:", ignoreCase = true) }
            if (errorLine != null) {
                return errorLine.removePrefix("ERROR:").trim().take(200)
            }
            val nonWarning = lines.lastOrNull { !it.startsWith("WARNING:", ignoreCase = true) }
            return (nonWarning ?: lines.last()).take(200)
        }
    }
}
