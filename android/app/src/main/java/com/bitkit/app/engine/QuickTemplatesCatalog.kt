package com.bitkit.app.engine

import com.bitkit.app.data.QuickTemplateParam
import com.bitkit.app.data.QuickTemplateSpec
import com.bitkit.app.data.TemplateCategory

/**
 * BitKit's 24 Quick Templates catalog ported directly from views/converter-quick.html
 * Uses BitKit's exact verified 11-locale quick.* keys (zero hardcoded UI text).
 */
object QuickTemplatesCatalog {
    val all: List<QuickTemplateSpec> = listOf(
        // === CONVERSION & EXPORT ===
        QuickTemplateSpec(
            id = "smart_convert",
            category = TemplateCategory.FORMAT,
            titleKey = "quick.smartTitle",
            descKey = "quick.smartDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "dl.format",
                options = listOf("mp4" to "MP4 (H.264)", "mkv" to "MKV (H.264)", "webm" to "WebM (VP9)"),
                defaultValue = "mp4"
            )
        ),
        QuickTemplateSpec(
            id = "audio_only",
            category = TemplateCategory.FORMAT,
            titleKey = "quick.audioTitle",
            descKey = "quick.audioDesc",
            outputExt = "mp3",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "dl.audioFormat",
                options = listOf(
                    "mp3" to "MP3 320k",
                    "m4a" to "M4A (AAC)",
                    "opus" to "Opus 192k",
                    "flac" to "FLAC",
                    "wav" to "WAV"
                ),
                defaultValue = "mp3"
            )
        ),
        QuickTemplateSpec(
            id = "video_mute",
            category = TemplateCategory.FORMAT,
            titleKey = "quick.muteTitle",
            descKey = "quick.muteDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "gif",
            category = TemplateCategory.FORMAT,
            titleKey = "quick.gifTitle",
            descKey = "quick.gifDesc",
            outputExt = "gif"
        ),
        QuickTemplateSpec(
            id = "webp_anim",
            category = TemplateCategory.FORMAT,
            titleKey = "quick.webpTitle",
            descKey = "quick.webpDesc",
            outputExt = "webp"
        ),
        QuickTemplateSpec(
            id = "max_compression",
            category = TemplateCategory.FORMAT,
            titleKey = "quick.maxCompTitle",
            descKey = "quick.maxCompDesc",
            outputExt = "mp4"
        ),

        // === SOCIAL MEDIA & PLATFORMS ===
        QuickTemplateSpec(
            id = "tiktok",
            category = TemplateCategory.PLATFORM,
            titleKey = "quick.tiktokTitle",
            descKey = "quick.tiktokDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "discord_basic",
            category = TemplateCategory.PLATFORM,
            titleKey = "quick.basicTitle",
            descKey = "quick.basicDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "discord_nitro",
            category = TemplateCategory.PLATFORM,
            titleKey = "quick.nitroTitle",
            descKey = "quick.nitroDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "whatsapp",
            category = TemplateCategory.PLATFORM,
            titleKey = "quick.whatsappTitle",
            descKey = "quick.whatsappDesc",
            outputExt = "mp4"
        ),

        // === VIDEO EDITING & EFFECTS ===
        QuickTemplateSpec(
            id = "trim",
            category = TemplateCategory.EDIT,
            titleKey = "quick.trimTitle",
            descKey = "quick.trimDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "timelapse",
            category = TemplateCategory.EDIT,
            titleKey = "quick.timelapseTitle",
            descKey = "quick.timelapseDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.speedMultiplier",
                options = listOf("2" to "2x", "4" to "4x", "8" to "8x"),
                defaultValue = "4"
            )
        ),
        QuickTemplateSpec(
            id = "slowmo",
            category = TemplateCategory.EDIT,
            titleKey = "quick.slowmoTitle",
            descKey = "quick.slowmoDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.slowMultiplier",
                options = listOf("2" to "0.5x", "4" to "0.25x"),
                defaultValue = "2"
            )
        ),
        QuickTemplateSpec(
            id = "rotate",
            category = TemplateCategory.EDIT,
            titleKey = "quick.rotateTitle",
            descKey = "quick.rotateDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.rotateParam",
                options = listOf("90R" to "90° ↻", "90L" to "90° ↺", "180" to "180°", "flipH" to "↔", "flipV" to "↕"),
                defaultValue = "90R"
            )
        ),
        QuickTemplateSpec(
            id = "reverse",
            category = TemplateCategory.EDIT,
            titleKey = "quick.reverseTitle",
            descKey = "quick.reverseDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "thumbnail",
            category = TemplateCategory.EDIT,
            titleKey = "quick.thumbnailTitle",
            descKey = "quick.thumbnailDesc",
            outputExt = "jpg",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.timeSeconds",
                options = listOf("1" to "1s", "3" to "3s", "5" to "5s", "10" to "10s"),
                defaultValue = "3"
            )
        ),

        // === AUDIO ===
        QuickTemplateSpec(
            id = "volume_boost",
            category = TemplateCategory.AUDIO,
            titleKey = "quick.volumeTitle",
            descKey = "quick.volumeDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.volumeLevel",
                options = listOf("150" to "150%", "200" to "200%", "300" to "300%"),
                defaultValue = "200"
            )
        ),
        QuickTemplateSpec(
            id = "loudnorm",
            category = TemplateCategory.AUDIO,
            titleKey = "quick.loudnormTitle",
            descKey = "quick.loudnormDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "audio_denoise",
            category = TemplateCategory.AUDIO,
            titleKey = "quick.audioDenoiseTitle",
            descKey = "quick.audioDenoiseDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.strength",
                options = listOf("30" to "30%", "50" to "50%", "80" to "80%"),
                defaultValue = "50"
            )
        ),

        // === FILTERS & TOOLS ===
        QuickTemplateSpec(
            id = "denoise",
            category = TemplateCategory.FILTERS,
            titleKey = "quick.denoiseTitle",
            descKey = "quick.denoiseDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.strength",
                options = listOf("30" to "30%", "50" to "50%", "80" to "80%"),
                defaultValue = "50"
            )
        ),
        QuickTemplateSpec(
            id = "sharpen",
            category = TemplateCategory.FILTERS,
            titleKey = "quick.sharpenTitle",
            descKey = "quick.sharpenDesc",
            outputExt = "mp4",
            param = QuickTemplateParam(
                key = "value",
                labelKey = "quick.strength",
                options = listOf("30" to "30%", "50" to "50%", "80" to "80%"),
                defaultValue = "50"
            )
        ),
        QuickTemplateSpec(
            id = "deshake",
            category = TemplateCategory.FILTERS,
            titleKey = "quick.deshakeTitle",
            descKey = "quick.deshakeDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "grayscale",
            category = TemplateCategory.FILTERS,
            titleKey = "quick.grayscaleTitle",
            descKey = "quick.grayscaleDesc",
            outputExt = "mp4"
        ),
        QuickTemplateSpec(
            id = "hdr2sdr",
            category = TemplateCategory.FILTERS,
            titleKey = "quick.hdr2sdrTitle",
            descKey = "quick.hdr2sdrDesc",
            outputExt = "mp4"
        )
    )
}
