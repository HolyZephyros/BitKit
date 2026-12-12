package com.bitkit.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bitkit.app.data.DownloadMode
import com.bitkit.app.data.EngineState
import com.bitkit.app.data.JobType
import com.bitkit.app.data.SaveFolder
import com.bitkit.app.ui.BitKitUiState
import com.bitkit.app.ui.BitKitViewModel
import com.bitkit.app.ui.components.BitKitCard
import com.bitkit.app.ui.components.BitKitChipRow
import com.bitkit.app.ui.components.BitKitJobProgressCard
import com.bitkit.app.ui.components.BitKitPrimaryButton
import com.bitkit.app.ui.components.BitKitSegmentToggle
import com.bitkit.app.ui.components.formatDuration
import com.bitkit.app.ui.theme.BitKitColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloaderScreen(
    ui: BitKitUiState,
    vm: BitKitViewModel
) {
    val clipboard = LocalClipboardManager.current
    val downloadJobs = ui.activeJobs.filter { it.type == JobType.DOWNLOAD }
    val engineReady = ui.engineState is EngineState.Ready

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. URL Input & Analyze Card (Always on top, clean & focused)
        item {
            BitKitCard {
                Text(
                    text = vm.t("dl.title"),
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = vm.t("mobile.shareHint"),
                    color = BitKitColors.TextMuted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = ui.urlInput,
                    onValueChange = vm::setUrlInput,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "https://youtube.com/watch?v=...",
                            color = BitKitColors.TextDisabled,
                            fontSize = 13.sp
                        )
                    },
                    trailingIcon = {
                        if (ui.urlInput.isNotEmpty()) {
                            IconButton(onClick = { vm.clearAnalyzedMedia() }) {
                                Icon(Icons.Rounded.Clear, null, tint = BitKitColors.TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.analyzeUrl() }),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BitKitColors.BgInput,
                        unfocusedContainerColor = BitKitColors.BgInput,
                        focusedBorderColor = BitKitColors.AccentTealHover,
                        unfocusedBorderColor = BitKitColors.GlassBorder,
                        focusedTextColor = BitKitColors.TextPrimary,
                        unfocusedTextColor = BitKitColors.TextPrimary
                    )
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = clipboard.getText()?.text.orEmpty().trim()
                            if (text.isNotEmpty()) {
                                vm.setUrlInput(text)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BitKitColors.GlassBorder),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = BitKitColors.TextSecondary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(vm.t("mobile.paste"), color = BitKitColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    BitKitPrimaryButton(
                        text = if (ui.isAnalyzing) vm.t("settings.checking") else vm.t("dl.analyze"),
                        icon = if (ui.isAnalyzing) null else Icons.Rounded.Search,
                        enabled = !ui.isAnalyzing && engineReady && ui.urlInput.isNotBlank(),
                        onClick = vm::analyzeUrl,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (ui.isAnalyzing) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = BitKitColors.AccentTealBright
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(vm.t("settings.checking"), color = BitKitColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        // 2. Clean Empty State when no media is analyzed yet (No cluttered premature options!)
        if (ui.analyzedMedia == null && !ui.isAnalyzing && downloadJobs.isEmpty()) {
            item {
                BitKitCard(backgroundColor = BitKitColors.BgSecondary.copy(alpha = 0.7f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = vm.t("toast.analyzeFirst"),
                            color = BitKitColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("YouTube", "Instagram", "TikTok", "X / Twitter", "Reddit", "1000+").forEach { site ->
                                Surface(
                                    color = BitKitColors.BgElevated,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, BitKitColors.GlassBorder)
                                ) {
                                    Text(
                                        text = site,
                                        color = BitKitColors.TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Analyzed Media Preview + Format/Quality/Folder Options (Shown ONLY AFTER analysis!)
        item {
            AnimatedVisibility(
                visible = ui.analyzedMedia != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val media = ui.analyzedMedia ?: return@AnimatedVisibility
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Media Preview Card
                    BitKitCard(borderColor = BitKitColors.AccentTeal.copy(alpha = 0.45f)) {
                        if (media.thumbnail.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BitKitColors.BgDeepest)
                            ) {
                                AsyncImage(
                                    model = media.thumbnail,
                                    contentDescription = media.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color(0xB807070C),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(30.dp)
                                ) {
                                    IconButton(onClick = { vm.clearAnalyzedMedia() }) {
                                        Icon(Icons.Rounded.Clear, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (media.durationSec > 0) {
                                    Surface(
                                        color = Color(0xCC07070C),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = formatDuration(media.durationSec),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        Text(
                            text = media.title,
                            color = BitKitColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        val sub = buildString {
                            if (media.uploader.isNotBlank()) append(media.uploader)
                            if (media.formatCount > 0) {
                                if (isNotEmpty()) append(" • ")
                                append(vm.t("dl.formatsAvailable", mapOf("count" to media.formatCount)))
                            }
                        }
                        if (sub.isNotBlank()) {
                            Text(sub, color = BitKitColors.TextSecondary, fontSize = 12.sp)
                        }
                    }

                    // Download Options Card (Video/Audio, Quality, Format, Save Folder, Trim, CTA)
                    BitKitCard {
                        BitKitSegmentToggle(
                            leftLabel = vm.t("history.videoDl"),
                            rightLabel = vm.t("history.audioDl"),
                            isLeftSelected = ui.downloadMode == DownloadMode.VIDEO,
                            onSelectLeft = { vm.setDownloadMode(DownloadMode.VIDEO) },
                            onSelectRight = { vm.setDownloadMode(DownloadMode.AUDIO) }
                        )

                        Spacer(Modifier.height(14.dp))

                        if (ui.downloadMode == DownloadMode.VIDEO) {
                            Text(vm.t("dl.quality"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))

                            val detectedHeights = media.availableHeights
                            val qualityOptions = buildList<Pair<Int?, String>> {
                                add(null to vm.t("dl.qualityBest"))
                                val standard = if (detectedHeights.isNotEmpty()) {
                                    detectedHeights
                                } else {
                                    listOf(2160, 1440, 1080, 720, 480, 360)
                                }
                                standard.forEach { h -> add(h to "${h}p") }
                            }
                            BitKitChipRow(
                                items = qualityOptions,
                                selected = ui.selectedQualityHeight,
                                onSelect = vm::setSelectedQualityHeight
                            )

                            Spacer(Modifier.height(14.dp))
                            Text(vm.t("dl.format"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            BitKitChipRow(
                                items = listOf("mp4" to "MP4", "mkv" to "MKV", "webm" to "WebM"),
                                selected = ui.selectedVideoFormat,
                                onSelect = vm::setSelectedVideoFormat
                            )
                        } else {
                            Text(vm.t("dl.audioFormat"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            BitKitChipRow(
                                items = listOf(
                                    "mp3" to "MP3",
                                    "m4a" to "M4A",
                                    "opus" to "Opus",
                                    "flac" to "FLAC",
                                    "wav" to "WAV",
                                    "ogg" to "OGG"
                                ),
                                selected = ui.selectedAudioFormat,
                                onSelect = vm::setSelectedAudioFormat,
                                accentColor = BitKitColors.AccentBordoHover
                            )

                            Spacer(Modifier.height(14.dp))
                            Text(vm.t("dl.quality"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            BitKitChipRow(
                                items = listOf(
                                    "best" to vm.t("dl.audioQualityBest"),
                                    "320" to "320k",
                                    "192" to "192k",
                                    "128" to "128k",
                                    "64" to "64k"
                                ),
                                selected = ui.selectedAudioBitrate,
                                onSelect = vm::setSelectedAudioBitrate,
                                accentColor = BitKitColors.AccentBordoHover
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(vm.t("dl.outputPath"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        val folderChoices = if (ui.downloadMode == DownloadMode.AUDIO) {
                            listOf(
                                SaveFolder.DOWNLOADS to SaveFolder.DOWNLOADS.displayLabel,
                                SaveFolder.MUSIC to SaveFolder.MUSIC.displayLabel
                            )
                        } else {
                            listOf(
                                SaveFolder.DOWNLOADS to SaveFolder.DOWNLOADS.displayLabel,
                                SaveFolder.MOVIES to SaveFolder.MOVIES.displayLabel
                            )
                        }
                        BitKitChipRow(
                            items = folderChoices,
                            selected = ui.selectedSaveFolder,
                            onSelect = vm::setSelectedSaveFolder,
                            accentColor = if (ui.downloadMode == DownloadMode.AUDIO) BitKitColors.AccentBordoHover else BitKitColors.AccentTealHover
                        )

                        Spacer(Modifier.height(14.dp))
                        Text(vm.t("quick.trimTimes"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = ui.trimStart,
                                onValueChange = { vm.setTrimRange(it, ui.trimEnd) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text("00:00", color = BitKitColors.TextDisabled, fontSize = 12.sp) },
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = BitKitColors.BgInput,
                                    unfocusedContainerColor = BitKitColors.BgInput,
                                    focusedBorderColor = BitKitColors.AccentTealHover,
                                    unfocusedBorderColor = BitKitColors.GlassBorder,
                                    focusedTextColor = BitKitColors.TextPrimary,
                                    unfocusedTextColor = BitKitColors.TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = ui.trimEnd,
                                onValueChange = { vm.setTrimRange(ui.trimStart, it) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                placeholder = { Text("01:30", color = BitKitColors.TextDisabled, fontSize = 12.sp) },
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = BitKitColors.BgInput,
                                    unfocusedContainerColor = BitKitColors.BgInput,
                                    focusedBorderColor = BitKitColors.AccentTealHover,
                                    unfocusedBorderColor = BitKitColors.GlassBorder,
                                    focusedTextColor = BitKitColors.TextPrimary,
                                    unfocusedTextColor = BitKitColors.TextPrimary
                                )
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        BitKitPrimaryButton(
                            text = if (ui.downloadMode == DownloadMode.AUDIO) vm.t("dl.downloadAudio") else vm.t("dl.downloadVideo"),
                            icon = Icons.Rounded.Download,
                            enabled = engineReady,
                            useBordo = ui.downloadMode == DownloadMode.AUDIO,
                            onClick = vm::startDownload
                        )
                    }
                }
            }
        }

        // 4. Active Download Jobs Queue
        if (downloadJobs.isNotEmpty()) {
            items(downloadJobs, key = { it.id }) { job ->
                BitKitJobProgressCard(
                    job = job,
                    onCancel = { vm.cancelJob(job.id) },
                    onDismiss = { vm.dismissJob(job.id) },
                    onOpen = { vm.openFile(job.publicUri, job.title) },
                    onShare = { vm.shareFile(job.publicUri, job.title) }
                )
            }
        }
    }
}
