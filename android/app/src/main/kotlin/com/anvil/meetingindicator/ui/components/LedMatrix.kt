package com.anvil.meetingindicator.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.anvil.meetingindicator.model.Mode
import com.anvil.meetingindicator.ui.theme.Anvil
import com.anvil.meetingindicator.ui.theme.AnvilTheme

/**
 * 5×5 NeoPixel matrix preview — the hero element across home screen,
 * settings, and (statically rendered) the widget. Port of the
 * components.jsx LedMatrix.
 *
 * - OFF / offline: every cell shows a dim off-dot only.
 * - VOICE: every cell additionally renders the voice color with glow.
 * - VIDEO: same as VOICE but pulsing — opacity 1 → 0.18 → 1 over [blinkRate]
 *   seconds, matching the firmware's cosine curve.
 * - `offline = true`: suppresses lit pixels and overlays a "NO SIGNAL" label.
 */
@Composable
fun LedMatrix(
    mode: Mode,
    modifier: Modifier = Modifier,
    voiceColor: Color = Anvil.colors.amber,
    videoColor: Color = Anvil.colors.red,
    blinkRate: Float = 1.2f,
    offline: Boolean = false,
    size: Dp = 180.dp,
) {
    val lit = !offline && (mode == Mode.Voice || mode == Mode.Video)
    val litColor = if (mode == Mode.Voice) voiceColor else videoColor

    // Pulse animation. RepeatMode.Reverse means one half-cycle per [tween]
    // duration; full bright-dim-bright cycle = 2 × tween = [blinkRate] seconds.
    val transition = rememberInfiniteTransition(label = "led-pulse")
    val pulsePhase by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (blinkRate * 500).toInt().coerceAtLeast(150),
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "led-pulse-phase",
    )
    // Map phase [0..1] -> [VIDEO_PULSE_MIN..1] so the dim trough matches
    // protocol.md / firmware/matrix.py.
    val opacity = when {
        !lit -> 0f
        mode == Mode.Video -> VIDEO_PULSE_MIN + (1f - VIDEO_PULSE_MIN) * pulsePhase
        else -> 1f
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A0F1D), Color(0xFF050810)),
                ),
            )
            .padding(size * BEZEL_PADDING_RATIO),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellSize = this.size.width / 5f
            val dotRadius = cellSize * 0.26f
            val offDotRadius = cellSize * 0.14f

            for (row in 0 until 5) {
                for (col in 0 until 5) {
                    val cx = cellSize * col + cellSize / 2f
                    val cy = cellSize * row + cellSize / 2f
                    val center = Offset(cx, cy)

                    // Always-on dim "off" indicator so the matrix reads as
                    // a 5x5 grid even when dark.
                    drawCircle(
                        color = OFF_DOT_COLOR,
                        radius = offDotRadius,
                        center = center,
                    )

                    if (opacity > 0f) {
                        // Outer glow halo
                        drawCircle(
                            color = litColor.copy(alpha = 0.45f * opacity),
                            radius = dotRadius * 1.9f,
                            center = center,
                        )
                        // Inner soft glow
                        drawCircle(
                            color = litColor.copy(alpha = 0.6f * opacity),
                            radius = dotRadius * 1.25f,
                            center = center,
                        )
                        // LED body — radial gradient: white core → lit color
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, litColor),
                                center = Offset(
                                    cx - dotRadius * 0.25f,
                                    cy - dotRadius * 0.25f,
                                ),
                                radius = dotRadius * 1.1f,
                            ),
                            radius = dotRadius,
                            center = center,
                            alpha = opacity,
                        )
                    }
                }
            }
        }

        if (offline) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "NO SIGNAL",
                    style = Anvil.type.monoSmall,
                    color = Anvil.colors.fg3,
                )
            }
        }
    }
}

/** Smaller variant for lists, spec sheets, and the widget. */
@Composable
fun LedMatrixMini(
    mode: Mode,
    modifier: Modifier = Modifier,
    voiceColor: Color = Anvil.colors.amber,
    videoColor: Color = Anvil.colors.red,
    blinkRate: Float = 1.2f,
    offline: Boolean = false,
    size: Dp = 36.dp,
) = LedMatrix(
    mode = mode,
    modifier = modifier,
    voiceColor = voiceColor,
    videoColor = videoColor,
    blinkRate = blinkRate,
    offline = offline,
    size = size,
)

// ── Visual constants matching firmware/matrix.py and tokens.css ───────────
private const val VIDEO_PULSE_MIN = 0.18f
private const val BEZEL_PADDING_RATIO = 0.04f
private val OFF_DOT_COLOR = Color(0x0AFFFFFF)

// ── Previews ──────────────────────────────────────────────────────────────

@Preview(name = "OFF",   showBackground = true, backgroundColor = 0xFF070B16, widthDp = 220, heightDp = 220)
@Composable
private fun PreviewOff() = AnvilTheme {
    Box(Modifier.padding(20.dp)) { LedMatrix(mode = Mode.Off) }
}

@Preview(name = "VOICE", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 220, heightDp = 220)
@Composable
private fun PreviewVoice() = AnvilTheme {
    Box(Modifier.padding(20.dp)) { LedMatrix(mode = Mode.Voice) }
}

@Preview(name = "VIDEO", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 220, heightDp = 220)
@Composable
private fun PreviewVideo() = AnvilTheme {
    Box(Modifier.padding(20.dp)) { LedMatrix(mode = Mode.Video) }
}

@Preview(name = "Offline", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 220, heightDp = 220)
@Composable
private fun PreviewOffline() = AnvilTheme {
    Box(Modifier.padding(20.dp)) { LedMatrix(mode = Mode.Voice, offline = true) }
}

@Preview(name = "Mini · off + voice + video", showBackground = true, backgroundColor = 0xFF070B16, widthDp = 220, heightDp = 80)
@Composable
private fun PreviewMini() = AnvilTheme {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        LedMatrixMini(mode = Mode.Off)
        LedMatrixMini(mode = Mode.Voice)
        LedMatrixMini(mode = Mode.Video)
    }
}
