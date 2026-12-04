package com.velo.ui.permissions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.velo.ui.theme.*

@Composable
fun PermissionsScreen(
    overlayGranted: Boolean,
    accessibilityGranted: Boolean,
    notificationsGranted: Boolean,
    showNotifications: Boolean,          // true فقط على Android 13+
    onOverlay: () -> Unit,
    onAccessibility: () -> Unit,
    onNotifications: () -> Unit,
    onContinue: () -> Unit,
) {
    val ready = overlayGranted && accessibilityGranted
    Column(
        Modifier.fillMaxSize().background(VeloColors.Background)
            .statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = VeloSpacing.ScreenH),
    ) {
        Spacer(Modifier.height(48.dp))
        Text("Velo", style = MaterialTheme.typography.displayLarge.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize * 0.7f), color = VeloColors.TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text("يحتاج إذنين ليعمل فوق التطبيقات ويمرّر عنك.", style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary)
        Spacer(Modifier.height(VeloSpacing.Hero))

        Column(verticalArrangement = Arrangement.spacedBy(VeloSpacing.CardGap)) {
            PermissionRow("العرض فوق التطبيقات", "لإظهار الكبسولة العائمة", overlayGranted, onOverlay)
            PermissionRow("خدمة إمكانية الوصول", "لتنفيذ السحب بدلاً عنك. لا نقرأ شاشتك.", accessibilityGranted, onAccessibility)
            if (showNotifications)
                PermissionRow("الإشعارات", "لإبقاء Velo يعمل في الخلفية (اختياري)", notificationsGranted, onNotifications)
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = onContinue, enabled = ready,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(VeloRadius.Button),
            colors = ButtonDefaults.buttonColors(
                containerColor = VeloColors.Accent, contentColor = Color.White,
                disabledContainerColor = VeloColors.SurfaceHigh, disabledContentColor = VeloColors.TextSecondary,
            ),
        ) { Text("ابدأ", style = MaterialTheme.typography.titleMedium) }
        TextButton(onClick = onContinue, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)) {
            Text("لاحقاً", color = VeloColors.TextSecondary)
        }
    }
}

@Composable
private fun PermissionRow(title: String, desc: String, granted: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(VeloRadius.Card)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(VeloColors.Surface)
            .border(1.dp, if (granted) VeloColors.Outline else VeloColors.Warning.copy(alpha = 0.6f), shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (granted) VeloColors.Success else VeloColors.Warning))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VeloColors.TextPrimary)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = VeloColors.TextSecondary)
        }
        if (!granted) TextButton(onClick = onClick) { Text("تفعيل", color = VeloColors.Accent) }
    }
}
