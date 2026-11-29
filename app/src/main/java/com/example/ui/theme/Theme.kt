package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LankaKeysColorScheme = darkColorScheme(
    primary = LankaOrange,
    onPrimary = PureWhite,
    primaryContainer = KeyDarkGrey,
    onPrimaryContainer = PureWhite,
    secondary = LankaOrangePressed,
    onSecondary = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = KeyDarkGrey,
    onSurface = PureWhite,
    surfaceVariant = KeyDarkGrey,
    onSurfaceVariant = MutedSilver,
    outline = KeyBorderGrey
)

@Composable
fun LankaKeysTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LankaKeysColorScheme,
        typography = LankaKeysTypography,
        content = content
    )
}
