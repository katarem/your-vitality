package com.katarem.yourvitality.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VitalityGreen = Color(0xFF2E7D32)
private val VitalityGreenLight = Color(0xFF81C784)
private val VitalityOrange = Color(0xFFEF6C00)

private val LightColors =
    lightColorScheme(
        primary = VitalityGreen,
        secondary = VitalityOrange,
    )

private val DarkColors =
    darkColorScheme(
        primary = VitalityGreenLight,
        secondary = VitalityOrange,
    )

@Composable
fun YourVitalityTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
