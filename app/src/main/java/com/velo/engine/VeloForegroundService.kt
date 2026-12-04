package com.velo.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import com.velo.MainActivity

const val ACTION_STOP = "com.velo.action.STOP"

private const val CHANNEL_ID = "com.velo.channel.shake"

class VeloForegroundService : Service(), SensorEventListener {

    companion object {
        fun startIfNeeded(context: Context) {
            val intent = Intent(context, VeloForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private lateinit var sensorManager: SensorManager
    private lateinit var accelerometer: Sensor
    private var isSensorRegistered = false
    private val shakeDetector = ShakeDetector(
        onAccelerationChanged = { VeloEngine.updateAcceleration(it) },
        onShakeDetected = { direction ->
            handleShakeDetected(direction)
        }
    )

    private var telephonyCallback: TelephonyCallback? = null
    private lateinit var telephonyManager: TelephonyManager
    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            VeloEngine.setScreenOn(action != Intent.ACTION_SCREEN_OFF)
        }
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!isSensorRegistered && accelerometer != null) {
            isSensorRegistered = sensorManager.registerListener(
                this, accelerometer, SensorManager.SENSOR_DELAY_UI
            )
        }
        VeloEngine.setServiceRunning(true)
        startForeground(1, buildNotification())
        registerScreenStateReceiver()
        registerTelephonyCallback()
        return START_STICKY
    }

    private fun handleShakeDetected(direction: ScrollDirection) {
        if (VeloEngine.state.value.isPhoneCallActive) {
            VeloEngine.addLogEntry(
                acceleration = VeloEngine.state.value.currentAcceleration,
                isExecuted = false,
                reason = "تم الرفض (مكالمة هاتفية نشطة)"
            )
            return
        }
        if (!VeloEngine.state.value.isScreenOn) {
            VeloEngine.addLogEntry(
                acceleration = VeloEngine.state.value.currentAcceleration,
                isExecuted = false,
                reason = "تم الرفض (الشاشة مغلقة)"
            )
            return
        }

        VeloEngine.emitShakeEvent()

        val accessibilityService = VeloAccessibilityService.instance
        if (accessibilityService != null) {
            val settings = VeloEngine.state.value.currentSettings
            val success = accessibilityService.performSingleVideoScroll(
                direction = direction,
                scrollDistanceRatio = settings.scrollDistanceRatio,
                scrollDurationMs = settings.scrollDurationMs
            )
            if (success) {
                VeloEngine.incrementScrollCount()
            }
        } else {
            VeloEngine.addLogEntry(
                acceleration = VeloEngine.state.value.currentAcceleration,
                isExecuted = false,
                reason = "خدمة التسهيلات غير مفعلة"
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER && isSensorRegistered) {
            shakeDetector.onSensorChanged(event)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op.
    }

    private fun registerScreenStateReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenStateReceiver, filter)
    }

    private fun registerTelephonyCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val listener = object : PhoneStateListener() {
                override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                    VeloEngine.setPhoneCallActive(state == TelephonyManager.CALL_STATE_OFFHOOK ||
                        state == TelephonyManager.CALL_STATE_RINGING)
                }
            }
            telephonyManager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        } else {
            telephonyCallback = object : TelephonyCallback() {}
            telephonyManager.registerTelephonyCallback(mainLooper, telephonyCallback!!)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(screenStateReceiver) } catch (_: Exception) {}
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            telephonyCallback?.let { telephonyManager.unregisterTelephonyCallback(it) }
        } else {
            telephonyManager.listen(null, PhoneStateListener.LISTEN_NONE)
        }
        unregisterSensor()
        shakeDetector.reset()
        VeloEngine.setServiceRunning(false)
        VeloEngine.updateAcceleration(0f)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun unregisterSensor() {
        if (isSensorRegistered) {
            sensorManager.unregisterListener(this)
            isSensorRegistered = false
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "خدمة كشف الهزة",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إبقاء مستشعر التسارع نشطًا في الخلفية لتمرير الفيديوهات عبر الاهتزاز"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, VeloForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("فيلو — قيد التشغيل")
            .setContentText("كشف الهزة نشط في الخلفية")
            .setSmallIcon(R.drawable.ic_velo_notification)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف", stopPendingIntent)
            .setOngoing(true)
            .build()
    }
}
