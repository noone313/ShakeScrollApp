package com.velo.ui.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.velo.R
import com.velo.data.VeloSettings
import com.velo.engine.detection.ShakeProfile
import com.velo.engine.detection.TiltAction
import com.velo.ui.theme.*

@Composable
fun SettingsScreen(
    settings: VeloSettings,
    onChange: (VeloSettings) -> Unit,
    onProfile: (ShakeProfile) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(VeloColors.Background)
            .statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = VeloSpacing.ScreenH),
    ) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = VeloColors.TextSecondary)
            }
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(VeloSpacing.CardGap),
        ) {
            SectionTitle(stringResource(R.string.section_profile))
            ProfileChips(settings.profile, onProfile)
            Text(
                stringResource(R.string.profile_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = VeloColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            SettingSlider(
                stringResource(R.string.setting_sensitivity), "%.1f g".format(settings.sensitivityG),
                stringResource(R.string.setting_sensitivity_hint),
                settings.sensitivityG, 0.6f..4f,
            ) { onChange(settings.copy(sensitivityG = it)) }

            SettingSlider(
                stringResource(R.string.setting_jerk), "%.0f g/s".format(settings.jerkThresholdGps),
                stringResource(R.string.setting_jerk_hint),
                settings.jerkThresholdGps, 20f..600f,
            ) { onChange(settings.copy(jerkThresholdGps = it)) }

            SettingSlider(
                stringResource(R.string.setting_cooldown), "${settings.cooldownMs.toInt()} ms",
                stringResource(R.string.setting_cooldown_hint),
                settings.cooldownMs, 500f..3000f,
            ) { onChange(settings.copy(cooldownMs = it.coerceAtLeast(500f))) }

            SettingSlider(
                stringResource(R.string.setting_distance), "${settings.swipeDistancePct.toInt()}%",
                stringResource(R.string.setting_distance_hint),
                settings.swipeDistancePct, 30f..80f,
            ) { onChange(settings.copy(swipeDistancePct = it)) }

            SettingSlider(
                stringResource(R.string.setting_duration), "${settings.swipeDurationMs.toInt()} ms",
                stringResource(R.string.setting_duration_hint),
                settings.swipeDurationMs, 80f..400f,
            ) { onChange(settings.copy(swipeDurationMs = it)) }

            SectionTitle(stringResource(R.string.section_direction))
            SettingSwitch(
                stringResource(R.string.setting_direction),
                stringResource(R.string.setting_direction_hint),
                settings.directionEnabled,
            ) { onChange(settings.copy(directionEnabled = it)) }
            if (settings.directionEnabled) {
                SettingSwitch(
                    stringResource(R.string.setting_invert),
                    stringResource(R.string.setting_invert_hint),
                    settings.invertDirection,
                ) { onChange(settings.copy(invertDirection = it)) }
            }

            SectionTitle(stringResource(R.string.section_gestures))
            SettingSwitch(
                stringResource(R.string.setting_double),
                stringResource(R.string.setting_double_hint),
                settings.doubleShakeEnabled,
            ) { onChange(settings.copy(doubleShakeEnabled = it)) }
            if (settings.doubleShakeEnabled) {
                SettingSlider(
                    stringResource(R.string.setting_double_window), "${settings.doubleShakeWindowMs.toInt()} ms",
                    stringResource(R.string.setting_double_window_hint),
                    settings.doubleShakeWindowMs, 250f..700f,
                ) { onChange(settings.copy(doubleShakeWindowMs = it)) }
            }
            SettingSwitch(
                stringResource(R.string.setting_jerk_filter),
                stringResource(R.string.setting_jerk_filter_hint),
                settings.jerkFilterEnabled,
            ) { onChange(settings.copy(jerkFilterEnabled = it)) }

            SectionTitle(stringResource(R.string.section_environment))
            SettingSwitch(
                stringResource(R.string.setting_pocket),
                stringResource(R.string.setting_pocket_hint),
                settings.pocketModeEnabled,
            ) { onChange(settings.copy(pocketModeEnabled = it)) }
            SettingSwitch(
                stringResource(R.string.setting_tilt),
                stringResource(R.string.setting_tilt_hint),
                settings.tiltEnabled,
            ) { onChange(settings.copy(tiltEnabled = it)) }
            if (settings.tiltEnabled) {
                SettingChoice(
                    stringResource(R.string.setting_tilt_right),
                    settings.tiltRightAction,
                ) { onChange(settings.copy(tiltRightAction = it)) }
                SettingChoice(
                    stringResource(R.string.setting_tilt_left),
                    settings.tiltLeftAction,
                ) { onChange(settings.copy(tiltLeftAction = it)) }
            }

            Spacer(Modifier.height(VeloSpacing.Section))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = VeloColors.TextSecondary,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp),
    )
}

@Composable
private fun ProfileChips(selected: ShakeProfile, onSelect: (ShakeProfile) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShakeProfile.entries.forEach { profile ->
            FilterChip(
                selected = profile == selected,
                onClick = { onSelect(profile) },
                label = { Text(stringResource(profile.labelRes)) },
            )
        }
    }
}

@Composable
private fun SettingSwitch(title: String, desc: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(VeloRadius.Card)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
            .border(1.dp, VeloColors.Outline, shape)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = VeloColors.Accent,
                uncheckedThumbColor = VeloColors.TextSecondary, uncheckedTrackColor = VeloColors.SurfaceHigh,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun SettingChoice(title: String, current: TiltAction, onSelect: (TiltAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(VeloRadius.Card)
    Box {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
                .border(1.dp, VeloColors.Outline, shape)
                .clickable { expanded = true }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary, modifier = Modifier.weight(1f))
            Text(stringResource(current.labelRes), style = MaterialTheme.typography.bodyMedium, color = VeloColors.Accent)
            Icon(Icons.Rounded.ArrowDropDown, null, tint = VeloColors.TextSecondary)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TiltAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.labelRes)) },
                    onClick = { onSelect(action); expanded = false },
                )
            }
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
