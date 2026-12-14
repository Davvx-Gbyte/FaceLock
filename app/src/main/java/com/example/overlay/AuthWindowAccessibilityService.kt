package com.example.overlay

import android.accessibilityservice.AccessibilityService
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AuthWindowAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastTriggerMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString().orEmpty()
        val cls = event.className?.toString().orEmpty()

        val looksLikeAuthPrompt = (
            cls.contains("Biometric", ignoreCase = true) ||
                cls.contains("Fingerprint", ignoreCase = true) ||
                cls.contains("Credential", ignoreCase = true) ||
                cls.contains("AuthDialog", ignoreCase = true) ||
                cls.contains("ConfirmDeviceCredential", ignoreCase = true)
            ) && (
            pkg.contains("systemui", ignoreCase = true) ||
                pkg.contains("android", ignoreCase = true) ||
                pkg.contains("gms", ignoreCase = true) ||
                pkg.contains("settings", ignoreCase = true)
            )

        if (!looksLikeAuthPrompt) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 1_800L) return
        lastTriggerMs = now

        serviceScope.launch {
            val config = SettingsRepository(this@AuthWindowAccessibilityService).configFlow.first()
            if (config.touchIdAutoOnAuth && Settings.canDrawOverlays(this@AuthWindowAccessibilityService)) {
                OverlayForegroundService.startOrUpdate(this@AuthWindowAccessibilityService)
                OverlayEventBus.emitTouchIdDemo()
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
