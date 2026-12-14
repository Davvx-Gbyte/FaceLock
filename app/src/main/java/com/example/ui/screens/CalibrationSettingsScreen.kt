package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.BouncePreset
import com.example.data.CalibrationConfig
import com.example.data.SideEdge
import com.example.data.ThemeMode
import com.example.data.TouchIdSensorMode
import com.example.overlay.AuthWindowAccessibilityService
import com.example.overlay.OverlayEventBus
import com.example.overlay.OverlayForegroundService
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassSlider
import com.example.ui.components.LiquidGlassToggle
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.BiometricAnimViewModel
import kotlin.math.roundToInt

@Composable
fun CalibrationSettingsScreen(
    config: CalibrationConfig,
    viewModel: BiometricAnimViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semanticColors = LocalFaceLockColors.current
    val density = LocalDensity.current

    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var accessibilityEnabled by remember {
        mutableStateOf(isAccessibilityServiceEnabled(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        OverlayForegroundService.startOrUpdate(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = Settings.canDrawOverlays(context)
                accessibilityEnabled = isAccessibilityServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Calibration & Overlay",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Drag the Touch ID target in the preview or fine-tune cutout offset, size, speed, bounce, and motion blur.",
                style = MaterialTheme.typography.bodyMedium,
                color = semanticColors.subtleText
            )

            // Interactive Drag-to-Position Mini Device Preview
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(PureBlack)
                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(26.dp))
            ) {
                val boxW = with(density) { maxWidth.toPx() }
                val boxH = with(density) { maxHeight.toPx() }

                // Simulated camera dot at top center
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.25f))
                        .border(1.dp, PureWhite.copy(alpha = 0.5f), CircleShape)
                )

                // Face ID miniature square scaled below the camera dot
                val miniFaceSize = (config.faceIdSizeDp * 0.42f).dp
                val miniOffset = (22f + config.faceIdOffsetYDp * 0.48f).dp
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = miniOffset)
                        .size(miniFaceSize)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PureBlack)
                        .border(1.2.dp, semanticColors.appleBlue, RoundedCornerShape(8.dp))
                )

                // Draggable Touch ID Target (Under-Display block OR Side Button edge pill without icon)
                if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
                    val miniLen = (config.sideFingerprintLengthDp * 0.50f).dp
                    val miniLenPx = with(density) { miniLen.toPx() }
                    val sideY = (boxH * config.sideFingerprintYFraction - miniLenPx / 2f)
                        .roundToInt()
                        .coerceIn(0, (boxH - miniLenPx).roundToInt().coerceAtLeast(0))
                    val isRight = config.sideFingerprintEdge == SideEdge.RIGHT

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("draggable_side_fp_preview")
                            .align(if (isRight) Alignment.TopEnd else Alignment.TopStart)
                            .padding(horizontal = 6.dp)
                            .offset { IntOffset(0, sideY) }
                            .width(24.dp)
                            .height(miniLen)
                            .pointerInput(boxH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val nextY = ((config.sideFingerprintYFraction * boxH + dragAmount.y) / boxH)
                                        .coerceIn(0.14f, 0.86f)
                                    viewModel.updateSideFingerprintY(nextY)
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                                .width(5.dp)
                                .height(miniLen)
                                .clip(CircleShape)
                                .background(semanticColors.appleBlue)
                        )
                    }
                } else {
                    val miniTouchSize = (config.touchIdSizeDp * 0.44f).dp
                    val miniTouchPx = with(density) { miniTouchSize.toPx() }
                    val touchX = (boxW * config.touchIdXFraction - miniTouchPx / 2f)
                        .roundToInt()
                        .coerceIn(0, (boxW - miniTouchPx).roundToInt().coerceAtLeast(0))
                    val touchY = (boxH * config.touchIdYFraction - miniTouchPx / 2f)
                        .roundToInt()
                        .coerceIn(0, (boxH - miniTouchPx).roundToInt().coerceAtLeast(0))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("draggable_touch_id_preview")
                            .offset { IntOffset(touchX, touchY) }
                            .size(miniTouchSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(semanticColors.appleBlue.copy(alpha = 0.2f))
                            .border(1.5.dp, semanticColors.verifiedGreen, RoundedCornerShape(10.dp))
                            .pointerInput(boxW, boxH) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val nextX = ((config.touchIdXFraction * boxW + dragAmount.x) / boxW)
                                        .coerceIn(0.08f, 0.92f)
                                    val nextY = ((config.touchIdYFraction * boxH + dragAmount.y) / boxH)
                                        .coerceIn(0.18f, 0.92f)
                                    viewModel.updateTouchIdPosition(nextX, nextY)
                                }
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "Drag Touch ID position",
                            tint = PureWhite,
                            modifier = Modifier.size(miniTouchSize * 0.58f)
                        )
                    }
                }

                Text(
                    text = if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
                        "DRAG SIDE PILL VERTICALLY"
                    } else {
                        "DRAG TOUCH ID TARGET"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                )
            }

            // Face ID Cutout Card
            SettingsSectionCard(title = "Face ID Cutout Block") {
                LabeledSlider(
                    label = "Distance Below Camera Dot",
                    valueText = "${config.faceIdOffsetYDp.roundToInt()} dp",
                    value = config.faceIdOffsetYDp,
                    range = 0f..56f,
                    testTag = "slider_face_offset",
                    onValueChange = { viewModel.updateFaceIdOffsetY(it) }
                )
                LabeledSlider(
                    label = "Square Size",
                    valueText = "${config.faceIdSizeDp.roundToInt()} dp",
                    value = config.faceIdSizeDp,
                    range = 56f..128f,
                    testTag = "slider_face_size",
                    onValueChange = { viewModel.updateFaceIdSize(it) }
                )
            }

            // Touch ID Sensor Type & Geometry Card
            SettingsSectionCard(title = "Touch ID Overlay Geometry") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TouchIdSensorMode.entries.forEach { mode ->
                        val selected = config.touchIdMode == mode
                        LiquidGlassButton(
                            onClick = { viewModel.updateTouchIdMode(mode) },
                            style = if (selected) LiquidButtonStyle.PRIMARY_BLUE else LiquidButtonStyle.DARK_GLASS,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
                    Text(
                        text = "Sensor Edge",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite.copy(alpha = 0.8f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SideEdge.entries.forEach { edge ->
                            val selected = config.sideFingerprintEdge == edge
                            LiquidGlassButton(
                                onClick = { viewModel.updateSideFingerprintEdge(edge) },
                                style = if (selected) LiquidButtonStyle.PRIMARY_BLUE else LiquidButtonStyle.DARK_GLASS,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(edge.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    LabeledSlider(
                        label = "Button Vertical Position (Y)",
                        valueText = "${(config.sideFingerprintYFraction * 100).roundToInt()}%",
                        value = config.sideFingerprintYFraction,
                        range = 0.14f..0.86f,
                        testTag = "slider_side_y",
                        onValueChange = { viewModel.updateSideFingerprintY(it) }
                    )
                    LabeledSlider(
                        label = "Side Pill Length",
                        valueText = "${config.sideFingerprintLengthDp.roundToInt()} dp",
                        value = config.sideFingerprintLengthDp,
                        range = 56f..144f,
                        testTag = "slider_side_length",
                        onValueChange = { viewModel.updateSideFingerprintLength(it) }
                    )
                } else {
                    LabeledSlider(
                        label = "Horizontal Position (X)",
                        valueText = "${(config.touchIdXFraction * 100).roundToInt()}%",
                        value = config.touchIdXFraction,
                        range = 0.08f..0.92f,
                        testTag = "slider_touch_x",
                        onValueChange = { viewModel.updateTouchIdPosition(it, config.touchIdYFraction) }
                    )
                    LabeledSlider(
                        label = "Vertical Position (Y)",
                        valueText = "${(config.touchIdYFraction * 100).roundToInt()}%",
                        value = config.touchIdYFraction,
                        range = 0.15f..0.93f,
                        testTag = "slider_touch_y",
                        onValueChange = { viewModel.updateTouchIdPosition(config.touchIdXFraction, it) }
                    )
                    LabeledSlider(
                        label = "Touch ID Size",
                        valueText = "${config.touchIdSizeDp.roundToInt()} dp",
                        value = config.touchIdSizeDp,
                        range = 52f..144f,
                        testTag = "slider_touch_size",
                        onValueChange = { viewModel.updateTouchIdSize(it) }
                    )
                }
            }

            // Motion Physics Card
            SettingsSectionCard(title = "Animation Physics & Haptics") {
                LabeledSlider(
                    label = "Animation Speed",
                    valueText = String.format("%.2fx", config.animationSpeed),
                    value = config.animationSpeed,
                    range = 0.4f..2.2f,
                    testTag = "slider_anim_speed",
                    onValueChange = { viewModel.updateAnimationSpeed(it) }
                )
                LabeledSlider(
                    label = "Motion Blur Intensity",
                    valueText = "${(config.motionBlurStrength * 100).roundToInt()}%",
                    value = config.motionBlurStrength,
                    range = 0f..1f,
                    testTag = "slider_motion_blur",
                    onValueChange = { viewModel.updateMotionBlur(it) }
                )

                Text(
                    text = "Spring Bounce Profile",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite.copy(alpha = 0.8f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BouncePreset.entries.forEach { preset ->
                        val selected = config.bouncePreset == preset
                        LiquidGlassButton(
                            onClick = { viewModel.updateBouncePreset(preset) },
                            style = if (selected) LiquidButtonStyle.PRIMARY_BLUE else LiquidButtonStyle.DARK_GLASS,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                SettingsToggleRow(
                    title = "Synchronized Haptics",
                    subtitle = "Ticks during scan and double-pulse on verify",
                    checked = config.hapticsEnabled,
                    testTag = "switch_haptics",
                    onCheckedChange = { viewModel.updateHapticsEnabled(it) }
                )
            }

            // Adaptive Appearance Card
            SettingsSectionCard(title = "Adaptive Palette Mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = config.themeMode == mode
                        LiquidGlassButton(
                            onClick = { viewModel.updateThemeMode(mode) },
                            style = if (selected) LiquidButtonStyle.PRIMARY_BLUE else LiquidButtonStyle.DARK_GLASS,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Floating Overlay & System Auth Integration
            SettingsSectionCard(title = "Floating Overlay & Android Auth") {
                SettingsToggleRow(
                    title = "Floating Overlay Service",
                    subtitle = if (canDrawOverlays) {
                        "Draws Face ID & Touch ID above other apps"
                    } else {
                        "Requires Display Over Other Apps permission"
                    },
                    checked = config.floatingOverlayEnabled && canDrawOverlays,
                    testTag = "switch_floating_overlay",
                    onCheckedChange = { enable ->
                        if (enable && !canDrawOverlays) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } else {
                            viewModel.updateFloatingOverlayEnabled(enable)
                            if (enable) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    OverlayForegroundService.startOrUpdate(context)
                                }
                            } else {
                                OverlayForegroundService.stop(context)
                            }
                        }
                    }
                )

                if (!canDrawOverlays) {
                    LiquidGlassButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        },
                        style = LiquidButtonStyle.PRIMARY_BLUE,
                        modifier = Modifier
                            .testTag("grant_overlay_permission_button")
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Allow Display Over Other Apps")
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LiquidGlassButton(
                            onClick = {
                                if (!config.floatingOverlayEnabled) {
                                    viewModel.updateFloatingOverlayEnabled(true)
                                    OverlayForegroundService.startOrUpdate(context)
                                }
                                OverlayEventBus.emitFaceIdSuccess()
                            },
                            style = LiquidButtonStyle.PRIMARY_BLUE,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Test Face Overlay", fontWeight = FontWeight.SemiBold)
                        }
                        LiquidGlassButton(
                            onClick = {
                                if (!config.floatingOverlayEnabled) {
                                    viewModel.updateFloatingOverlayEnabled(true)
                                    OverlayForegroundService.startOrUpdate(context)
                                }
                                OverlayEventBus.emitTouchIdDemo()
                            },
                            style = LiquidButtonStyle.DARK_GLASS,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Test Touch Overlay", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                SettingsToggleRow(
                    title = "Auto-Show Touch ID on Auth",
                    subtitle = if (accessibilityEnabled) {
                        "Auth Detector active — flashes Touch ID on Android auth prompts"
                    } else {
                        "Enable FaceLock Auth Detector in Accessibility for system auth screens"
                    },
                    checked = config.touchIdAutoOnAuth,
                    testTag = "switch_auto_auth",
                    onCheckedChange = { viewModel.updateTouchIdAutoOnAuth(it) }
                )

                LiquidGlassButton(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    style = LiquidButtonStyle.OUTLINE_GLASS,
                    modifier = Modifier
                        .testTag("open_accessibility_settings_button")
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessibilityNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (accessibilityEnabled) {
                            "Auth Detector Enabled (Manage)"
                        } else {
                            "Enable Auth Screen Detector"
                        }
                    )
                }
            }

            LiquidGlassButton(
                onClick = { viewModel.resetCalibration() },
                style = LiquidButtonStyle.OUTLINE_GLASS,
                modifier = Modifier
                    .testTag("reset_calibration_button")
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Calibration Defaults")
            }

            SettingsSectionCard(title = "Contributors") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_art_1797218444078),
                        contentDescription = "FaceLock logo",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FaceLock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite
                        )
                        Text(
                            text = "Designed and built for biometric animation",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.65f)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.gemini_logo),
                            contentDescription = "Gemini",
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Gemini",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val semanticColors = LocalFaceLockColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(PureBlack)
            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite
        )
        content()
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val semanticColors = LocalFaceLockColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.85f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = semanticColors.appleBlue
            )
        }
        LiquidGlassSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = PureWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.65f)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        LiquidGlassToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = "${context.packageName}/${AuthWindowAccessibilityService::class.java.name}"
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
}
