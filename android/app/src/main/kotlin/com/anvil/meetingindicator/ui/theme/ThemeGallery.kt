package com.anvil.meetingindicator.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

// A visual gallery of every Anvil token. Lives next to the theme so a
// regression in colors / type / shapes shows up immediately in Android
// Studio's Compose preview. Not referenced at runtime.

@Preview(
    showBackground = true, backgroundColor = 0xFF070B16,
    widthDp = 360, heightDp = 1400,
    name = "Anvil tokens",
)
@Composable
private fun GalleryPreview() {
    AnvilTheme { TokenGallery() }
}

@Composable
private fun TokenGallery() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Anvil.colors.ink0)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Section("Surfaces") {
            SwatchRow(
                listOf(
                    "ink-0" to Anvil.colors.ink0,
                    "ink-1" to Anvil.colors.ink1,
                    "ink-2" to Anvil.colors.ink2,
                    "ink-3" to Anvil.colors.ink3,
                    "ink-4" to Anvil.colors.ink4,
                    "ink-5" to Anvil.colors.ink5,
                ),
            )
        }
        Section("Foreground") {
            SwatchRow(
                listOf(
                    "fg-0" to Anvil.colors.fg0,
                    "fg-1" to Anvil.colors.fg1,
                    "fg-2" to Anvil.colors.fg2,
                    "fg-3" to Anvil.colors.fg3,
                ),
            )
        }
        Section("Accent + status") {
            SwatchRow(
                listOf(
                    "blue" to Anvil.colors.blue,
                    "blue-2" to Anvil.colors.blue2,
                    "amber" to Anvil.colors.amber,
                    "red" to Anvil.colors.red,
                    "green" to Anvil.colors.green,
                    "rose" to Anvil.colors.rose,
                    "violet" to Anvil.colors.violet,
                ),
            )
        }
        Section("Display type") {
            Text("Set the matrix.", style = MaterialTheme.typography.headlineLarge, color = Anvil.colors.fg0)
            Text("Meeting status;", style = MaterialTheme.typography.displaySmall, color = Anvil.colors.fg0)
            Text("Body — Space Grotesk regular at 16sp.", style = MaterialTheme.typography.bodyLarge, color = Anvil.colors.fg1)
            Text("Small body, 12sp.", style = MaterialTheme.typography.bodySmall, color = Anvil.colors.fg2)
        }
        Section("Mono type") {
            Text("// served by FeatherS2 Neo", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
            Text("● VOICE", style = Anvil.type.monoCaps, color = Anvil.colors.amber)
            Text("● VIDEO", style = Anvil.type.monoCaps, color = Anvil.colors.red)
            Text("● ACTIVE", style = Anvil.type.monoSmall, color = Anvil.colors.amber)
            Text("audio only", style = Anvil.type.monoItalic, color = Anvil.colors.fg2)
            Text("[anvil-meeting]", style = Anvil.type.monoMeta, color = Anvil.colors.fg1)
        }
        Section("Shapes") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShapeChip("sm 4", RoundedCornerShape(RadiusSm))
                ShapeChip("md 8", RoundedCornerShape(RadiusMd))
                ShapeChip("btn 10", Anvil.shapes.button)
                ShapeChip("card 12", Anvil.shapes.card)
                ShapeChip("lg 14", RoundedCornerShape(RadiusLg))
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title.uppercase(),
            style = Anvil.type.monoSmall,
            color = Anvil.colors.fg2,
        )
        content()
    }
}

@Composable
private fun SwatchRow(swatches: List<Pair<String, Color>>) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        swatches.forEach { (name, color) ->
            Swatch(name, color)
        }
    }
}

@Composable
private fun Swatch(name: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color, Anvil.shapes.button)
                .border(1.dp, Anvil.colors.ink4, Anvil.shapes.button),
        )
        Text(name, style = Anvil.type.monoSmall, color = Anvil.colors.fg2)
    }
}

@Composable
private fun ShapeChip(label: String, shape: androidx.compose.ui.graphics.Shape) {
    Box(
        modifier = Modifier
            .width(64.dp)
            .height(48.dp)
            .background(Anvil.colors.ink2, shape)
            .border(1.dp, Anvil.colors.ink4, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Anvil.type.monoSmall, color = Anvil.colors.fg1)
    }
}

