package com.velo.engine

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.velo.overlay.FloatingOverlayService

/** يُبقي المستشعر حياً في الخلفية ويدير الكبسولة. هو الوحيد الذي يبدأ FloatingOverlayService. */
class VeloForegroundService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        when (intent?.action) {
            ACTION_OVERLAY_ON -> startService(Intent(this, FloatingOverlayService::class.java))
            ACTION_OVERLAY_OFF -> stopService(Intent(this, FloatingOverlayService::class.java))
            ACTION_STOP -> {
                stopService(Intent(this, FloatingOverlayService::class.java))
                VeloEngine.stop()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        // Restore accessibility state from persistent storage
        val sharedPref = getSharedPreferences("velo_prefs", Context.MODE_PRIVATE)
        val savedAccessibilityOn = sharedPref.getBoolean("accessibility_on", false)
        VeloEngine.onAccessibilityChanged(savedAccessibilityOn)
        VeloEngine.start(this)
        return START_STICKY
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Velo", NotificationManager.IMPORTANCE_LOW))
    }

    private fun buildNotification(): Notification {
        val stop = PendingIntent.getService(
            this, 0, Intent(this, VeloForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_next)   // استبدلها بأيقونة Velo
            .setContentTitle("Velo يعمل")
            .setContentText("الهز مفعّل")
            .setOngoing(true)
            .addAction(0, "إيقاف", stop)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "velo_main"
        private const val NOTIF_ID = 1
        const val ACTION_OVERLAY_ON = "velo.OVERLAY_ON"
        const val ACTION_OVERLAY_OFF = "velo.OVERLAY_OFF"
        const val ACTION_STOP = "velo.STOP"

        fun send(context: Context, action: String? = null) {
            val i = Intent(context, VeloForegroundService::class.java).setAction(action)
            androidx.core.content.ContextCompat.startForegroundService(context, i)
        }
    }
}
