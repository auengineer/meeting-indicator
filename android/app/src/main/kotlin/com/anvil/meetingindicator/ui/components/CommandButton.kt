package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anvil.meetingindicator.ui.theme.Anvil
import com.anvil.meetingindicator.ui.theme.AnvilTheme

/**
 * `$ ./do-thing →`-style button from the design system (components.jsx
 * CommandButton). Two variants — `primary = true` fills with blue;
 * otherwise outlined.
 */
@Composable
fun CommandButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    glyph: String = "$",
    showArrow: Boolean = true,
    fullWidth: Boolean = false,
    enabled: Boolean = true,
) {
    val bg: Color = if (primary) Anvil.colors.blue else Color.Transparent
    val borderColor: Color = if (primary) Anvil.colors.blue else Anvil.colors.ink4
    val fg: Color = if (primary) Color.White else Anvil.colors.fg0
    val glyphAlpha = if (primary) 0.7f else 0.5f

    val shape = RoundedCornerShape(6.dp)
    val baseModifier = modifier
        .let { if (fullWidth) it.fillMaxWidth() else it }
        .clip(shape)
        .background(bg, shape)
        .border(BorderStroke(1.dp, borderColor), shape)
        .clickable(enabled = enabled, onClick = onClick)
        .padding(PaddingValues(horizontal = 16.dp, vertical = 12.dp))

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (fullWidth) Arrangement.SpaceBetween else Arrangement.Start,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(glyph, style = Anvil.type.monoComment, color = fg.copy(alpha = glyphAlpha))
            Text(text, style = Anvil.type.monoMeta, color = fg)
        }
        if (showArrow) {
            Text("→", style = Anvil.type.monoMeta, color = fg.copy(alpha = 0.8f))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070B16, widthDp = 320, heightDp = 240)
@Composable
private fun PreviewCommandButtons() = AnvilTheme {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CommandButton(text = "./connect", onClick = {}, primary = true, fullWidth = true)
        CommandButton(text = "./retry-scan", onClick = {}, fullWidth = true)
        CommandButton(text = "./manual-ip", onClick = {}, glyph = "?", fullWidth = true)
    }
}
