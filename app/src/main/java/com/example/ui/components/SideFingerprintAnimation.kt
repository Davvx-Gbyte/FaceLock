package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalibrationConfig
import com.example.data.SideEdge
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Apple-style Side-Button Touch ID indicator:
 * - No fingerprint icon
 * - No black background pill
 * - No glow or gradient halo
 * - Clean solid rising edge bar (White -> Apple Blue -> Apple Green) + clean floating text
 */
@Composable
fun SideFingerprintPill(
    animState: TouchIdAnimState,
    config: CalibrationConfig,
    isOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalFaceLockColors.current
    val speed = config.animationSpeed.coerceIn(0.4f, 2.2f)
    val damping = config.bouncePreset.dampingRatio
    val stiffness = config.bouncePreset.stiffness * speed
    val isRightEdge = config.sideFingerprintEdge == SideEdge.RIGHT

    val targetScale = when (animState) {
        TouchIdAnimState.Hidden -> 0.80f
        is TouchIdAnimState.Scanning -> 1.0f
        TouchIdAnimState.Verified -> 1.04f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "sideFpScale"
    )

    var lastScale by remember { mutableFloatStateOf(animatedScale) }
    val scaleVel = abs(animatedScale - lastScale) * 18f
    lastScale = animatedScale

    val blurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (scaleVel * config.motionBlurStrength * 5f).coerceIn(0f, 6f).dp
    } else {
        0.dp
    }

    val targetFill = when (animState) {
        TouchIdAnimState.Hidden -> 0f
        is TouchIdAnimState.Scanning -> animState.progress.coerceIn(0.08f, 1f)
        TouchIdAnimState.Verified -> 1f
    }
    val smoothFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = tween(
            durationMillis = (180 / speed).roundToInt().coerceAtLeast(70),
            easing = FastOutSlowInEasing
        ),
        label = "sideBarFill"
    )

    val fillColor by animateColorAsState(
        targetValue = when (animState) {
            TouchIdAnimState.Verified -> semanticColors.verifiedGreen
            is TouchIdAnimState.Scanning -> {
                if (animState.progress < 0.22f) PureWhite else semanticColors.appleBlue
            }
            TouchIdAnimState.Hidden -> PureWhite
        },
        animationSpec = tween(durationMillis = (200 / speed).roundToInt().coerceAtLeast(80)),
        label = "sideBarColor"
    )

    val floatingTextColor = when {
        animState == TouchIdAnimState.Verified -> semanticColors.verifiedGreen
        isOverlay -> PureWhite
        semanticColors.isDark -> PureWhite
        else -> PureBlack
    }

    val trackBaseColor = when {
        isOverlay -> PureWhite.copy(alpha = 0.35f)
        semanticColors.isDark -> PureWhite.copy(alpha = 0.26f)
        else -> PureBlack.copy(alpha = 0.16f)
    }

    val barLength = config.sideFingerprintLengthDp.dp
    val showText = config.sideFingerprintLengthDp >= 64f

    AnimatedVisibility(
        visible = animState != TouchIdAnimState.Hidden,
        enter = fadeIn(tween((150 / speed).roundToInt())) + slideInHorizontally(
            initialOffsetX = { fullWidth -> if (isRightEdge) fullWidth else -fullWidth },
            animationSpec = spring(dampingRatio = damping, stiffness = stiffness)
        ),
        exit = fadeOut(tween((150 / speed).roundToInt())) + slideOutHorizontally(
            targetOffsetX = { fullWidth -> if (isRightEdge) fullWidth else -fullWidth },
            animationSpec = tween((160 / speed).roundToInt())
        ),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .testTag("side_fingerprint_pill")
                .height(barLength)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                }
                .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier)
                .padding(horizontal = 4.dp)
        ) {
            if (!isRightEdge) {
                SolidRisingEdgeBar(
                    fillFraction = smoothFill,
                    trackColor = trackBaseColor,
                    fillColor = fillColor,
                    barHeightDp = config.sideFingerprintLengthDp
                )
                if (showText) {
                    Spacer(modifier = Modifier.width(10.dp))
                }
            }

            if (showText) {
                Text(
                    text = if (animState == TouchIdAnimState.Verified) "Verified" else "Touch ID",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = floatingTextColor
                )
            }

            if (isRightEdge) {
                if (showText) {
                    Spacer(modifier = Modifier.width(10.dp))
                }
                SolidRisingEdgeBar(
                    fillFraction = smoothFill,
                    trackColor = trackBaseColor,
                    fillColor = fillColor,
                    barHeightDp = config.sideFingerprintLengthDp
                )
            }
        }
    }
}

@Composable
private fun SolidRisingEdgeBar(
    fillFraction: Float,
    trackColor: Color,
    fillColor: Color,
    barHeightDp: Float
) {
    Canvas(
        modifier = Modifier
            .width(5.5.dp)
            .height(barHeightDp.dp)
    ) {
        val r = size.width / 2f
        val capsulePath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }

        clipPath(capsulePath) {
            // Crisp unlit base track
            drawRect(color = trackColor)

            // Clean solid rising fill from bottom to top with zero glow
            val fillH = (size.height * fillFraction.coerceIn(0f, 1f))
            if (fillH > 0f) {
                drawRect(
                    color = fillColor,
                    topLeft = Offset(0f, size.height - fillH),
                    size = Size(size.width, fillH)
                )
            }
        }
    }
}
