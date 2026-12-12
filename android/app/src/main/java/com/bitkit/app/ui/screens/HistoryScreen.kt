package com.bitkit.app.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitkit.app.ui.BitKitUiState
import com.bitkit.app.ui.BitKitViewModel
import com.bitkit.app.ui.components.BitKitCard
import com.bitkit.app.ui.components.BitKitChipRow
import com.bitkit.app.ui.components.formatFileSize
import com.bitkit.app.ui.theme.BitKitColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    ui: BitKitUiState,
    vm: BitKitViewModel
) {
    val filtered = when (ui.historyFilter) {
        "download" -> ui.history.filter { it.type == "download" }
        "convert" -> ui.history.filter { it.type == "convert" }
        else -> ui.history
    }
    val dateFmt = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = vm.t("history.title"),
                    color = BitKitColors.TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                if (ui.history.isNotEmpty()) {
                    TextButton(onClick = vm::clearHistory) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = BitKitColors.Error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(vm.t("history.clear"), color = BitKitColors.Error, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            BitKitChipRow(
                items = listOf(
                    "all" to vm.t("mobile.all"),
                    "download" to vm.t("history.type.download"),
                    "convert" to vm.t("history.type.convert")
                ),
                selected = ui.historyFilter,
                onSelect = vm::setHistoryFilter
            )
        }

        if (filtered.isEmpty()) {
            item {
                BitKitCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = BitKitColors.TextDisabled,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = vm.t("history.emptyTitle"),
                            color = BitKitColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = vm.t("history.emptyDesc"),
                            color = BitKitColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                BitKitCard(backgroundColor = BitKitColors.BgSecondary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = if (item.type == "download") {
                                        BitKitColors.AccentTealDim.copy(alpha = 0.45f)
                                    } else {
                                        BitKitColors.AccentBordoDim.copy(alpha = 0.5f)
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = item.format.ifBlank { item.type.uppercase() },
                                        color = BitKitColors.TextPrimary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = buildString {
                                        append(dateFmt.format(Date(item.timestampMs)))
                                        if (item.fileSizeBytes > 0) {
                                            append(" • ")
                                            append(formatFileSize(item.fileSizeBytes))
                                        }
                                    },
                                    color = BitKitColors.TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                color = BitKitColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.outputPath.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = item.outputPath,
                                    color = BitKitColors.TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (item.publicUri.isNotBlank()) {
                            IconButton(onClick = { vm.openFile(item.publicUri, item.title) }) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = BitKitColors.AccentTealBright, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { vm.shareFile(item.publicUri, item.title) }) {
                                Icon(Icons.Rounded.Share, null, tint = BitKitColors.TextSecondary, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
