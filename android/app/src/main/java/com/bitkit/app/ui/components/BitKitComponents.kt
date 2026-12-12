package com.bitkit.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitkit.app.data.ActiveJob
import com.bitkit.app.data.JobStatus
import com.bitkit.app.ui.theme.BitKitColors

@Composable
fun BitKitCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BitKitColors.GlassBorder,
    backgroundColor: Color = BitKitColors.BgSecondary,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun BitKitSegmentToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BitKitColors.BgInput)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SegmentItem(
            label = leftLabel,
            selected = isLeftSelected,
            accent = BitKitColors.AccentTeal,
            onClick = onSelectLeft,
            modifier = Modifier.weight(1f)
        )
        SegmentItem(
            label = rightLabel,
            selected = !isLeftSelected,
            accent = BitKitColors.AccentBordo,
            onClick = onSelectRight,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SegmentItem(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(if (selected) accent else Color.Transparent, label = "segBg")
    val txt by animateColorAsState(if (selected) Color.White else BitKitColors.TextSecondary, label = "segTxt")

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = txt,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun <T> BitKitChipRow(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    accentColor: Color = BitKitColors.AccentTealHover
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for ((value, label) in items) {
            val isSelected = value == selected
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.2f) else BitKitColors.BgElevated,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) accentColor else BitKitColors.GlassBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(value) }
            ) {
                Text(
                    text = label,
                    color = if (isSelected) BitKitColors.AccentTealBright else BitKitColors.TextSecondary,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun BitKitPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    useBordo: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradient = if (useBordo) {
        Brush.horizontalGradient(listOf(BitKitColors.AccentBordo, BitKitColors.AccentBordoHover))
    } else {
        Brush.horizontalGradient(listOf(BitKitColors.AccentTeal, BitKitColors.AccentTealHover))
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = BitKitColors.BgElevated
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(if (enabled) gradient else Brush.horizontalGradient(listOf(BitKitColors.BgElevated, BitKitColors.BgElevated))),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) Color.White else BitKitColors.TextDisabled,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = if (enabled) Color.White else BitKitColors.TextDisabled,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun BitKitJobProgressCard(
    job: ActiveJob,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val borderColor = when (job.status) {
        JobStatus.COMPLETED -> BitKitColors.Success.copy(alpha = 0.55f)
        JobStatus.ERROR -> BitKitColors.Error.copy(alpha = 0.55f)
        else -> BitKitColors.AccentTeal.copy(alpha = 0.45f)
    }

    BitKitCard(
        borderColor = borderColor,
        backgroundColor = BitKitColors.BgTertiary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = BitKitColors.AccentTealDim.copy(alpha = 0.45f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = job.formatBadge,
                    color = BitKitColors.AccentTealBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = job.title,
                color = BitKitColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            when (job.status) {
                JobStatus.RUNNING, JobStatus.POSTPROCESSING -> {
                    IconButton(onClick = onCancel, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = null,
                            tint = BitKitColors.Error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                JobStatus.COMPLETED -> {
                    IconButton(onClick = onOpen, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = BitKitColors.AccentTealBright, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Share, null, tint = BitKitColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, null, tint = BitKitColors.TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
                JobStatus.ERROR, JobStatus.CANCELLED -> {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, null, tint = BitKitColors.TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (job.status) {
            JobStatus.RUNNING, JobStatus.POSTPROCESSING -> {
                LinearProgressIndicator(
                    progress = { (job.progress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = BitKitColors.AccentTealBright,
                    trackColor = BitKitColors.BgElevated,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${job.progress.toInt()}%",
                        color = BitKitColors.AccentTealBright,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val meta = listOf(job.speed, job.eta).filter { it.isNotBlank() }.joinToString(" • ")
                    Text(
                        text = meta,
                        color = BitKitColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
            JobStatus.COMPLETED -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = BitKitColors.SuccessBright, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = job.outputPath,
                        color = BitKitColors.SuccessBright,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            JobStatus.ERROR -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = BitKitColors.Error, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = job.errorMessage,
                        color = BitKitColors.Error,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            JobStatus.CANCELLED -> {
                Text(text = "Cancelled", color = BitKitColors.TextMuted, fontSize = 11.sp)
            }
        }
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "0:00"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> "%.2f GB".format(gb)
        mb >= 1.0 -> "%.1f MB".format(mb)
        else -> "%.0f KB".format(kb)
    }
}
