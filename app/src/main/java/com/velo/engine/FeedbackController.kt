package com.velo.engine

import android.content.Context
import android.app.NotificationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import com.velo.data.HapticStrength

/** اهتزاز خفيف و/أو نغمة قصيرة عند تأكيد إيماءة. */
class FeedbackController(context: Context) {

    private val appContext = context.applicationContext
    private val vibrator = appContext.getSystemService(Vibrator::class.java)
    private val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val handler = Handler(Looper.getMainLooper())

    private val hasVibrator = vibrator?.hasVibrator() == true
    private val hasAmplitude = vibrator?.hasAmplitudeControl() == true

    fun onGestureConfirmed(strength: HapticStrength, vibrate: Boolean, sound: Boolean) {
        if (vibrate && hasVibrator) vibrateOnce(strength)
        if (sound) playBeep()
    }

    private fun vibrateOnce(strength: HapticStrength) {
        val light = strength == HapticStrength.LIGHT
        val durationMs = if (light) 25L else 45L
        val amplitude = when {
            !hasAmplitude -> VibrationEffect.DEFAULT_AMPLITUDE
            light -> 120
            else -> 220
        }
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude)) }
    }

    /** يحترم الصامت و«عدم الإزعاج»: لا نغمة إلا في الوضع العادي، بلا DND، وبموسيقى غير مكتومة. */
    private fun playBeep() {
        val am = audio ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val filter = appContext.getSystemService(NotificationManager::class.java)
            ?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        val muted = runCatching { am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false)
        if (muted) return
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            handler.postDelayed({ runCatching { tone.release() } }, 300)
        }
    }

    private companion object {
        const val TONE_VOLUME = 35 // 0..100
    }
}
