package com.anvil.meetingindicator.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

// Radii from tokens.css (--r-sm 4px, --r-md 8px, --r-lg 14px) plus a couple
// of additional values the design uses for buttons and cards.

val RadiusSm = 4.dp
val RadiusMd = 8.dp
val RadiusLg = 14.dp
val RadiusButton = 10.dp        // mode button corners in design
val RadiusCard = 12.dp          // matrix bezel + cards

val AnvilShapes = Shapes(
    extraSmall = RoundedCornerShape(RadiusSm),
    small = RoundedCornerShape(RadiusMd),
    medium = RoundedCornerShape(RadiusButton),
    large = RoundedCornerShape(RadiusCard),
    extraLarge = RoundedCornerShape(RadiusLg),
)

@Immutable
data class AnvilExtendedShapes(
    val button: RoundedCornerShape = RoundedCornerShape(RadiusButton),
    val card: RoundedCornerShape = RoundedCornerShape(RadiusCard),
    val pill: RoundedCornerShape = RoundedCornerShape(999.dp),
)

internal val LocalAnvilShapes = staticCompositionLocalOf { AnvilExtendedShapes() }
