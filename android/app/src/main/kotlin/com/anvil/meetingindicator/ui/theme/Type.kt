package com.anvil.meetingindicator.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.anvil.meetingindicator.R

// Downloadable Google Fonts provider. Falls back to system fonts if the
// device can't reach the Google Fonts service.
private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val spaceGroteskFont = GoogleFont("Space Grotesk")
private val jetbrainsMonoFont = GoogleFont("JetBrains Mono")

private val spaceGrotesk = FontFamily(
    Font(googleFont = spaceGroteskFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = spaceGroteskFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = spaceGroteskFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = spaceGroteskFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
)

private val jetbrainsMono = FontFamily(
    Font(googleFont = jetbrainsMonoFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = jetbrainsMonoFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = jetbrainsMonoFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = jetbrainsMonoFont, fontProvider = googleFontProvider, weight = FontWeight.Normal, style = FontStyle.Italic),
    Font(googleFont = jetbrainsMonoFont, fontProvider = googleFontProvider, weight = FontWeight.Medium, style = FontStyle.Italic),
)

val Display = spaceGrotesk
val Mono = jetbrainsMono

// ── Material3 typography slots ────────────────────────────────────────────
// Mapped to Anvil-style display values so existing M3 components pick up the
// design language without us needing to override every callsite.
val AnvilTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Bold,
        fontSize = 56.sp, lineHeight = 56.sp, letterSpacing = (-1.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Bold,
        fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-1).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Bold,
        fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp, lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp, lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Display, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Mono, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, letterSpacing = 1.6.sp,
    ),
)

// ── Anvil-specific mono / utility text styles ─────────────────────────────
// These don't have a clean Material3 slot — exposed via Anvil.type.
@Immutable
data class AnvilExtendedTypography(
    /** Mono caption — `// served by FeatherS2 Neo` style. 11sp, fg-2. */
    val monoComment: TextStyle = TextStyle(
        fontFamily = Mono, fontWeight = FontWeight.Normal,
        fontSize = 11.sp, letterSpacing = 0.4.sp,
    ),
    /** Mono caps — mode button labels and category headers. 13sp, +0.12em. */
    val monoCaps: TextStyle = TextStyle(
        fontFamily = Mono, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, letterSpacing = 1.6.sp,
    ),
    /** Small mono — status chips, "● ACTIVE", "● connected". 10sp. */
    val monoSmall: TextStyle = TextStyle(
        fontFamily = Mono, fontWeight = FontWeight.Medium,
        fontSize = 10.sp, letterSpacing = 1.5.sp,
    ),
    /** Italic mono — button subtitles like "audio only". 11sp italic. */
    val monoItalic: TextStyle = TextStyle(
        fontFamily = Mono, fontWeight = FontWeight.Normal,
        fontStyle = FontStyle.Italic, fontSize = 11.sp,
    ),
    /** Metadata pill — `[anvil-meeting]` style brackets. 11sp. */
    val monoMeta: TextStyle = TextStyle(
        fontFamily = Mono, fontWeight = FontWeight.Normal,
        fontSize = 11.sp, letterSpacing = 0.2.sp,
    ),
)

internal val LocalAnvilTypography = staticCompositionLocalOf { AnvilExtendedTypography() }
