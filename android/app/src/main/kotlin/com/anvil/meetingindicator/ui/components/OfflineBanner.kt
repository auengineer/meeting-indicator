package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.anvil.meetingindicator.ui.theme.Anvil

/**
 * Top-of-screen banner shown when the state-sync layer is in `Offline`.
 * Has a red status dot, a label, and a Reconnect CTA that fires [onReconnect].
 */
@Composable
fun OfflineBanner(
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Anvil.colors.red.copy(alpha = 0.08f), shape)
            .border(1.dp, Anvil.colors.red.copy(alpha = 0.35f), shape)
            .padding(PaddingValues(horizontal = 12.dp, vertical = 10.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(Anvil.colors.red),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                "Lost connection",
                style = Anvil.type.monoCaps,
                color = Anvil.colors.fg0,
            )
            Text(
                "can't reach the device",
                style = Anvil.type.monoSmall,
                color = Anvil.colors.fg2,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Anvil.colors.red.copy(alpha = 0.04f))
                .border(1.dp, Anvil.colors.red.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                .clickable(onClick = onReconnect)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                "↻ reconnect",
                style = Anvil.type.monoSmall,
                color = Anvil.colors.red,
            )
        }
    }
}
