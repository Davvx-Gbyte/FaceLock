package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalibrationConfig
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.roundToInt

sealed interface TouchIdAnimState {
    data object Hidden : TouchIdAnimState
    data class Scanning(val progress: Float) : TouchIdAnimState
    data object Verified : TouchIdAnimState
}

@Composable
fun TouchIdPulseBlock(
    animState: TouchIdAnimState,
    config: CalibrationConfig,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalFaceLockColors.current
    val speed = config.animationSpeed.coerceIn(0.4f, 2.2f)
    val damping = config.bouncePreset.dampingRatio
    val stiffness = config.bouncePreset.stiffness * speed

    val targetScale = when (animState) {
        TouchIdAnimState.Hidden -> 0.4f
        is TouchIdAnimState.Scanning -> 1.0f
        TouchIdAnimState.Verified -> 1.08f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "touchIdScale"
    )

    var lastScale by remember { mutableFloatStateOf(animatedScale) }
    val scaleVelocity = abs(animatedScale - lastScale) * 20f
    lastScale = animatedScale

    val blurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (scaleVelocity * config.motionBlurStrength * 6f).coerceIn(0f, 8f).dp
    } else {
        0.dp
    }

    val checkAnim = remember { Animatable(0f) }
    LaunchedEffect(animState, speed) {
        if (animState == TouchIdAnimState.Verified) {
            checkAnim.snapTo(0f)
            checkAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (320 / speed).roundToInt().coerceAtLeast(140),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            checkAnim.snapTo(0f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "touchIdWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (1000 / speed).roundToInt().coerceAtLeast(400),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val blockSize = config.touchIdSizeDp.dp
    val cornerRadius = (config.touchIdSizeDp * 0.28f).dp

    AnimatedVisibility(
        visible = animState != TouchIdAnimState.Hidden,
        enter = fadeIn(tween((160 / speed).roundToInt())) + scaleIn(
            initialScale = 0.45f,
            animationSpec = spring(dampingRatio = damping, stiffness = stiffness)
        ),
        exit = fadeOut(tween((160 / speed).roundToInt())) + scaleOut(
            targetScale = 0.45f,
            animationSpec = tween((160 / speed).roundToInt())
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
            }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("touch_id_anim_block")
                    .size(blockSize)
                    .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier)
                    .liquidGlassAgsl(
                        cornerRadiusDp = (config.touchIdSizeDp * 0.28f),
                        timeSeconds = wavePhase * 6.283f,
                        pressBoost = if (animState == TouchIdAnimState.Verified) 0.45f else 0.15f
                    )
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(PureBlack)
                    .border(
                        width = 1.dp,
                        color = when (animState) {
                            TouchIdAnimState.Verified -> semanticColors.verifiedGreen.copy(alpha = 0.78f)
                            is TouchIdAnimState.Scanning -> semanticColors.appleBlue.copy(alpha = 0.65f)
                            TouchIdAnimState.Hidden -> PureWhite.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(cornerRadius)
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .size(blockSize)
                        .padding((config.touchIdSizeDp * 0.16f).dp)
                ) {
                    val stroke = size.minDimension * 0.055f
                    when (animState) {
                        TouchIdAnimState.Hidden -> Unit
                        is TouchIdAnimState.Scanning -> {
                            drawAppleTouchIdRidges(
                                fillProgress = animState.progress,
                                wavePhase = wavePhase,
                                baseColor = PureWhite.copy(alpha = 0.26f),
                                activeColor = semanticColors.appleBlue,
                                strokeWidth = stroke,
                                motionTrailAlpha = (scaleVelocity * config.motionBlurStrength * 0.3f)
                                    .coerceIn(0f, 0.35f)
                            )
                        }
                        TouchIdAnimState.Verified -> {
                            drawAppleTouchIdRidges(
                                fillProgress = 1f,
                                wavePhase = 1f,
                                baseColor = semanticColors.verifiedGreen.copy(alpha = 0.28f),
                                activeColor = semanticColors.verifiedGreen.copy(
                                    alpha = (1f - checkAnim.value * 0.65f).coerceIn(0.25f, 1f)
                                ),
                                strokeWidth = stroke,
                                motionTrailAlpha = 0f
                            )
                            drawTouchIdCheck(
                                color = semanticColors.verifiedGreen,
                                progress = checkAnim.value,
                                strokeWidth = stroke * 1.4f
                            )
                        }
                    }
                }
            }

            if (showLabel && config.touchIdSizeDp >= 64f) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PureBlack)
                        .border(
                            width = 0.75.dp,
                            color = if (animState == TouchIdAnimState.Verified) {
                                semanticColors.verifiedGreen.copy(alpha = 0.55f)
                            } else {
                                semanticColors.appleBlue.copy(alpha = 0.45f)
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (animState == TouchIdAnimState.Verified) "Verified" else "Touch ID",
                        color = PureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private data class RidgeArcSpec(
    val radiusFraction: Float,
    val startAngle: Float,
    val sweepAngle: Float
)

private val touchIdRidges = listOf(
    RidgeArcSpec(0.14f, 200f, 250f),
    RidgeArcSpec(0.26f, 175f, 290f),
    RidgeArcSpec(0.38f, 145f, 225f),
    RidgeArcSpec(0.38f, 25f, 95f),
    RidgeArcSpec(0.50f, 195f, 170f),
    RidgeArcSpec(0.50f, 35f, 130f),
    RidgeArcSpec(0.62f, 210f, 145f),
    RidgeArcSpec(0.62f, 20f, 115f),
    RidgeArcSpec(0.74f, 225f, 115f),
    RidgeArcSpec(0.74f, 40f, 80f),
    RidgeArcSpec(0.86f, 238f, 90f),
    RidgeArcSpec(0.86f, 25f, 75f)
)

private fun DrawScope.drawAppleTouchIdRidges(
    fillProgress: Float,
    wavePhase: Float,
    baseColor: Color,
    activeColor: Color,
    strokeWidth: Float,
    motionTrailAlpha: Float
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = size.minDimension * 0.48f

    touchIdRidges.forEachIndexed { index, spec ->
        val r = maxR * spec.radiusFraction
        val topLeft = Offset(cx - r, cy - r * 1.08f)
        val arcSize = Size(r * 2f, r * 2.16f)

        // Base unlit fingerprint ridge
        drawArc(
            color = baseColor,
            startAngle = spec.startAngle,
            sweepAngle = spec.sweepAngle,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // Radial progress threshold from inner to outer ridges
        val threshold = index.toFloat() / touchIdRidges.size.toFloat()
        val localProgress = ((fillProgress - threshold * 0.72f) / 0.28f).coerceIn(0f, 1f)

        // Traveling radial pulse wave
        val waveDist = abs((spec.radiusFraction) - wavePhase)
        val waveGlow = (1f - (waveDist / 0.25f)).coerceIn(0f, 1f) * 0.45f

        val litFraction = maxOf(localProgress, waveGlow * if (fillProgress > 0f) 1f else 0f)
        if (litFraction > 0.02f) {
            if (motionTrailAlpha > 0.01f) {
                drawArc(
                    color = activeColor.copy(alpha = motionTrailAlpha),
                    startAngle = spec.startAngle,
                    sweepAngle = spec.sweepAngle * litFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth * 1.8f, cap = StrokeCap.Round)
                )
            }
            drawArc(
                color = activeColor.copy(alpha = (0.45f + 0.55f * litFraction).coerceIn(0f, 1f)),
                startAngle = spec.startAngle,
                sweepAngle = spec.sweepAngle * litFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.drawTouchIdCheck(
    color: Color,
    progress: Float,
    strokeWidth: Float
) {
    if (progress <= 0f) return
    val p1 = Offset(size.width * 0.28f, size.height * 0.52f)
    val p2 = Offset(size.width * 0.45f, size.height * 0.68f)
    val p3 = Offset(size.width * 0.74f, size.height * 0.34f)

    val path = Path().apply {
        moveTo(p1.x, p1.y)
        if (progress <= 0.45f) {
            val t = progress / 0.45f
            lineTo(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t)
        } else {
            lineTo(p2.x, p2.y)
            val t = (progress - 0.45f) / 0.55f
            lineTo(p2.x + (p3.x - p2.x) * t, p2.y + (p3.y - p2.y) * t)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
