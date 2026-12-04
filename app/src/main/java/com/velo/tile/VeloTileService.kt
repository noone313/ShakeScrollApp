package com.velo.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.velo.MainActivity
import com.velo.R
import com.velo.engine.VeloAccessibilityService
import com.velo.engine.VeloEngine
import com.velo.engine.VeloForegroundService

/** بلاطة الإعدادات السريعة: تشغيل/إيقاف Velo مع عرض الحالة. */
class VeloTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (!VeloAccessibilityService.isEnabled(this) || VeloAccessibilityService.instance == null) {
            openApp()
            return
        }
        if (VeloEngine.isRunning) {
            VeloForegroundService.send(this, VeloForegroundService.ACTION_STOP)
        } else {
            VeloForegroundService.send(this)
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val accessibility = VeloAccessibilityService.isEnabled(this)
        val connected = VeloAccessibilityService.instance != null
        val running = VeloEngine.isRunning

        tile.state = when {
            !accessibility -> Tile.STATE_UNAVAILABLE
            !connected -> Tile.STATE_INACTIVE
            running -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.label = getString(R.string.app_name)
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = getString(
                when {
                    !accessibility -> R.string.tile_subtitle_unavailable
                    !connected -> R.string.tile_subtitle_not_connected
                    running -> R.string.tile_subtitle_on
                    else -> R.string.tile_subtitle_off
                }
            )
        }
        tile.updateTile()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= 34) {
            val pending = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        /** اطلب من النظام تحديث البلاطة عند تغيّر حالة الخدمة أو إمكانية الوصول. */
        fun requestUpdate(context: Context) {
            runCatching {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, VeloTileService::class.java),
                )
            }
        }
    }
}
