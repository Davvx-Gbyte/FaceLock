package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.FaceTelemetry
import com.example.data.BouncePreset
import com.example.data.CalibrationConfig
import com.example.data.SettingsRepository
import com.example.data.SideEdge
import com.example.data.ThemeMode
import com.example.data.TouchIdSensorMode
import com.example.haptics.BiometricHaptics
import com.example.overlay.OverlayEventBus
import com.example.ui.components.FaceIdScanState
import com.example.ui.components.TouchIdAnimState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class SetupWizardStage {
    INTRO,
    SCANNING_RING,
    COMPLETE
}

data class BiometricUiState(
    val faceIdScanState: FaceIdScanState = FaceIdScanState.Idle,
    val forceFailDemo: Boolean = false,
    val telemetry: FaceTelemetry = FaceTelemetry(),
    val touchIdAnimState: TouchIdAnimState = TouchIdAnimState.Hidden,
    val authSheetVisible: Boolean = false,
    val authSheetTitle: String = "App Store",
    val authSheetSubtitle: String = "Confirm with FaceLock",
    val setupStage: SetupWizardStage = SetupWizardStage.INTRO,
    val setupSegments: List<Boolean> = List(36) { false },
    val setupAutoSweepRunning: Boolean = false
)

class BiometricAnimViewModel(application: Application) : AndroidViewModel(application) {

    val repository = SettingsRepository(application)
    private val haptics = BiometricHaptics(application)

    val config: StateFlow<CalibrationConfig> = repository.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalibrationConfig()
    )

    private val _uiState = MutableStateFlow(BiometricUiState())
    val uiState: StateFlow<BiometricUiState> = _uiState.asStateFlow()

    private var faceScanJob: Job? = null
    private var touchScanJob: Job? = null
    private var autoSweepJob: Job? = null

    fun onTelemetry(telemetry: FaceTelemetry) {
        val currentStage = _uiState.value.setupStage
        var updatedSegments = _uiState.value.setupSegments

        if (currentStage == SetupWizardStage.SCANNING_RING && telemetry.faceDetected) {
            val yaw = telemetry.headYaw
            val pitch = telemetry.headPitch
            val tiltMagnitude = hypot(yaw.toDouble(), pitch.toDouble())
            if (tiltMagnitude > 5.0) {
                val angleRad = atan2(-pitch.toDouble(), yaw.toDouble())
                var deg = Math.toDegrees(angleRad)
                if (deg < 0) deg += 360.0
                val centerIndex = ((deg / 360.0) * updatedSegments.size).roundToInt() % updatedSegments.size
                val mutable = updatedSegments.toMutableList()
                var newlyLit = false
                for (offset in -2..2) {
                    val idx = (centerIndex + offset + mutable.size) % mutable.size
                    if (!mutable[idx]) {
                        mutable[idx] = true
                        newlyLit = true
                    }
                }
                if (newlyLit) {
                    updatedSegments = mutable
                    haptics.playSegmentClick(config.value.hapticsEnabled)
                }
            }
        }

        val completed = updatedSegments.count { it } >= updatedSegments.size - 2
        if (completed && currentStage == SetupWizardStage.SCANNING_RING) {
            haptics.playSuccess(config.value.hapticsEnabled)
            viewModelScope.launch { repository.updateFaceIdEnrolled(true) }
            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    setupSegments = List(36) { true },
                    setupStage = SetupWizardStage.COMPLETE,
                    setupAutoSweepRunning = false
                )
            }
        } else {
            _uiState.update {
                it.copy(telemetry = telemetry, setupSegments = updatedSegments)
            }
        }
    }

    fun triggerFaceIdScan(hasCameraPermission: Boolean) {
        faceScanJob?.cancel()
        val cfg = config.value
        val speed = cfg.animationSpeed.coerceIn(0.4f, 2.2f)

        faceScanJob = viewModelScope.launch {
            haptics.playScanTick(cfg.hapticsEnabled)
            val totalSteps = 18
            val stepDelay = (55f / speed).roundToInt().toLong().coerceAtLeast(22L)
            var faceSeenFrames = 0

            for (step in 1..totalSteps) {
                val detected = if (_uiState.value.forceFailDemo) {
                    false
                } else if (!hasCameraPermission || _uiState.value.telemetry.cameraError != null) {
                    // Fallback simulation when camera permission not yet granted or hardware absent
                    true
                } else {
                    _uiState.value.telemetry.faceDetected
                }

                if (detected) faceSeenFrames++
                if (step == 6 || step == 12) {
                    haptics.playScanTick(cfg.hapticsEnabled)
                }

                _uiState.update {
                    it.copy(
                        faceIdScanState = FaceIdScanState.Scanning(
                            faceDetected = detected,
                            progress = step.toFloat() / totalSteps
                        )
                    )
                }
                delay(stepDelay)
            }

            val passed = !_uiState.value.forceFailDemo && (faceSeenFrames >= 2 || !hasCameraPermission)
            if (passed) {
                haptics.playSuccess(cfg.hapticsEnabled)
                _uiState.update { it.copy(faceIdScanState = FaceIdScanState.Verified) }
                OverlayEventBus.emitFaceIdSuccess()
                delay((1350f / speed).roundToInt().toLong().coerceAtLeast(600L))
                _uiState.update { it.copy(faceIdScanState = FaceIdScanState.Idle) }
            } else {
                haptics.playFailShake(cfg.hapticsEnabled)
                _uiState.update { it.copy(faceIdScanState = FaceIdScanState.Failed) }
                OverlayEventBus.emitFaceIdFail()
                delay((1200f / speed).roundToInt().toLong().coerceAtLeast(550L))
                _uiState.update { it.copy(faceIdScanState = FaceIdScanState.Idle) }
            }
        }
    }

    fun triggerTouchIdSequence(alsoEmitFloatingOverlay: Boolean = true) {
        touchScanJob?.cancel()
        val cfg = config.value
        val speed = cfg.animationSpeed.coerceIn(0.4f, 2.2f)

        if (alsoEmitFloatingOverlay && cfg.floatingOverlayEnabled) {
            OverlayEventBus.emitTouchIdDemo()
        }

        touchScanJob = viewModelScope.launch {
            haptics.playTouchIdPulse(cfg.hapticsEnabled)
            val steps = 16
            val stepDelay = (50f / speed).roundToInt().toLong().coerceAtLeast(20L)
            for (i in 1..steps) {
                if (i % 4 == 0) haptics.playTouchIdPulse(cfg.hapticsEnabled)
                _uiState.update {
                    it.copy(touchIdAnimState = TouchIdAnimState.Scanning(i.toFloat() / steps))
                }
                delay(stepDelay)
            }
            haptics.playSuccess(cfg.hapticsEnabled)
            _uiState.update { it.copy(touchIdAnimState = TouchIdAnimState.Verified) }
            delay((1250f / speed).roundToInt().toLong().coerceAtLeast(550L))
            _uiState.update {
                it.copy(
                    touchIdAnimState = TouchIdAnimState.Hidden,
                    authSheetVisible = false
                )
            }
        }
    }

    fun showAuthSheet(title: String, subtitle: String) {
        _uiState.update {
            it.copy(
                authSheetVisible = true,
                authSheetTitle = title,
                authSheetSubtitle = subtitle
            )
        }
        triggerTouchIdSequence(alsoEmitFloatingOverlay = true)
    }

    fun dismissAuthSheet() {
        touchScanJob?.cancel()
        _uiState.update {
            it.copy(
                authSheetVisible = false,
                touchIdAnimState = TouchIdAnimState.Hidden
            )
        }
    }

    fun toggleForceFailDemo(enabled: Boolean) {
        _uiState.update { it.copy(forceFailDemo = enabled) }
    }

    // Face ID Fun Setup Wizard Actions
    fun startSetupScanning() {
        autoSweepJob?.cancel()
        _uiState.update {
            it.copy(
                setupStage = SetupWizardStage.SCANNING_RING,
                setupSegments = List(36) { false },
                setupAutoSweepRunning = false
            )
        }
    }

    fun runSetupAutoSweep() {
        autoSweepJob?.cancel()
        val cfg = config.value
        val speed = cfg.animationSpeed.coerceIn(0.4f, 2.2f)
        autoSweepJob = viewModelScope.launch {
            _uiState.update { it.copy(setupAutoSweepRunning = true) }
            val segments = _uiState.value.setupSegments.toMutableList()
            for (i in segments.indices) {
                if (!segments[i]) {
                    segments[i] = true
                    if (i % 3 == 0) haptics.playSegmentClick(cfg.hapticsEnabled)
                    _uiState.update { it.copy(setupSegments = segments.toList()) }
                    delay((48f / speed).roundToInt().toLong().coerceAtLeast(18L))
                }
            }
            haptics.playSuccess(cfg.hapticsEnabled)
            repository.updateFaceIdEnrolled(true)
            _uiState.update {
                it.copy(
                    setupStage = SetupWizardStage.COMPLETE,
                    setupAutoSweepRunning = false
                )
            }
        }
    }

    fun resetSetupWizard() {
        autoSweepJob?.cancel()
        _uiState.update {
            it.copy(
                setupStage = SetupWizardStage.INTRO,
                setupSegments = List(36) { false },
                setupAutoSweepRunning = false
            )
        }
    }

    // Calibration Persistence Updates
    fun updateFaceIdOffsetY(dp: Float) = viewModelScope.launch { repository.updateFaceIdOffsetY(dp) }
    fun updateFaceIdSize(dp: Float) = viewModelScope.launch { repository.updateFaceIdSize(dp) }
    fun updateTouchIdMode(mode: TouchIdSensorMode) = viewModelScope.launch { repository.updateTouchIdMode(mode) }
    fun updateTouchIdPosition(x: Float, y: Float) = viewModelScope.launch { repository.updateTouchIdPosition(x, y) }
    fun updateTouchIdSize(dp: Float) = viewModelScope.launch { repository.updateTouchIdSize(dp) }
    fun updateSideFingerprintEdge(edge: SideEdge) = viewModelScope.launch { repository.updateSideFingerprintEdge(edge) }
    fun updateSideFingerprintY(y: Float) = viewModelScope.launch { repository.updateSideFingerprintY(y) }
    fun updateSideFingerprintLength(dp: Float) = viewModelScope.launch { repository.updateSideFingerprintLength(dp) }
    fun updateAnimationSpeed(speed: Float) = viewModelScope.launch { repository.updateAnimationSpeed(speed) }
    fun updateBouncePreset(preset: BouncePreset) = viewModelScope.launch { repository.updateBouncePreset(preset) }
    fun updateMotionBlur(strength: Float) = viewModelScope.launch { repository.updateMotionBlur(strength) }
    fun updateHapticsEnabled(enabled: Boolean) = viewModelScope.launch { repository.updateHapticsEnabled(enabled) }
    fun updateThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.updateThemeMode(mode) }
    fun updateFloatingOverlayEnabled(enabled: Boolean) = viewModelScope.launch { repository.updateFloatingOverlayEnabled(enabled) }
    fun updateTouchIdAutoOnAuth(enabled: Boolean) = viewModelScope.launch { repository.updateTouchIdAutoOnAuth(enabled) }
    fun resetCalibration() = viewModelScope.launch { repository.resetCalibration() }
}
