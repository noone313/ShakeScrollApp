package com.velo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.launch
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.velo.engine.SettingsRepository
import com.velo.engine.VeloEngine
import com.velo.engine.VeloForegroundService
import com.velo.ui.theme.VeloTheme
import kotlinx.coroutines.flow.first

private const val REQUEST_NOTIFICATION = 1001

class MainActivity : ComponentActivity() {

    private val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            VeloForegroundService.startIfNeeded(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load settings from DataStore before the first composition so there is no flash
        // of defaults, then keep VeloEngine.settings in sync.
        val repository = SettingsRepository(applicationContext)
        lifecycleScope.launch {
            val saved = repository.settingsFlow.first()
            VeloEngine.updateSettings(saved)
        }
        VeloEngine.initialize(this)

        ensureNotificationPermission()

        setContent {
            VeloTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                onNavigateToSettings = { navController.navigate("settings") },
                                onNavigateToSandbox = { navController.navigate("sandbox") },
                                onNavigateToGuide = { navController.navigate("guide") }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(onBack = { navController.popBackStack() })
                        }
                        composable("sandbox") {
                            SandboxScreen(onBack = { navController.popBackStack() })
                        }
                        composable("guide") {
                            PermissionsScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }

    /** Requests the notifications permission if not already granted (API 33+). */
    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            VeloForegroundService.startIfNeeded(this)
        }
    }
}

/** Starts the foreground sensor service (foreground service on O+). */
fun Context.startVeloSensorService() {
    val intent = Intent(this, VeloForegroundService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        startForegroundService(intent)
    } else {
        startService(intent)
    }
}
