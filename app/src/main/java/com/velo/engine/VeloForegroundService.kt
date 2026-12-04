package com.velo.engine

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.velo.R
import com.velo.data.SettingsRepository
import com.velo.overlay.FloatingOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** يُبقي المستشعر حياً في الخلفية ويدير الكبسولة. هو الوحيد الذي يبدأ FloatingOverlayService. */
class VeloForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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
                VeloEngine.setOverlay(false)
                VeloEngine.stop()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        // حالة إمكانية الوصول: مسجّلة من النظام + اتصال فعلي بالخدمة
        VeloEngine.syncAccessibility(this)
        // الإعدادات من DataStore (تُطبَّق فور جاهزيتها؛ الكشف يقرأ settings ديناميكياً)
        scope.launch { VeloEngine.updateSettings(SettingsRepository(applicationContext).load()) }
        VeloEngine.start(this)
        return START_STICKY
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.app_name), NotificationManager.IMPORTANCE_LOW))
    }

    private fun buildNotification(): Notification = createNotification(this)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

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

        private fun createNotification(context: Context): Notification {
            val connected = VeloAccessibilityService.instance != null
            val listed = VeloAccessibilityService.isEnabled(context)
            val textRes = when {
                connected -> R.string.notif_text
                listed -> R.string.notif_text_not_connected
                else -> R.string.notif_text_disabled
            }
            val stop = PendingIntent.getService(
                context, 0, Intent(context, VeloForegroundService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_next)   // استبدلها بأيقونة Velo
                .setContentTitle(context.getString(R.string.notif_title))
                .setContentText(context.getString(textRes))
                .setOngoing(true)
                .addAction(0, context.getString(R.string.notif_stop), stop)
                .build()
        }

        /** يحدّث نص الإشعار عند تغيّر اتصال خدمة إمكانية الوصول (أثناء عمل الخدمة فقط). */
        fun refreshNotification(context: Context) {
            if (!VeloEngine.isRunning) return
            runCatching {
                context.getSystemService(NotificationManager::class.java)
                    ?.notify(NOTIF_ID, createNotification(context))
            }
        }
    }
}
