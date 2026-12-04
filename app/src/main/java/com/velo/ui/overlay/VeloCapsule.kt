package com.velo.ui.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Point
import android.os.Build
import android.view.WindowManager
import androidx.animation.OvershootInterpolator
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pointer.pointerInput
import androidx.compose.foundation.pointer.detectDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.velo.engine.ScrollDirection
import com.velo.engine.SettingsRepository
import com.velo.ui.theme.VeloColors
import com.velo.ui.theme.VeloSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SPRING_STIFFNESS = 150f
private val SPRING_DAMPING = 20f
private val EDGE_OFFSET_DP = 8f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VeloCapsule(
    onUpdatePosition: (Int, Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    repository: SettingsRepository
) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val edgeOffsetPx = (EDGE_OFFSET_DP * density).toInt()
    val capsuleW = (VeloSpacing.capsuleWidth * density).toInt()
    val capsuleH = (VeloSpacing.capsuleHeight * density).toInt()
    val collapseSize = (VeloSpacing.collapseSize * density).toInt()

    val screenSize = rememberScreenSize(context)
    val (collapsed, setCollapsed) = remember { mutableStateOf(false) }
    val (targetX, setTargetX) = remember { mutableStateOf(0f) }
    val (targetY, setTargetY) = remember { mutableStateOf(0f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!restored) {
            val (x, y) = repository.loadCapsulePosition()
            setTargetX(x)
            setTargetY(y)
            offsetX = x
            offsetY = y
            restored = true
        }
    }

    val animX by animateFloatAsState(
        targetValue = targetX,
        animationSpec = spring(stiffness = SPRING_STIFFNESS, dampingRatio = SPRING_DAMPING)
    )
    val animY by animateFloatAsState(
        targetValue = targetY,
        animationSpec = spring(stiffness = SPRING_STIFFNESS, dampingRatio = SPRING_DAMPING)
    )

    LaunchedEffect(animX, animY) {
        onUpdatePosition(animX.roundToInt(), animY.roundToInt())
    }

    val dragModifier = pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { _, _ -> },
            onDrag = { change, dragAmount ->
                change.consume()
                val nx = (offsetX + dragAmount.x).coerceIn(0f, (screenSize.x - capsuleW).coerceAtLeast(0).toFloat())
                val ny = (offsetY + dragAmount.y).coerceIn(0f, (screenSize.y - capsuleH).coerceAtLeast(0).toFloat())
                offsetX = nx
                offsetY = ny
                setTargetX(nx)
                setTargetY(ny)
            },
            onDragEnd = { _, _ ->
                val snap = computeSnapTarget(offsetX, offsetY, screenSize, capsuleW, capsuleH, edgeOffsetPx)
                setTargetX(snap.first)
                setTargetY(snap.second)
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { }
    ) {
        val boxModifier = Modifier
            .offset { IntOffset(animX.roundToInt(), animY.roundToInt()) }
            .then(dragModifier)
            .size(if (collapsed) collapseSize.toFloat() else capsuleW.toFloat(),
                if (collapsed) collapseSize.toFloat() else capsuleH.toFloat())

        if (collapsed) {
            Box(
                modifier = boxModifier
                    .clickable { setCollapsed(false) }
                    .background(VeloColors.Accent, CircleShape)
                    .size(collapseSize.toFloat())
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = "توسيع الكبسولة",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Box(
                modifier = boxModifier
                    .background(
                        color = VeloColors.SurfaceDark,
                        shape = RoundedCornerShape(VeloSpacing.capsuleHeight / 2)
                    )
                    .border(
                        1.dp, VeloColors.Accent.copy(alpha = 0.4f),
                        RoundedCornerShape(VeloSpacing.capsuleHeight / 2)
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ButtonBox(
                        onClick = onPrevious,
                        icon = Icons.Default.ArrowBackward,
                        label = "السابق"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { _, _ -> },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val nx = (offsetX + dragAmount.x).coerceIn(0f, (screenSize.x - capsuleW).coerceAtLeast(0).toFloat())
                                        val ny = (offsetY + dragAmount.y).coerceIn(0f, (screenSize.y - capsuleH).coerceAtLeast(0).toFloat())
                                        offsetX = nx
                                        offsetY = ny
                                        setTargetX(nx)
                                        setTargetY(ny)
                                    },
                                    onDragEnd = { _, _ ->
                                        val snap = computeSnapTarget(offsetX, offsetY, screenSize, capsuleW, capsuleH, edgeOffsetPx)
                                        setTargetX(snap.first)
                                        setTargetY(snap.second)
                                    },
                                    onLongPress = { setCollapsed(true) }
                                )
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "مقبض السحب",
                            tint = VeloColors.Accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    ButtonBox(
                        onClick = onNext,
                        icon = Icons.Default.ArrowForward,
                        label = "التالي"
                    )
                }
            }
        }
}

@Composable
private fun ButtonBox(onClick: () -> Unit, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick)
            .border(1.dp, VeloColors.Accent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = VeloColors.Accent,
            modifier = Modifier.size(44.dp).align(Alignment.Center)
        )
    }
}

@Composable
private fun rememberScreenSize(context: Context): Point {
    var size by remember { mutableStateOf(Point(0, 0)) }
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    LaunchedEffect(Unit) {
        val bounds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm.currentWindowMetrics.bounds
        } else {
            val d = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getMetrics(d)
            android.graphics.Rect(0, 0, d.widthPixels, d.heightPixels)
        }
        size = Point(bounds.width(), bounds.height())
    }
    return size
}

private fun computeSnapTarget(
    x: Float, y: Float, screen: Point, capsuleW: Int, capsuleH: Int, edgeOffset: Int
): Pair<Float, Float> {
    val right = screen.x - capsuleW
    val bottom = screen.y - capsuleH
    val cx = x + capsuleW / 2f
    val cy = y + capsuleH / 2f
    val distLeft = cx
    val distRight = screen.x - cx
    val distTop = cy
    val distBottom = screen.y - cy
    val min = minOf(distLeft, distRight, distTop, distBottom)
    return when (min) {
        distLeft -> edgeOffset.toFloat() to y.coerceIn(0f, bottom.coerceAtLeast(0).toFloat())
        distRight -> right.coerceAtLeast(0).toFloat() to y.coerceIn(0f, bottom.coerceAtLeast(0).toFloat())
        distTop -> x.coerceIn(0f, right.coerceAtLeast(0).toFloat()) to edgeOffset.toFloat()
        else -> x.coerceIn(0f, right.coerceAtLeast(0).toFloat()) to bottom.coerceAtLeast(0).toFloat()
    }
}

