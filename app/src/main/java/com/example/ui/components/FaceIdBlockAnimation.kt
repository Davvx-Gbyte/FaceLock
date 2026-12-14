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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalibrationConfig
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

sealed interface FaceIdScanState {
    data object Idle : FaceIdScanState
    data class Scanning(val faceDetected: Boolean, val progress: Float) : FaceIdScanState
    data object Verified : FaceIdScanState
    data object Failed : FaceIdScanState
}

@Composable
fun FaceIdCutoutBlock(
    scanState: FaceIdScanState,
    config: CalibrationConfig,
    faceCenterOffsetX: Float = 0f,
    faceCenterOffsetY: Float = 0f,
    alwaysShowDormant: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalFaceLockColors.current
    val isVisible = scanState != FaceIdScanState.Idle || alwaysShowDormant

    val speed = config.animationSpeed.coerceIn(0.4f, 2.2f)
    val damping = config.bouncePreset.dampingRatio
    val stiffness = config.bouncePreset.stiffness * speed

    val targetScale = when (scanState) {
        FaceIdScanState.Idle -> if (alwaysShowDormant) 0.88f else 0.25f
        is FaceIdScanState.Scanning -> 1.0f
        FaceIdScanState.Verified -> 1.06f
        FaceIdScanState.Failed -> 1.0f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "faceIdScale"
    )

    val targetOffsetY = when (scanState) {
        FaceIdScanState.Idle -> if (alwaysShowDormant) 0f else -14f
        else -> 0f
    }
    val animatedDropY by animateFloatAsState(
        targetValue = targetOffsetY,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "faceIdDropY"
    )

    // Shake animatable on Failed
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(scanState, speed) {
        if (scanState == FaceIdScanState.Failed) {
            shakeAnim.snapTo(0f)
            val stepMs = (60 / speed).roundToInt().coerceAtLeast(25)
            val offsets = listOf(-16f, 16f, -12f, 11f, -6f, 4f, 0f)
            for (target in offsets) {
                shakeAnim.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = stepMs, easing = FastOutSlowInEasing)
                )
            }
        } else {
            shakeAnim.snapTo(0f)
        }
    }

    // Checkmark draw progress
    val checkProgress = remember { Animatable(0f) }
    LaunchedEffect(scanState, speed) {
        if (scanState == FaceIdScanState.Verified) {
            checkProgress.snapTo(0f)
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = (340 / speed).roundToInt().coerceAtLeast(140),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            checkProgress.snapTo(0f)
        }
    }

    // Velocity estimation for real optical motion blur
    var lastScale by remember { mutableFloatStateOf(animatedScale) }
    var lastShake by remember { mutableFloatStateOf(0f) }
    val velocity = abs(animatedScale - lastScale) * 18f + abs(shakeAnim.value - lastShake) * 0.25f
    lastScale = animatedScale
    lastShake = shakeAnim.value

    val blurRadiusDp: Dp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (velocity * config.motionBlurStrength * 6f).coerceIn(0f, 8f).dp
    } else {
        0.dp
    }

    val infiniteTransition = rememberInfiniteTransition(label = "faceIdPulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (1100 / speed).roundToInt().coerceAtLeast(450),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    val blockSize = config.faceIdSizeDp.dp
    val cornerRadius = (config.faceIdSizeDp * 0.28f).dp

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween((180 / speed).roundToInt())) + scaleIn(
            initialScale = 0.45f,
            animationSpec = spring(dampingRatio = damping, stiffness = stiffness)
        ),
        exit = fadeOut(tween((180 / speed).roundToInt())) + scaleOut(
            targetScale = 0.5f,
            animationSpec = tween((180 / speed).roundToInt())
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = shakeAnim.value.dp.roundToPx(),
                        y = animatedDropY.dp.roundToPx()
                    )
                }
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("face_id_cutout_block")
                    .size(blockSize)
                    .then(if (blurRadiusDp > 0.2.dp) Modifier.blur(blurRadiusDp) else Modifier)
                    .liquidGlassAgsl(
                        cornerRadiusDp = (config.faceIdSizeDp * 0.28f),
                        timeSeconds = pulsePhase * 6.283f,
                        pressBoost = if (scanState == FaceIdScanState.Verified) 0.45f else 0.15f
                    )
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(PureBlack)
                    .border(
                        width = 1.dp,
                        color = when (scanState) {
                            FaceIdScanState.Verified -> semanticColors.verifiedGreen.copy(alpha = 0.7f)
                            is FaceIdScanState.Scanning -> if (scanState.faceDetected) {
                                semanticColors.appleBlue.copy(alpha = 0.65f)
                            } else {
                                PureWhite.copy(alpha = 0.16f)
                            }
                            else -> PureWhite.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(cornerRadius)
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .size(blockSize)
                        .padding((config.faceIdSizeDp * 0.18f).dp)
                ) {
                    val stroke = size.minDimension * 0.082f
                    val ghostTrailAlpha = (velocity * config.motionBlurStrength * 0.35f).coerceIn(0f, 0.35f)

                    when (scanState) {
                        FaceIdScanState.Idle -> {
                            drawFaceIdGlyph(
                                bracketColor = PureWhite.copy(alpha = 0.85f),
                                faceColor = PureWhite.copy(alpha = 0.85f),
                                strokeWidth = stroke,
                                breathe = 0f,
                                parallaxX = 0f,
                                parallaxY = 0f
                            )
                        }

                        is FaceIdScanState.Scanning -> {
                            val breathe = sin(pulsePhase * Math.PI.toFloat() * 2f) * 0.04f
                            if (ghostTrailAlpha > 0.02f) {
                                drawFaceIdGlyph(
                                    bracketColor = semanticColors.appleBlue.copy(alpha = ghostTrailAlpha),
                                    faceColor = PureWhite.copy(alpha = ghostTrailAlpha),
                                    strokeWidth = stroke * 1.35f,
                                    breathe = breathe + 0.05f,
                                    parallaxX = faceCenterOffsetX,
                                    parallaxY = faceCenterOffsetY
                                )
                            }

                            val activeColor = if (scanState.faceDetected) {
                                semanticColors.appleBlue
                            } else {
                                PureWhite
                            }

                            drawFaceIdGlyph(
                                bracketColor = activeColor,
                                faceColor = PureWhite,
                                strokeWidth = stroke,
                                breathe = breathe,
                                parallaxX = faceCenterOffsetX,
                                parallaxY = faceCenterOffsetY
                            )

                            // Kinetic scan sweep line across the face glyph
                            val sweepY = size.height * pulsePhase
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        semanticColors.appleBlue.copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(0f, sweepY),
                                end = Offset(size.width, sweepY),
                                strokeWidth = stroke * 0.8f,
                                cap = StrokeCap.Round
                            )
                        }

                        FaceIdScanState.Verified -> {
                            drawVerifiedCheckRing(
                                color = semanticColors.verifiedGreen,
                                progress = checkProgress.value,
                                strokeWidth = stroke
                            )
                        }

                        FaceIdScanState.Failed -> {
                            if (ghostTrailAlpha > 0.02f) {
                                drawFaceIdGlyph(
                                    bracketColor = PureWhite.copy(alpha = ghostTrailAlpha),
                                    faceColor = PureWhite.copy(alpha = ghostTrailAlpha),
                                    strokeWidth = stroke * 1.4f,
                                    breathe = 0f,
                                    parallaxX = -0.06f,
                                    parallaxY = 0f
                                )
                            }
                            drawFaceIdGlyph(
                                bracketColor = PureWhite.copy(alpha = 0.92f),
                                faceColor = PureWhite.copy(alpha = 0.55f),
                                strokeWidth = stroke,
                                breathe = -0.03f,
                                parallaxX = 0f,
                                parallaxY = 0f
                            )
                        }
                    }
                }
            }

            if (scanState == FaceIdScanState.Verified || scanState == FaceIdScanState.Failed) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PureBlack)
                        .border(
                            width = 0.75.dp,
                            color = if (scanState == FaceIdScanState.Verified) {
                                semanticColors.verifiedGreen.copy(alpha = 0.5f)
                            } else {
                                PureWhite.copy(alpha = 0.22f)
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (scanState == FaceIdScanState.Verified) "Face ID" else "Try Again",
                        color = PureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFaceIdGlyph(
    bracketColor: Color,
    faceColor: Color,
    strokeWidth: Float,
    breathe: Float,
    parallaxX: Float,
    parallaxY: Float
) {
    val w = size.width
    val h = size.height
    val inset = w * (0.04f - breathe).coerceIn(0f, 0.14f)
    val cornerLen = w * 0.22f
    val arcR = w * 0.14f

    // 4 Corner Brackets
    val bracketStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val left = inset
    val top = inset
    val right = w - inset
    val bottom = h - inset

    // Top-left
    drawPath(
        Path().apply {
            moveTo(left, top + cornerLen)
            lineTo(left, top + arcR)
            quadraticTo(left, top, left + arcR, top)
            lineTo(left + cornerLen, top)
        },
        color = bracketColor,
        style = bracketStroke
    )
    // Top-right
    drawPath(
        Path().apply {
            moveTo(right - cornerLen, top)
            lineTo(right - arcR, top)
            quadraticTo(right, top, right, top + arcR)
            lineTo(right, top + cornerLen)
        },
        color = bracketColor,
        style = bracketStroke
    )
    // Bottom-right
    drawPath(
        Path().apply {
            moveTo(right, bottom - cornerLen)
            lineTo(right, bottom - arcR)
            quadraticTo(right, bottom, right - arcR, bottom)
            lineTo(right - cornerLen, bottom)
        },
        color = bracketColor,
        style = bracketStroke
    )
    // Bottom-left
    drawPath(
        Path().apply {
            moveTo(left + cornerLen, bottom)
            lineTo(left + arcR, bottom)
            quadraticTo(left, bottom, left, bottom - arcR)
            lineTo(left, bottom - cornerLen)
        },
        color = bracketColor,
        style = bracketStroke
    )

    // Geometric Face Details with subtle live parallax
    val px = parallaxX.coerceIn(-0.08f, 0.08f) * w
    val py = parallaxY.coerceIn(-0.08f, 0.08f) * h
    val cx = w / 2f + px
    val cy = h / 2f + py

    val faceStroke = Stroke(width = strokeWidth * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left eye
    drawLine(
        color = faceColor,
        start = Offset(cx - w * 0.16f, cy - h * 0.14f),
        end = Offset(cx - w * 0.16f, cy - h * 0.03f),
        strokeWidth = strokeWidth * 0.95f,
        cap = StrokeCap.Round
    )
    // Right eye
    drawLine(
        color = faceColor,
        start = Offset(cx + w * 0.16f, cy - h * 0.14f),
        end = Offset(cx + w * 0.16f, cy - h * 0.03f),
        strokeWidth = strokeWidth * 0.95f,
        cap = StrokeCap.Round
    )
    // Nose L-curve
    drawPath(
        Path().apply {
            moveTo(cx + w * 0.01f, cy - h * 0.14f)
            lineTo(cx + w * 0.01f, cy + h * 0.05f)
            quadraticTo(cx + w * 0.01f, cy + h * 0.09f, cx - w * 0.05f, cy + h * 0.09f)
        },
        color = faceColor,
        style = faceStroke
    )
    // Smile arc
    drawArc(
        color = faceColor,
        startAngle = 22f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = Offset(cx - w * 0.19f, cy + h * 0.02f),
        size = Size(w * 0.38f, h * 0.24f),
        style = faceStroke
    )
}

private fun DrawScope.drawVerifiedCheckRing(
    color: Color,
    progress: Float,
    strokeWidth: Float
) {
    val ringSweep = (progress * 1.35f).coerceIn(0f, 1f) * 360f
    drawArc(
        color = color,
        startAngle = -90f,
        sweepAngle = ringSweep,
        useCenter = false,
        topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
        size = Size(size.width - strokeWidth, size.height - strokeWidth),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )

    val checkPhase = ((progress - 0.25f) / 0.75f).coerceIn(0f, 1f)
    if (checkPhase > 0f) {
        val p1 = Offset(size.width * 0.28f, size.height * 0.52f)
        val p2 = Offset(size.width * 0.45f, size.height * 0.68f)
        val p3 = Offset(size.width * 0.74f, size.height * 0.35f)

        val checkPath = Path().apply {
            moveTo(p1.x, p1.y)
            if (checkPhase <= 0.45f) {
                val t = checkPhase / 0.45f
                lineTo(p1.x + (p2.x - p1.x) * t, p1.y + (p2.y - p1.y) * t)
            } else {
                lineTo(p2.x, p2.y)
                val t = (checkPhase - 0.45f) / 0.55f
                lineTo(p2.x + (p3.x - p2.x) * t, p2.y + (p3.y - p2.y) * t)
            }
        }
        drawPath(
            path = checkPath,
            color = color,
            style = Stroke(width = strokeWidth * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
