package com.brixis.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

@Composable
fun BrixisTheme(
    palette: BrixisPalette = BrixisPalettes.ClassicMidnight,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = BrixisBackground,
            secondary = palette.reviveAccent,
            onSecondary = BrixisBackground,
            tertiary = palette.lineClearHighlight,
            onTertiary = BrixisBackground,
            background = palette.background,
            onBackground = BrixisOnBackground,
            surface = palette.surface,
            onSurface = BrixisOnSurface,
            surfaceVariant = BrixisSurfaceVariant,
            onSurfaceVariant = BrixisOnSurfaceMuted,
            outline = BrixisOutline,
            error = BrixisError,
            onError = BrixisBackground,
        )
    }

    CompositionLocalProvider(LocalBrixisPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BrixisTypography,
            content = content,
        )
    }
}
