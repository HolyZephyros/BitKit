package com.bitkit.app.data

import kotlinx.serialization.Serializable

enum class NavTab {
    DOWNLOADER, CONVERTER, HISTORY, SETTINGS
}

enum class DownloadMode {
    VIDEO, AUDIO
}

enum class SaveFolder(val displayLabel: String) {
    DOWNLOADS("Downloads/BitKit"),
    MOVIES("Movies/BitKit"),
    MUSIC("Music/BitKit")
}

enum class ConverterTab {
    QUICK, PRO
}

@Serializable
data class AppSettings(
    val language: String = "tr",
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val useAria2c: Boolean = false,
    val maxConcurrentDownloads: Int = 1,
    val defaultVideoFormat: String = "mp4",
    val defaultAudioFormat: String = "mp3"
)

@Serializable
data class HistoryItem(
    val id: String,
    val type: String, // "download" | "convert"
    val title: String,
    val url: String = "",
    val format: String = "",
    val outputPath: String = "",
    val publicUri: String = "",
    val thumbnail: String = "",
    val fileSizeBytes: Long = 0L,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AnalyzedMedia(
    val url: String,
    val title: String,
    val uploader: String,
    val durationSec: Long,
    val thumbnail: String,
    val availableHeights: List<Int>,
    val formatCount: Int,
    val isPlaylist: Boolean = false,
    val playlistCount: Int = 1
)

data class ProbedMedia(
    val uriString: String,
    val localPath: String,
    val displayName: String,
    val durationSec: Double,
    val width: Int,
    val height: Int,
    val videoCodec: String,
    val audioCodec: String,
    val sizeBytes: Long
)

enum class JobType { DOWNLOAD, CONVERT }
enum class JobStatus { RUNNING, POSTPROCESSING, COMPLETED, ERROR, CANCELLED }

data class ActiveJob(
    val id: String,
    val type: JobType,
    val title: String,
    val formatBadge: String,
    val progress: Float = 0f,
    val speed: String = "",
    val eta: String = "",
    val status: JobStatus = JobStatus.RUNNING,
    val statusNote: String = "",
    val outputPath: String = "",
    val publicUri: String = "",
    val errorMessage: String = ""
)

data class DownloadOptions(
    val url: String,
    val title: String,
    val thumbnail: String = "",
    val mode: DownloadMode = DownloadMode.VIDEO,
    val qualityHeight: Int? = null, // null = best
    val videoFormat: String = "mp4",
    val audioFormat: String = "mp3",
    val audioBitrate: String = "best", // best, 320, 192, 128, 64
    val trimStart: String = "",
    val trimEnd: String = "",
    val saveFolder: SaveFolder = SaveFolder.DOWNLOADS,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val useAria2c: Boolean = false
)

enum class TemplateCategory(val titleKey: String) {
    FORMAT("quick.catConversion"),
    PLATFORM("quick.catSocial"),
    EDIT("quick.catEditing"),
    AUDIO("quick.audioTitle"),
    FILTERS("quick.catTools")
}

data class QuickTemplateParam(
    val key: String,
    val labelKey: String,
    val options: List<Pair<String, String>> = emptyList(), // value -> label or i18n key
    val defaultValue: String = ""
)

data class QuickTemplateSpec(
    val id: String,
    val category: TemplateCategory,
    val titleKey: String,
    val descKey: String,
    val outputExt: String,
    val param: QuickTemplateParam? = null
)

data class CustomConvertConfig(
    val outputFormat: String = "mp4",
    val videoCodec: String = "libx264",
    val audioCodec: String = "aac",
    val crf: Int = 20,
    val resolution: String = "original", // original, 1080, 720, 480
    val fps: String = "original",        // original, 60, 30, 24
    val audioBitrate: String = "192k"
)

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val updateAvailable: Boolean,
    val apkUrl: String? = null,
    val releaseUrl: String = ""
)

sealed class EngineState {
    data object Initializing : EngineState()
    data class Ready(val ytdlpVersion: String) : EngineState()
    data class Error(val message: String) : EngineState()
}
