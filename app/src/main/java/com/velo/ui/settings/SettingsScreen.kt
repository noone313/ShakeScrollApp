package com.velo.ui.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.velo.ui.theme.*

data class VeloSettings(
    val sensitivityG: Float = 2.5f,     // عتبة الهز
    val cooldownMs: Float = 800f,       // الحد الأدنى 800
    val swipeDistancePct: Float = 55f,  // % من ارتفاع الشاشة
    val swipeDurationMs: Float = 180f,
)

@Composable
fun SettingsScreen(
    settings: VeloSettings,
    onChange: (VeloSettings) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(VeloColors.Background)
            .statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = VeloSpacing.ScreenH),
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = VeloColors.TextSecondary)
            }
            Text("الإعدادات", style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(VeloSpacing.CardGap),
        ) {
            SettingSlider(
                "الحساسية", "%.1f g".format(settings.sensitivityG), "كلما قل الرقم زادت الحساسية",
                settings.sensitivityG, 1.2f..4f,
            ) { onChange(settings.copy(sensitivityG = it)) }

            SettingSlider(
                "فترة التهدئة", "${settings.cooldownMs.toInt()} ms", "الحد الأدنى 800ms بين تمريرتين",
                settings.cooldownMs, 800f..3000f,
            ) { onChange(settings.copy(cooldownMs = it.coerceAtLeast(800f))) }

            SettingSlider(
                "مسافة السحب", "${settings.swipeDistancePct.toInt()}%", "نسبة من ارتفاع الشاشة",
                settings.swipeDistancePct, 30f..80f,
            ) { onChange(settings.copy(swipeDistancePct = it)) }

            SettingSlider(
                "مدة السحب", "${settings.swipeDurationMs.toInt()} ms", "الأقصر أسرع، والأطول أنعم",
                settings.swipeDurationMs, 80f..400f,
            ) { onChange(settings.copy(swipeDurationMs = it)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingSlider(
    title: String, valueText: String, hint: String,
    value: Float, range: ClosedFloatingPointRange<Float>, onValue: (Float) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val dragging by source.collectIsDraggedAsState()
    val thumb by animateDpAsState(if (dragging) 26.dp else 20.dp, label = "thumb")
    val shape = RoundedCornerShape(VeloRadius.Card)

    Column(
        Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
            .border(1.dp, VeloColors.Outline, shape).padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.titleMedium, color = VeloColors.Accent)
        }
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary)
        Slider(
            value = value, onValueChange = onValue, valueRange = range, interactionSource = source,
            modifier = Modifier.padding(top = 6.dp),
            thumb = { Box(Modifier.size(thumb).clip(CircleShape).background(Color.White)) },
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state, modifier = Modifier.height(4.dp),
                    colors = SliderDefaults.colors(
                        activeTrackColor = VeloColors.Accent, inactiveTrackColor = VeloColors.SurfaceHigh,
                    ),
                )
            },
        )
    }
}
