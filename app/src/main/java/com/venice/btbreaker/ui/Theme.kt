package com.venice.btbreaker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ice = Color(0xFF7FD4FF)
val IceDim = Color(0xFF3E9BC4)
val Deep = Color(0xFF06121A)
val Panel = Color(0xFF0E1E28)
val Edge = Color(0xFF1D3644)
val Signal = Color(0xFF4BE3A2)
val Warn = Color(0xFFFFC24B)
val Danger = Color(0xFFFF5F6D)
val Text = Color(0xFFDCEAF2)
val Muted = Color(0xFF9FB6C4)

private val scheme = darkColorScheme(
    primary = Ice, onPrimary = Deep,
    primaryContainer = IceDim, onPrimaryContainer = Deep,
    secondary = Signal,
    background = Deep, onBackground = Text,
    surface = Panel, onSurface = Text,
    surfaceVariant = Edge, onSurfaceVariant = Muted,
    error = Danger, outline = Edge
)

@Composable
fun BreakerTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme, content = content)
