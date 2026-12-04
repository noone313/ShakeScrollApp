package com.velo.ui.permissions

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velo.R
import com.velo.engine.SettingsRepository
import com.velo.engine.VeloEngine
import com.velo.ui.theme.VeloColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { SettingsRepository(context) }
    val scope = rememberCoroutineScope()
    var skipped by remember { mutableStateOf(false) }

    val canDrawOverlays = remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val accessibilityEnabled = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        skipped = repository.loadPermissionSkipped()
        scope.launch {
            accessibilityEnabled.value = VeloEngine.isAccessibilityEnabled.first()
        }
    }

    val openAccessibilityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        accessibilityEnabled.value = VeloEngine.isAccessibilityEnabled.first()
    }
    val openOverlayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        canDrawOverlays.value = Settings.canDrawOverlays(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.permissions_title), fontWeight = FontWeight.Bold, fontSize = 18.sp) },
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
            Text(stringResource(R.string.permissions_overlay), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            permissionRow(
                title = stringResource(R.string.permissions_overlay),
                granted = canDrawOverlays.value,
                onGrant = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                            .setData(android.net.Uri.parse("package:${context.packageName}"))
                        openOverlayLauncher.launch(intent)
                    }
                }
            )

            Text(stringResource(R.string.permissions_accessibility), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            permissionRow(
                title = stringResource(R.string.permissions_accessibility),
                granted = accessibilityEnabled.value,
                onGrant = {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    openAccessibilityLauncher.launch(intent)
                }
            )

            Text(stringResource(R.string.permissions_notification), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            permissionRow(
                title = stringResource(R.string.permissions_notification),
                granted = true,
                onGrant = {}
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = {
                        scope.launch { repository.savePermissionSkipped(true) }
                        skipped = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.permissions_skip))
                }
                Button(
                    onClick = {
                        scope.launch { repository.savePermissionSkipped(false) }
                        skipped = false
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = VeloColors.Accent, contentColor = Color.White)
                ) {
                    Text(stringResource(R.string.permissions_continue))
                }
            }
        }
    }
}

@Composable
private fun permissionRow(title: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = if (granted) "مفعل" else "غير مفعل",
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) Color(0xFF00C853) else Color(0xFFFFB300)
            )
        }
        if (!granted) {
            Button(onClick = onGrant) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = VeloColors.Accent)
            }
        } else {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00C853))
        }
    }
}
