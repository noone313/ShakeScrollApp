package com.velo.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.velo.R
import com.velo.ui.theme.*
import java.text.NumberFormat

data class HomeUiState(
    val serviceRunning: Boolean,
    val accessibilityEnabled: Boolean,      // مسجّلة كمفعّلة في إعدادات النظام
    val accessibilityConnected: Boolean,    // الخدمة متصلة فعلاً الآن
    val overlayEnabled: Boolean,
    val swipeCount: Int,
    val samples: List<Float>,          // آخر ~3 ثوانٍ من قراءة التسارع بوحدة g
    val threshold: Float,              // عتبة الحساسية بوحدة g
)

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOverlayToggle: (Boolean) -> Unit,
    onEnableAccessibility: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSandbox: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(VeloColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = VeloSpacing.ScreenH),
    ) {
        TopBar(onOpenSettings)

        Spacer(Modifier.weight(1f))
        SwipeCounter(state.swipeCount)
        Spacer(Modifier.height(VeloSpacing.Hero))
        AccelWave(state.samples, state.threshold)
        Spacer(Modifier.weight(1f))

        Row(horizontalArrangement = Arrangement.spacedBy(VeloSpacing.CardGap)) {
            StatusCard(
                Modifier.weight(1f), stringResource(R.string.home_service),
                if (state.serviceRunning) stringResource(R.string.home_status_running) else stringResource(R.string.home_status_stopped),
                if (state.serviceRunning) VeloColors.Success else VeloColors.TextSecondary,
            )
            StatusCard(
                Modifier.weight(1f), stringResource(R.string.home_access),
                when {
                    state.accessibilityConnected -> stringResource(R.string.state_enabled)
                    state.accessibilityEnabled -> stringResource(R.string.state_not_connected)
                    else -> stringResource(R.string.state_disabled)
                },
                if (state.accessibilityConnected) VeloColors.Success else VeloColors.Warning,
                warn = !state.accessibilityConnected,
                onAction = onEnableAccessibility,
            )
        }
        if (state.accessibilityEnabled && !state.accessibilityConnected) {
            Text(
                stringResource(R.string.access_stale_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = VeloColors.Warning,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            )
        }
        Spacer(Modifier.height(VeloSpacing.Section))
        OverlayToggleCard(state.overlayEnabled, onOverlayToggle)

        TextButton(
            onClick = onOpenSandbox,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
        ) { Text(stringResource(R.string.sandbox_title), color = VeloColors.TextSecondary) }
    }
}

@Composable
private fun TopBar(onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Velo", style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onSettings) {
            Icon(Icons.Rounded.Settings, stringResource(R.string.settings_title), tint = VeloColors.TextSecondary)
        }
    }
}

/** بطل الشاشة: رقم ضخم بلا بطاقة ولا حدود. */
@Composable
private fun SwipeCounter(count: Int) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                (slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(220))) togetherWith
                    (slideOutVertically(tween(220)) { -it / 2 } + fadeOut(tween(160)))
            },
            label = "count",
        ) { n ->
            Text(
                NumberFormat.getInstance().format(n),
                style = MaterialTheme.typography.displayLarge,
                color = VeloColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
        }
        Text(stringResource(R.string.swipes_today), style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary)
    }
}

/** خط واحد رفيع + عتبة منقطة. يتوهج عند تجاوز العتبة. */
@Composable
private fun AccelWave(samples: List<Float>, threshold: Float, maxG: Float = 4f) {
    val last = samples.lastOrNull() ?: 0f
    val hot = last > threshold
    Box(Modifier.fillMaxWidth().height(72.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val th = size.height * (1f - (threshold / maxG).coerceIn(0f, 1f))
            drawLine(
                VeloColors.TextSecondary.copy(alpha = 0.4f), Offset(0f, th), Offset(size.width, th),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
            )
            if (samples.size < 2) return@Canvas
            val path = Path()
            samples.forEachIndexed { i, g ->
                val x = size.width * i / (samples.size - 1)
                val y = size.height * (1f - (g / maxG).coerceIn(0f, 1f))
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            if (hot) drawPath(path, VeloColors.Accent.copy(alpha = 0.25f), style = Stroke(8.dp.toPx()))
            drawPath(path, VeloColors.Accent, style = Stroke(2.dp.toPx()))
        }
        Text(
            "%.1f g".format(last),
            style = MaterialTheme.typography.labelSmall,
            color = VeloColors.TextSecondary,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

@Composable
private fun StatusCard(
    modifier: Modifier,
    title: String,
    status: String,
    dot: Color,
    warn: Boolean = false,
    onAction: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(VeloRadius.Card)
    Column(
        modifier
            .height(84.dp)
            .clip(shape)
            .background(VeloColors.Surface)
            .border(1.dp, if (warn) VeloColors.Warning.copy(alpha = 0.6f) else VeloColors.Outline, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(status, style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
            if (warn && onAction != null) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onAction, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.action_enable), color = VeloColors.Warning)
                }
            }
        }
    }
}

/** العنصر الوحيد المتوهج في الشاشة عند التفعيل. */
@Composable
private fun OverlayToggleCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(VeloRadius.Card)
    val bg = if (enabled)
        Brush.horizontalGradient(listOf(VeloColors.Accent.copy(alpha = 0.15f), VeloColors.Surface))
    else Brush.horizontalGradient(listOf(VeloColors.Surface, VeloColors.Surface))
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, if (enabled) VeloColors.Accent else VeloColors.Outline), shape)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.overlay_title), style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
            Text(
                if (enabled) stringResource(R.string.overlay_visible) else stringResource(R.string.overlay_hidden),
                style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary,
            )
        }
        Switch(
            checked = enabled, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = VeloColors.Accent,
                uncheckedThumbColor = VeloColors.TextSecondary, uncheckedTrackColor = VeloColors.SurfaceHigh,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
