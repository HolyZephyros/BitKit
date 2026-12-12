package com.bitkit.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bitkit.app.BitKitApplication
import com.bitkit.app.data.ActiveJob
import com.bitkit.app.data.AnalyzedMedia
import com.bitkit.app.data.AppSettings
import com.bitkit.app.data.AppUpdateInfo
import com.bitkit.app.data.CookieStatus
import com.bitkit.app.data.ConverterTab
import com.bitkit.app.data.CustomConvertConfig
import com.bitkit.app.data.DownloadMode
import com.bitkit.app.data.DownloadOptions
import com.bitkit.app.data.EngineState
import com.bitkit.app.data.HistoryItem
import com.bitkit.app.data.JobStatus
import com.bitkit.app.data.JobType
import com.bitkit.app.data.NavTab
import com.bitkit.app.data.ProbedMedia
import com.bitkit.app.data.SaveFolder
import com.bitkit.app.engine.FfmpegCommandBuilder
import com.bitkit.app.engine.QuickTemplatesCatalog
import com.bitkit.app.service.BitKitMediaService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class BitKitUiState(
    val activeTab: NavTab = NavTab.DOWNLOADER,
    val langVersion: Int = 0, // Bumped on locale switch so Compose recomposes all t() labels cleanly
    val settings: AppSettings = AppSettings(),
    val cookieStatus: CookieStatus = CookieStatus(),
    val engineState: EngineState = EngineState.Initializing,

    // Downloader
    val urlInput: String = "",
    val isAnalyzing: Boolean = false,
    val analyzedMedia: AnalyzedMedia? = null,
    val downloadMode: DownloadMode = DownloadMode.VIDEO,
    val selectedQualityHeight: Int? = null,
    val selectedVideoFormat: String = "mp4",
    val selectedAudioFormat: String = "mp3",
    val selectedAudioBitrate: String = "best",
    val selectedSaveFolder: SaveFolder = SaveFolder.DOWNLOADS,
    val trimStart: String = "",
    val trimEnd: String = "",

    // Converter
    val converterTab: ConverterTab = ConverterTab.QUICK,
    val isProbing: Boolean = false,
    val probedMedia: ProbedMedia? = null,
    val selectedTemplateId: String = "smart_convert",
    val templateParamValue: String = "mp4",
    val convTrimStart: String = "",
    val convTrimEnd: String = "",
    val customConfig: CustomConvertConfig = CustomConvertConfig(),

    // Jobs & History
    val activeJobs: List<ActiveJob> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
    val historyFilter: String = "all", // all | download | convert

    // Updates & Toast
    val isUpdatingYtDlp: Boolean = false,
    val isCheckingAppUpdate: Boolean = false,
    val appUpdateInfo: AppUpdateInfo? = null,
    val apkDownloadPercent: Int? = null,
    val toastMessage: String? = null,
    val toastIsError: Boolean = false
)

class BitKitViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BitKitApplication
    val i18n get() = app.i18n
    val repository get() = app.repository

    private val _ui = MutableStateFlow(
        BitKitUiState(
            settings = app.repository.loadSettings(),
            cookieStatus = app.cookieStore.inspect(),
            history = app.repository.loadHistory()
        )
    )
    val ui: StateFlow<BitKitUiState> = _ui.asStateFlow()

    init {
        val initial = _ui.value.settings
        _ui.update {
            it.copy(
                selectedVideoFormat = initial.defaultVideoFormat,
                selectedAudioFormat = initial.defaultAudioFormat
            )
        }
        initEngines()
    }

    fun t(key: String, params: Map<String, Any?> = emptyMap()): String = i18n.t(key, params)

    private fun initEngines() {
        viewModelScope.launch {
            _ui.update { it.copy(engineState = EngineState.Initializing) }
            val res = app.engineManager.ensureInitialized()
            res.fold(
                onSuccess = { ver ->
                    _ui.update { it.copy(engineState = EngineState.Ready(ver)) }
                },
                onFailure = { err ->
                    _ui.update { it.copy(engineState = EngineState.Error(err.message ?: "Engine init failed")) }
                }
            )
        }
    }

    fun selectTab(tab: NavTab) {
        _ui.update { it.copy(activeTab = tab) }
    }

    fun clearToast() {
        _ui.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String, isError: Boolean = false) {
        _ui.update { it.copy(toastMessage = message, toastIsError = isError) }
    }

    // ===== Incoming Share Sheet URL =====
    fun handleSharedText(rawText: String) {
        val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
        val extracted = urlRegex.find(rawText)?.value ?: return
        _ui.update {
            it.copy(
                activeTab = NavTab.DOWNLOADER,
                urlInput = extracted,
                analyzedMedia = null
            )
        }
        analyzeUrl()
    }

    // ===== Downloader Actions =====
    fun setUrlInput(url: String) {
        _ui.update { it.copy(urlInput = url) }
    }

    fun clearAnalyzedMedia() {
        _ui.update { it.copy(analyzedMedia = null, urlInput = "", trimStart = "", trimEnd = "") }
    }

    fun setDownloadMode(mode: DownloadMode) {
        _ui.update { cur ->
            val adjustedFolder = when {
                mode == DownloadMode.AUDIO && cur.selectedSaveFolder == SaveFolder.MOVIES -> SaveFolder.MUSIC
                mode == DownloadMode.VIDEO && cur.selectedSaveFolder == SaveFolder.MUSIC -> SaveFolder.MOVIES
                else -> cur.selectedSaveFolder
            }
            cur.copy(downloadMode = mode, selectedSaveFolder = adjustedFolder)
        }
    }

    fun setSelectedSaveFolder(folder: SaveFolder) {
        _ui.update { it.copy(selectedSaveFolder = folder) }
    }

    fun setSelectedQualityHeight(height: Int?) {
        _ui.update { it.copy(selectedQualityHeight = height) }
    }

    fun setSelectedVideoFormat(fmt: String) {
        _ui.update { it.copy(selectedVideoFormat = fmt) }
    }

    fun setSelectedAudioFormat(fmt: String) {
        _ui.update { it.copy(selectedAudioFormat = fmt) }
    }

    fun setSelectedAudioBitrate(bitrate: String) {
        _ui.update { it.copy(selectedAudioBitrate = bitrate) }
    }

    fun setTrimRange(start: String, end: String) {
        _ui.update { it.copy(trimStart = start, trimEnd = end) }
    }

    fun analyzeUrl() {
        val url = _ui.value.urlInput.trim()
        if (url.isBlank()) {
            showToast(t("toast.invalidUrl"), isError = true)
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isAnalyzing = true, analyzedMedia = null) }
            val res = app.downloadEngine.analyzeUrl(url)
            res.fold(
                onSuccess = { media ->
                    _ui.update {
                        it.copy(
                            isAnalyzing = false,
                            analyzedMedia = media,
                            selectedQualityHeight = null
                        )
                    }
                },
                onFailure = { err ->
                    _ui.update { it.copy(isAnalyzing = false) }
                    showToast(err.message ?: t("backend.formatInfoFailed"), isError = true)
                }
            )
        }
    }

    fun startDownload() {
        val st = _ui.value
        val url = st.analyzedMedia?.url ?: st.urlInput.trim()
        if (url.isBlank()) {
            showToast(t("toast.invalidUrl"), isError = true)
            return
        }
        val runningDownloads = st.activeJobs.count { it.type == JobType.DOWNLOAD && it.status == JobStatus.RUNNING }
        if (runningDownloads >= st.settings.maxConcurrentDownloads) {
            showToast(t("toast.concurrentLimitReached"), isError = true)
            return
        }

        val jobId = "dl_${UUID.randomUUID().toString().take(8)}"
        val title = st.analyzedMedia?.title ?: url
        val badge = if (st.downloadMode == DownloadMode.AUDIO) {
            st.selectedAudioFormat.uppercase()
        } else {
            val q = st.selectedQualityHeight?.let { "${it}p " } ?: ""
            "$q${st.selectedVideoFormat.uppercase()}"
        }

        val job = ActiveJob(
            id = jobId,
            type = JobType.DOWNLOAD,
            title = title,
            formatBadge = badge,
            status = JobStatus.RUNNING
        )
        _ui.update { it.copy(activeJobs = listOf(job) + it.activeJobs) }
        syncForegroundNotification()

        val opts = DownloadOptions(
            url = url,
            title = title,
            thumbnail = st.analyzedMedia?.thumbnail.orEmpty(),
            mode = st.downloadMode,
            qualityHeight = st.selectedQualityHeight,
            videoFormat = st.selectedVideoFormat,
            audioFormat = st.selectedAudioFormat,
            audioBitrate = st.selectedAudioBitrate,
            trimStart = st.trimStart,
            trimEnd = st.trimEnd,
            saveFolder = st.selectedSaveFolder,
            embedThumbnail = st.settings.embedThumbnail,
            embedMetadata = st.settings.embedMetadata,
            useAria2c = st.settings.useAria2c
        )

        viewModelScope.launch {
            val result = app.downloadEngine.download(jobId, opts) { upd ->
                updateJob(jobId) { cur ->
                    cur.copy(
                        progress = upd.percent,
                        speed = upd.speed,
                        eta = upd.eta,
                        status = if (upd.postprocessing) JobStatus.POSTPROCESSING else JobStatus.RUNNING
                    )
                }
                syncForegroundNotification()
            }

            result.fold(
                onSuccess = { done ->
                    updateJob(jobId) { cur ->
                        cur.copy(
                            progress = 100f,
                            status = JobStatus.COMPLETED,
                            outputPath = done.outputPath,
                            publicUri = done.publicUri
                        )
                    }
                    val hist = app.repository.addHistoryItem(
                        HistoryItem(
                            id = jobId,
                            type = "download",
                            title = done.fileName,
                            url = url,
                            format = badge,
                            outputPath = done.outputPath,
                            publicUri = done.publicUri,
                            thumbnail = opts.thumbnail,
                            fileSizeBytes = done.fileSizeBytes
                        )
                    )
                    _ui.update { it.copy(history = hist) }
                    showToast(t("mobile.savedToDownloads"))
                },
                onFailure = { err ->
                    val current = _ui.value.activeJobs.find { it.id == jobId }
                    if (current?.status != JobStatus.CANCELLED) {
                        updateJob(jobId) { cur ->
                            cur.copy(status = JobStatus.ERROR, errorMessage = err.message ?: "Error")
                        }
                        showToast(err.message ?: t("app.errorOccurred"), isError = true)
                    }
                }
            )
            syncForegroundNotification()
        }
    }

    // ===== Converter Actions =====
    fun setConverterTab(tab: ConverterTab) {
        _ui.update { it.copy(converterTab = tab) }
    }

    fun selectTemplate(templateId: String) {
        val spec = QuickTemplatesCatalog.all.find { it.id == templateId }
        _ui.update {
            it.copy(
                selectedTemplateId = templateId,
                templateParamValue = spec?.param?.defaultValue.orEmpty()
            )
        }
    }

    fun setTemplateParamValue(value: String) {
        _ui.update { it.copy(templateParamValue = value) }
    }

    fun setConvTrimRange(start: String, end: String) {
        _ui.update { it.copy(convTrimStart = start, convTrimEnd = end) }
    }

    fun updateCustomConfig(transform: (CustomConvertConfig) -> CustomConvertConfig) {
        _ui.update { it.copy(customConfig = transform(it.customConfig)) }
    }

    fun onMediaFilePicked(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _ui.update { it.copy(isProbing = true) }
            try {
                val (localFile, displayName) = app.repository.copyUriToLocalCache(uri)
                val probeRes = app.ffmpegEngine.probeMedia(uri.toString(), localFile, displayName)
                probeRes.fold(
                    onSuccess = { probed ->
                        _ui.update { it.copy(isProbing = false, probedMedia = probed) }
                    },
                    onFailure = { err ->
                        _ui.update { it.copy(isProbing = false) }
                        showToast(err.message ?: t("backend.formatInfoFailed"), isError = true)
                    }
                )
            } catch (e: Exception) {
                _ui.update { it.copy(isProbing = false) }
                showToast(e.message ?: t("app.errorOccurred"), isError = true)
            }
        }
    }

    fun startConversion() {
        val st = _ui.value
        val media = st.probedMedia
        if (media == null) {
            showToast(t("quick.errNoFile"), isError = true)
            return
        }

        val jobId = "cv_${UUID.randomUUID().toString().take(8)}"
        val baseName = media.displayName.substringBeforeLast('.').ifBlank { "bitkit_converted" }
        val tempOutDir = app.repository.workDir("conv")
        val rawTempOut = File(tempOutDir, "${jobId}_$baseName.mp4").absolutePath

        val plan = if (st.converterTab == ConverterTab.QUICK) {
            FfmpegCommandBuilder.buildQuickTemplate(
                templateId = st.selectedTemplateId,
                inputPath = media.localPath,
                outputPath = rawTempOut,
                sourceDurationSec = media.durationSec,
                sourceHeight = media.height,
                paramValue = st.templateParamValue,
                trimStart = st.convTrimStart,
                trimEnd = st.convTrimEnd
            )
        } else {
            FfmpegCommandBuilder.buildCustomConvert(
                inputPath = media.localPath,
                outputPath = rawTempOut,
                config = st.customConfig
            )
        }

        val suffix = if (st.converterTab == ConverterTab.QUICK) st.selectedTemplateId else "converted"
        val finalName = "${baseName}_${suffix}.${plan.outputExt}"
        val badge = plan.outputExt.uppercase()

        val job = ActiveJob(
            id = jobId,
            type = JobType.CONVERT,
            title = finalName,
            formatBadge = badge,
            status = JobStatus.RUNNING
        )
        _ui.update { it.copy(activeJobs = listOf(job) + it.activeJobs) }
        syncForegroundNotification()

        viewModelScope.launch {
            val res = app.ffmpegEngine.runConversion(
                jobId = jobId,
                plan = plan,
                preferredOutputName = finalName,
                sourceDurationSec = media.durationSec
            ) { upd ->
                updateJob(jobId) { cur -> cur.copy(progress = upd.percent, speed = upd.speed) }
                syncForegroundNotification()
            }

            res.fold(
                onSuccess = { done ->
                    updateJob(jobId) { cur ->
                        cur.copy(
                            progress = 100f,
                            status = JobStatus.COMPLETED,
                            outputPath = done.outputPath,
                            publicUri = done.publicUri
                        )
                    }
                    val hist = app.repository.addHistoryItem(
                        HistoryItem(
                            id = jobId,
                            type = "convert",
                            title = done.fileName,
                            format = badge,
                            outputPath = done.outputPath,
                            publicUri = done.publicUri,
                            fileSizeBytes = done.fileSizeBytes
                        )
                    )
                    _ui.update { it.copy(history = hist) }
                    showToast(t("mobile.savedToDownloads"))
                },
                onFailure = { err ->
                    val current = _ui.value.activeJobs.find { it.id == jobId }
                    if (current?.status != JobStatus.CANCELLED) {
                        updateJob(jobId) { cur ->
                            cur.copy(status = JobStatus.ERROR, errorMessage = err.message ?: "Error")
                        }
                        showToast(err.message ?: t("backend.convertFailed"), isError = true)
                    }
                }
            )
            syncForegroundNotification()
        }
    }

    fun cancelJob(jobId: String) {
        val job = _ui.value.activeJobs.find { it.id == jobId } ?: return
        updateJob(jobId) { it.copy(status = JobStatus.CANCELLED) }
        if (job.type == JobType.DOWNLOAD) {
            app.downloadEngine.cancel(jobId)
        } else {
            app.ffmpegEngine.cancel(jobId)
        }
        syncForegroundNotification()
    }

    fun dismissJob(jobId: String) {
        _ui.update { st -> st.copy(activeJobs = st.activeJobs.filterNot { it.id == jobId }) }
    }

    // ===== History Actions =====
    fun setHistoryFilter(filter: String) {
        _ui.update { it.copy(historyFilter = filter) }
    }

    fun clearHistory() {
        app.repository.clearHistory()
        _ui.update { it.copy(history = emptyList()) }
    }

    fun openFile(uriString: String, fileName: String) {
        app.repository.openMediaUri(uriString, fileName)
    }

    fun shareFile(uriString: String, fileName: String) {
        app.repository.shareMediaUri(uriString, fileName)
    }

    // ===== Settings & Updates =====
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_ui.value.settings)
        val langChanged = updated.language != _ui.value.settings.language
        if (langChanged) {
            app.i18n.setLocale(updated.language)
        }
        app.repository.saveSettings(updated)
        _ui.update {
            it.copy(
                settings = updated,
                langVersion = if (langChanged) it.langVersion + 1 else it.langVersion
            )
        }
    }

    // ===== Site Cookies (Auto Login Harvest & cookies.txt Import) =====
    fun refreshCookieStatus(showSavedToast: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = app.cookieStore.inspect()
            _ui.update { it.copy(cookieStatus = status) }
            if (showSavedToast && status.hasCookies) {
                showToast(t("toast.cookiesSet"))
            }
        }
    }

    fun importCookiesUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = app.cookieStore.importFromUri(uri)
            res.fold(
                onSuccess = { status ->
                    _ui.update { it.copy(cookieStatus = status) }
                    showToast(t("toast.cookiesSet"))
                },
                onFailure = { err ->
                    showToast(err.message ?: t("app.errorOccurred"), isError = true)
                }
            )
        }
    }

    fun clearCookies() {
        viewModelScope.launch(Dispatchers.IO) {
            val empty = app.cookieStore.clear()
            _ui.update { it.copy(cookieStatus = empty) }
            showToast(t("toast.cookiesCleared"))
        }
    }

    fun updateYtDlp() {
        if (_ui.value.isUpdatingYtDlp) return
        viewModelScope.launch {
            _ui.update { it.copy(isUpdatingYtDlp = true) }
            val res = app.engineManager.updateYtDlp()
            res.fold(
                onSuccess = { msg ->
                    val ver = app.engineManager.getYtDlpVersion()
                    _ui.update {
                        it.copy(
                            isUpdatingYtDlp = false,
                            engineState = EngineState.Ready(ver)
                        )
                    }
                    showToast(t("toast.updateSuccess", mapOf("tool" to "yt-dlp")) + " ($msg)")
                },
                onFailure = { err ->
                    _ui.update { it.copy(isUpdatingYtDlp = false) }
                    showToast(err.message ?: t("toast.updateFailed", mapOf("tool" to "yt-dlp")), isError = true)
                }
            )
        }
    }

    fun checkAppUpdate() {
        if (_ui.value.isCheckingAppUpdate) return
        viewModelScope.launch {
            _ui.update { it.copy(isCheckingAppUpdate = true) }
            val res = app.appUpdater.checkForUpdate()
            res.fold(
                onSuccess = { info ->
                    _ui.update { it.copy(isCheckingAppUpdate = false, appUpdateInfo = info) }
                    if (!info.updateAvailable) {
                        showToast(t("toast.systemReady"))
                    }
                },
                onFailure = { err ->
                    _ui.update { it.copy(isCheckingAppUpdate = false) }
                    showToast(t("toast.updateError", mapOf("error" to (err.message ?: "Network"))), isError = true)
                }
            )
        }
    }

    fun installAppUpdate() {
        val apkUrl = _ui.value.appUpdateInfo?.apkUrl ?: return
        viewModelScope.launch {
            _ui.update { it.copy(apkDownloadPercent = 0) }
            val res = app.appUpdater.downloadAndInstallApk(apkUrl) { pct ->
                _ui.update { it.copy(apkDownloadPercent = pct) }
            }
            _ui.update { it.copy(apkDownloadPercent = null) }
            res.onFailure { err ->
                showToast(t("toast.updateError", mapOf("error" to (err.message ?: "APK"))), isError = true)
            }
        }
    }

    private fun updateJob(jobId: String, transform: (ActiveJob) -> ActiveJob) {
        _ui.update { st ->
            st.copy(activeJobs = st.activeJobs.map { if (it.id == jobId) transform(it) else it })
        }
    }

    private fun syncForegroundNotification() {
        val running = _ui.value.activeJobs.filter {
            it.status == JobStatus.RUNNING || it.status == JobStatus.POSTPROCESSING
        }
        if (running.isEmpty()) {
            BitKitMediaService.stop(app)
        } else {
            val first = running.first()
            val pct = first.progress.toInt().coerceIn(0, 100)
            val sub = buildString {
                append("$pct%")
                if (first.speed.isNotBlank()) append(" • ${first.speed}")
                if (first.eta.isNotBlank()) append(" • ${first.eta}")
            }
            BitKitMediaService.updateProgress(app, first.title, sub, pct)
        }
    }
}
