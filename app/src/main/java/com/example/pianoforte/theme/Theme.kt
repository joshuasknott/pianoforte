package com.example.pianoforte.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GeminiBlueLight,
    onPrimary = ObsidianBg,
    primaryContainer = GeminiBlue,
    onPrimaryContainer = Color.White,
    secondary = GeminiPurple,
    onSecondary = Color.White,
    tertiary = GeminiPink,
    onTertiary = Color.White,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder
)

private val LightColorScheme = lightColorScheme(
    primary = AIStudioBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F0FE), // Google soft blue highlight
    onPrimaryContainer = AIStudioBlue,
    secondary = AIStudioPurple,
    onSecondary = Color.White,
    tertiary = AIStudioPink,
    onTertiary = Color.White,
    background = AIStudioBg,
    onBackground = LightTextPrimary,
    surface = AIStudioSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = AIStudioSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = AIStudioBorder
)

@Composable
fun PianoforteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

