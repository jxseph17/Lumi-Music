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

// Lumi's own brand colours. The interface itself is monochrome, as BitChord's
// is, and the brand cyan only appears on the logo and the brand marks.
val CyanAccent = Color(0xFF19E6FF)
val LumiTeal = Color(0xFF00BFA6)
val LumiBrand = CyanAccent
val SoftViolet = Color(0xFFB39DFF)
val PinkAccent = CyanAccent
val NightBlack = Color(0xFF07060A)
val CardDark = Color(0xFF141018)
val TextMuted = Color(0xFF8E8E93)

// Surfaces measured off BitChord: pure black page, near-black cards, and the
// grouped iOS grey that settings cards use.
val LumiInk = Color(0xFF050506)
val LumiSurface = Color(0xFF0D0D0F)
val LumiGroup = Color(0xFF1C1C1E)
val LumiOutline = Color(0xFF2C2C2E)
val LumiSecondaryText = Color(0xFF8E8E93)
val LumiGreen = Color(0xFF30D158)

private val LumiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W800,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W800,
        fontSize = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W800,
        fontSize = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W700,
        fontSize = 22.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W700,
        fontSize = 20.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        letterSpacing = 0.05.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W600,
        fontSize = 15.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W400,
        fontSize = 13.sp,
        letterSpacing = 0.3.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W400,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W600,
        fontSize = 12.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.W600,
        fontSize = 11.sp,
        letterSpacing = 0.3.sp
    )
)

private val LumiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun LumiTheme(
    amoled: Boolean = false,
    accent: Color = CyanAccent,
    content: @Composable () -> Unit
) {
    val background = if (amoled) Color.Black else LumiInk
    val scheme = darkColorScheme(
        primary = Color.White,
        onPrimary = Color.Black,
        primaryContainer = Color.White.copy(alpha = 0.12f),
        onPrimaryContainer = Color.White,
        secondary = Color.White,
        onSecondary = Color.Black,
        tertiary = accent,
        onTertiary = Color.Black,
        background = background,
        onBackground = Color.White,
        surface = if (amoled) Color(0xFF0A0A0A) else LumiSurface,
        onSurface = Color.White,
        surfaceVariant = LumiGroup,
        onSurfaceVariant = LumiSecondaryText,
        outline = LumiOutline,
        error = Color(0xFFFF453A)
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = LumiTypography,
        shapes = LumiShapes,
        content = content
    )
}
