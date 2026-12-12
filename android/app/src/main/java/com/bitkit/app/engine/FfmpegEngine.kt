package com.bitkit.app.engine

import com.bitkit.app.data.BitKitRepository
import com.bitkit.app.data.ProbedMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class ConvertProgressUpdate(
    val percent: Float,
    val speed: String
)

data class ConvertResult(
    val outputPath: String,
    val publicUri: String,
    val fileName: String,
    val fileSizeBytes: Long
)

class FfmpegEngine(
    private val engineManager: EngineManager,
    private val repository: BitKitRepository
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val activeProcesses = ConcurrentHashMap<String, Process>()

    suspend fun probeMedia(uriString: String, localFile: File, displayName: String): Result<ProbedMedia> =
        withContext(Dispatchers.IO) {
            runCatching {
                engineManager.ensureInitialized().getOrThrow()
                val ffprobe = engineManager.ffprobeBinary()
                val cmd = listOf(
                    ffprobe.absolutePath,
                    "-v", "quiet",
                    "-print_format", "json",
                    "-show_format",
                    "-show_streams",
                    localFile.absolutePath
                )
                val pb = ProcessBuilder(cmd).apply {
                    environment().putAll(engineManager.nativeEnvironment())
                    redirectErrorStream(false)
                }
                val proc = pb.start()
                val stdout = proc.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                proc.waitFor()

                var duration = 0.0
                var width = 0
                var height = 0
                var vCodec = ""
                var aCodec = ""

                if (stdout.isNotBlank()) {
                    val root = json.parseToJsonElement(stdout).jsonObject
                    duration = root["format"]?.jsonObject?.get("duration")?.jsonPrimitive?.doubleOrNull ?: 0.0
                    val streams = root["streams"]?.jsonArray ?: emptyList()
                    for (el in streams) {
                        val s = el.jsonObject
                        val type = s["codec_type"]?.jsonPrimitive?.content.orEmpty()
                        if (type == "video" && vCodec.isEmpty()) {
                            vCodec = s["codec_name"]?.jsonPrimitive?.content.orEmpty()
                            width = s["width"]?.jsonPrimitive?.intOrNull ?: 0
                            height = s["height"]?.jsonPrimitive?.intOrNull ?: 0
                        } else if (type == "audio" && aCodec.isEmpty()) {
                            aCodec = s["codec_name"]?.jsonPrimitive?.content.orEmpty()
                        }
                    }
                }

                ProbedMedia(
                    uriString = uriString,
                    localPath = localFile.absolutePath,
                    displayName = displayName,
                    durationSec = duration,
                    width = width,
                    height = height,
                    videoCodec = vCodec,
                    audioCodec = aCodec,
                    sizeBytes = localFile.length()
                )
            }
        }

    suspend fun runConversion(
        jobId: String,
        plan: BuiltFfmpegPlan,
        preferredOutputName: String,
        sourceDurationSec: Double,
        onProgress: (ConvertProgressUpdate) -> Unit
    ): Result<ConvertResult> = withContext(Dispatchers.IO) {
        try {
            engineManager.ensureInitialized().getOrThrow()
            val ffmpeg = engineManager.ffmpegBinary()
            val fullCmd = listOf(ffmpeg.absolutePath) + plan.args
            val outPath = plan.args.last()

            val pb = ProcessBuilder(fullCmd).apply {
                environment().putAll(engineManager.nativeEnvironment())
                redirectErrorStream(false)
            }
            val proc = pb.start()
            activeProcesses[jobId] = proc

            val stderrLines = ArrayDeque<String>()
            val stderrThread = Thread {
                runCatching {
                    proc.errorStream.bufferedReader(Charsets.UTF_8).forEachLine { line ->
                        if (stderrLines.size > 30) stderrLines.removeFirst()
                        stderrLines.addLast(line)
                    }
                }
            }.apply { start() }

            val effectiveDuration = (sourceDurationSec * plan.durationMultiplier).coerceAtLeast(0.1)
            var lastSpeed = ""
            proc.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { line ->
                when {
                    line.startsWith("speed=") -> {
                        lastSpeed = line.substringAfter("speed=").trim()
                    }
                    line.startsWith("out_time_us=") -> {
                        val us = line.substringAfter("out_time_us=").trim().toLongOrNull()
                        if (us != null && us >= 0 && sourceDurationSec > 0.0) {
                            val sec = us / 1_000_000.0
                            val pct = ((sec / effectiveDuration) * 100.0).toFloat().coerceIn(0f, 99f)
                            onProgress(ConvertProgressUpdate(pct, lastSpeed))
                        }
                    }
                    line == "progress=end" -> {
                        onProgress(ConvertProgressUpdate(100f, lastSpeed))
                    }
                }
            }

            val exitCode = proc.waitFor()
            stderrThread.join(1500)
            activeProcesses.remove(jobId)

            val outFile = File(outPath)
            if (exitCode != 0 || !outFile.exists() || outFile.length() == 0L) {
                val tail = stderrLines.takeLast(4).joinToString(" | ").ifBlank { "FFmpeg exit code $exitCode" }
                outFile.delete()
                return@withContext Result.failure(IllegalStateException(tail))
            }

            val sizeBytes = outFile.length()
            val (displayPath, publicUri) = repository.exportToPublicDownloads(outFile, preferredOutputName)
            outFile.delete()

            Result.success(
                ConvertResult(
                    outputPath = displayPath,
                    publicUri = publicUri,
                    fileName = preferredOutputName,
                    fileSizeBytes = sizeBytes
                )
            )
        } catch (e: Exception) {
            activeProcesses.remove(jobId)
            Result.failure(e)
        }
    }

    fun cancel(jobId: String) {
        activeProcesses.remove(jobId)?.destroyForcibly()
    }
}
