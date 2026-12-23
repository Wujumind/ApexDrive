package com.apexdrive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ApexColors {
    val ObsidianBg = Color(0xFF0A0A0D)
    val SurfaceCard = Color(0xFF14161B)
    val SurfaceElevated = Color(0xFF1C1F26)
    val SurfaceHighlight = Color(0xFF252932)
    val Hairline = Color(0xFF242832)

    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF8E95A4)
    val TextMuted = Color(0xFF5C6270)

    val AccentBlue = Color(0xFF3B82F6)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentEmerald = Color(0xFF10B981)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentRed = Color(0xFFEF4444)
    val PureWhite = Color(0xFFFFFFFF)
}

private val ApexDarkColorScheme = darkColorScheme(
    primary = ApexColors.PureWhite,
    onPrimary = ApexColors.ObsidianBg,
    secondary = ApexColors.AccentBlue,
    onSecondary = ApexColors.PureWhite,
    tertiary = ApexColors.AccentEmerald,
    background = ApexColors.ObsidianBg,
    onBackground = ApexColors.TextPrimary,
    surface = ApexColors.SurfaceCard,
    onSurface = ApexColors.TextPrimary,
    surfaceVariant = ApexColors.SurfaceElevated,
    onSurfaceVariant = ApexColors.TextSecondary,
    outline = ApexColors.Hairline,
    error = ApexColors.AccentRed
)

private val ApexTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp,
        color = ApexColors.TextPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp,
        color = ApexColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp,
        color = ApexColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = 0.sp,
        color = ApexColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = ApexColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = ApexColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
        color = ApexColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.7.sp,
        color = ApexColors.TextMuted
    )
)

@Composable
fun ApexDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = ApexTypography,
        content = content
    )
}
