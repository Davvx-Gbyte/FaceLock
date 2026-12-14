package com.example.data

enum class BouncePreset(val label: String, val dampingRatio: Float, val stiffness: Float) {
    CRISP("Crisp", 0.78f, 520f),
    BOUNCY("Bouncy", 0.52f, 380f),
    ELASTIC("Elastic", 0.38f, 300f)
}

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("White"),
    DARK("Charcoal")
}

enum class TouchIdSensorMode(val label: String) {
    UNDER_DISPLAY("Under-Display"),
    SIDE_BUTTON("Side Button")
}

enum class SideEdge(val label: String) {
    RIGHT("Right"),
    LEFT("Left")
}

data class CalibrationConfig(
    val faceIdOffsetYDp: Float = 8f,
    val faceIdSizeDp: Float = 76f,
    val touchIdMode: TouchIdSensorMode = TouchIdSensorMode.UNDER_DISPLAY,
    val touchIdXFraction: Float = 0.50f,
    val touchIdYFraction: Float = 0.78f,
    val touchIdSizeDp: Float = 88f,
    val sideFingerprintEdge: SideEdge = SideEdge.RIGHT,
    val sideFingerprintYFraction: Float = 0.36f,
    val sideFingerprintLengthDp: Float = 96f,
    val animationSpeed: Float = 1.0f,
    val bouncePreset: BouncePreset = BouncePreset.BOUNCY,
    val motionBlurStrength: Float = 0.65f,
    val hapticsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val floatingOverlayEnabled: Boolean = false,
    val touchIdAutoOnAuth: Boolean = true,
    val faceIdEnrolled: Boolean = false
)
