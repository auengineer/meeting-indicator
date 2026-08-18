package com.anvil.meetingindicator.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Anvil design tokens — direct port of design/project/tokens.css. The
// Material3 ColorScheme can only host a handful of these (background,
// surface, primary, etc.); the rest are exposed through AnvilExtendedColors
// and accessed via `Anvil.colors.ink2`-style.

// ── Surfaces ───────────────────────────────────────────────────────────────
val Ink0 = Color(0xFF070B16)   // page void
val Ink1 = Color(0xFF0D1322)   // window body
val Ink2 = Color(0xFF131A2D)   // card
val Ink3 = Color(0xFF1A2440)   // elevated card
val Ink4 = Color(0xFF243154)   // border / divider
val Ink5 = Color(0xFF2F3F6E)   // strong border / hover

// ── Foreground ─────────────────────────────────────────────────────────────
val Fg0 = Color(0xFFF4F6FB)    // primary text
val Fg1 = Color(0xFFB6C0D6)    // secondary text
val Fg2 = Color(0xFF6E7A96)    // tertiary / mono comments
val Fg3 = Color(0xFF4A5575)    // disabled / dim

// ── Accent ─────────────────────────────────────────────────────────────────
val Blue = Color(0xFF3A6DF0)
val Blue2 = Color(0xFF5D89FF)
val BlueSoft = Color(0x243A6DF0)  // rgba(58, 109, 240, 0.14)

// ── Status / mode colors ───────────────────────────────────────────────────
val Amber = Color(0xFFF5B338)       // VOICE mode default
val AmberGlow = Color(0x8CF5B338)   // rgba(245, 179, 56, 0.55)
val Red = Color(0xFFEF4444)         // VIDEO mode default
val RedGlow = Color(0x8CEF4444)     // rgba(239, 68, 68, 0.55)
val Green = Color(0xFF5FB878)       // online
val Rose = Color(0xFFF43F5E)
val Violet = Color(0xFFA78BFA)

// ── Extended color slot ───────────────────────────────────────────────────
// Bundles every token the Anvil design system uses. Material3's ColorScheme
// alone can't carry these because it has a fixed slot list, so we expose
// them through a CompositionLocal and access via `Anvil.colors.<name>`.
@Immutable
data class AnvilExtendedColors(
    val ink0: Color,
    val ink1: Color,
    val ink2: Color,
    val ink3: Color,
    val ink4: Color,
    val ink5: Color,
    val fg0: Color,
    val fg1: Color,
    val fg2: Color,
    val fg3: Color,
    val blue: Color,
    val blue2: Color,
    val blueSoft: Color,
    val amber: Color,
    val amberGlow: Color,
    val red: Color,
    val redGlow: Color,
    val green: Color,
    val rose: Color,
    val violet: Color,
)

val AnvilDarkExtendedColors = AnvilExtendedColors(
    ink0 = Ink0, ink1 = Ink1, ink2 = Ink2, ink3 = Ink3, ink4 = Ink4, ink5 = Ink5,
    fg0 = Fg0, fg1 = Fg1, fg2 = Fg2, fg3 = Fg3,
    blue = Blue, blue2 = Blue2, blueSoft = BlueSoft,
    amber = Amber, amberGlow = AmberGlow,
    red = Red, redGlow = RedGlow,
    green = Green, rose = Rose, violet = Violet,
)

internal val LocalAnvilColors = staticCompositionLocalOf<AnvilExtendedColors> {
    error("AnvilExtendedColors not provided — wrap content in AnvilTheme { ... }")
}
