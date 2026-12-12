package com.bitkit.app.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitkit.app.BuildConfig
import com.bitkit.app.CookieLoginActivity
import com.bitkit.app.core.BitKitI18n
import com.bitkit.app.data.CookiePlatform
import com.bitkit.app.data.EngineState
import com.bitkit.app.ui.BitKitUiState
import com.bitkit.app.ui.BitKitViewModel
import com.bitkit.app.ui.components.BitKitCard
import com.bitkit.app.ui.components.BitKitChipRow
import com.bitkit.app.ui.components.BitKitPrimaryButton
import com.bitkit.app.ui.theme.BitKitColors

@Composable
fun SettingsScreen(
    ui: BitKitUiState,
    vm: BitKitViewModel
) {
    val s = ui.settings
    val context = LocalContext.current

    val cookieLoginLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.refreshCookieStatus(showSavedToast = true)
        }
    }

    val cookieFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importCookiesUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Language Selector (All 11 Shared BitKit Languages)
        item {
            BitKitCard {
                Text(
                    text = vm.t("settings.language"),
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(10.dp))
                BitKitChipRow(
                    items = BitKitI18n.SUPPORTED_LOCALES.map { it.code to it.nativeName },
                    selected = s.language,
                    onSelect = { code -> vm.updateSettings { it.copy(language = code) } }
                )
            }
        }

        // Download & Engine Settings
        item {
            BitKitCard {
                Text(
                    text = vm.t("dl.title"),
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(10.dp))

                SettingToggleRow(
                    title = vm.t("mobile.aria2Toggle"),
                    subtitle = vm.t("mobile.aria2Desc"),
                    checked = s.useAria2c,
                    onCheckedChange = { v -> vm.updateSettings { it.copy(useAria2c = v) } }
                )
                HorizontalDivider(color = BitKitColors.GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

                SettingToggleRow(
                    title = vm.t("dl.toggleThumbnail"),
                    subtitle = "MP4 / MKV / MP3 / M4A",
                    checked = s.embedThumbnail,
                    onCheckedChange = { v -> vm.updateSettings { it.copy(embedThumbnail = v) } }
                )
                HorizontalDivider(color = BitKitColors.GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

                SettingToggleRow(
                    title = vm.t("dl.toggleMetadata"),
                    subtitle = "ID3 / MP4 tags",
                    checked = s.embedMetadata,
                    onCheckedChange = { v -> vm.updateSettings { it.copy(embedMetadata = v) } }
                )

                HorizontalDivider(color = BitKitColors.GlassBorder, modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = vm.t("settings.concurrentDownloads"),
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                BitKitChipRow(
                    items = listOf(1 to vm.t("settings.concurrentSafe"), 2 to "2", 3 to "3"),
                    selected = s.maxConcurrentDownloads,
                    onSelect = { n -> vm.updateSettings { it.copy(maxConcurrentDownloads = n) } }
                )
            }
        }

        // Site Cookies (1-Tap In-App Account Login & cookies.txt Import)
        item {
            val cs = ui.cookieStatus
            BitKitCard(
                borderColor = if (cs.hasCookies) BitKitColors.AccentTeal.copy(alpha = 0.45f) else BitKitColors.GlassBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cookie,
                        contentDescription = null,
                        tint = BitKitColors.AccentTealBright,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = vm.t("settings.cookies"),
                        color = BitKitColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (cs.hasCookies) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = BitKitColors.Success.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BitKitColors.Success.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = vm.t("mobile.cookieActiveCount", mapOf("count" to cs.count)),
                                color = BitKitColors.SuccessBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = vm.t("settings.cookiesDesc"),
                    color = BitKitColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                if (!cs.hasCookies) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = vm.t("settings.cookiesPlaceholder"),
                        color = BitKitColors.TextMuted,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.height(12.dp))

                // 2x2 1-Tap Platform Login Buttons
                val platformRows = CookiePlatform.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (rowItems in platformRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (platform in rowItems) {
                                val connected = platform.siteTag in cs.connectedSites
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (connected) BitKitColors.AccentTeal.copy(alpha = 0.16f) else BitKitColors.BgElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (connected) BitKitColors.AccentTealHover else BitKitColors.GlassBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            cookieLoginLauncher.launch(
                                                CookieLoginActivity.createIntent(context, platform)
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (connected) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.Login,
                                            contentDescription = null,
                                            tint = if (connected) BitKitColors.SuccessBright else BitKitColors.AccentTealBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = platform.displayName,
                                            color = BitKitColors.TextPrimary,
                                            fontWeight = if (connected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Import cookies.txt + Clear Cookies Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BitKitColors.BgInput,
                        border = BorderStroke(1.dp, BitKitColors.GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                cookieFileLauncher.launch(arrayOf("text/plain", "*/*"))
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = null,
                                tint = BitKitColors.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = vm.t("mobile.cookieImportFile"),
                                color = BitKitColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (cs.hasCookies) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BitKitColors.Error.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BitKitColors.Error.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { vm.clearCookies() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = BitKitColors.Error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = vm.t("settings.cookiesClear"),
                                    color = BitKitColors.Error,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = vm.t("settings.cookiesWarning"),
                    color = BitKitColors.TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // Versions & Self-Updater Card
        item {
            val ytdlpVer = when (val es = ui.engineState) {
                is EngineState.Ready -> es.ytdlpVersion
                is EngineState.Initializing -> "..."
                is EngineState.Error -> "Error"
            }

            BitKitCard {
                Text(
                    text = vm.t("settings.checkUpdates"),
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(12.dp))

                VersionRow("BitKit Android", "v${BuildConfig.VERSION_NAME}")
                Spacer(Modifier.height(6.dp))
                VersionRow("yt-dlp", ytdlpVer)
                Spacer(Modifier.height(6.dp))
                VersionRow("FFmpeg / FFprobe", "ARM64 Native")
                Spacer(Modifier.height(6.dp))
                VersionRow(vm.t("mobile.savedToDownloads"), "Downloads/BitKit")

                Spacer(Modifier.height(14.dp))
                BitKitPrimaryButton(
                    text = if (ui.isUpdatingYtDlp) vm.t("settings.checkingYtdlp") else "yt-dlp ${vm.t("settings.update")}",
                    icon = Icons.Rounded.Refresh,
                    enabled = !ui.isUpdatingYtDlp,
                    onClick = vm::updateYtDlp
                )

                Spacer(Modifier.height(10.dp))
                if (ui.appUpdateInfo?.updateAvailable == true) {
                    BitKitPrimaryButton(
                        text = "BitKit ${ui.appUpdateInfo.latestVersion} ${vm.t("settings.update")}",
                        icon = Icons.Rounded.SystemUpdate,
                        useBordo = true,
                        enabled = ui.apkDownloadPercent == null,
                        onClick = vm::installAppUpdate
                    )
                } else {
                    BitKitPrimaryButton(
                        text = if (ui.isCheckingAppUpdate) vm.t("settings.checkingBitKit") else vm.t("settings.checkUpdates"),
                        icon = Icons.Rounded.SystemUpdate,
                        useBordo = true,
                        enabled = !ui.isCheckingAppUpdate,
                        onClick = vm::checkAppUpdate
                    )
                }

                ui.apkDownloadPercent?.let { pct ->
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = BitKitColors.AccentBordoHover,
                        trackColor = BitKitColors.BgElevated
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = BitKitColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = BitKitColors.TextMuted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BitKitColors.AccentTealHover,
                uncheckedThumbColor = BitKitColors.TextMuted,
                uncheckedTrackColor = BitKitColors.BgElevated
            )
        )
    }
}

@Composable
private fun VersionRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = BitKitColors.TextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = BitKitColors.AccentTealBright,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}
