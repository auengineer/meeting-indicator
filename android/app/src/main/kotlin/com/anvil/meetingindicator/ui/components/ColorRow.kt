package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.anvil.meetingindicator.ui.theme.Anvil
import com.anvil.meetingindicator.ui.theme.AnvilTheme

/**
 * Row of selectable color swatches with a small caps label above.
 * Matches the design's ColorRow. The selected swatch gets a white border
 * and slightly thicker outline.
 */
@Composable
fun ColorRow(
    label: String,
    colors: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label.uppercase(),
            style = Anvil.type.monoSmall,
            color = Anvil.colors.fg2,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            colors.forEach { hex ->
                val color = remember(hex) { Color(hex.toColorInt()) }
                val isSelected = hex.equals(selected, ignoreCase = true)
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(shape)
                        .background(color, shape)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.White else Anvil.colors.ink4,
                            shape = shape,
                        )
                        .clickable { onSelect(hex) },
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070B16, widthDp = 360, heightDp = 160)
@Composable
private fun PreviewColorRow() = AnvilTheme {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ColorRow(
            label = "voice",
            colors = listOf("#f5b338", "#10b981", "#3a6df0", "#a78bfa", "#f43f5e"),
            selected = "#f5b338",
            onSelect = {},
        )
        ColorRow(
            label = "video",
            colors = listOf("#ef4444", "#f97316", "#ec4899", "#a855f7", "#ffffff"),
            selected = "#ef4444",
            onSelect = {},
        )
    }
}
