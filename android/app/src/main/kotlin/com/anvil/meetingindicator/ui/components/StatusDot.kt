package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anvil.meetingindicator.ui.theme.Anvil

/** Small connection-state indicator dot from the design system. */
enum class ConnectionState { Online, Offline, Connecting }

@Composable
fun StatusDot(
    state: ConnectionState,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
) {
    val color: Color = when (state) {
        ConnectionState.Online -> Anvil.colors.green
        ConnectionState.Offline -> Anvil.colors.red
        ConnectionState.Connecting -> Anvil.colors.amber
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}
