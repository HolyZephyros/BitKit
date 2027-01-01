package com.bitkit.app

import com.bitkit.app.data.CookieStore
import com.bitkit.app.data.CustomConvertConfig
import com.bitkit.app.engine.AppUpdater
import com.bitkit.app.engine.DownloadEngine
import com.bitkit.app.engine.FfmpegCommandBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FfmpegCommandBuilderTest {

    @Test
    fun dynamicCrfScalesWithResolution() {
        assertEquals(18, FfmpegCommandBuilder.dynamicCrf(1080, 18))
        assertEquals(22, FfmpegCommandBuilder.dynamicCrf(2160, 18))
        assertTrue(FfmpegCommandBuilder.dynamicCrf(480, 18) < 18)
    }

    @Test
    fun atempoChainsOutOfRangeSpeeds() {
        val fast = FfmpegCommandBuilder.buildAtempoChain(8.0)
        assertEquals(listOf("atempo=2.0", "atempo=2.0", "atempo=2.0000"), fast)

        val slow = FfmpegCommandBuilder.buildAtempoChain(0.25)
        assertEquals(listOf("atempo=0.5", "atempo=0.5000"), slow)
    }

    @Test
    fun buildsQuickTemplatesCorrectly() {
        val audio = FfmpegCommandBuilder.buildQuickTemplate(
            templateId = "audio_only",
            inputPath = "/tmp/in.mp4",
            outputPath = "/tmp/out.mp4",
            sourceDurationSec = 60.0,
            sourceHeight = 1080,
            paramValue = "mp3"
        )
        assertEquals("mp3", audio.outputExt)
        assertTrue(audio.args.contains("-vn"))
        assertTrue(audio.args.contains("libmp3lame"))
        assertTrue(audio.args.last().endsWith(".mp3"))

        val discord = FfmpegCommandBuilder.buildQuickTemplate(
            templateId = "discord_basic",
            inputPath = "/tmp/in.mp4",
            outputPath = "/tmp/out.mp4",
            sourceDurationSec = 30.0,
            sourceHeight = 1080
        )
        assertEquals("mp4", discord.outputExt)
        assertTrue(discord.args.contains("-maxrate"))

        val timelapse = FfmpegCommandBuilder.buildQuickTemplate(
            templateId = "timelapse",
            inputPath = "/tmp/in.mp4",
            outputPath = "/tmp/out.mp4",
            sourceDurationSec = 40.0,
            sourceHeight = 1080,
            paramValue = "4"
        )
        assertEquals(0.25, timelapse.durationMultiplier, 0.001)
    }

    @Test
    fun buildsCustomConvertArgs() {
        val plan = FfmpegCommandBuilder.buildCustomConvert(
            inputPath = "/tmp/video.mkv",
            outputPath = "/tmp/out.mp4",
            config = CustomConvertConfig(
                outputFormat = "mp4",
                videoCodec = "libx264",
                audioCodec = "aac",
                crf = 21,
                resolution = "720",
                fps = "30",
                audioBitrate = "192k"
            )
        )
        assertEquals("mp4", plan.outputExt)
        assertTrue(plan.args.contains("scale=-2:720,fps=30"))
        assertTrue(plan.args.contains("-crf"))
        assertTrue(plan.args.contains("21"))
    }

    @Test
    fun semverComparisonWorks() {
        assertTrue(AppUpdater.isNewerVersion("v2.0.4", "v2.0.3"))
        assertTrue(AppUpdater.isNewerVersion("v2.1.0", "v2.0.9"))
        assertFalse(AppUpdater.isNewerVersion("v2.0.3", "v2.0.3"))
        assertFalse(AppUpdater.isNewerVersion("v2.0.2", "v2.0.3"))
    }

    @Test
    fun stripsWarningsFromYtDlpError() {
        val raw = """
            WARNING: Your yt-dlp version (2025.11.12) is older than 90 days!
            WARNING: [youtube] CD-E-LDc384: Some web client https formats have been skipped
            ERROR: unable to download video data: HTTP Error 403: Forbidden
        """.trimIndent()
        assertEquals("unable to download video data: HTTP Error 403: Forbidden", DownloadEngine.cleanError(raw))
    }

    @Test
    fun mergesAndInspectsNetscapeCookiesAcrossPlatforms() {
        val ytText = CookieStore.buildMergedNetscapeText(
            existingNetscape = "",
            newDomainHeaders = listOf(
                ".youtube.com" to "SID=abc123; HSID=def456",
                ".google.com" to "SAPISID=xyz789"
            )
        )
        assertTrue(ytText.startsWith("# Netscape HTTP Cookie File"))
        val ytStatus = CookieStore.parseStatus(ytText)
        assertTrue(ytStatus.hasCookies)
        assertEquals(3, ytStatus.count)
        assertEquals(listOf("YouTube"), ytStatus.connectedSites)

        // Merge Instagram cookies & update existing SID without duplicating
        val mergedText = CookieStore.buildMergedNetscapeText(
            existingNetscape = ytText,
            newDomainHeaders = listOf(
                ".youtube.com" to "SID=updated999",
                ".instagram.com" to "sessionid=ig_tok_1; csrftoken=ig_csrf_2"
            )
        )
        val mergedStatus = CookieStore.parseStatus(mergedText)
        assertEquals(5, mergedStatus.count)
        assertEquals(listOf("YouTube", "Instagram"), mergedStatus.connectedSites)
        assertTrue(mergedText.contains("\tSID\tupdated999"))
        assertFalse(mergedText.contains("\tSID\tabc123"))
    }

    @Test
    fun detectsTransientAnalyzeErrorsForAutoRetry() {
        assertTrue(DownloadEngine.isTransientAnalyzeError("ERROR: Error -3 while decompressing data: incorrect header check"))
        assertTrue(DownloadEngine.isTransientAnalyzeError("ERROR: [Instagram] Failed to parse JSON (caused by JSONDecodeError(\"Expecting value in '<!DOCTYPE '\"))"))
        assertTrue(DownloadEngine.isCookieHtmlOrZlibError("JSONDecodeError(\"Expecting value in '<!DOCTYPE '\")"))
        assertFalse(DownloadEngine.isTransientAnalyzeError("ERROR: Private video. Sign in if you've been granted access"))
    }
}
