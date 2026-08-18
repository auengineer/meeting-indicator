package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anvil.meetingindicator.ui.theme.Anvil

/**
 * Generic settings row: small mono label + value + optional trailing slot.
 * Pass [divider = true] to draw the bottom separator (last row in a block
 * should pass false).
 */
@Composable
fun SettingsRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
) {
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PaddingValues(horizontal = 14.dp, vertical = 12.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                label,
                style = Anvil.type.monoMeta,
                color = Anvil.colors.fg2,
                modifier = Modifier.width(86.dp),
            )
            Text(
                value,
                style = Anvil.type.monoMeta,
                color = Anvil.colors.fg0,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailing != null) trailing()
        }
        if (divider) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                color = Anvil.colors.ink3,
                thickness = 1.dp,
            )
        }
    }
}

/** Row that hosts arbitrary composable content (used for sliders / color
 *  pickers / inline editors that don't fit the label-value shape). */
@Composable
fun SettingsCustomRow(
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            content()
        }
        if (divider) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                color = Anvil.colors.ink3,
                thickness = 1.dp,
            )
        }
    }
}
