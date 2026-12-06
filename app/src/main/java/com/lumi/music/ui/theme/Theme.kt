package com.lumi.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CyanAccent = Color(0xFF00D9FF)
val LumiTeal = Color(0xFF00BFA6)
val SoftViolet = Color(0xFFB39DFF)
val PinkAccent = CyanAccent // compatibilidad
val NightBlack = Color(0xFF07060A)
val CardDark = Color(0xFF141018)
val TextMuted = Color(0xFFB9B2C4)

private val LumiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp
    )
)

private val LumiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LumiTheme(
    amoled: Boolean = false,
    accent: Color = CyanAccent,
    content: @Composable () -> Unit
) {
    val background = if (amoled) Color.Black else NightBlack
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.24f),
        onPrimaryContainer = Color.White,
        secondary = SoftViolet,
        onSecondary = Color.Black,
        background = background,
        onBackground = Color(0xFFF4F0FA),
        surface = if (amoled) Color(0xFF0A0A0A) else CardDark,
        onSurface = Color(0xFFF4F0FA),
        surfaceVariant = Color(0xFF1D1924),
        onSurfaceVariant = TextMuted,
        outline = Color(0xFF3A3343),
        error = Color(0xFFFF6B81)
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = LumiTypography,
        shapes = LumiShapes,
        content = content
    )
}
