package com.ahsan.cyberlab.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme

/** Premium dark cybersecurity palette. */
val CyberBackground = Color(0xFF0A0F1E)
val CyberSurface = Color(0xFF111A2E)
val CyberSurfaceLight = Color(0xFF1A2540)
val CyberAccent = Color(0xFF00E5FF)
val CyberGreen = Color(0xFF00E676)
val CyberAmber = Color(0xFFFFB300)
val CyberRed = Color(0xFFFF5252)
val CyberText = Color(0xFFE8ECF5)
val CyberMuted = Color(0xFF8A94A8)

private val CyberColors = darkColorScheme(
    primary = CyberAccent,
    secondary = CyberGreen,
    tertiary = CyberAmber,
    error = CyberRed,
    background = CyberBackground,
    surface = CyberSurface,
    onBackground = CyberText,
    onSurface = CyberText,
    onPrimary = Color.Black,
    onSecondary = Color.Black
)

private val CyberTypography = Typography(
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontSize = 12.sp, color = CyberMuted),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
)

@Composable
fun CyberLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberColors,
        typography = CyberTypography,
        content = content
    )
}

/** Risk-level colour used across all screens. */
fun riskColor(level: String): Color = when (level.uppercase()) {
    "CRITICAL", "HIGH" -> CyberRed
    "MEDIUM" -> CyberAmber
    "LOW" -> CyberGreen
    "SAFE" -> CyberGreen
    else -> CyberMuted
}
