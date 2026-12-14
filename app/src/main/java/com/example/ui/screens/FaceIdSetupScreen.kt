package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.camera.FaceTelemetry
import com.example.camera.FrontCameraMonitor
import com.example.data.CalibrationConfig
import com.example.ui.components.FaceIdCutoutBlock
import com.example.ui.components.FaceIdScanState
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.BiometricUiState
import com.example.viewmodel.SetupWizardStage
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FaceIdSetupScreen(
    uiState: BiometricUiState,
    config: CalibrationConfig,
    onTelemetry: (FaceTelemetry) -> Unit,
    onStartScanning: () -> Unit,
    onAutoSweep: () -> Unit,
    onResetSetup: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalFaceLockColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) onStartScanning()
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 28.dp, bottom = 112.dp)
        ) {
            AnimatedContent(
                targetState = uiState.setupStage,
                label = "setupStageTransition"
            ) { stage ->
                when (stage) {
                    SetupWizardStage.INTRO -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(PureBlack)
                                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(26.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Face,
                                    contentDescription = "Face ID Setup",
                                    tint = semanticColors.appleBlue,
                                    modifier = Modifier.size(54.dp)
                                )
                            }

                            Text(
                                text = "How to Set Up Face ID",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Position your face in the camera frame, then slowly turn your head in a circle to light up every segment around the ring.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = semanticColors.subtleText,
                                textAlign = TextAlign.Center
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(PureBlack)
                                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(22.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Lightweight On-Device AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Uses fast head-angle tracking for playful setup motion without saving biometric images or hogging memory.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite.copy(alpha = 0.72f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LiquidGlassButton(
                                onClick = {
                                    if (hasCameraPermission) {
                                        onStartScanning()
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                style = LiquidButtonStyle.PRIMARY_BLUE,
                                modifier = Modifier
                                    .testTag("setup_get_started_button")
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Text("Get Started", fontWeight = FontWeight.SemiBold)
                            }

                            if (!hasCameraPermission) {
                                LiquidGlassButton(
                                    onClick = { onStartScanning() },
                                    style = LiquidButtonStyle.OUTLINE_GLASS,
                                    modifier = Modifier
                                        .testTag("setup_demo_no_cam_button")
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Try Simulated Ring Without Camera")
                                }
                            }
                        }
                    }

                    SetupWizardStage.SCANNING_RING -> {
                        val litCount = uiState.setupSegments.count { it }
                        val ringScale by animateFloatAsState(
                            targetValue = if (uiState.telemetry.faceDetected) 1.03f else 0.98f,
                            animationSpec = spring(
                                dampingRatio = config.bouncePreset.dampingRatio,
                                stiffness = config.bouncePreset.stiffness
                            ),
                            label = "setupRingScale"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Move your head slowly",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Rotate in a full circle to fill the green calibration ring",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semanticColors.subtleText,
                                textAlign = TextAlign.Center
                            )

                            // Circular Viewfinder + 36 Radial Green Segments
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size((260 * ringScale).dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val total = uiState.setupSegments.size
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val outerR = size.minDimension * 0.48f
                                    val innerR = size.minDimension * 0.41f

                                    for (i in 0 until total) {
                                        val angleDeg = (i * (360f / total)) - 90f
                                        val rad = Math.toRadians(angleDeg.toDouble())
                                        val isLit = uiState.setupSegments[i]
                                        val start = Offset(
                                            x = cx + (innerR * cos(rad)).toFloat(),
                                            y = cy + (innerR * sin(rad)).toFloat()
                                        )
                                        val end = Offset(
                                            x = cx + ((if (isLit) outerR else (innerR + outerR) / 2f) * cos(rad)).toFloat(),
                                            y = cy + ((if (isLit) outerR else (innerR + outerR) / 2f) * sin(rad)).toFloat()
                                        )
                                        drawLine(
                                            color = if (isLit) {
                                                semanticColors.verifiedGreen
                                            } else {
                                                semanticColors.subtleText.copy(alpha = 0.25f)
                                            },
                                            start = start,
                                            end = end,
                                            strokeWidth = if (isLit) 7.dp.toPx() else 3.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(192.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack)
                                ) {
                                    if (hasCameraPermission) {
                                        FrontCameraMonitor(
                                            enabled = true,
                                            showPreview = true,
                                            onTelemetry = onTelemetry,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Rounded.CameraFront,
                                                contentDescription = "Simulated viewfinder",
                                                tint = PureWhite.copy(alpha = 0.8f),
                                                modifier = Modifier.size(44.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Demo Mode",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PureWhite.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Segment Counter Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PureBlack)
                                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "$litCount / ${uiState.setupSegments.size} SEGMENTS SCANNED",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (litCount > 0) semanticColors.verifiedGreen else PureWhite
                                )
                            }

                            LiquidGlassButton(
                                onClick = onAutoSweep,
                                enabled = !uiState.setupAutoSweepRunning,
                                style = LiquidButtonStyle.PRIMARY_BLUE,
                                modifier = Modifier
                                    .testTag("setup_auto_sweep_button")
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.setupAutoSweepRunning) "Completing Circle..." else "Auto-Sweep Circle",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            LiquidGlassButton(
                                onClick = onResetSetup,
                                style = LiquidButtonStyle.OUTLINE_GLASS,
                                modifier = Modifier
                                    .testTag("setup_cancel_button")
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }

                    SetupWizardStage.COMPLETE -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Spacer(modifier = Modifier.height(24.dp))

                            FaceIdCutoutBlock(
                                scanState = FaceIdScanState.Verified,
                                config = config.copy(faceIdSizeDp = 96f),
                                alwaysShowDormant = false
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = semanticColors.verifiedGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Face ID is Now Set Up",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            Text(
                                text = "Your FaceLock profile is calibrated and ready for cutout scan animations and floating overlays.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = semanticColors.subtleText,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LiquidGlassButton(
                                onClick = onDone,
                                style = LiquidButtonStyle.PRIMARY_BLUE,
                                modifier = Modifier
                                    .testTag("setup_done_button")
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Text("Done", fontWeight = FontWeight.SemiBold)
                            }

                            LiquidGlassButton(
                                onClick = onStartScanning,
                                style = LiquidButtonStyle.OUTLINE_GLASS,
                                modifier = Modifier
                                    .testTag("setup_scan_again_button")
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Again")
                            }
                        }
                    }
                }
            }
        }
    }
}
