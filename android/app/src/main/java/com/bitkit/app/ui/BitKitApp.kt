package com.bitkit.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitkit.app.R
import com.bitkit.app.data.EngineState
import com.bitkit.app.data.JobStatus
import com.bitkit.app.data.JobType
import com.bitkit.app.data.NavTab
import com.bitkit.app.ui.screens.ConverterScreen
import com.bitkit.app.ui.screens.DownloaderScreen
import com.bitkit.app.ui.screens.HistoryScreen
import com.bitkit.app.ui.screens.SettingsScreen
import com.bitkit.app.ui.theme.BitKitColors

@Composable
fun BitKitApp(vm: BitKitViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ui.toastMessage) {
        val msg = ui.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val activeDownloads = ui.activeJobs.count {
        it.type == JobType.DOWNLOAD && (it.status == JobStatus.RUNNING || it.status == JobStatus.POSTPROCESSING)
    }
    val activeConversions = ui.activeJobs.count {
        it.type == JobType.CONVERT && (it.status == JobStatus.RUNNING || it.status == JobStatus.POSTPROCESSING)
    }

    // Recompose cleanly when language changes
    key(ui.langVersion) {
        Scaffold(
            containerColor = BitKitColors.BgPrimary,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        containerColor = if (ui.toastIsError) Color(0xFF2B1218) else BitKitColors.BgElevated,
                        contentColor = if (ui.toastIsError) Color(0xFFFCA5A5) else BitKitColors.TextPrimary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = data.visuals.message,
                            fontSize = 12.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            topBar = {
                BitKitTopBar(engineState = ui.engineState, vm = vm)
            },
            bottomBar = {
                Column(modifier = Modifier.background(BitKitColors.BgSecondary)) {
                    HorizontalDivider(color = BitKitColors.GlassBorder)
                    NavigationBar(
                        containerColor = BitKitColors.BgSecondary,
                        tonalElevation = 0.dp,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BitKitColors.AccentTealBright,
                            selectedTextColor = BitKitColors.AccentTealBright,
                            indicatorColor = BitKitColors.AccentTealDim.copy(alpha = 0.45f),
                            unselectedIconColor = BitKitColors.TextMuted,
                            unselectedTextColor = BitKitColors.TextMuted
                        )

                        NavigationBarItem(
                            selected = ui.activeTab == NavTab.DOWNLOADER,
                            onClick = { vm.selectTab(NavTab.DOWNLOADER) },
                            colors = navColors,
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (activeDownloads > 0) {
                                            Badge(containerColor = BitKitColors.AccentTealHover) {
                                                Text("$activeDownloads", color = Color.White)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Download, null)
                                }
                            },
                            label = {
                                Text(vm.t("nav.downloader"), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )

                        NavigationBarItem(
                            selected = ui.activeTab == NavTab.CONVERTER,
                            onClick = { vm.selectTab(NavTab.CONVERTER) },
                            colors = navColors,
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (activeConversions > 0) {
                                            Badge(containerColor = BitKitColors.AccentBordoHover) {
                                                Text("$activeConversions", color = Color.White)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, null)
                                }
                            },
                            label = {
                                Text(vm.t("nav.converter"), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )

                        NavigationBarItem(
                            selected = ui.activeTab == NavTab.HISTORY,
                            onClick = { vm.selectTab(NavTab.HISTORY) },
                            colors = navColors,
                            icon = { Icon(Icons.Rounded.History, null) },
                            label = {
                                Text(vm.t("nav.history"), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )

                        NavigationBarItem(
                            selected = ui.activeTab == NavTab.SETTINGS,
                            onClick = { vm.selectTab(NavTab.SETTINGS) },
                            colors = navColors,
                            icon = { Icon(Icons.Rounded.Settings, null) },
                            label = {
                                Text(vm.t("nav.settings"), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Crossfade(targetState = ui.activeTab, label = "tabCrossfade") { tab ->
                    when (tab) {
                        NavTab.DOWNLOADER -> DownloaderScreen(ui = ui, vm = vm)
                        NavTab.CONVERTER -> ConverterScreen(ui = ui, vm = vm)
                        NavTab.HISTORY -> HistoryScreen(ui = ui, vm = vm)
                        NavTab.SETTINGS -> SettingsScreen(ui = ui, vm = vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun BitKitTopBar(
    engineState: EngineState,
    vm: BitKitViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BitKitColors.BgSecondary)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Crisp rounded BitKit icon with proper safe-zone padding
                Image(
                    painter = painterResource(id = R.drawable.ic_bitkit_legacy),
                    contentDescription = "BitKit",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "BitKit",
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.3).sp
                )
            }

            // Native engine status pill
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = BitKitColors.BgElevated
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (engineState) {
                        is EngineState.Initializing -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(11.dp),
                                strokeWidth = 1.8.dp,
                                color = BitKitColors.AccentTealBright
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = vm.t("settings.checking"),
                                color = BitKitColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        is EngineState.Ready -> {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BitKitColors.SuccessBright)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = vm.t("mobile.engineReady"),
                                color = BitKitColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        is EngineState.Error -> {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BitKitColors.Error)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Error",
                                color = BitKitColors.Error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = BitKitColors.GlassBorder)
    }
}
