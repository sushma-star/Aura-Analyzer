package com.sushma.auraanalyzer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** All app colours live here — screens never declare colours. */
object AuraColors {
    val Night = Color(0xFF07061A)
    val NightMid = Color(0xFF120F35)
    val NightGlow = Color(0xFF2A1B6B)
    val Surface = Color(0xFF16133A)
    val SurfaceHigh = Color(0xFF221E52)
    val GlassTop = Color(0x33FFFFFF)
    val GlassBottom = Color(0x0FFFFFFF)
    val GlassBorder = Color(0x33C9B8FF)

    val Primary = Color(0xFFB388FF)
    val Cyan = Color(0xFF5EE7DF)
    val Gold = Color(0xFFFFC857)
    val Rose = Color(0xFFFF6B9D)

    val TextPrimary = Color(0xFFF4F1FF)
    val TextSecondary = Color(0xFFA9A4D4)
    val TextMuted = Color(0xFF6E6A9E)

    val Positive = Color(0xFF4ADE9B)
    val Neutral = Color(0xFF7FB3FF)
    val Low = Color(0xFFFF7A8A)
    val Star = Color(0xFFFFFFFF)
    val Scrim = Color(0x99000000)
    val Transparent = Color(0x00000000)

    // Symbolic aura colours
    val AuraGold = Color(0xFFFFC857)
    val AuraGreen = Color(0xFF4ADE80)
    val AuraBlue = Color(0xFF4FA8FF)
    val AuraViolet = Color(0xFFA66CFF)
    val AuraOrange = Color(0xFFFF9248)
    val AuraRed = Color(0xFFFF4D6D)
    val AuraPink = Color(0xFFFF8AD8)
    val AuraIndigo = Color(0xFF5B5BD6)
    val AuraWhite = Color(0xFFF3F0FF)

    val BrandGradient = listOf(Primary, Cyan)
    val GoldGradient = listOf(Gold, Rose)
    val ScanGradient = listOf(Cyan, Primary, Rose, Cyan)
    val GoodGradient = listOf(Positive, Cyan)
    val BalancedGradient = listOf(Neutral, Primary)
    val BadGradient = listOf(Low, AuraOrange)
    val EnergyTrack = Color(0x1FFFFFFF)
}

private val Display = FontFamily.SansSerif

val AuraTypography = Typography(
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = Display, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Display, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Display, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.8.sp),
)

@Composable
fun AuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AuraColors.Primary,
            secondary = AuraColors.Cyan,
            tertiary = AuraColors.Gold,
            background = AuraColors.Night,
            surface = AuraColors.Surface,
            surfaceContainer = AuraColors.SurfaceHigh,
            surfaceContainerHigh = AuraColors.SurfaceHigh,
            onPrimary = AuraColors.Night,
            onBackground = AuraColors.TextPrimary,
            onSurface = AuraColors.TextPrimary,
            onSurfaceVariant = AuraColors.TextSecondary,
            outline = AuraColors.GlassBorder,
            error = AuraColors.Low,
        ),
        typography = AuraTypography,
        content = content,
    )
}
