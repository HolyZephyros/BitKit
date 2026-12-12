package com.bitkit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * BitKit exact visual palette ported 1:1 from src/css/design-system.css
 */
object BitKitColors {
    val BgDeepest = Color(0xFF07070C)
    val BgPrimary = Color(0xFF0A0A0F)
    val BgSecondary = Color(0xFF101018)
    val BgTertiary = Color(0xFF161622)
    val BgElevated = Color(0xFF1C1C2C)
    val BgInput = Color(0xFF12121C)

    val AccentBordo = Color(0xFF8B2040)
    val AccentBordoHover = Color(0xFFA62850)
    val AccentBordoDim = Color(0xFF5C1530)

    val AccentTeal = Color(0xFF0E7490)
    val AccentTealHover = Color(0xFF0891B2)
    val AccentTealBright = Color(0xFF22D3EE)
    val AccentTealDim = Color(0xFF0A5268)

    val Glass = Color(0x08FFFFFF)
    val GlassBorder = Color(0x14FFFFFF)
    val GlassHover = Color(0x0FFFFFFF)

    val TextPrimary = Color(0xFFE2E8F0)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val TextDisabled = Color(0xFF475569)

    val Success = Color(0xFF059669)
    val SuccessBright = Color(0xFF10B981)
    val Warning = Color(0xFFD97706)
    val Error = Color(0xFFDC2626)
}

private val BitKitDarkScheme = darkColorScheme(
    primary = BitKitColors.AccentTealHover,
    onPrimary = Color.White,
    primaryContainer = BitKitColors.AccentTealDim,
    onPrimaryContainer = BitKitColors.TextPrimary,
    secondary = BitKitColors.AccentBordoHover,
    onSecondary = Color.White,
    secondaryContainer = BitKitColors.AccentBordoDim,
    onSecondaryContainer = BitKitColors.TextPrimary,
    background = BitKitColors.BgPrimary,
    onBackground = BitKitColors.TextPrimary,
    surface = BitKitColors.BgSecondary,
    onSurface = BitKitColors.TextPrimary,
    surfaceVariant = BitKitColors.BgElevated,
    onSurfaceVariant = BitKitColors.TextSecondary,
    outline = BitKitColors.GlassBorder,
    error = BitKitColors.Error,
    onError = Color.White
)

private val BitKitTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        color = BitKitColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        color = BitKitColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = BitKitColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = BitKitColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = BitKitColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = BitKitColors.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = BitKitColors.TextSecondary
    )
)

@Composable
fun BitKitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BitKitDarkScheme,
        typography = BitKitTypography,
        content = content
    )
}
