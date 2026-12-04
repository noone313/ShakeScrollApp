package com.velo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Midnight Pulse: لون تمييز واحد فقط (Accent). الأخضر والكهرماني لنقاط الحالة الصغيرة. */
object VeloColors {
    val Background = Color(0xFF0B0E14)
    val Surface = Color(0xFF141923)
    val SurfaceHigh = Color(0xFF1C2230)
    val SurfaceButton = Color(0xFF252C3B)
    val Accent = Color(0xFF4D8BFF)
    val Success = Color(0xFF3DDC97)
    val Warning = Color(0xFFFFB84D)
    val Danger = Color(0xFFFF6B81)
    val TextPrimary = Color(0xFFEEF1F7)
    val TextSecondary = Color(0xFF8A93A6)
    val Outline = Color.White.copy(alpha = 0.08f)
}

object VeloSpacing {
    val ScreenH = 20.dp
    val Section = 16.dp
    val Hero = 32.dp
    val CardGap = 12.dp
}

object VeloRadius {
    val Card = 24.dp
    val Button = 16.dp
}

/** ضع ملفات Manrope في res/font ثم استبدل FontFamily.Default بها. */
private val VeloFont = FontFamily.Default

val VeloTypography = Typography(
    displayLarge = TextStyle(fontFamily = VeloFont, fontWeight = FontWeight.ExtraBold, fontSize = 72.sp, letterSpacing = (-1).sp),
    titleMedium = TextStyle(fontFamily = VeloFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = VeloFont, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelSmall = TextStyle(fontFamily = VeloFont, fontWeight = FontWeight.Medium, fontSize = 12.sp),
)

private val VeloScheme = darkColorScheme(
    primary = VeloColors.Accent,
    background = VeloColors.Background,
    surface = VeloColors.Surface,
    onBackground = VeloColors.TextPrimary,
    onSurface = VeloColors.TextPrimary,
    outline = VeloColors.Outline,
)

/** الثيم داكن دائماً: هوية Velo لا تتغير مع وضع النظام. */
@Composable
fun VeloTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = VeloScheme, typography = VeloTypography, content = content)
}
