package com.bitkit.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitkit.app.data.ConverterTab
import com.bitkit.app.data.EngineState
import com.bitkit.app.data.JobType
import com.bitkit.app.data.TemplateCategory
import com.bitkit.app.engine.QuickTemplatesCatalog
import com.bitkit.app.ui.BitKitUiState
import com.bitkit.app.ui.BitKitViewModel
import com.bitkit.app.ui.components.BitKitCard
import com.bitkit.app.ui.components.BitKitChipRow
import com.bitkit.app.ui.components.BitKitJobProgressCard
import com.bitkit.app.ui.components.BitKitPrimaryButton
import com.bitkit.app.ui.components.BitKitSegmentToggle
import com.bitkit.app.ui.components.formatDuration
import com.bitkit.app.ui.components.formatFileSize
import com.bitkit.app.ui.theme.BitKitColors

@Composable
fun ConverterScreen(
    ui: BitKitUiState,
    vm: BitKitViewModel
) {
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.onMediaFilePicked(uri)
    }

    val expandedCategories = remember {
        mutableStateMapOf(
            TemplateCategory.FORMAT to true,
            TemplateCategory.PLATFORM to true,
            TemplateCategory.EDIT to false,
            TemplateCategory.AUDIO to false,
            TemplateCategory.FILTERS to false
        )
    }

    val convertJobs = ui.activeJobs.filter { it.type == JobType.CONVERT }
    val engineReady = ui.engineState is EngineState.Ready
    val selectedTemplate = QuickTemplatesCatalog.all.find { it.id == ui.selectedTemplateId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // File Picker Dropzone Card (Native Android SAF)
        item {
            BitKitCard(
                borderColor = if (ui.probedMedia != null) BitKitColors.AccentTealHover.copy(alpha = 0.55f) else BitKitColors.GlassBorder,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { filePicker.launch(arrayOf("video/*", "audio/*")) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = BitKitColors.AccentTealDim.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = if (ui.probedMedia != null) Icons.Rounded.Movie else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = BitKitColors.AccentTealBright,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (ui.isProbing) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = BitKitColors.AccentTealBright
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(vm.t("settings.checking"), color = BitKitColors.TextSecondary, fontSize = 13.sp)
                            }
                        } else if (ui.probedMedia != null) {
                            val m = ui.probedMedia
                            Text(
                                text = m.displayName,
                                color = BitKitColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            val meta = buildList {
                                if (m.height > 0) add("${m.width}x${m.height}")
                                if (m.durationSec > 0) add(formatDuration(m.durationSec.toLong()))
                                if (m.videoCodec.isNotBlank()) add(m.videoCodec.uppercase())
                                if (m.sizeBytes > 0) add(formatFileSize(m.sizeBytes))
                            }.joinToString(" • ")
                            Text(
                                text = meta,
                                color = BitKitColors.AccentTealBright,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        } else {
                            Text(
                                text = vm.t("conv.selectMediaFiles"),
                                color = BitKitColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = vm.t("mobile.pickFileHint"),
                                color = BitKitColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Quick Templates vs Pro Mode Switch
        item {
            BitKitSegmentToggle(
                leftLabel = vm.t("mobile.quickMode"),
                rightLabel = vm.t("mobile.proMode"),
                isLeftSelected = ui.converterTab == ConverterTab.QUICK,
                onSelectLeft = { vm.setConverterTab(ConverterTab.QUICK) },
                onSelectRight = { vm.setConverterTab(ConverterTab.PRO) }
            )
        }

        if (ui.converterTab == ConverterTab.QUICK) {
            // Selected Template Dynamic Parameters Card + Start Button
            if (selectedTemplate != null) {
                item {
                    BitKitCard(borderColor = BitKitColors.AccentTeal.copy(alpha = 0.5f)) {
                        Text(
                            text = vm.t(selectedTemplate.titleKey),
                            color = BitKitColors.AccentTealBright,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = vm.t(selectedTemplate.descKey),
                            color = BitKitColors.TextSecondary,
                            fontSize = 12.sp
                        )

                        selectedTemplate.param?.let { param ->
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = vm.t(param.labelKey),
                                color = BitKitColors.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(8.dp))
                            BitKitChipRow(
                                items = param.options,
                                selected = ui.templateParamValue.ifBlank { param.defaultValue },
                                onSelect = vm::setTemplateParamValue
                            )
                        }

                        if (selectedTemplate.id == "trim") {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = ui.convTrimStart,
                                    onValueChange = { vm.setConvTrimRange(it, ui.convTrimEnd) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text("00:00", color = BitKitColors.TextDisabled) },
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
                                    value = ui.convTrimEnd,
                                    onValueChange = { vm.setConvTrimRange(ui.convTrimStart, it) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text("00:30", color = BitKitColors.TextDisabled) },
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
                        }

                        Spacer(Modifier.height(14.dp))
                        BitKitPrimaryButton(
                            text = vm.t("quick.applyTemplate"),
                            icon = Icons.Rounded.AutoFixHigh,
                            enabled = engineReady && ui.probedMedia != null,
                            onClick = vm::startConversion
                        )
                    }
                }
            }

            // Category Accordions matching BitKit desktop
            for (category in TemplateCategory.entries) {
                val templatesInCat = QuickTemplatesCatalog.all.filter { it.category == category }
                val isOpen = expandedCategories[category] == true
                item(key = "cat_${category.name}") {
                    BitKitCard(backgroundColor = BitKitColors.BgSecondary) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedCategories[category] = !isOpen },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = vm.t(category.titleKey),
                                color = BitKitColors.TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                letterSpacing = 0.4.sp
                            )
                            Icon(
                                imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = BitKitColors.TextSecondary
                            )
                        }

                        if (isOpen) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (tpl in templatesInCat) {
                                    val active = ui.selectedTemplateId == tpl.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) BitKitColors.AccentTealDim.copy(alpha = 0.35f) else BitKitColors.BgElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) BitKitColors.AccentTealBright else BitKitColors.GlassBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { vm.selectTemplate(tpl.id) }
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = vm.t(tpl.titleKey),
                                                color = if (active) BitKitColors.AccentTealBright else BitKitColors.TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = vm.t(tpl.descKey),
                                                color = BitKitColors.TextMuted,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Pro Custom Converter Mode
            item {
                val cfg = ui.customConfig
                val isAudio = cfg.outputFormat in listOf("mp3", "m4a", "opus", "flac", "wav", "ogg")
                BitKitCard {
                    Text(vm.t("dl.format"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    BitKitChipRow(
                        items = listOf(
                            "mp4" to "MP4", "mkv" to "MKV", "webm" to "WebM", "mov" to "MOV",
                            "mp3" to "MP3", "m4a" to "M4A", "opus" to "Opus", "flac" to "FLAC", "wav" to "WAV"
                        ),
                        selected = cfg.outputFormat,
                        onSelect = { f -> vm.updateCustomConfig { it.copy(outputFormat = f) } }
                    )

                    if (!isAudio) {
                        Spacer(Modifier.height(14.dp))
                        Text(vm.t("quick.smartVcodec"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        BitKitChipRow(
                            items = listOf(
                                "libx264" to "H.264",
                                "libx265" to "H.265 (HEVC)",
                                "libvpx-vp9" to "VP9",
                                "copy" to "Copy"
                            ),
                            selected = cfg.videoCodec,
                            onSelect = { c -> vm.updateCustomConfig { it.copy(videoCodec = c) } }
                        )

                        if (cfg.videoCodec != "copy") {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("CRF", color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${cfg.crf}", color = BitKitColors.AccentTealBright, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = cfg.crf.toFloat(),
                                onValueChange = { v -> vm.updateCustomConfig { it.copy(crf = v.toInt()) } },
                                valueRange = 14f..36f,
                                colors = SliderDefaults.colors(
                                    thumbColor = BitKitColors.AccentTealBright,
                                    activeTrackColor = BitKitColors.AccentTealHover,
                                    inactiveTrackColor = BitKitColors.BgElevated
                                )
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(vm.t("dl.quality"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        BitKitChipRow(
                            items = listOf(
                                "original" to vm.t("quick.original"),
                                "1080" to "1080p",
                                "720" to "720p",
                                "480" to "480p"
                            ),
                            selected = cfg.resolution,
                            onSelect = { r -> vm.updateCustomConfig { it.copy(resolution = r) } }
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(vm.t("dl.audioSettings"), color = BitKitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    BitKitChipRow(
                        items = listOf("320k" to "320k", "256k" to "256k", "192k" to "192k", "128k" to "128k"),
                        selected = cfg.audioBitrate,
                        onSelect = { b -> vm.updateCustomConfig { it.copy(audioBitrate = b) } },
                        accentColor = BitKitColors.AccentBordoHover
                    )

                    Spacer(Modifier.height(16.dp))
                    BitKitPrimaryButton(
                        text = vm.t("nav.converter"),
                        icon = Icons.Rounded.AutoFixHigh,
                        enabled = engineReady && ui.probedMedia != null,
                        useBordo = true,
                        onClick = vm::startConversion
                    )
                }
            }
        }

        // Active Conversions Queue
        if (convertJobs.isNotEmpty()) {
            items(convertJobs, key = { it.id }) { job ->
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
