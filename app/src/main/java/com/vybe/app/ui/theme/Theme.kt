package com.vybe.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Brand {
    val Lime = Color(0xFF9AFF36)
    val Emerald = Color(0xFF10B98A)
    val Mint = Color(0xFFEFFFF5)
    val Deep = Color(0xFF005B47)
    val Bg = Color(0xFF050706)
    val Surface = Color(0xFF14251C)
    val SurfaceLow = Color(0xFF0C1410)
    val Muted = Color(0xFF8FA89B)
}

@Composable
fun VybeTheme(amoled: Boolean, content: @Composable () -> Unit) {
    val bg = if (amoled) Color.Black else Brand.Bg
    val scheme = darkColorScheme(
        primary = Brand.Lime,
        onPrimary = Brand.Bg,
        primaryContainer = Brand.Deep,
        onPrimaryContainer = Brand.Mint,
        secondary = Brand.Emerald,
        onSecondary = Brand.Bg,
        secondaryContainer = Brand.Deep,
        onSecondaryContainer = Brand.Mint,
        tertiary = Brand.Emerald,
        background = bg,
        onBackground = Brand.Mint,
        surface = bg,
        onSurface = Brand.Mint,
        surfaceVariant = Brand.Surface,
        onSurfaceVariant = Brand.Muted,
        surfaceContainerLowest = bg,
        surfaceContainerLow = Brand.SurfaceLow,
        surfaceContainer = Brand.SurfaceLow,
        surfaceContainerHigh = Brand.Surface,
        surfaceContainerHighest = Brand.Surface,
        outline = Brand.Muted,
        outlineVariant = Brand.Deep
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
