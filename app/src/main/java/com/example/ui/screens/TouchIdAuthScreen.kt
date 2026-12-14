package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.foundation.shape.CircleShape
import androidx.fragment.app.FragmentActivity
import com.example.data.CalibrationConfig
import com.example.data.SideEdge
import com.example.data.TouchIdSensorMode
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.SideFingerprintPill
import com.example.ui.components.TouchIdAnimState
import com.example.ui.components.TouchIdPulseBlock
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.BiometricUiState
import kotlin.math.roundToInt

@Composable
fun TouchIdAuthScreen(
    uiState: BiometricUiState,
    config: CalibrationConfig,
    onTriggerTouchId: () -> Unit,
    onShowAuthSheet: (String, String) -> Unit,
    onDismissAuthSheet: () -> Unit,
    onSelectSensorMode: (TouchIdSensorMode) -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalFaceLockColors.current
    val density = LocalDensity.current

    var systemBiometricStatus by remember { mutableStateOf<String?>(null) }

    fun launchSystemBiometricPrompt() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            systemBiometricStatus = "Simulated prompt triggered"
            onTriggerTouchId()
            return
        }

        val biometricManager = BiometricManager.from(context)
        val canAuth = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )

        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            systemBiometricStatus = "No device biometrics enrolled — running Apple-style Touch ID overlay"
            onTriggerTouchId()
            return
        }

        // Trigger the configured Apple-style Touch ID animation alongside Android's auth dialog
        onTriggerTouchId()

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    systemBiometricStatus = "Android BiometricPrompt Verified"
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    systemBiometricStatus = errString.toString()
                }

                override fun onAuthenticationFailed() {
                    systemBiometricStatus = "Fingerprint not recognized"
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("FaceLock Touch ID Test")
            .setSubtitle("Authenticate to preview your Touch ID animation")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        prompt.authenticate(promptInfo)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val fullWidthPx = with(density) { maxWidth.toPx() }
        val fullHeightPx = with(density) { maxHeight.toPx() }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 112.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Touch ID & Auth",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Test Apple-style Touch ID animations triggered during authentication screens at your exact calibrated coordinates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = semanticColors.subtleText
                )

                // Hero Test Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(PureBlack)
                        .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(26.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
                                    "Side Button Position"
                                } else {
                                    "Calibrated Position"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
                                    "${config.sideFingerprintEdge.label} Edge • Y ${(config.sideFingerprintYFraction * 100).roundToInt()}% • ${config.sideFingerprintLengthDp.roundToInt()}dp"
                                } else {
                                    "X ${(config.touchIdXFraction * 100).roundToInt()}% • Y ${(config.touchIdYFraction * 100).roundToInt()}% • ${config.touchIdSizeDp.roundToInt()}dp"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite.copy(alpha = 0.72f)
                            )
                        }
                        LiquidGlassButton(
                            onClick = onOpenCalibration,
                            style = LiquidButtonStyle.OUTLINE_GLASS,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("open_calibration_from_touch")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Adjust position",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Adjust")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TouchIdSensorMode.entries.forEach { mode ->
                            val selected = config.touchIdMode == mode
                            LiquidGlassButton(
                                onClick = { onSelectSensorMode(mode) },
                                style = if (selected) LiquidButtonStyle.PRIMARY_BLUE else LiquidButtonStyle.DARK_GLASS,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("touch_mode_${mode.name.lowercase()}")
                            ) {
                                Text(mode.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    LiquidGlassButton(
                        onClick = { onTriggerTouchId() },
                        style = LiquidButtonStyle.PRIMARY_BLUE,
                        modifier = Modifier
                            .testTag("trigger_touch_id_button")
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play Touch ID Animation", fontWeight = FontWeight.SemiBold)
                    }

                    LiquidGlassButton(
                        onClick = { launchSystemBiometricPrompt() },
                        style = LiquidButtonStyle.DARK_GLASS,
                        modifier = Modifier
                            .testTag("launch_android_biometric_button")
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = semanticColors.appleBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Trigger Android BiometricPrompt", fontWeight = FontWeight.SemiBold)
                    }

                    if (systemBiometricStatus != null) {
                        Text(
                            text = systemBiometricStatus!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = semanticColors.verifiedGreen
                        )
                    }
                }

                // Simulated App Authentication Triggers
                Text(
                    text = "APP AUTH SCREENS",
                    style = MaterialTheme.typography.labelMedium,
                    color = semanticColors.subtleText,
                    modifier = Modifier.padding(top = 4.dp)
                )

                AuthTriggerRow(
                    icon = Icons.Rounded.ShoppingBag,
                    title = "Confirm Purchase Sheet",
                    subtitle = "Shows auth prompt + calibrated Touch ID pulse",
                    onClick = { onShowAuthSheet("App Store", "Double-check with Touch ID") },
                    modifier = Modifier.testTag("auth_sheet_store_button")
                )

                AuthTriggerRow(
                    icon = Icons.Rounded.Lock,
                    title = "Private Vault Unlock",
                    subtitle = "Triggers Touch ID & floating overlay",
                    onClick = { onShowAuthSheet("Private Vault", "Authenticate to unlock") },
                    modifier = Modifier.testTag("auth_sheet_vault_button")
                )
            }
        }

        // Simulated Apple-style Bottom Auth Sheet
        AnimatedVisibility(
            visible = uiState.authSheetVisible,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(PureBlack)
                    .border(1.dp, PureWhite.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.authSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    LiquidGlassButton(
                        onClick = onDismissAuthSheet,
                        style = LiquidButtonStyle.DARK_GLASS,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Cancel")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = uiState.authSheetSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(86.dp))
            }
        }

        // Calibrated Touch ID Animation Overlay inside screen (Under-Display or Side Button)
        if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
            val pillLenPx = with(density) { config.sideFingerprintLengthDp.dp.toPx() }
            val sideY = ((fullHeightPx * config.sideFingerprintYFraction) - pillLenPx / 2f)
                .roundToInt()
                .coerceIn(0, (fullHeightPx - pillLenPx).roundToInt().coerceAtLeast(0))
            val isRight = config.sideFingerprintEdge == SideEdge.RIGHT
            Box(
                modifier = Modifier
                    .align(if (isRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 8.dp)
                    .offset { IntOffset(0, sideY) }
            ) {
                SideFingerprintPill(
                    animState = uiState.touchIdAnimState,
                    config = config
                )
            }
        } else {
            val blockSizePx = with(density) { config.touchIdSizeDp.dp.toPx() }
            val posX = ((fullWidthPx * config.touchIdXFraction) - blockSizePx / 2f)
                .roundToInt()
                .coerceIn(0, (fullWidthPx - blockSizePx).roundToInt().coerceAtLeast(0))
            val posY = ((fullHeightPx * config.touchIdYFraction) - blockSizePx / 2f)
                .roundToInt()
                .coerceIn(0, (fullHeightPx - blockSizePx).roundToInt().coerceAtLeast(0))

            Box(
                modifier = Modifier.offset { IntOffset(posX, posY) }
            ) {
                TouchIdPulseBlock(
                    animState = uiState.touchIdAnimState,
                    config = config,
                    showLabel = true
                )
            }
        }
    }
}

@Composable
private fun AuthTriggerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalFaceLockColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PureBlack)
            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(semanticColors.appleBlue)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = PureWhite,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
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
}
