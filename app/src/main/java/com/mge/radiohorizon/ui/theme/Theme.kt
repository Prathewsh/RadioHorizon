package com.mge.radiohorizon.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ColorPrimary,
    onPrimary = Color(0xFF000000),
    primaryContainer = ColorPrimarySubtle,
    onPrimaryContainer = ColorPrimary,
    secondary = RadioGardenGreen,
    onSecondary = Color(0xFF000000),
    secondaryContainer = ColorSurface2,
    onSecondaryContainer = ColorText,
    background = ColorBg,
    onBackground = ColorText,
    surface = ColorSurface,
    onSurface = ColorText,
    surfaceVariant = ColorSurface2,
    onSurfaceVariant = ColorTextMuted,
    outline = ColorDivider,
    error = ColorError,
    onError = Color(0xFF000000)
)

@Composable
fun RadioHorizonTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = ColorBg.toArgb()
            window.navigationBarColor = ColorBg.toArgb()
            window.setBackgroundDrawableResource(android.R.color.transparent)
            view.rootView.setBackgroundColor(ColorBg.toArgb())
            val insetsController = WindowCompat.getInsetsController(window, view)
            
            // Set to false for Dark Mode icons (white icons on dark bar)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}