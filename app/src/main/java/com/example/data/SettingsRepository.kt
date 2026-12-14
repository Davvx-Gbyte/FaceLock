package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.calibrationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "facelock_calibration"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val FACE_ID_OFFSET_Y = floatPreferencesKey("face_id_offset_y")
        val FACE_ID_SIZE = floatPreferencesKey("face_id_size")
        val TOUCH_ID_MODE = stringPreferencesKey("touch_id_mode")
        val TOUCH_ID_X = floatPreferencesKey("touch_id_x")
        val TOUCH_ID_Y = floatPreferencesKey("touch_id_y")
        val TOUCH_ID_SIZE = floatPreferencesKey("touch_id_size")
        val SIDE_EDGE = stringPreferencesKey("side_edge")
        val SIDE_Y_FRACTION = floatPreferencesKey("side_y_fraction")
        val SIDE_LENGTH_DP = floatPreferencesKey("side_length_dp")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val BOUNCE_PRESET = stringPreferencesKey("bounce_preset")
        val MOTION_BLUR = floatPreferencesKey("motion_blur")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FLOATING_OVERLAY_ENABLED = booleanPreferencesKey("floating_overlay_enabled")
        val TOUCH_ID_AUTO_ON_AUTH = booleanPreferencesKey("touch_id_auto_on_auth")
        val FACE_ID_ENROLLED = booleanPreferencesKey("face_id_enrolled")
    }

    val configFlow: Flow<CalibrationConfig> = context.calibrationDataStore.data.map { prefs ->
        val bounceName = prefs[Keys.BOUNCE_PRESET]
        val themeName = prefs[Keys.THEME_MODE]
        val touchModeName = prefs[Keys.TOUCH_ID_MODE]
        val sideEdgeName = prefs[Keys.SIDE_EDGE]
        CalibrationConfig(
            faceIdOffsetYDp = prefs[Keys.FACE_ID_OFFSET_Y] ?: 8f,
            faceIdSizeDp = prefs[Keys.FACE_ID_SIZE] ?: 76f,
            touchIdMode = TouchIdSensorMode.entries.firstOrNull { it.name == touchModeName }
                ?: TouchIdSensorMode.UNDER_DISPLAY,
            touchIdXFraction = prefs[Keys.TOUCH_ID_X] ?: 0.50f,
            touchIdYFraction = prefs[Keys.TOUCH_ID_Y] ?: 0.78f,
            touchIdSizeDp = prefs[Keys.TOUCH_ID_SIZE] ?: 88f,
            sideFingerprintEdge = SideEdge.entries.firstOrNull { it.name == sideEdgeName }
                ?: SideEdge.RIGHT,
            sideFingerprintYFraction = prefs[Keys.SIDE_Y_FRACTION] ?: 0.36f,
            sideFingerprintLengthDp = prefs[Keys.SIDE_LENGTH_DP] ?: 96f,
            animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: 1.0f,
            bouncePreset = BouncePreset.entries.firstOrNull { it.name == bounceName }
                ?: BouncePreset.BOUNCY,
            motionBlurStrength = prefs[Keys.MOTION_BLUR] ?: 0.65f,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName }
                ?: ThemeMode.SYSTEM,
            floatingOverlayEnabled = prefs[Keys.FLOATING_OVERLAY_ENABLED] ?: false,
            touchIdAutoOnAuth = prefs[Keys.TOUCH_ID_AUTO_ON_AUTH] ?: true,
            faceIdEnrolled = prefs[Keys.FACE_ID_ENROLLED] ?: false
        )
    }

    suspend fun updateFaceIdOffsetY(dp: Float) {
        context.calibrationDataStore.edit { it[Keys.FACE_ID_OFFSET_Y] = dp.coerceIn(0f, 56f) }
    }

    suspend fun updateFaceIdSize(dp: Float) {
        context.calibrationDataStore.edit { it[Keys.FACE_ID_SIZE] = dp.coerceIn(56f, 128f) }
    }

    suspend fun updateTouchIdMode(mode: TouchIdSensorMode) {
        context.calibrationDataStore.edit { it[Keys.TOUCH_ID_MODE] = mode.name }
    }

    suspend fun updateTouchIdPosition(xFraction: Float, yFraction: Float) {
        context.calibrationDataStore.edit {
            it[Keys.TOUCH_ID_X] = xFraction.coerceIn(0.08f, 0.92f)
            it[Keys.TOUCH_ID_Y] = yFraction.coerceIn(0.15f, 0.93f)
        }
    }

    suspend fun updateTouchIdSize(dp: Float) {
        context.calibrationDataStore.edit { it[Keys.TOUCH_ID_SIZE] = dp.coerceIn(52f, 144f) }
    }

    suspend fun updateSideFingerprintEdge(edge: SideEdge) {
        context.calibrationDataStore.edit { it[Keys.SIDE_EDGE] = edge.name }
    }

    suspend fun updateSideFingerprintY(yFraction: Float) {
        context.calibrationDataStore.edit { it[Keys.SIDE_Y_FRACTION] = yFraction.coerceIn(0.14f, 0.86f) }
    }

    suspend fun updateSideFingerprintLength(dp: Float) {
        context.calibrationDataStore.edit { it[Keys.SIDE_LENGTH_DP] = dp.coerceIn(56f, 144f) }
    }

    suspend fun updateAnimationSpeed(speed: Float) {
        context.calibrationDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.coerceIn(0.4f, 2.2f) }
    }

    suspend fun updateBouncePreset(preset: BouncePreset) {
        context.calibrationDataStore.edit { it[Keys.BOUNCE_PRESET] = preset.name }
    }

    suspend fun updateMotionBlur(strength: Float) {
        context.calibrationDataStore.edit { it[Keys.MOTION_BLUR] = strength.coerceIn(0f, 1f) }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.calibrationDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.calibrationDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateFloatingOverlayEnabled(enabled: Boolean) {
        context.calibrationDataStore.edit { it[Keys.FLOATING_OVERLAY_ENABLED] = enabled }
    }

    suspend fun updateTouchIdAutoOnAuth(enabled: Boolean) {
        context.calibrationDataStore.edit { it[Keys.TOUCH_ID_AUTO_ON_AUTH] = enabled }
    }

    suspend fun resetCalibration() {
        context.calibrationDataStore.edit { prefs ->
            prefs[Keys.FACE_ID_OFFSET_Y] = 8f
            prefs[Keys.FACE_ID_SIZE] = 76f
            prefs[Keys.TOUCH_ID_MODE] = TouchIdSensorMode.UNDER_DISPLAY.name
            prefs[Keys.TOUCH_ID_X] = 0.50f
            prefs[Keys.TOUCH_ID_Y] = 0.78f
            prefs[Keys.TOUCH_ID_SIZE] = 88f
            prefs[Keys.SIDE_EDGE] = SideEdge.RIGHT.name
            prefs[Keys.SIDE_Y_FRACTION] = 0.36f
            prefs[Keys.SIDE_LENGTH_DP] = 96f
            prefs[Keys.ANIMATION_SPEED] = 1.0f
            prefs[Keys.BOUNCE_PRESET] = BouncePreset.BOUNCY.name
            prefs[Keys.MOTION_BLUR] = 0.65f
            prefs[Keys.HAPTICS_ENABLED] = true
        }
    }

    suspend fun updateFaceIdEnrolled(enrolled: Boolean) {
        context.calibrationDataStore.edit { it[Keys.FACE_ID_ENROLLED] = enrolled }
    }
}
