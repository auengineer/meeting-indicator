package com.anvil.meetingindicator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

// Material3 ColorScheme — what M3 components consume by default. The
// remaining Anvil tokens live in AnvilExtendedColors, accessed via
// `Anvil.colors.<name>`.
private val AnvilDarkColorScheme = darkColorScheme(
    background = Ink0,
    surface = Ink1,
    surfaceVariant = Ink2,
    surfaceContainer = Ink2,
    surfaceContainerHigh = Ink3,
    onBackground = Fg0,
    onSurface = Fg0,
    onSurfaceVariant = Fg1,
    primary = Blue,
    onPrimary = Fg0,
    secondary = Blue2,
    onSecondary = Fg0,
    tertiary = Amber,
    error = Red,
    outline = Ink4,
    outlineVariant = Ink3,
)

@Composable
fun AnvilTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAnvilColors provides AnvilDarkExtendedColors,
        LocalAnvilTypography provides AnvilExtendedTypography(),
        LocalAnvilShapes provides AnvilExtendedShapes(),
    ) {
        MaterialTheme(
            colorScheme = AnvilDarkColorScheme,
            typography = AnvilTypography,
            shapes = AnvilShapes,
            content = content,
        )
    }
}

/**
 * Anvil-specific design tokens that don't fit Material3's slot list.
 * Usage: `Anvil.colors.ink2`, `Anvil.type.monoCaps`, `Anvil.shapes.card`.
 */
object Anvil {
    val colors: AnvilExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalAnvilColors.current

    val type: AnvilExtendedTypography
        @Composable @ReadOnlyComposable
        get() = LocalAnvilTypography.current

    val shapes: AnvilExtendedShapes
        @Composable @ReadOnlyComposable
        get() = LocalAnvilShapes.current
}
