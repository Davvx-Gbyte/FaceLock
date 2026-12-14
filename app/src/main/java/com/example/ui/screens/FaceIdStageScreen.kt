package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.camera.FrontCameraMonitor
import com.example.data.CalibrationConfig
import com.example.ui.components.FaceIdCutoutBlock
import com.example.ui.components.FaceIdScanState
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassToggle
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.BiometricUiState
import kotlin.math.roundToInt

@Composable
fun FaceIdStageScreen(
    uiState: BiometricUiState,
    config: CalibrationConfig,
    onTelemetry: (com.example.camera.FaceTelemetry) -> Unit,
    onAuthenticateFaceId: (Boolean) -> Unit,
    onToggleForceFail: (Boolean) -> Unit,
    onNavigateToSetup: () -> Unit,
    onNavigateToTouchId: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalFaceLockColors.current
    val density = LocalDensity.current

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
    }

    // Calculate top clearance below camera dot / display cutout so the Face ID square never covers it
    val cutoutTopPx = WindowInsets.displayCutout.getTop(density)
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val anchorBaseDp = with(density) { maxOf(cutoutTopPx, statusTopPx).toDp() }
    val faceIdTopPadding = anchorBaseDp + config.faceIdOffsetYDp.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = anchorBaseDp + 96.dp, bottom = 112.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FaceLock",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Cutout Biometric Studio",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semanticColors.subtleText
                        )
                    }

                    if (config.faceIdEnrolled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PureBlack)
                                .border(
                                    1.dp,
                                    semanticColors.verifiedGreen.copy(alpha = 0.55f),
                                    CircleShape
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Face ID enrolled",
                                tint = semanticColors.verifiedGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Enrolled",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite
                            )
                        }
                    }
                }

                // Pure Black Hero Block with Live Front Camera + Lightweight Face AI
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(PureBlack)
                        .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(26.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(164.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.5.dp,
                                color = when {
                                    uiState.faceIdScanState == FaceIdScanState.Verified ->
                                        semanticColors.verifiedGreen
                                    uiState.telemetry.faceDetected ->
                                        semanticColors.verifiedGreen.copy(alpha = 0.85f)
                                    else -> PureWhite.copy(alpha = 0.24f)
                                },
                                shape = CircleShape
                            )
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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraFront,
                                    contentDescription = "Camera permission needed",
                                    tint = PureWhite,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Camera Off",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Lightweight ML Kit telemetry badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.telemetry.faceDetected) {
                                        semanticColors.verifiedGreen
                                    } else {
                                        PureWhite.copy(alpha = 0.4f)
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !hasCameraPermission -> "Grant camera access for live Face AI"
                                uiState.telemetry.cameraError != null -> uiState.telemetry.cameraError
                                uiState.telemetry.faceDetected -> "Face Locked • Ready"
                                else -> "Looking for Face..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = PureWhite
                        )
                    }

                    if (hasCameraPermission && uiState.telemetry.faceDetected) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "YAW ${uiState.telemetry.headYaw.roundToInt()}°  •  PITCH ${uiState.telemetry.headPitch.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.65f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (!hasCameraPermission) {
                        LiquidGlassButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            style = LiquidButtonStyle.PRIMARY_BLUE,
                            modifier = Modifier
                                .testTag("grant_camera_button")
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraFront,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable Front Camera", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    LiquidGlassButton(
                        onClick = { onAuthenticateFaceId(hasCameraPermission) },
                        style = LiquidButtonStyle.PRIMARY_BLUE,
                        modifier = Modifier
                            .testTag("authenticate_face_id_button")
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Authenticate with Face ID", fontWeight = FontWeight.SemiBold)
                    }
                }

                // Spoof / Fail Simulation Toggle Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(PureBlack)
                        .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(22.dp))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simulate Unrecognized Face",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = "Force the bouncy double-shake rejection animation",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhite.copy(alpha = 0.65f)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    LiquidGlassToggle(
                        checked = uiState.forceFailDemo,
                        onCheckedChange = onToggleForceFail,
                        modifier = Modifier.testTag("force_fail_switch")
                    )
                }

                // Quick Navigation Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActionShortcutCard(
                        icon = Icons.Rounded.Face,
                        title = "Face ID Setup",
                        subtitle = "Fun 360° circle",
                        onClick = onNavigateToSetup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_setup_card")
                    )
                    ActionShortcutCard(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Touch ID Test",
                        subtitle = "Auth & overlay",
                        onClick = onNavigateToTouchId,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shortcut_touch_id_card")
                    )
                }

                // Info Pill about Camera Dot Clearance
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(PureBlack)
                        .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = semanticColors.appleBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Cutout offset ${config.faceIdOffsetYDp.roundToInt()}dp • Size ${config.faceIdSizeDp.roundToInt()}dp • Speed ${String.format("%.1fx", config.animationSpeed)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Top Camera-Cutout Face ID Square (positioned just below camera dot, never covering it)
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = faceIdTopPadding)
        ) {
            val parallaxX = (uiState.telemetry.faceCenterRatioX - 0.5f) * -0.14f
            val parallaxY = (uiState.telemetry.faceCenterRatioY - 0.5f) * 0.14f
            FaceIdCutoutBlock(
                scanState = uiState.faceIdScanState,
                config = config,
                faceCenterOffsetX = parallaxX,
                faceCenterOffsetY = parallaxY,
                alwaysShowDormant = true
            )
        }
    }
}

@Composable
private fun ActionShortcutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalFaceLockColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(PureBlack)
            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(semanticColors.appleBlue)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = PureWhite,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = PureWhite.copy(alpha = 0.65f)
        )
    }
}
