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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.velo.R
import com.velo.data.CapsuleSize
import com.velo.data.CapsuleTheme
import com.velo.data.HapticStrength
import com.velo.data.VeloSettings
import com.velo.data.VolumeKeyScope
import com.velo.engine.detection.ShakeProfile
import com.velo.engine.detection.TiltAction
import com.velo.overlay.CapsuleStyle
import com.velo.ui.theme.*

@Composable
fun SettingsScreen(
    settings: VeloSettings,
    onChange: (VeloSettings) -> Unit,
    onProfile: (ShakeProfile) -> Unit,
    onStopVelo: () -> Unit,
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
                    TiltAction.entries,
                    label = { stringResource(it.labelRes) },
                ) { onChange(settings.copy(tiltRightAction = it)) }
                SettingChoice(
                    stringResource(R.string.setting_tilt_left),
                    settings.tiltLeftAction,
                    TiltAction.entries,
                    label = { stringResource(it.labelRes) },
                ) { onChange(settings.copy(tiltLeftAction = it)) }
            }

            SectionTitle(stringResource(R.string.section_feedback))
            SettingSwitch(
                stringResource(R.string.setting_haptics),
                stringResource(R.string.setting_haptics_hint),
                settings.hapticEnabled,
            ) { onChange(settings.copy(hapticEnabled = it)) }
            if (settings.hapticEnabled) {
                SettingChoice(
                    stringResource(R.string.setting_haptic_strength),
                    settings.hapticStrength,
                    HapticStrength.entries,
                    label = { stringResource(it.labelRes) },
                ) { onChange(settings.copy(hapticStrength = it)) }
            }
            SettingSwitch(
                stringResource(R.string.setting_sound),
                stringResource(R.string.setting_sound_hint),
                settings.soundEnabled,
            ) { onChange(settings.copy(soundEnabled = it)) }

            SectionTitle(stringResource(R.string.section_volume_keys))
            SettingSwitch(
                stringResource(R.string.setting_volume_keys),
                stringResource(R.string.setting_volume_keys_hint),
                settings.volumeKeysEnabled,
            ) { onChange(settings.copy(volumeKeysEnabled = it)) }
            if (settings.volumeKeysEnabled) {
                SettingChoice(
                    stringResource(R.string.volume_scope),
                    settings.volumeKeyScope,
                    VolumeKeyScope.entries,
                    label = { stringResource(it.labelRes) },
                ) { onChange(settings.copy(volumeKeyScope = it)) }
                Text(
                    stringResource(R.string.volume_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VeloColors.Warning,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            SectionTitle(stringResource(R.string.section_capsule))
            SettingChoice(
                stringResource(R.string.capsule_size),
                settings.capsuleSize,
                CapsuleSize.entries,
                label = { stringResource(it.labelRes) },
            ) { onChange(settings.copy(capsuleSize = it)) }
            SettingSlider(
                stringResource(R.string.capsule_opacity), "${(settings.capsuleOpacity * 100).toInt()}%",
                stringResource(R.string.capsule_opacity_hint),
                settings.capsuleOpacity, 0.4f..1f,
            ) { onChange(settings.copy(capsuleOpacity = it)) }
            SettingChoice(
                stringResource(R.string.capsule_theme),
                settings.capsuleTheme,
                CapsuleTheme.entries,
                label = { stringResource(it.labelRes) },
            ) { onChange(settings.copy(capsuleTheme = it)) }
            if (settings.capsuleTheme == CapsuleTheme.CUSTOM) {
                CustomColorRow(settings.customColorArgb) { onChange(settings.copy(customColorArgb = it)) }
            }
            SettingSwitch(
                stringResource(R.string.capsule_autohide),
                stringResource(R.string.capsule_autohide_hint),
                settings.autoHideEnabled,
            ) { onChange(settings.copy(autoHideEnabled = it)) }
            if (settings.autoHideEnabled) {
                SettingSlider(
                    stringResource(R.string.capsule_autohide_duration),
                    "%.0f s".format(settings.autoHideMs / 1000f),
                    stringResource(R.string.capsule_autohide_duration_hint),
                    settings.autoHideMs, 2000f..15000f,
                ) { onChange(settings.copy(autoHideMs = it)) }
            }
            Text(
                stringResource(R.string.capsule_preview),
                style = MaterialTheme.typography.titleMedium,
                color = VeloColors.TextSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
            CapsulePreview(CapsuleStyle.from(settings))

            SectionTitle(stringResource(R.string.section_about))
            AboutCard(versionName())
            StopVeloCard(onStopVelo)

            Spacer(Modifier.height(VeloSpacing.Section))
        }
    }
}

@Composable
private fun versionName(): String {
    val context = LocalContext.current
    return remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
}

@Composable
private fun AboutCard(version: String) {
    val shape = RoundedCornerShape(VeloRadius.Card)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
            .border(1.dp, VeloColors.Outline, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Velo", style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
        Text(
            stringResource(R.string.about_version, version),
            style = MaterialTheme.typography.bodyMedium,
            color = VeloColors.TextSecondary,
        )
        Text(
            stringResource(R.string.about_developer),
            style = MaterialTheme.typography.bodyMedium,
            color = VeloColors.TextSecondary,
        )
    }
}

@Composable
private fun StopVeloCard(onStop: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(VeloRadius.Card)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
            .border(1.dp, VeloColors.Danger.copy(alpha = 0.4f), shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            stringResource(R.string.stop_forever),
            style = MaterialTheme.typography.titleMedium,
            color = VeloColors.Danger,
        )
        Text(
            stringResource(R.string.stop_forever_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = VeloColors.TextSecondary,
        )
        Button(
            onClick = { confirm = true },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp),
            shape = RoundedCornerShape(VeloRadius.Button),
            colors = ButtonDefaults.buttonColors(
                containerColor = VeloColors.Danger,
                contentColor = Color.White,
            ),
        ) { Text(stringResource(R.string.stop_forever)) }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.stop_confirm_title)) },
            text = { Text(stringResource(R.string.stop_confirm_message)) },
            confirmButton = {
                TextButton(onClick = { confirm = false; onStop() }) {
                    Text(stringResource(R.string.stop_confirm_action), color = VeloColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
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
private fun <T> SettingChoice(
    title: String,
    current: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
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
            Text(label(current), style = MaterialTheme.typography.bodyMedium, color = VeloColors.Accent)
            Icon(Icons.Rounded.ArrowDropDown, null, tint = VeloColors.TextSecondary)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = { onSelect(option); expanded = false },
                )
            }
        }
    }
}

private val CapsulePalette = intArrayOf(
    0xFF4D8BFF.toInt(), 0xFF3DDC97.toInt(), 0xFFFFB84D.toInt(),
    0xFFFF6B81.toInt(), 0xFFB18CFF.toInt(), 0xFF8A93A6.toInt(),
)

@Composable
private fun CustomColorRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CapsulePalette.forEach { argb ->
            Box(
                Modifier.size(28.dp).clip(CircleShape)
                    .background(Color(argb))
                    .border(if (argb == selected) 2.dp else 0.dp, Color.White, CircleShape)
                    .clickable { onSelect(argb) },
            )
        }
    }
}

@Composable
private fun CapsulePreview(style: CapsuleStyle) {
    val s = style.scale
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            Modifier.alpha(style.opacity)
                .size(width = (148 * s).dp, height = (56 * s).dp)
                .clip(CircleShape)
                .background(style.surface)
                .border(1.dp, style.border, CircleShape)
                .padding((6 * s).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size((44 * s).dp).clip(CircleShape).background(style.prevSurface))
            Column(
                verticalArrangement = Arrangement.spacedBy((3 * s).dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { repeat(3) { Box(Modifier.size((3 * s).dp).clip(CircleShape).background(VeloColors.TextSecondary)) } }
            Box(Modifier.size((44 * s).dp).clip(CircleShape).background(style.accent))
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
