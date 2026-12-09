package com.example.core.designsystem

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SolexDarkColorScheme = darkColorScheme(
    primary = SolexColors.ElectricBlue,
    onPrimary = SolexColors.PureWhite,
    primaryContainer = SolexColors.ElevatedNavy,
    onPrimaryContainer = SolexColors.NeonCyan,
    secondary = SolexColors.NeonCyan,
    onSecondary = SolexColors.MidnightNavy,
    secondaryContainer = Color(0xFF0A2C47),
    onSecondaryContainer = SolexColors.NeonCyan,
    tertiary = SolexColors.Violet,
    onTertiary = SolexColors.PureWhite,
    tertiaryContainer = Color(0xFF26174F),
    onTertiaryContainer = Color(0xFFDFCEFF),
    background = SolexColors.MidnightNavy,
    onBackground = SolexColors.PureWhite,
    surface = SolexColors.DeepNavy,
    onSurface = SolexColors.PureWhite,
    surfaceVariant = SolexColors.ElevatedNavy,
    onSurfaceVariant = SolexColors.MutedGrey,
    outline = SolexColors.SurfaceBorderDark,
    outlineVariant = Color(0xFF172547),
    error = SolexColors.ErrorRed,
    onError = SolexColors.PureWhite
)

private val SolexLightColorScheme = lightColorScheme(
    primary = SolexColors.ElectricBlue,
    onPrimary = SolexColors.PureWhite,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0A2B66),
    secondary = SolexColors.LightCyan,
    onSecondary = SolexColors.PureWhite,
    secondaryContainer = Color(0xFFD1F5FF),
    onSecondaryContainer = Color(0xFF004052),
    tertiary = SolexColors.LightViolet,
    onTertiary = SolexColors.PureWhite,
    tertiaryContainer = Color(0xFFECE2FF),
    onTertiaryContainer = Color(0xFF2B0E6E),
    background = SolexColors.LightBackground,
    onBackground = SolexColors.LightTextPrimary,
    surface = SolexColors.LightSurface,
    onSurface = SolexColors.LightTextPrimary,
    surfaceVariant = SolexColors.LightSurfaceVariant,
    onSurfaceVariant = SolexColors.LightTextSecondary,
    outline = SolexColors.LightBorder,
    outlineVariant = Color(0xFFE2E8F4),
    error = SolexColors.ErrorRed,
    onError = SolexColors.PureWhite
)

val SolexShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

data class SolexExtendedColors(
    val isDark: Boolean,
    val success: Color,
    val warning: Color,
    val cyanAccent: Color,
    val violetAccent: Color,
    val cardBorder: Color,
    val glowHighlight: Color
)

val LocalSolexColors = staticCompositionLocalOf {
    SolexExtendedColors(
        isDark = true,
        success = SolexColors.SuccessGreen,
        warning = SolexColors.WarningAmber,
        cyanAccent = SolexColors.NeonCyan,
        violetAccent = SolexColors.Violet,
        cardBorder = SolexColors.SurfaceBorderDark,
        glowHighlight = SolexColors.NeonCyan.copy(alpha = 0.28f)
    )
}

@Composable
fun SolexTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SolexDarkColorScheme else SolexLightColorScheme
    val extendedColors = if (darkTheme) {
        SolexExtendedColors(
            isDark = true,
            success = SolexColors.SuccessGreen,
            warning = SolexColors.WarningAmber,
            cyanAccent = SolexColors.NeonCyan,
            violetAccent = SolexColors.Violet,
            cardBorder = SolexColors.SurfaceBorderDark,
            glowHighlight = SolexColors.NeonCyan.copy(alpha = 0.28f)
        )
    } else {
        SolexExtendedColors(
            isDark = false,
            success = Color(0xFF14A87B),
            warning = Color(0xFFD98B00),
            cyanAccent = SolexColors.LightCyan,
            violetAccent = SolexColors.LightViolet,
            cardBorder = SolexColors.LightBorder,
            glowHighlight = SolexColors.ElectricBlue.copy(alpha = 0.14f)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSolexColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SolexTypography,
            shapes = SolexShapes,
            content = content
        )
    }
}
