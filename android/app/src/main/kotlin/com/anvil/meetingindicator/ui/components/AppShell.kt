package com.anvil.meetingindicator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import com.anvil.meetingindicator.ui.theme.Anvil

/**
 * Standard top-bar + scrolling content layout shared by Home and Settings.
 * The header shows the page title, a mono subtitle (typically device id),
 * and an optional trailing action (e.g., the settings cog).
 */
@Composable
fun AppShell(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Anvil.colors.ink0),
    ) {
        Header(
            title = title,
            subtitle = subtitle,
            actionIcon = actionIcon,
            onActionClick = onActionClick,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            content()
        }
    }
}

@Composable
private fun Header(
    title: String,
    subtitle: String,
    actionIcon: ImageVector?,
    onActionClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 14.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = Anvil.type.monoCaps,
                color = Anvil.colors.fg0,
            )
            Text(
                subtitle,
                style = Anvil.type.monoComment,
                color = Anvil.colors.fg2,
            )
        }
        if (actionIcon != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Anvil.colors.ink3)
                    .border(1.dp, Anvil.colors.ink4, RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = "Settings",
                    tint = Anvil.colors.fg1,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Convenience — the cog icon used by Home for the settings action. */
val SettingsIcon: ImageVector
    get() = Icons.Outlined.Settings
