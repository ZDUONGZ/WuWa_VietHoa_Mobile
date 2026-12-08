package com.wuwa.viethoa.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryMint,
    onPrimary = OnPrimaryMint,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = PrimaryMint,
    secondary = PrimaryGold,
    onSecondary = OnPrimaryMint,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = PrimaryGold,
    tertiary = AccentCyan,
    onTertiary = OnPrimaryMint,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = SheetSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    outlineVariant = OutlineSubtle,
    error = DangerText,
    onError = DarkBackground,
    errorContainer = DangerSurface,
    onErrorContainer = DangerText
)

@Composable
fun WuWaVietHoaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = WuWaTypography,
        content = content
    )
}
