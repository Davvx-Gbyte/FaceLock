package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.CalibrationConfig
import com.example.data.SettingsRepository
import com.example.data.SideEdge
import com.example.data.TouchIdSensorMode
import com.example.haptics.BiometricHaptics
import com.example.ui.components.FaceIdCutoutBlock
import com.example.ui.components.FaceIdScanState
import com.example.ui.components.SideFingerprintPill
import com.example.ui.components.TouchIdAnimState
import com.example.ui.components.TouchIdPulseBlock
import com.example.ui.theme.FaceLockTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class OverlayForegroundService : LifecycleService(), SavedStateRegistryOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var haptics: BiometricHaptics

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        settingsRepository = SettingsRepository(this)
        haptics = BiometricHaptics(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        startForegroundNotification()

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        attachOverlayView()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.overlay_notification_title))
            .setContentText(getString(R.string.overlay_notification_body))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attachOverlayView() {
        val statusBarHeightPx = getStatusBarHeightPx()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OverlayForegroundService)
            setViewTreeSavedStateRegistryOwner(this@OverlayForegroundService)
            setContent {
                val config by settingsRepository.configFlow.collectAsStateWithLifecycle(
                    initialValue = CalibrationConfig()
                )
                var faceState by remember { mutableStateOf<FaceIdScanState>(FaceIdScanState.Idle) }
                var touchState by remember { mutableStateOf<TouchIdAnimState>(TouchIdAnimState.Hidden) }

                LaunchedEffect(Unit) {
                    OverlayEventBus.commands.collect { cmd ->
                        val speed = config.animationSpeed.coerceIn(0.4f, 2.2f)
                        when (cmd) {
                            OverlayCommand.TriggerFaceIdSuccess -> {
                                lifecycleScope.launch {
                                    faceState = FaceIdScanState.Scanning(faceDetected = true, progress = 0.2f)
                                    haptics.playScanTick(config.hapticsEnabled)
                                    delay((650f / speed).roundToInt().toLong().coerceAtLeast(250L))
                                    faceState = FaceIdScanState.Verified
                                    haptics.playSuccess(config.hapticsEnabled)
                                    delay((1200f / speed).roundToInt().toLong().coerceAtLeast(500L))
                                    faceState = FaceIdScanState.Idle
                                }
                            }

                            OverlayCommand.TriggerFaceIdFail -> {
                                lifecycleScope.launch {
                                    faceState = FaceIdScanState.Scanning(faceDetected = false, progress = 0.2f)
                                    haptics.playScanTick(config.hapticsEnabled)
                                    delay((650f / speed).roundToInt().toLong().coerceAtLeast(250L))
                                    faceState = FaceIdScanState.Failed
                                    haptics.playFailShake(config.hapticsEnabled)
                                    delay((1150f / speed).roundToInt().toLong().coerceAtLeast(500L))
                                    faceState = FaceIdScanState.Idle
                                }
                            }

                            OverlayCommand.TriggerTouchId -> {
                                lifecycleScope.launch {
                                    val steps = 12
                                    val stepDelay = (55f / speed).roundToInt().toLong().coerceAtLeast(22L)
                                    for (i in 1..steps) {
                                        if (i % 4 == 0) haptics.playTouchIdPulse(config.hapticsEnabled)
                                        touchState = TouchIdAnimState.Scanning(i.toFloat() / steps)
                                        delay(stepDelay)
                                    }
                                    touchState = TouchIdAnimState.Verified
                                    haptics.playSuccess(config.hapticsEnabled)
                                    delay((1150f / speed).roundToInt().toLong().coerceAtLeast(500L))
                                    touchState = TouchIdAnimState.Hidden
                                }
                            }
                        }
                    }
                }

                FaceLockTheme(themeMode = config.themeMode) {
                    val density = LocalDensity.current
                    val topBaseDp = with(density) { statusBarHeightPx.toDp() }
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val widthPx = with(density) { maxWidth.toPx() }
                        val heightPx = with(density) { maxHeight.toPx() }

                        // Face ID Cutout Block below camera dot
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = topBaseDp + config.faceIdOffsetYDp.dp)
                        ) {
                            FaceIdCutoutBlock(
                                scanState = faceState,
                                config = config,
                                alwaysShowDormant = false
                            )
                        }

                        // Touch ID Overlay at configured position/mode (Under-Display OR Side Button)
                        if (config.touchIdMode == TouchIdSensorMode.SIDE_BUTTON) {
                            val pillLenPx = with(density) { config.sideFingerprintLengthDp.dp.toPx() }
                            val sideY = ((heightPx * config.sideFingerprintYFraction) - pillLenPx / 2f)
                                .roundToInt()
                                .coerceIn(0, (heightPx - pillLenPx).roundToInt().coerceAtLeast(0))
                            val isRight = config.sideFingerprintEdge == SideEdge.RIGHT
                            Box(
                                modifier = Modifier
                                    .align(if (isRight) Alignment.TopEnd else Alignment.TopStart)
                                    .padding(horizontal = 8.dp)
                                    .offset { IntOffset(0, sideY) }
                            ) {
                                SideFingerprintPill(
                                    animState = touchState,
                                    config = config,
                                    isOverlay = true
                                )
                            }
                        } else {
                            val blockPx = with(density) { config.touchIdSizeDp.dp.toPx() }
                            val posX = ((widthPx * config.touchIdXFraction) - blockPx / 2f)
                                .roundToInt()
                                .coerceIn(0, (widthPx - blockPx).roundToInt().coerceAtLeast(0))
                            val posY = ((heightPx * config.touchIdYFraction) - blockPx / 2f)
                                .roundToInt()
                                .coerceIn(0, (heightPx - blockPx).roundToInt().coerceAtLeast(0))

                            Box(modifier = Modifier.offset { IntOffset(posX, posY) }) {
                                TouchIdPulseBlock(
                                    animState = touchState,
                                    config = config,
                                    showLabel = true
                                )
                            }
                        }
                    }
                }
            }
        }

        overlayView = composeView
        windowManager.addView(composeView, params)
    }

    private fun getStatusBarHeightPx(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 72
    }

    override fun onDestroy() {
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "facelock_overlay_channel"
        private const val NOTIFICATION_ID = 4102

        fun startOrUpdate(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, OverlayForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayForegroundService::class.java))
        }
    }
}
