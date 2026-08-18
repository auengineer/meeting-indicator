package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anvil.meetingindicator.model.Mode
import com.anvil.meetingindicator.ui.theme.Anvil
import com.anvil.meetingindicator.ui.theme.AnvilTheme

/**
 * Tactile mode toggle from the design system (components.jsx ModeButton).
 * The active button fills with the mode's color at low alpha, gains a
 * matching border, and reveals an "● ACTIVE" chip. Mono caps label,
 * italic mono subtitle.
 */
@Composable
fun ModeButton(
    mode: Mode,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    voiceColor: Color = Anvil.colors.amber,
    videoColor: Color = Anvil.colors.red,
    subtitleOverride: String? = null,
) {
    val accent = when (mode) {
        Mode.Voice -> voiceColor
        Mode.Video -> videoColor
        Mode.Off -> Anvil.colors.fg2
    }
    val (label, defaultSub, glyph) = when (mode) {
        Mode.Off -> Triple("OFF", "available", "○")
        Mode.Voice -> Triple("VOICE", "audio only", "◐")
        Mode.Video -> Triple("VIDEO", "on camera", "●")
    }
    val sub = subtitleOverride ?: defaultSub

    val bg: Color = when {
        !active -> Color(0x0AFFFFFF)
        mode == Mode.Off -> Color(0x1F6E7A96)
        else -> accent.copy(alpha = 0.22f)
    }
    val borderColor: Color = if (active) accent else Color(0x14FFFFFF)
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg, shape)
            .border(if (active) 1.5.dp else 1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(PaddingValues(horizontal = 14.dp, vertical = 14.dp)),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = glyph,
                style = Anvil.type.monoCaps,
                color = if (active) accent else Anvil.colors.fg2,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = Anvil.type.monoCaps,
                color = if (active) Anvil.colors.fg0 else Anvil.colors.fg1,
            )
            if (active) {
                Spacer(Modifier.weight(1f))
                Text(
                    "● ACTIVE",
                    style = Anvil.type.monoSmall,
                    color = accent,
                )
            }
        }
        Text(
            sub,
            style = Anvil.type.monoItalic,
            color = Anvil.colors.fg2,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070B16, widthDp = 360, heightDp = 280)
@Composable
private fun PreviewModeButtons() = AnvilTheme {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ModeButton(mode = Mode.Off, active = false, onClick = {})
        ModeButton(mode = Mode.Voice, active = true, onClick = {})
        ModeButton(mode = Mode.Video, active = false, onClick = {})
    }
}
