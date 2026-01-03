package com.example.mycalc.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = DarkButtonsContainer,
    secondary = DarkOperatorBackground,
    tertiary = DarkEquals,
    background = DarkBackground,
    surface = DarkNumberButton,
    onPrimary = DarkOn,
    onSecondary = DarkOn,
    onBackground = DarkOn,
    onSurface = DarkOn,
)

private val LightColorScheme = lightColorScheme(
    primary = LightButtonsContainer,
    secondary = LightOperatorBackground,
    tertiary = LightEquals,
    background = LightBackground,
    surface = LightNumberButton,
    onPrimary = LightOn,
    onSecondary = LightOn,
    onBackground = LightOn,
    onSurface = LightOn,
)

@Composable
fun MyCalcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
