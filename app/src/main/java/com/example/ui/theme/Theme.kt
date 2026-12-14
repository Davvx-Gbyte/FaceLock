package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class FaceLockSemanticColors(
    val blockSurface: Color,
    val onBlockSurface: Color,
    val verifiedGreen: Color,
    val appleBlue: Color,
    val hairlineBorder: Color,
    val subtleText: Color,
    val cardSurface: Color,
    val isDark: Boolean
)

val LocalFaceLockColors = staticCompositionLocalOf {
    FaceLockSemanticColors(
        blockSurface = PureBlack,
        onBlockSurface = PureWhite,
        verifiedGreen = AppleGreenLight,
        appleBlue = AppleBlue,
        hairlineBorder = PureBlack.copy(alpha = 0.12f),
        subtleText = PureBlack.copy(alpha = 0.60f),
        cardSurface = PureWhite,
        isDark = false
    )
}

private val FaceLockLightColorScheme = lightColorScheme(
    primary = AppleBlue,
    onPrimary = PureWhite,
    primaryContainer = AppleBlue.copy(alpha = 0.12f),
    onPrimaryContainer = AppleBlue,
    secondary = AppleGreenLight,
    onSecondary = PureWhite,
    tertiary = PureBlack,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = PureBlack,
    surface = PureWhite,
    onSurface = PureBlack,
    surfaceVariant = PureBlack.copy(alpha = 0.05f),
    onSurfaceVariant = PureBlack.copy(alpha = 0.65f),
    outline = PureBlack.copy(alpha = 0.14f),
    outlineVariant = PureBlack.copy(alpha = 0.08f)
)

private val FaceLockDarkColorScheme = darkColorScheme(
    primary = AppleBlue,
    onPrimary = PureWhite,
    primaryContainer = AppleBlue.copy(alpha = 0.22f),
    onPrimaryContainer = PureWhite,
    secondary = AppleGreenDark,
    onSecondary = PureBlack,
    tertiary = PureWhite,
    onTertiary = PureBlack,
    background = CharcoalBackground,
    onBackground = PureWhite,
    surface = PureBlack,
    onSurface = PureWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = PureWhite.copy(alpha = 0.68f),
    outline = PureWhite.copy(alpha = 0.16f),
    outlineVariant = PureWhite.copy(alpha = 0.10f)
)

private val FaceLockShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FaceLockTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) FaceLockDarkColorScheme else FaceLockLightColorScheme
    val semanticColors = if (useDark) {
        FaceLockSemanticColors(
            blockSurface = PureBlack,
            onBlockSurface = PureWhite,
            verifiedGreen = AppleGreenDark,
            appleBlue = AppleBlue,
            hairlineBorder = PureWhite.copy(alpha = 0.14f),
            subtleText = PureWhite.copy(alpha = 0.65f),
            cardSurface = PureBlack,
            isDark = true
        )
    } else {
        FaceLockSemanticColors(
            blockSurface = PureBlack,
            onBlockSurface = PureWhite,
            verifiedGreen = AppleGreenLight,
            appleBlue = AppleBlue,
            hairlineBorder = PureBlack.copy(alpha = 0.12f),
            subtleText = PureBlack.copy(alpha = 0.60f),
            cardSurface = PureWhite,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalFaceLockColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = FaceLockShapes,
            content = content
        )
    }
}
