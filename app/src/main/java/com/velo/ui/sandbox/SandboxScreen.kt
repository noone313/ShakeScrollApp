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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velo.ui.theme.*

data class ShakeLog(
    val time: String,        // "12:04:31"
    val g: Float,
    val accepted: Boolean,
    val reason: String? = null, // مثل "cooldown"
)

@Composable
fun SandboxScreen(
    pulseKey: Int,                 // يزيد عند كل هزة مكتشفة لتشغيل النبضة
    lastAccepted: Boolean,
    cooldownProgress: Float,       // 0..1
    logs: List<ShakeLog>,          // الأحدث أولاً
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = VeloColors.TextSecondary)
            }
            Text("ساحة الاختبار", style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear) { Text("مسح", color = VeloColors.TextSecondary) }
        }

        PulseCircle(pulseKey, lastAccepted, Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp))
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
                Text("هز الهاتف لتظهر القراءات هنا", color = VeloColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
            items(logs) { l -> LogLine(l) }
        }
    }
}

/** دائرة كبيرة تنبض عند كل هزة: أزرق إن قُبلت، رمادي إن رُفضت. */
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
    Canvas(modifier.size(180.dp)) {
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
            Text("التهدئة", style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary, modifier = Modifier.weight(1f))
            Text(if (progress in 0.001f..0.999f) "انتظار" else "جاهز", style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = VeloColors.Accent, trackColor = VeloColors.SurfaceHigh,
        )
    }
}

/** 12:04:31  2.6g  ✓ accepted — المرفوض بالرمادي. */
@Composable
private fun LogLine(l: ShakeLog) {
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    val color = if (l.accepted) VeloColors.TextPrimary else VeloColors.TextSecondary.copy(alpha = 0.6f)
    val tail = if (l.accepted) "✓ accepted" else "✗ ${l.reason ?: "rejected"}"
    Text("${l.time}  shake  ${"%.1f".format(l.g)}g  $tail", style = mono, color = color)
}
