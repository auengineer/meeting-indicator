package com.anvil.meetingindicator.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/**
 * Home-screen widget that toggles between OFF and a configured meeting mode.
 * One widget class, two layouts:
 *
 * - **2×2 (square)** — vertical stack: header + indicator + footer.
 * - **4×1 (wide)** — horizontal: indicator + status text + ON/OFF chip.
 *
 * Layout is picked from `LocalSize.current`. State lives in
 * `PreferencesGlanceStateDefinition`; see [WidgetPrefs].
 */
class MeetingWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetRoot() }
    }
}

@Composable
private fun WidgetRoot() {
    val prefs = currentState<Preferences>()
    val state = readWidgetState(prefs)
    val size = LocalSize.current
    // Smallest dimension under ~80 dp = no room for chrome → render tiny.
    val isTiny = size.width.value < 80f && size.height.value < 80f
    val isWide = !isTiny && size.width.value > size.height.value * 1.5f

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Bg))
            .cornerRadius(if (isTiny) 14.dp else 20.dp)
            .clickable(actionRunCallback<ToggleAction>()),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isTiny -> Widget1x1Content(state)
            isWide -> Widget4x1Content(state)
            else -> Widget2x2Content(state)
        }
    }
}

// ─── 1×1 layout — pure indicator, single glyph ────────────────────────────

@Composable
private fun Widget1x1Content(state: WidgetState) {
    val accent = when (state) {
        is WidgetState.Active -> state.color.toComposeColor()
        is WidgetState.Offline -> Red
        else -> Fg3
    }
    val filled = state is WidgetState.Active
    val glyph = when (state) {
        is WidgetState.Active -> if (state.mode == "voice") "◐" else "●"
        is WidgetState.Idle -> if (state.configuredMode == "voice") "◐" else "●"
        is WidgetState.Offline -> "↻"
        WidgetState.NotConfigured -> "○"
    }
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(if (filled) accent else Color(0x14FFFFFF)))
                .cornerRadius(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                glyph,
                style = TextStyle(
                    color = ColorProvider(if (filled) Color(0xFF1A1106) else accent),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

// ─── 2×2 layout ───────────────────────────────────────────────────────────

@Composable
private fun Widget2x2Content(state: WidgetState) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
    ) {
        HeaderRow(state)
        Box(
            modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            MatrixIndicator(state, indicatorSize = 58.dp, glyphSize = 28.sp)
        }
        FooterText(state, headingSize = 14.sp)
    }
}

// ─── 4×1 layout ───────────────────────────────────────────────────────────

@Composable
private fun Widget4x1Content(state: WidgetState) {
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MatrixIndicator(state, indicatorSize = 50.dp, glyphSize = 24.sp)
        Spacer(GlanceModifier.width(14.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            StatusChip(state)
            FooterText(state, headingSize = 16.sp, showHint = false)
        }
        Spacer(GlanceModifier.width(10.dp))
        TapTile(state)
    }
}

// ─── Shared pieces ────────────────────────────────────────────────────────

@Composable
private fun HeaderRow(state: WidgetState) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "anvil",
            style = TextStyle(
                color = ColorProvider(Fg2),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        StatusChip(state)
    }
}

@Composable
private fun StatusChip(state: WidgetState) {
    val (label, color) = when (state) {
        is WidgetState.Active -> "ACTIVE" to state.color.toComposeColor()
        is WidgetState.Idle -> "IDLE" to Fg2
        is WidgetState.Offline -> "OFFLINE" to Red
        WidgetState.NotConfigured -> "TAP TO SET UP" to Fg2
    }
    Text(
        label,
        style = TextStyle(
            color = ColorProvider(color),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

@Composable
private fun MatrixIndicator(
    state: WidgetState,
    indicatorSize: androidx.compose.ui.unit.Dp,
    glyphSize: androidx.compose.ui.unit.TextUnit,
) {
    val accent = when (state) {
        is WidgetState.Active -> state.color.toComposeColor()
        is WidgetState.Idle -> Fg3
        is WidgetState.Offline -> Red
        WidgetState.NotConfigured -> Fg3
    }
    val filled = state is WidgetState.Active
    val glyph = when (state) {
        is WidgetState.Active -> if (state.mode == "voice") "◐" else "●"
        is WidgetState.Idle -> if (state.configuredMode == "voice") "◐" else "●"
        is WidgetState.Offline -> "↻"
        WidgetState.NotConfigured -> "○"
    }
    Box(
        modifier = GlanceModifier
            .size(indicatorSize)
            .background(ColorProvider(if (filled) accent else Color(0x14FFFFFF)))
            .cornerRadius(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            glyph,
            style = TextStyle(
                color = ColorProvider(if (filled) Color(0xFF1A1106) else accent),
                fontSize = glyphSize,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun FooterText(
    state: WidgetState,
    headingSize: androidx.compose.ui.unit.TextUnit,
    showHint: Boolean = true,
) {
    val (heading, hint, headingColor) = when (state) {
        is WidgetState.Active ->
            Triple("In meeting", "// tap to clear", state.color.toComposeColor())
        is WidgetState.Idle ->
            Triple("Available", "// tap → ${state.configuredMode}", Fg0)
        is WidgetState.Offline ->
            Triple("Reconnect", "// tap to retry", Fg2)
        WidgetState.NotConfigured ->
            Triple("Anvil", "// tap to configure", Fg2)
    }
    Column {
        Text(
            heading,
            style = TextStyle(
                color = ColorProvider(headingColor),
                fontSize = headingSize,
                fontWeight = FontWeight.Bold,
            ),
        )
        if (showHint) {
            Text(
                hint,
                style = TextStyle(
                    color = ColorProvider(Fg2),
                    fontSize = 10.sp,
                ),
            )
        }
    }
}

@Composable
private fun TapTile(state: WidgetState) {
    val active = state is WidgetState.Active
    val tint = when (state) {
        is WidgetState.Active -> state.color.toComposeColor()
        else -> Color(0x14FFFFFF)
    }
    val label = if (active) "OFF" else "ON"
    val labelColor = if (active) Color(0xFF1A1106) else Fg1

    Box(
        modifier = GlanceModifier
            .width(56.dp)
            .height(50.dp)
            .background(ColorProvider(tint))
            .cornerRadius(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                label,
                style = TextStyle(
                    color = ColorProvider(labelColor),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                "tap",
                style = TextStyle(
                    color = ColorProvider(if (active) Color(0xCC1A1106) else Fg2),
                    fontSize = 9.sp,
                ),
            )
        }
    }
}

// ─── Widget state model ───────────────────────────────────────────────────
internal sealed interface WidgetState {
    data object NotConfigured : WidgetState
    data class Idle(val configuredMode: String) : WidgetState
    data class Active(val mode: String, val color: String) : WidgetState
    data class Offline(val configuredMode: String) : WidgetState
}

internal fun readWidgetState(prefs: Preferences): WidgetState {
    val configured = prefs[WidgetPrefs.Configured] ?: false
    if (!configured) return WidgetState.NotConfigured
    val configuredMode = prefs[WidgetPrefs.ConfiguredMode] ?: "voice"
    val online = prefs[WidgetPrefs.Online] ?: true
    if (!online) return WidgetState.Offline(configuredMode)
    val currentMode = prefs[WidgetPrefs.CurrentMode] ?: "off"
    return when (currentMode) {
        "voice" -> WidgetState.Active(
            mode = "voice",
            color = prefs[WidgetPrefs.VoiceColor] ?: DEFAULT_VOICE_COLOR,
        )
        "video" -> WidgetState.Active(
            mode = "video",
            color = prefs[WidgetPrefs.VideoColor] ?: DEFAULT_VIDEO_COLOR,
        )
        else -> WidgetState.Idle(configuredMode)
    }
}

// ─── Constants ────────────────────────────────────────────────────────────
internal const val DEFAULT_VOICE_COLOR = "#f5b338"
internal const val DEFAULT_VIDEO_COLOR = "#ef4444"

private val Bg = Color(0xFF0D1322)
private val Fg0 = Color(0xFFF4F6FB)
private val Fg1 = Color(0xFFB6C0D6)
private val Fg2 = Color(0xFF6E7A96)
private val Fg3 = Color(0xFF4A5575)
private val Red = Color(0xFFEF4444)

internal fun String.toComposeColor(): Color = try {
    Color(this.toColorInt())
} catch (_: Exception) {
    Fg0
}
