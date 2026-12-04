package com.velo.overlay

import androidx.compose.ui.graphics.Color
import com.velo.data.CapsuleTheme
import com.velo.data.VeloSettings
import com.velo.ui.theme.VeloColors

/** ألوان وأبعاد الكبسولة مشتقة من الإعدادات. */
data class CapsuleStyle(
    val scale: Float,
    val opacity: Float,
    val surface: Color,
    val border: Color,
    val accent: Color,
    val prevSurface: Color,
    val prevTint: Color,
    val nextTint: Color,
) {
    companion object {
        fun from(s: VeloSettings): CapsuleStyle {
            val accent = if (s.capsuleTheme == CapsuleTheme.CUSTOM) Color(s.customColorArgb) else VeloColors.Accent
            return when (s.capsuleTheme) {
                CapsuleTheme.DARK -> CapsuleStyle(
                    scale = s.capsuleSize.scale,
                    opacity = s.capsuleOpacity,
                    surface = Color(0xE6101318),
                    border = Color.White.copy(alpha = 0.10f),
                    accent = accent,
                    prevSurface = Color(0xFF252C3B),
                    prevTint = Color(0xFFB9C1CF),
                    nextTint = Color.White,
                )
                CapsuleTheme.LIGHT -> CapsuleStyle(
                    scale = s.capsuleSize.scale,
                    opacity = s.capsuleOpacity,
                    surface = Color(0xF2FFFFFF),
                    border = Color.Black.copy(alpha = 0.10f),
                    accent = accent,
                    prevSurface = Color(0xFFE7EBF2),
                    prevTint = Color(0xFF5A6473),
                    nextTint = Color.White,
                )
                else -> CapsuleStyle(
                    scale = s.capsuleSize.scale,
                    opacity = s.capsuleOpacity,
                    surface = VeloColors.SurfaceHigh.copy(alpha = 0.88f),
                    border = Color.White.copy(alpha = 0.10f),
                    accent = accent,
                    prevSurface = VeloColors.SurfaceButton,
                    prevTint = VeloColors.TextSecondary,
                    nextTint = Color.White,
                )
            }
        }
    }
}
