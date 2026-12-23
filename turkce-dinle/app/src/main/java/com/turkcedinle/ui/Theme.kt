package com.turkcedinle.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF00807F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFEDEA),
    onPrimaryContainer = Color(0xFF00302F),
    secondaryContainer = Color(0xFFBFEDEA),
    onSecondaryContainer = Color(0xFF00302F),
    background = Color(0xFFF3FAF9),
    onBackground = Color(0xFF0E1F1E),
    surface = Color(0xFFF3FAF9),
    onSurface = Color(0xFF0E1F1E),
    surfaceVariant = Color(0xFFDDEDEB),
    onSurfaceVariant = Color(0xFF3B4F4D),
    surfaceContainer = Color.White,
    surfaceContainerHighest = Color(0xFFDDEDEB),
    outline = Color(0xFF6B807E),
    outlineVariant = Color(0xFFC4D6D4),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFCE1DE),
    onErrorContainer = Color(0xFF4A0D09),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF4FD8D3),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504E),
    onPrimaryContainer = Color(0xFFBFEDEA),
    secondaryContainer = Color(0xFF00504E),
    onSecondaryContainer = Color(0xFFBFEDEA),
    background = Color(0xFF071716),
    onBackground = Color(0xFFDDEDEB),
    surface = Color(0xFF071716),
    onSurface = Color(0xFFDDEDEB),
    surfaceVariant = Color(0xFF1D3331),
    onSurfaceVariant = Color(0xFFABC1BE),
    surfaceContainer = Color(0xFF102624),
    surfaceContainerHighest = Color(0xFF1D3331),
    outline = Color(0xFF7F9693),
    outlineVariant = Color(0xFF2C4442),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF5C1712),
    onErrorContainer = Color(0xFFFFDAD5),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
