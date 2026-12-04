package com.velo.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext        // يحتاج material-icons-extended
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velo.R
import com.velo.engine.VeloEngine
import com.velo.ui.theme.VeloColors
import kotlinx.coroutines.delay

/** الكبسولة: 148×56dp. [السابق] [مقبض] [التالي] */
@Composable
fun VeloCapsule(
    cooldownProgress: Float,                 // 0..1 يملأ حلقة حول زر التالي أثناء تهدئة 800ms
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    var lastTouch by remember { mutableLongStateOf(System.nanoTime()) }
    var idle by remember { mutableStateOf(false) }
    LaunchedEffect(lastTouch) { idle = false; delay(3000); idle = true }
    val alpha by animateFloatAsState(if (idle) 0.45f else 1f, tween(300), label = "idle")

    Row(
        Modifier
            .alpha(alpha)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) { awaitPointerEvent(PointerEventPass.Initial); lastTouch = System.nanoTime() }
                }
            }
            .size(width = 148.dp, height = 56.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(VeloColors.SurfaceHigh.copy(alpha = 0.88f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CapsuleButton(Icons.Rounded.SkipPrevious, stringResource(R.string.capsule_previous), VeloColors.SurfaceButton, VeloColors.TextSecondary, 0f, onPrevious)
        DragHandle(onDrag, onDragEnd)
        CapsuleButton(Icons.Rounded.SkipNext, stringResource(R.string.capsule_next), VeloColors.Accent, Color.White, cooldownProgress, onNext)
    }
}

@Composable
private fun CapsuleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String, bg: Color, tint: Color, ring: Float, onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(120), label = "press")
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier.size(48.dp).scale(scale)
            .clickable(source, indication = null) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, desc, tint = tint, modifier = Modifier.size(22.dp))
        }
        if (ring > 0f) Canvas(Modifier.fillMaxSize()) {
            val w = 2.dp.toPx()
            drawArc(
                Color.White.copy(alpha = 0.85f), -90f, 360f * ring, false,
                topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w),
                style = Stroke(w, cap = StrokeCap.Round),
            )
        }
    }
}

/** ثلاث نقاط عمودية؛ السحب من هنا فقط حتى لا يتعارض مع الأزرار. */
@Composable
private fun DragHandle(onDrag: (Float, Float) -> Unit, onDragEnd: () -> Unit) {
    Column(
        Modifier.width(24.dp).fillMaxHeight()
            .pointerInput(Unit) {
                detectDragGestures(onDragEnd = onDragEnd, onDragCancel = onDragEnd) { change, amount ->
                    change.consume(); onDrag(amount.x, amount.y)
                }
            },
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { repeat(3) { Box(Modifier.size(3.dp).clip(CircleShape).background(VeloColors.TextSecondary)) } }
}

/** خدمة تعرض الكبسولة عبر WindowManager. تحتاج SYSTEM_ALERT_WINDOW وForeground Service. */
class FloatingOverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private var view: ComposeView? = null

    override fun onCreate() {
        super.onCreate()
        savedState.performAttach(); savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // NOT_TOUCH_MODAL: اللمس خارج الكبسولة يمر للتطبيق الأسفل
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val dm = resources.displayMetrics
            x = dm.widthPixels - (148 * dm.density).toInt() - (8 * dm.density).toInt()
            y = dm.heightPixels / 2
        }

        view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatingOverlayService)
            setViewTreeViewModelStoreOwner(this@FloatingOverlayService)
            setContent {
                val engine by VeloEngine.state.collectAsState()
                VeloCapsule(
                    cooldownProgress = engine.cooldownProgress,
                    onPrevious = { VeloEngine.requestPrevious() },
                    onNext = { VeloEngine.requestNext() },
                    onDrag = { dx, dy -> params.x += dx.toInt(); params.y += dy.toInt(); wm.updateViewLayout(this, params) },
                    onDragEnd = { snapToEdge() },
                )
            }
        }
        wm.addView(view, params)
        VeloEngine.setOverlay(true)
    }

    /** يلتصق بأقرب حافة مع هامش 8dp. استبدل القفز الفوري بـ ValueAnimator إن أردت حركة spring. */
    private fun snapToEdge() {
        val dm = resources.displayMetrics
        val margin = (8 * dm.density).toInt()
        val w = view?.width ?: (148 * dm.density).toInt()
        params.x = if (params.x + w / 2 < dm.widthPixels / 2) margin else dm.widthPixels - w - margin
        view?.let { wm.updateViewLayout(it, params) }
    }

    override fun onDestroy() {
        view?.let { wm.removeView(it) }
        VeloEngine.setOverlay(false)
        registry.currentState = Lifecycle.State.DESTROYED
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
