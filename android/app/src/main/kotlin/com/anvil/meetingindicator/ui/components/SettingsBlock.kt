package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.anvil.meetingindicator.ui.theme.Anvil

/**
 * Settings section wrapper from the design — uppercase mono title, italic
 * comment, content card. Children compose vertically inside the card.
 */
@Composable
fun SettingsBlock(
    title: String,
    comment: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                title.uppercase(),
                style = Anvil.type.monoSmall,
                color = Anvil.colors.fg0,
            )
            Text(
                comment,
                style = Anvil.type.monoItalic,
                color = Anvil.colors.fg2,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Anvil.colors.ink1)
                .border(1.dp, Anvil.colors.ink3, RoundedCornerShape(10.dp)),
        ) {
            content()
        }
    }
}
