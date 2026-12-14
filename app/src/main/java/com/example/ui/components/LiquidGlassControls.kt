package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LiquidButtonStyle {
    PRIMARY_BLUE,
    DARK_GLASS,
    OUTLINE_GLASS
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: LiquidButtonStyle = LiquidButtonStyle.PRIMARY_BLUE,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val semanticColors = LocalFaceLockColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "pillBtnScale"
    )

    val containerBrush = when (style) {
        LiquidButtonStyle.PRIMARY_BLUE -> Brush.verticalGradient(
            colors = listOf(
                semanticColors.appleBlue.copy(alpha = if (enabled) 0.95f else 0.45f),
                semanticColors.appleBlue.copy(alpha = if (enabled) 1.0f else 0.45f)
            )
        )
        LiquidButtonStyle.DARK_GLASS -> Brush.verticalGradient(
            colors = listOf(
                PureWhite.copy(alpha = if (enabled) 0.16f else 0.08f),
                PureWhite.copy(alpha = if (enabled) 0.08f else 0.04f)
            )
        )
        LiquidButtonStyle.OUTLINE_GLASS -> Brush.verticalGradient(
            colors = listOf(
                PureBlack.copy(alpha = if (semanticColors.isDark) 0.55f else 0.04f),
                PureBlack.copy(alpha = if (semanticColors.isDark) 0.72f else 0.02f)
            )
        )
    }

    val rimBrush = when (style) {
        LiquidButtonStyle.PRIMARY_BLUE -> Brush.verticalGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.48f),
                PureWhite.copy(alpha = 0.12f)
            )
        )
        LiquidButtonStyle.DARK_GLASS -> Brush.verticalGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.34f),
                PureWhite.copy(alpha = 0.10f)
            )
        )
        LiquidButtonStyle.OUTLINE_GLASS -> Brush.verticalGradient(
            colors = listOf(
                semanticColors.appleBlue.copy(alpha = 0.72f),
                semanticColors.appleBlue.copy(alpha = 0.32f)
            )
        )
    }

    val contentColor = when (style) {
        LiquidButtonStyle.PRIMARY_BLUE -> PureWhite
        LiquidButtonStyle.DARK_GLASS -> PureWhite
        LiquidButtonStyle.OUTLINE_GLASS -> semanticColors.appleBlue
    }.copy(alpha = if (enabled) 1f else 0.55f)

    val agslPressBoost by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.85f else 0.12f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 450f),
        label = "btnAgslBoost"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassAgsl(
                pressBoost = agslPressBoost,
                isFullPill = true
            )
            .clip(CircleShape)
            .background(containerBrush, CircleShape)
            .border(width = 0.9.dp, brush = rimBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding)
    ) {
        ProvideTextStyle(
            value = MaterialTheme.typography.labelLarge.copy(color = contentColor)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val semanticColors = LocalFaceLockColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.54f, stiffness = 420f),
        label = "toggleThumbProgress"
    )

    // Mid-transition & press stretch for stretchy glass droplet feel
    val transitionActivity = 1f - abs(thumbProgress * 2f - 1f)
    val stretchFactor by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.26f
            transitionActivity > 0.08f -> 1f + transitionActivity * 0.28f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 500f),
        label = "toggleDropletStretch"
    )
    val liftScale by animateFloatAsState(
        targetValue = if (isPressed || transitionActivity > 0.1f) 1.10f else 1.0f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 480f),
        label = "toggleDropletLift"
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) semanticColors.appleBlue else PureWhite.copy(alpha = 0.16f),
        animationSpec = tween(durationMillis = 220),
        label = "toggleTrackColor"
    )

    val agslBrushHolder = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AgslDropletBrushHolder() else null
    }
    val agslTime by rememberInfiniteTransition(label = "toggleAgslTime").animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "togglePhase"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interactionSource,
                indication = null,
                onValueChange = onCheckedChange
            )
    ) {
        Canvas(
            modifier = Modifier
                .width(58.dp)
                .height(34.dp)
        ) {
            val w = size.width
            val h = size.height
            val trackRadius = h / 2f

            // Track background
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(trackRadius, trackRadius)
            )
            // Subtle top glass rim around track
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = 0.34f),
                        PureWhite.copy(alpha = 0.10f)
                    )
                ),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
                style = Stroke(width = 1.dp.toPx())
            )

            // Stretchy glass droplet thumb
            val paddingPx = 3.dp.toPx()
            val baseThumbH = h - paddingPx * 2f
            val thumbW = (baseThumbH * stretchFactor).coerceAtMost(w * 0.62f) * liftScale
            val thumbH = baseThumbH * liftScale
            val travelRange = (w - paddingPx * 2f - thumbW).coerceAtLeast(0f)
            val leftX = paddingPx + travelRange * thumbProgress
            val topY = (h - thumbH) / 2f
            val cornerR = thumbH / 2f

            val isStretched = isPressed || transitionActivity > 0.1f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslBrushHolder != null) {
                agslBrushHolder.update(
                    centerX = leftX + thumbW * 0.5f,
                    centerY = topY + thumbH * 0.5f,
                    widthPx = thumbW,
                    heightPx = thumbH,
                    timeSeconds = agslTime,
                    activeMix = thumbProgress,
                    stretched = if (isStretched) 1f else 0f
                )
                drawRoundRect(
                    brush = agslBrushHolder.brush,
                    topLeft = Offset(leftX, topY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
            } else {
                val dropletAlpha = if (isStretched) 0.56f else 0.94f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            PureWhite.copy(alpha = dropletAlpha),
                            PureWhite.copy(alpha = (dropletAlpha - 0.18f).coerceAtLeast(0.28f))
                        ),
                        startY = topY,
                        endY = topY + thumbH
                    ),
                    topLeft = Offset(leftX, topY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
            }

            // Thin, sharp specular glass rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = 0.95f),
                        PureWhite.copy(alpha = 0.36f)
                    ),
                    startY = topY,
                    endY = topY + thumbH
                ),
                topLeft = Offset(leftX, topY),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(cornerR, cornerR),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val semanticColors = LocalFaceLockColors.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var isInteracting by remember { mutableStateOf(false) }
    var dragVelocityBoost by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val agslBrushHolder = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) AgslDropletBrushHolder() else null
    }
    val agslTime by rememberInfiniteTransition(label = "sliderAgslTime").animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sliderPhase"
    )

    val animatedFraction by animateFloatAsState(
        targetValue = normalized,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 750f),
        label = "sliderFraction"
    )
    val stretchFactor by animateFloatAsState(
        targetValue = if (isInteracting) (1.36f + dragVelocityBoost).coerceAtMost(1.58f) else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "sliderThumbStretch"
    )
    val heightScale by animateFloatAsState(
        targetValue = if (isInteracting) 1.22f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 460f),
        label = "sliderThumbHeightScale"
    )

    fun updateFromX(xPx: Float) {
        val usableWidth = trackWidthPx.coerceAtLeast(1f)
        val fraction = (xPx / usableWidth).coerceIn(0f, 1f)
        val mapped = valueRange.start + fraction * span
        currentOnValueChange(mapped)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange
                )
            }
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = { offset ->
                        isInteracting = true
                        updateFromX(offset.x)
                        tryAwaitRelease()
                        isInteracting = false
                        dragVelocityBoost = 0f
                    }
                )
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                var currentX = normalized * trackWidthPx
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isInteracting = true
                        currentX = startOffset.x
                        updateFromX(currentX)
                    },
                    onDragEnd = {
                        isInteracting = false
                        dragVelocityBoost = 0f
                    },
                    onDragCancel = {
                        isInteracting = false
                        dragVelocityBoost = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        currentX = (currentX + dragAmount).coerceIn(0f, trackWidthPx)
                        dragVelocityBoost = (abs(dragAmount) / 28f).coerceIn(0f, 0.22f)
                        updateFromX(currentX)
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val w = size.width
            val cy = size.height / 2f
            val trackH = 10.dp.toPx()
            val trackTop = cy - trackH / 2f
            val trackR = trackH / 2f

            // Recessed dark glass track
            drawRoundRect(
                color = PureWhite.copy(alpha = 0.14f),
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackR, trackR)
            )

            // Active Apple Blue fill
            val baseThumbW = 28.dp.toPx()
            val baseThumbH = 22.dp.toPx()
            val thumbW = baseThumbW * stretchFactor
            val thumbH = baseThumbH * heightScale
            val travel = (w - thumbW).coerceAtLeast(0f)
            val thumbLeft = travel * animatedFraction
            val thumbTop = cy - thumbH / 2f
            val thumbR = thumbH / 2f

            val fillWidth = (thumbLeft + thumbW * 0.5f).coerceIn(trackH, w)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        semanticColors.appleBlue.copy(alpha = 0.88f),
                        semanticColors.appleBlue
                    )
                ),
                topLeft = Offset(0f, trackTop),
                size = Size(fillWidth, trackH),
                cornerRadius = CornerRadius(trackR, trackR)
            )

            // Crisp specular rim on track
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = 0.28f),
                        PureWhite.copy(alpha = 0.08f)
                    ),
                    startY = trackTop,
                    endY = trackTop + trackH
                ),
                topLeft = Offset(0f, trackTop),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(trackR, trackR),
                style = Stroke(width = 0.9.dp.toPx())
            )

            // Stretchy Liquid Glass Droplet Thumb
            val glassCenterAlpha = if (isInteracting) 0.24f else 0.90f
            val glassBottomAlpha = if (isInteracting) 0.12f else 0.78f

            // Glass body (AGSL edge-only optical droplet shader on Android 13+, smooth gradient fallback below)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslBrushHolder != null) {
                agslBrushHolder.update(
                    centerX = thumbLeft + thumbW * 0.5f,
                    centerY = thumbTop + thumbH * 0.5f,
                    widthPx = thumbW,
                    heightPx = thumbH,
                    timeSeconds = agslTime,
                    activeMix = animatedFraction,
                    stretched = if (isInteracting) 1f else 0f
                )
                drawRoundRect(
                    brush = agslBrushHolder.brush,
                    topLeft = Offset(thumbLeft, thumbTop),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(thumbR, thumbR)
                )
            } else {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            PureWhite.copy(alpha = glassCenterAlpha),
                            PureWhite.copy(alpha = glassBottomAlpha)
                        ),
                        startY = thumbTop,
                        endY = thumbTop + thumbH
                    ),
                    topLeft = Offset(thumbLeft, thumbTop),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(thumbR, thumbR)
                )
            }

            // Thin, sharp white specular rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = 0.96f),
                        PureWhite.copy(alpha = 0.38f)
                    ),
                    startY = thumbTop,
                    endY = thumbTop + thumbH
                ),
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbR, thumbR),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

data class FloatingGlassNavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun FloatingGlassNavBar(
    items: List<FloatingGlassNavItem>,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalFaceLockColors.current
    val density = LocalDensity.current
    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "floatingNavIndicator"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(64.dp)
                .liquidGlassAgsl(
                    pressBoost = 0.25f,
                    isFullPill = true
                )
                .clip(CircleShape)
                .background(PureBlack.copy(alpha = 0.86f), CircleShape)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            PureWhite.copy(alpha = 0.28f),
                            PureWhite.copy(alpha = 0.09f)
                        )
                    ),
                    shape = CircleShape
                )
                .padding(5.dp)
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val slotWidthDp: Dp = maxWidth / items.size.coerceAtLeast(1)
            val slotWidthPx = totalWidthPx / items.size.coerceAtLeast(1)

            // Sliding Apple Blue Liquid Glass active pill
            Box(
                modifier = Modifier
                    .offset { IntOffset((animatedIndex * slotWidthPx).roundToInt(), 0) }
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                semanticColors.appleBlue.copy(alpha = 0.94f),
                                semanticColors.appleBlue
                            )
                        ),
                        shape = CircleShape
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                PureWhite.copy(alpha = 0.46f),
                                PureWhite.copy(alpha = 0.10f)
                            )
                        ),
                        shape = CircleShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .testTag(item.testTag)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = item.onClick
                            )
                    ) {
                        Icon(
                            imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = if (item.selected) PureWhite else PureWhite.copy(alpha = 0.68f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.selected) PureWhite else PureWhite.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
