package com.velo.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.velo.engine.SettingsRepository
import com.velo.engine.VeloAccessibilityService
import com.velo.engine.ScrollDirection
import com.velo.ui.theme.VeloTheme
import com.velo.ui.overlay.VeloCapsule

class FloatingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null

    companion object {
        fun startService(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, FloatingOverlayService::class.java)
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        showFloatingWidget()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        removeFloatingWidget()
    }

    private fun showFloatingWidget() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
            x = 0
            y = 0
        }

        composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            id = com.velo.R.id.velo_capsule_view
            val repository = SettingsRepository(applicationContext)
            setContent {
                VeloTheme(contentLayoutDirection = androidx.compose.ui.layout.LayoutDirection.Ltr) {
                    VeloCapsule(
                        onUpdatePosition = { x, y ->
                            params.x = x
                            params.y = y
                            windowManager?.updateViewLayout(this@FloatingOverlayService.composeView!!, params)
                        },
                        onPrevious = {
                            VeloAccessibilityService.instance?.performSingleVideoScroll(
                                direction = ScrollDirection.PREVIOUS
                            )
                        },
                        onNext = {
                            VeloAccessibilityService.instance?.performSingleVideoScroll(
                                direction = ScrollDirection.NEXT
                            )
                        },
                        repository = repository
                    )
                }
            }
        }

        windowManager?.addView(composeView!!, params)
    }

    private fun removeFloatingWidget() {
        composeView?.let { view ->
            windowManager?.removeViewImmediate(view)
            composeView = null
        }
    }
}
