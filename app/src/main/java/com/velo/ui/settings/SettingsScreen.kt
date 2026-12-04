package com.velo.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velo.R
import com.velo.engine.SettingsRepository
import com.velo.engine.ShakeSettings
import com.velo.engine.VeloEngine
import com.velo.ui.theme.VeloColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    val currentSettings by VeloEngine.currentSettings.collectAsState()

    var threshold by remember(currentSettings) { mutableFloatStateOf(currentSettings.shakeThreshold) }
    var cooldown by remember(currentSettings) { mutableFloatStateOf(currentSettings.cooldownMs.toFloat().coerceAtLeast(800f)) }
    var distanceRatio by remember(currentSettings) { mutableFloatStateOf(currentSettings.scrollDistanceRatio) }
    var duration by remember(currentSettings) { mutableFloatStateOf(currentSettings.scrollDurationMs.toFloat()) }

    fun saveSettings() {
        val updated = ShakeSettings(
            shakeThreshold = threshold,
            cooldownMs = cooldown.toLong().coerceAtLeast(800L),
            scrollDistanceRatio = distanceRatio,
            scrollDurationMs = duration.toLong()
        )
        VeloEngine.updateSettings(updated)
        scope.launch { repository.updateSettings(updated) }
    }

    val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = VeloColors.Accent)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = cardBorder,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_presets), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VeloColors.Accent)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                threshold = 2.0f
                                cooldown = 1000f
                                distanceRatio = 0.72f
                                duration = 300f
                                saveSettings()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = VeloColors.Accent)
                        ) {
                            Text(stringResource(R.string.settings_reset), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            settingCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.settings_shake_threshold), fontWeight = FontWeight.Bold)
                    Text("%.2f".format(threshold), color = VeloColors.Accent, fontWeight = FontWeight.Black)
                }
                Text(stringResource(R.string.settings_shake_threshold_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = threshold,
                    onValueChange = { threshold = it },
                    onValueChangeFinished = { saveSettings() },
                    valueRange = 0.5f..4.0f,
                    colors = sliderColors()
                )
            }

            settingCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.settings_cooldown), fontWeight = FontWeight.Bold)
                    Text("${cooldown.roundToInt()} ms", color = VeloColors.Accent, fontWeight = FontWeight.Black)
                }
                Text(stringResource(R.string.settings_cooldown_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = cooldown,
                    onValueChange = { cooldown = it.coerceAtLeast(800f) },
                    onValueChangeFinished = { saveSettings() },
                    valueRange = 800f..5000f,
                    colors = sliderColors()
                )
            }

            settingCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.settings_distance_ratio), fontWeight = FontWeight.Bold)
                    Text("${(distanceRatio * 100).roundToInt()}%", color = VeloColors.Accent, fontWeight = FontWeight.Black)
                }
                Text(stringResource(R.string.settings_distance_ratio_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = distanceRatio,
                    onValueChange = { distanceRatio = it },
                    onValueChangeFinished = { saveSettings() },
                    valueRange = 0.45f..0.85f,
                    colors = sliderColors()
                )
            }

            settingCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.settings_duration), fontWeight = FontWeight.Bold)
                    Text("${duration.roundToInt()} ms", color = VeloColors.Accent, fontWeight = FontWeight.Black)
                }
                Text(stringResource(R.string.settings_duration_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = duration,
                    onValueChange = { duration = it },
                    onValueChangeFinished = { saveSettings() },
                    valueRange = 200f..450f,
                    colors = sliderColors()
                )
            }
        }
    }
}

private fun settingCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

private fun sliderColors(): SliderColors {
    return SliderDefaults.colors(
        thumbColor = VeloColors.Accent,
        activeTrackColor = VeloColors.Accent
    )
}
