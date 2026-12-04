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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.layout.onSizeChanged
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

/**
 * الكبسولة: [السابق] [مقبض] [التالي] بالحجم/الشفافية/السمة من الإعدادات.
 * عند الخمول (إن فُعّل) تنكمش إلى شريط حافة رفيع يبقى قابلاً للمس،
 * ويعود الظهور بلمسه أو بهزة مقبولة.
 */
@Composable
fun VeloCapsule(
    cooldownProgress: Float,
    style: CapsuleStyle,
    autoHideMs: Long?,
    revealKey: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDrag: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit,
    onSizeChanged: (width: Int, height: Int, hidden: Boolean) -> Unit,
) {
    var hidden by remember { mutableStateOf(false) }
    var lastActivity by remember { mutableLongStateOf(System.nanoTime()) }

    LaunchedEffect(autoHideMs, lastActivity) {
        if (autoHideMs == null) {
            hidden = false
            return@LaunchedEffect
        }
        hidden = false
        delay(autoHideMs)
        hidden = true
    }
    LaunchedEffect(revealKey) {
        if (revealKey != 0) {
            hidden = false
            lastActivity = System.nanoTime()
        }
    }

    Box(
        Modifier
            .wrapContentSize()
            .onSizeChanged { onSizeChanged(it.width, it.height, hidden) },
    ) {
        if (hidden) {
            HiddenSliver(style) {
                hidden = false
                lastActivity = System.nanoTime()
            }
        } else {
            ExpandedCapsule(
                cooldownProgress = cooldownProgress,
                style = style,
                onPrevious = onPrevious,
                onNext = onNext,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                onActivity = { lastActivity = System.nanoTime() },
            )
        }
    }
}

@Composable
private fun ExpandedCapsule(
    cooldownProgress: Float,
    style: CapsuleStyle,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onActivity: () -> Unit,
) {
    val s = style.scale
    Row(
        Modifier
            .alpha(style.opacity)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) { awaitPointerEvent(PointerEventPass.Initial); onActivity() }
                }
            }
            .size(width = (148 * s).dp, height = (56 * s).dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(style.surface)
            .border(1.dp, style.border, CircleShape)
            .padding((6 * s).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CapsuleButton(
            Icons.Rounded.SkipPrevious, stringResource(R.string.capsule_previous),
            style.prevSurface, style.prevTint, 0f, s, onPrevious, onActivity,
        )
        DragHandle(s, onDrag, onDragEnd, onActivity)
        CapsuleButton(
            Icons.Rounded.SkipNext, stringResource(R.string.capsule_next),
            style.accent, style.nextTint, cooldownProgress, s, onNext, onActivity,
        )
    }
}

@Composable
private fun CapsuleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String, bg: Color, tint: Color, ring: Float, scale: Float,
    onClick: () -> Unit, onActivity: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(120), label = "press")
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier.size((48 * scale).dp).scale(pressScale)
            .clickable(source, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onActivity()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size((44 * scale).dp).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, desc, tint = tint, modifier = Modifier.size((22 * scale).dp))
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
private fun DragHandle(
    scale: Float,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onActivity: () -> Unit,
) {
    Column(
        Modifier.width((24 * scale).dp).fillMaxHeight()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onActivity() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                ) { change, amount ->
                    change.consume(); onActivity(); onDrag(amount.x, amount.y)
                }
            },
        verticalArrangement = Arrangement.spacedBy((3 * scale).dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { repeat(3) { Box(Modifier.size((3 * scale).dp).clip(CircleShape).background(VeloColors.TextSecondary)) } }
}

/** شريط الحافة عند الإخفاء: يبقى قابلاً للمس لإعادة الظهور. */
@Composable
private fun HiddenSliver(style: CapsuleStyle, onReveal: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier
            .size(width = 10.dp, height = (44 * style.scale).dp)
            .clip(RoundedCornerShape(5.dp))
            .background(style.accent.copy(alpha = (style.opacity * 0.9f).coerceIn(0.2f, 0.9f)))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onReveal()
            },
    )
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

    private var rightSide = true
    private var widthPx = 0
    private var heightPx = 0
    private var hidden = false

    override fun onCreate() {
        super.onCreate()
        savedState.performAttach(); savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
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
                val settings by VeloEngine.settingsFlow.collectAsState()
                VeloCapsule(
                    cooldownProgress = engine.cooldownProgress,
                    style = CapsuleStyle.from(settings),
                    autoHideMs = if (settings.autoHideEnabled) settings.autoHideMs.toLong() else null,
                    revealKey = if (engine.lastAccepted) engine.pulseKey else 0,
                    onPrevious = { VeloEngine.requestPrevious() },
                    onNext = { VeloEngine.requestNext() },
                    onDrag = ::onDrag,
                    onDragEnd = ::onDragEnd,
                    onSizeChanged = ::applyEdgeLayout,
                )
            }
        }
        wm.addView(view, params)
        VeloEngine.setOverlay(true)
    }

    /** الحافة مع هامش أكبر عند الإخفاء لتجنّب إيماءة الرجوع في التنقل بالإيماءات. */
    private fun applyEdgeLayout(width: Int, height: Int, isHidden: Boolean) {
        widthPx = width
        heightPx = height
        hidden = isHidden
        val dm = resources.displayMetrics
        val margin = ((if (isHidden) HIDDEN_MARGIN_DP else MARGIN_DP) * dm.density).toInt()
        params.x = if (rightSide) dm.widthPixels - width - margin else margin
        params.y = params.y.coerceIn(0, (dm.heightPixels - height).coerceAtLeast(0))
        view?.let { wm.updateViewLayout(it, params) }
    }

    private fun onDrag(dx: Float, dy: Float) {
        params.x += dx.toInt()
        params.y += dy.toInt()
        view?.let { wm.updateViewLayout(it, params) }
    }

    private fun onDragEnd() {
        val dm = resources.displayMetrics
        rightSide = params.x + widthPx / 2 >= dm.widthPixels / 2
        applyEdgeLayout(widthPx, heightPx, hidden)
    }

    override fun onDestroy() {
        view?.let { wm.removeView(it) }
        VeloEngine.setOverlay(false)
        registry.currentState = Lifecycle.State.DESTROYED
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private companion object {
        const val MARGIN_DP = 8
        const val HIDDEN_MARGIN_DP = 24 // خارج منطقة إيماءة الرجوع
    }
}
