package com.bitkit.app.engine

import com.bitkit.app.data.CustomConvertConfig
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt

data class BuiltFfmpegPlan(
    val args: List<String>,
    val outputExt: String,
    val durationMultiplier: Double = 1.0
)

/**
 * Pure Kotlin port of src-tauri/src/commands/command_builder.rs
 * Optimized for ARM64 mobile presets (fast/medium x264 presets so phones encode swiftly & coolly).
 */
object FfmpegCommandBuilder {

    fun dynamicCrf(sourceHeight: Int, baseCrf: Int): Int {
        if (sourceHeight <= 0) return baseCrf.coerceIn(14, 42)
        val log2Ratio = ln(sourceHeight.toDouble() / 1080.0) / ln(2.0)
        return (baseCrf + (4.0 * log2Ratio)).roundToInt().coerceIn(14, 42)
    }

    fun buildAtempoChain(targetTempo: Double): List<String> {
        var tempo = targetTempo.coerceAtLeast(0.05)
        val parts = mutableListOf<String>()
        if (tempo < 0.5) {
            while (tempo < 0.5) {
                parts += "atempo=0.5"
                tempo /= 0.5
            }
            parts += String.format(Locale.US, "atempo=%.4f", tempo)
        } else if (tempo > 2.0) {
            while (tempo > 2.0) {
                parts += "atempo=2.0"
                tempo /= 2.0
            }
            parts += String.format(Locale.US, "atempo=%.4f", tempo)
        } else {
            parts += String.format(Locale.US, "atempo=%.4f", tempo)
        }
        return parts
    }

    fun buildQuickTemplate(
        templateId: String,
        inputPath: String,
        outputPath: String,
        sourceDurationSec: Double,
        sourceHeight: Int,
        paramValue: String = "",
        trimStart: String = "",
        trimEnd: String = ""
    ): BuiltFfmpegPlan {
        val args = mutableListOf<String>()
        var ext = QuickTemplatesCatalog.all.find { it.id == templateId }?.outputExt ?: "mp4"
        var multiplier = 1.0

        if (templateId == "trim") {
            if (trimStart.isNotBlank()) args += listOf("-ss", trimStart.trim())
            if (trimEnd.isNotBlank()) args += listOf("-to", trimEnd.trim())
        }

        args += listOf("-i", inputPath, "-y", "-threads", "0")

        when (templateId) {
            "smart_convert" -> {
                val targetFmt = paramValue.ifBlank { "mp4" }
                ext = targetFmt
                val crf = dynamicCrf(sourceHeight, 18).toString()
                when (targetFmt) {
                    "webm" -> args += listOf(
                        "-c:v", "libvpx-vp9", "-crf", crf, "-b:v", "0",
                        "-deadline", "realtime", "-cpu-used", "4", "-row-mt", "1",
                        "-c:a", "libopus", "-b:a", "192k"
                    )
                    else -> args += listOf(
                        "-c:v", "libx264", "-preset", "fast", "-crf", crf,
                        "-c:a", "aac", "-b:a", "256k"
                    )
                }
            }
            "audio_only" -> {
                val afmt = paramValue.ifBlank { "mp3" }
                ext = afmt
                args += "-vn"
                when (afmt) {
                    "mp3" -> args += listOf("-c:a", "libmp3lame", "-b:a", "320k")
                    "m4a" -> args += listOf("-c:a", "aac", "-b:a", "256k")
                    "opus" -> args += listOf("-c:a", "libopus", "-b:a", "192k", "-vbr", "on")
                    "flac" -> args += listOf("-c:a", "flac")
                    "wav" -> args += listOf("-c:a", "pcm_s16le")
                    else -> args += listOf("-c:a", "libmp3lame", "-b:a", "320k")
                }
            }
            "video_mute" -> {
                args += listOf("-an", "-c:v", "copy")
            }
            "gif" -> {
                ext = "gif"
                args += listOf(
                    "-vf", "fps=15,scale=640:-1:flags=lanczos,split[s0][s1];[s0]palettegen[p];[s1][p]paletteuse",
                    "-loop", "0"
                )
            }
            "webp_anim" -> {
                ext = "webp"
                args += listOf(
                    "-c:v", "libwebp", "-lossless", "0", "-q:v", "70",
                    "-loop", "0", "-an",
                    "-vf", "fps=15,scale=640:-1:flags=lanczos"
                )
            }
            "max_compression" -> {
                args += listOf(
                    "-c:v", "libx265", "-preset", "fast",
                    "-crf", dynamicCrf(sourceHeight, 24).toString(),
                    "-tag:v", "hvc1", "-c:a", "aac", "-b:a", "192k"
                )
            }
            "tiktok" -> {
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast",
                    "-crf", dynamicCrf(sourceHeight, 19).toString(),
                    "-vf", "split[original][copy];[copy]scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,boxblur=20:20[bg];[original]scale=1080:1920:force_original_aspect_ratio=decrease[fg];[bg][fg]overlay=(W-w)/2:(H-h)/2,format=yuv420p",
                    "-c:a", "aac", "-b:a", "256k"
                )
            }
            "discord_basic" -> {
                val kbps = if (sourceDurationSec > 0.0) {
                    floor((9.5 * 8192.0) / sourceDurationSec - 128.0).toInt().coerceIn(150, 4500)
                } else 1400
                args += listOf(
                    "-c:v", "libx264", "-preset", "faster",
                    "-b:v", "${kbps}k", "-maxrate", "${kbps}k", "-bufsize", "${kbps * 2}k",
                    "-c:a", "aac", "-b:a", "128k"
                )
            }
            "discord_nitro" -> {
                val kbps = if (sourceDurationSec > 0.0) {
                    floor((48.0 * 8192.0) / sourceDurationSec - 192.0).toInt().coerceIn(400, 12000)
                } else 6000
                args += listOf(
                    "-c:v", "libx264", "-preset", "faster",
                    "-b:v", "${kbps}k", "-maxrate", "${kbps}k", "-bufsize", "${kbps * 2}k",
                    "-c:a", "aac", "-b:a", "256k"
                )
            }
            "whatsapp" -> {
                val kbps = if (sourceDurationSec > 0.0) {
                    floor((15.0 * 8192.0) / sourceDurationSec - 128.0).toInt().coerceIn(200, 8000)
                } else 2500
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast",
                    "-b:v", "${kbps}k", "-maxrate", "${kbps}k", "-bufsize", "${kbps * 2}k",
                    "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "128k"
                )
            }
            "trim" -> {
                args += listOf("-c", "copy")
            }
            "timelapse" -> {
                val speed = (paramValue.toDoubleOrNull() ?: 4.0).coerceAtLeast(1.1)
                multiplier = 1.0 / speed
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", "19",
                    "-vf", String.format(Locale.US, "setpts=%.4f*PTS", 1.0 / speed),
                    "-an"
                )
            }
            "slowmo" -> {
                val slow = (paramValue.toDoubleOrNull() ?: 2.0).coerceAtLeast(1.1)
                multiplier = slow
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", "19",
                    "-vf", String.format(Locale.US, "setpts=%.4f*PTS", slow),
                    "-an"
                )
            }
            "rotate" -> {
                when (paramValue.ifBlank { "90R" }) {
                    "flipH" -> args += listOf("-c:v", "libx264", "-preset", "fast", "-crf", "19", "-c:a", "copy", "-vf", "hflip")
                    "flipV" -> args += listOf("-c:v", "libx264", "-preset", "fast", "-crf", "19", "-c:a", "copy", "-vf", "vflip")
                    "90L" -> args += listOf("-c:v", "libx264", "-preset", "fast", "-crf", "19", "-c:a", "copy", "-vf", "transpose=2")
                    "180" -> args += listOf("-c:v", "libx264", "-preset", "fast", "-crf", "19", "-c:a", "copy", "-vf", "transpose=1,transpose=1")
                    else -> args += listOf("-c:v", "libx264", "-preset", "fast", "-crf", "19", "-c:a", "copy", "-vf", "transpose=1")
                }
            }
            "reverse" -> {
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", "19",
                    "-vf", "reverse", "-c:a", "aac", "-b:a", "256k", "-af", "areverse"
                )
            }
            "thumbnail" -> {
                ext = "jpg"
                var sec = (paramValue.toIntOrNull() ?: 3).coerceAtLeast(0)
                if (sourceDurationSec > 1.0 && sec >= sourceDurationSec) {
                    sec = max(0, sourceDurationSec.toInt() - 1)
                }
                args += listOf("-ss", sec.toString(), "-vframes", "1", "-q:v", "2")
            }
            "volume_boost" -> {
                val vol = (paramValue.toDoubleOrNull() ?: 200.0).coerceIn(50.0, 500.0)
                args += listOf(
                    "-c:v", "copy",
                    "-af", String.format(Locale.US, "volume=%.2f", vol / 100.0),
                    "-c:a", "aac", "-b:a", "256k"
                )
            }
            "loudnorm" -> {
                args += listOf(
                    "-c:v", "copy",
                    "-af", "loudnorm=I=-16:TP=-1.5:LRA=11",
                    "-c:a", "aac", "-b:a", "256k"
                )
            }
            "audio_denoise" -> {
                val v = (paramValue.toDoubleOrNull() ?: 50.0).coerceIn(10.0, 100.0)
                val nr = (4.0 + (v / 100.0) * 20.0).roundToInt()
                args += listOf("-c:v", "copy", "-af", "afftdn=nr=$nr", "-c:a", "aac", "-b:a", "256k")
            }
            "denoise" -> {
                val v = (paramValue.toDoubleOrNull() ?: 50.0).coerceIn(10.0, 100.0)
                val luma = max(1.0, v / 10.0)
                val tmp = max(1.0, (v / 10.0) * 1.5)
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", dynamicCrf(sourceHeight, 19).toString(),
                    "-vf", String.format(Locale.US, "hqdn3d=%.1f:%.1f:%.1f:%.1f", luma, luma, tmp, tmp),
                    "-c:a", "copy"
                )
            }
            "sharpen" -> {
                val v = (paramValue.toDoubleOrNull() ?: 50.0).coerceIn(10.0, 100.0)
                val amt = max(0.2, v / 50.0)
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", dynamicCrf(sourceHeight, 19).toString(),
                    "-vf", String.format(Locale.US, "unsharp=5:5:%.2f", amt),
                    "-c:a", "copy"
                )
            }
            "deshake" -> {
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", dynamicCrf(sourceHeight, 19).toString(),
                    "-vf", "deshake", "-c:a", "copy"
                )
            }
            "grayscale" -> {
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", dynamicCrf(sourceHeight, 19).toString(),
                    "-vf", "format=gray", "-c:a", "copy"
                )
            }
            "hdr2sdr" -> {
                args += listOf(
                    "-c:v", "libx264", "-preset", "fast", "-crf", "19",
                    "-vf", "format=gbrpf32le,tonemap=hable:desat=0,format=yuv420p",
                    "-c:a", "copy"
                )
            }
            else -> {
                args += listOf("-c:v", "libx264", "-preset", "fast", "-crf", "20", "-c:a", "aac", "-b:a", "192k")
            }
        }

        val finalOutput = replaceExt(outputPath, ext)
        args += listOf("-progress", "pipe:1", "-nostats", finalOutput)
        return BuiltFfmpegPlan(args = args, outputExt = ext, durationMultiplier = multiplier)
    }

    fun buildCustomConvert(
        inputPath: String,
        outputPath: String,
        config: CustomConvertConfig
    ): BuiltFfmpegPlan {
        val ext = config.outputFormat.lowercase(Locale.ROOT)
        val isAudioOnly = ext in listOf("mp3", "m4a", "opus", "flac", "wav", "ogg")
        val args = mutableListOf("-i", inputPath, "-y", "-threads", "0")

        if (isAudioOnly) {
            args += "-vn"
            when (ext) {
                "mp3" -> args += listOf("-c:a", "libmp3lame", "-b:a", config.audioBitrate)
                "m4a" -> args += listOf("-c:a", "aac", "-b:a", config.audioBitrate)
                "opus" -> args += listOf("-c:a", "libopus", "-b:a", config.audioBitrate)
                "ogg" -> args += listOf("-c:a", "libvorbis", "-b:a", config.audioBitrate)
                "flac" -> args += listOf("-c:a", "flac")
                "wav" -> args += listOf("-c:a", "pcm_s16le")
            }
        } else {
            val vf = mutableListOf<String>()
            if (config.resolution != "original") {
                val h = config.resolution.toIntOrNull()
                if (h != null && h > 0) vf += "scale=-2:$h"
            }
            if (config.fps != "original") {
                val f = config.fps.toIntOrNull()
                if (f != null && f > 0) vf += "fps=$f"
            }

            val vcodec = if (vf.isNotEmpty() && config.videoCodec == "copy") "libx264" else config.videoCodec
            args += listOf("-c:v", vcodec)
            when (vcodec) {
                "libx264", "libx265" -> {
                    args += listOf("-preset", "fast", "-crf", config.crf.coerceIn(14, 38).toString())
                    if (vcodec == "libx265") args += listOf("-tag:v", "hvc1")
                }
                "libvpx-vp9" -> {
                    args += listOf("-crf", config.crf.coerceIn(18, 42).toString(), "-b:v", "0", "-deadline", "realtime", "-cpu-used", "4")
                }
            }
            if (vf.isNotEmpty()) {
                args += listOf("-vf", vf.joinToString(","))
            }

            if (config.audioCodec == "none") {
                args += "-an"
            } else {
                args += listOf("-c:a", config.audioCodec)
                if (config.audioCodec != "copy" && config.audioCodec != "flac") {
                    args += listOf("-b:a", config.audioBitrate)
                }
            }
        }

        val finalOutput = replaceExt(outputPath, ext)
        args += listOf("-progress", "pipe:1", "-nostats", finalOutput)
        return BuiltFfmpegPlan(args = args, outputExt = ext, durationMultiplier = 1.0)
    }

    private fun replaceExt(path: String, newExt: String): String {
        val dot = path.lastIndexOf('.')
        val base = if (dot > path.lastIndexOf('/')) path.substring(0, dot) else path
        return "$base.$newExt"
    }
}
