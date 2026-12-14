package com.elfali.cekim.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Kahve = Color(0xFF6B3F27)
val KahveAcik = Color(0xFFB9825F)
val Krem = Color(0xFFF7F2EC)
val Yesil = Color(0xFF2E8B57)
val Amber = Color(0xFFE0A100)
val Kirmizi = Color(0xFFC0392B)

private val colors = lightColorScheme(
    primary = Kahve,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF0DDCF),
    onPrimaryContainer = Color(0xFF3A1F10),
    secondary = KahveAcik,
    background = Krem,
    surface = Krem,
    surfaceVariant = Color(0xFFEDE3DA),
    error = Kirmizi,
)

@Composable
fun ElCekimTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
