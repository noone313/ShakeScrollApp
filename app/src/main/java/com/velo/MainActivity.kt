package com.velo

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velo.data.SettingsRepository
import com.velo.data.VeloSettings
import com.velo.engine.VeloAccessibilityService
import com.velo.engine.VeloEngine
import com.velo.engine.VeloForegroundService
import com.velo.engine.toHomeState
import com.velo.ui.home.HomeScreen
import com.velo.ui.permissions.PermissionsScreen
import com.velo.ui.sandbox.SandboxScreen
import com.velo.ui.settings.SettingsScreen
import com.velo.ui.theme.VeloTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // اقرأ الحالة الحقيقية من النظام قبل أول رسم حتى لا تظهر "غير مفعّل" خطأً
        VeloEngine.onAccessibilityChanged(VeloAccessibilityService.isEnabled(this))
        enableEdgeToEdge()
        setContent { VeloTheme { VeloApp() } }
    }

    override fun onResume() {
        super.onResume()
        // بعد العودة من إعدادات النظام (أو إعادة فتح التطبيق) زامن الحالة مع النظام
        VeloEngine.onAccessibilityChanged(VeloAccessibilityService.isEnabled(this))
    }
}

private enum class Route { Home, Settings, Sandbox }

@Composable
private fun VeloApp() {
    val ctx = LocalContext.current
    val engine by VeloEngine.state.collectAsStateWithLifecycle()

    // ---- الإعدادات: DataStore مصدر الحقيقة ----
    val appCtx = ctx.applicationContext
    val repo = remember { SettingsRepository(appCtx) }
    var settings by remember { mutableStateOf(VeloSettings()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        settings = repo.load()
        loaded = true
    }
    LaunchedEffect(settings, loaded) {
        VeloEngine.updateSettings(settings)
        if (loaded) {
            delay(300)   // تجميع تعديلات السلايدر
            repo.save(settings)
        }
    }
    DisposableEffect(Unit) {
        VeloEngine.profileSwitchSink = { updated -> settings = updated }
        onDispose { VeloEngine.profileSwitchSink = null }
    }

    // ---- الأذونات: تُعاد قراءتها كلما عاد المستخدم من شاشة إعدادات النظام ----
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(ctx)) }
    val needsNotifPermission = Build.VERSION.SDK_INT >= 33
    var notifGranted by remember {
        mutableStateOf(!needsNotifPermission ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == 0)
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) overlayGranted = Settings.canDrawOverlays(ctx)
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }

    val openOverlaySettings = {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
    }
    val openAccessibilitySettings = { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

    // المحرك والمستشعر يعملان طالما التطبيق مفتوح أو الخدمة قائمة
    LaunchedEffect(Unit) { VeloForegroundService.send(ctx) }

    var skipped by rememberSaveable { mutableStateOf(false) }
    var route by rememberSaveable { mutableStateOf(Route.Home) }
    BackHandler(enabled = route != Route.Home) { route = Route.Home }

    if (!skipped && !(overlayGranted && engine.accessibilityOn)) {
        PermissionsScreen(
            overlayGranted, engine.accessibilityOn, notifGranted, needsNotifPermission,
            onOverlay = openOverlaySettings,
            onAccessibility = openAccessibilitySettings,
            onNotifications = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            onContinue = { skipped = true },
        )
        return
    }

    when (route) {
        Route.Home -> HomeScreen(
            state = engine.toHomeState(settings).copy(overlayEnabled = engine.overlayOn),
            onOverlayToggle = { on ->
                when {
                    on && !overlayGranted -> openOverlaySettings()
                    on -> VeloForegroundService.send(ctx, VeloForegroundService.ACTION_OVERLAY_ON)
                    else -> VeloForegroundService.send(ctx, VeloForegroundService.ACTION_OVERLAY_OFF)
                }
            },
            onEnableAccessibility = openAccessibilitySettings,
            onOpenSettings = { route = Route.Settings },
            onOpenSandbox = { route = Route.Sandbox },
        )
        Route.Settings -> SettingsScreen(
            settings = settings,
            onChange = { settings = it },
            onProfile = VeloEngine::switchTo,
            onBack = { route = Route.Home },
        )
        Route.Sandbox -> SandboxScreen(
            pulseKey = engine.pulseKey, lastAccepted = engine.lastAccepted,
            cooldownProgress = engine.cooldownProgress, logs = engine.logs,
            calibration = engine.calibration,
            onStartCalibration = VeloEngine::startCalibration,
            onCancelCalibration = VeloEngine::cancelCalibration,
            onApplyCalibration = { result ->
                settings = settings.copy(
                    sensitivityG = result.sensitivityG,
                    jerkThresholdGps = result.jerkGps,
                )
                VeloEngine.cancelCalibration()
            },
            onClear = VeloEngine::clearLogs, onBack = { route = Route.Home },
        )
    }
}
