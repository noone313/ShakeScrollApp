package com.velo.ui.sandbox

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velo.R
import com.velo.engine.CalibrationUiState
import com.velo.engine.detection.CalibrationError
import com.velo.engine.detection.CalibrationResult
import com.velo.ui.theme.*

data class ShakeLog(
    val time: String,        // "12:04:31"
    val g: Float,
    val accepted: Boolean,
    val reason: String? = null, // مثل "cooldown"
)

@Composable
fun SandboxScreen(
    pulseKey: Int,                 // يزيد عند كل حدث لتشغيل النبضة
    lastAccepted: Boolean,
    cooldownProgress: Float,       // 0..1
    logs: List<ShakeLog>,          // الأحدث أولاً
    calibration: CalibrationUiState,
    onStartCalibration: () -> Unit,
    onCancelCalibration: () -> Unit,
    onApplyCalibration: (CalibrationResult) -> Unit,
    onClear: () -> Unit,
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
            Text(stringResource(R.string.sandbox_title), style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear) { Text(stringResource(R.string.sandbox_clear), color = VeloColors.TextSecondary) }
        }

        CalibrationCard(calibration, onStartCalibration, onCancelCalibration, onApplyCalibration)
        Spacer(Modifier.height(16.dp))

        PulseCircle(pulseKey, lastAccepted, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
        Spacer(Modifier.height(20.dp))
        CooldownBar(cooldownProgress)
        Spacer(Modifier.height(VeloSpacing.Hero))

        val shape = RoundedCornerShape(VeloRadius.Card)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = VeloSpacing.Section)
                .clip(shape).background(VeloColors.Surface).border(1.dp, VeloColors.Outline, shape),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (logs.isEmpty()) item {
                Text(stringResource(R.string.sandbox_empty), color = VeloColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
            items(logs) { l -> LogLine(l) }
        }
    }
}

@Composable
private fun CalibrationCard(
    calibration: CalibrationUiState,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onApply: (CalibrationResult) -> Unit,
) {
    val shape = RoundedCornerShape(VeloRadius.Card)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
            .border(1.dp, VeloColors.Outline, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val result = calibration.result
        when {
            calibration.active -> {
                Text(
                    stringResource(R.string.calibration_progress, calibration.collected, calibration.target),
                    style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary,
                )
                LinearProgressIndicator(
                    progress = { calibration.collected.toFloat() / calibration.target },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = VeloColors.Accent, trackColor = VeloColors.SurfaceHigh,
                )
                TextButton(onClick = onCancel, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.calibration_cancel), color = VeloColors.TextSecondary)
                }
            }
            result != null -> {
                Text(stringResource(R.string.calibration_result_title), style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
                Text(
                    "${stringResource(R.string.calibration_sensitivity)}  ${"%.1f g".format(result.sensitivityG)}   ·   " +
                        "${stringResource(R.string.calibration_jerk)}  ${"%.0f g/s".format(result.jerkGps)}",
                    style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onApply(result) },
                        colors = ButtonDefaults.buttonColors(containerColor = VeloColors.Accent, contentColor = androidx.compose.ui.graphics.Color.White),
                    ) { Text(stringResource(R.string.calibration_save)) }
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.calibration_discard), color = VeloColors.TextSecondary) }
                }
            }
            calibration.error != null -> {
                Text(
                    when (calibration.error) {
                        CalibrationError.TOO_SPREAD -> stringResource(R.string.calibration_err_spread)
                        CalibrationError.TOO_WEAK -> stringResource(R.string.calibration_err_weak)
                    },
                    style = MaterialTheme.typography.bodyMedium, color = VeloColors.Warning,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onStart) { Text(stringResource(R.string.calibration_retry), color = VeloColors.Accent) }
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.calibration_cancel), color = VeloColors.TextSecondary) }
                }
            }
            else -> {
                Text(
                    stringResource(R.string.calibration_hint),
                    style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary,
                )
                TextButton(onClick = onStart, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.calibration_start), color = VeloColors.Accent)
                }
            }
        }
    }
}

/** دائرة كبيرة تنبض عند كل حدث: أزرق إن قُبلت، رمادي إن رُفضت. */
@Composable
private fun PulseCircle(pulseKey: Int, accepted: Boolean, modifier: Modifier) {
    val scale = remember { Animatable(1f) }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(pulseKey) {
        if (pulseKey == 0) return@LaunchedEffect
        scale.snapTo(0.92f); glow.snapTo(1f)
        scale.animateTo(1f, tween(380))
        glow.animateTo(0f, tween(380))
    }
    val color = if (accepted) VeloColors.Accent else VeloColors.TextSecondary
    Canvas(modifier.size(160.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 * 0.62f * scale.value
        drawCircle(color.copy(alpha = 0.25f * glow.value), r + 22.dp.toPx() * glow.value, c)
        drawCircle(VeloColors.SurfaceHigh, r, c)
        drawCircle(color.copy(alpha = 0.35f + 0.65f * glow.value), r, c, style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun CooldownBar(progress: Float) {
    Column {
        Row {
            Text(stringResource(R.string.sandbox_cooldown), style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary, modifier = Modifier.weight(1f))
            Text(
                if (progress in 0.001f..0.999f) stringResource(R.string.sandbox_waiting) else stringResource(R.string.sandbox_ready),
                style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextPrimary,
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = VeloColors.Accent, trackColor = VeloColors.SurfaceHigh,
        )
    }
}

/** 12:04:31  2.6g  shake  ✓ accepted — المرفوض بالرمادي. */
@Composable
private fun LogLine(l: ShakeLog) {
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    val color = if (l.accepted) VeloColors.TextPrimary else VeloColors.TextSecondary.copy(alpha = 0.6f)
    val tail = if (l.accepted) "✓ accepted" else "✗ ${l.reason ?: "rejected"}"
    Text("${l.time}  shake  ${"%.1f".format(l.g)}g  $tail", style = mono, color = color)
}
