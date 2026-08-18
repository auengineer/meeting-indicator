package com.anvil.meetingindicator.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anvil.meetingindicator.MeetingIndicatorApp
import com.anvil.meetingindicator.data.dto.DeviceStateDto
import com.anvil.meetingindicator.data.dto.StatePatch
import com.anvil.meetingindicator.model.ConnectionState
import com.anvil.meetingindicator.model.Mode
import com.anvil.meetingindicator.ui.components.AppShell
import com.anvil.meetingindicator.ui.components.ColorRow
import com.anvil.meetingindicator.ui.components.LedMatrix
import com.anvil.meetingindicator.ui.components.ModeButton
import com.anvil.meetingindicator.ui.components.OfflineBanner
import com.anvil.meetingindicator.ui.components.SettingsIcon
import com.anvil.meetingindicator.ui.theme.Anvil
import kotlinx.coroutines.launch

/**
 * Real home control surface (design screens 03a–03e).
 *
 * - Hero card: LedMatrix preview + current mode label + flavor description.
 * - Three ModeButtons stacked. Active mode is visually dominant.
 * - Collapsible color picker with palette swatches for VOICE / VIDEO.
 * - Offline banner with Reconnect CTA when the state repo reports Offline.
 * - Settings cog routes to /settings.
 */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as MeetingIndicatorApp
    val repo = app.stateRepository
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val state by repo.state.collectAsStateWithLifecycle()
    val info by repo.info.collectAsStateWithLifecycle()
    val connection by repo.connection.collectAsStateWithLifecycle()
    val host by app.hostStore.host.collectAsStateWithLifecycle(initialValue = null)

    var pickerOpen by remember { mutableStateOf(false) }

    val subtitle = when (connection) {
        ConnectionState.Offline -> "reconnecting…"
        ConnectionState.Connecting -> "connecting…"
        ConnectionState.Connected -> {
            val name = info?.deviceName ?: state?.deviceName
            val h = host ?: info?.ip ?: ""
            if (!name.isNullOrEmpty()) "$name · $h" else h
        }
    }

    AppShell(
        title = "meeting-status",
        subtitle = subtitle,
        actionIcon = SettingsIcon,
        onActionClick = onOpenSettings,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (connection == ConnectionState.Offline) {
                OfflineBanner(
                    onReconnect = { scope.launch { repo.refresh() } },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            HeroCard(
                state = state,
                offline = connection == ConnectionState.Offline,
                modifier = Modifier.padding(top = 8.dp),
            )

            ModeSelector(
                state = state,
                onPickMode = { picked ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch { repo.setMode(picked) }
                },
            )

            ColorPickerSection(
                state = state,
                open = pickerOpen,
                onToggle = { pickerOpen = !pickerOpen },
                onPickVoice = { hex ->
                    scope.launch { repo.update(StatePatch(voiceColor = hex)) }
                },
                onPickVideo = { hex ->
                    scope.launch { repo.update(StatePatch(videoColor = hex)) }
                },
            )
        }
    }
}

// ─── Hero — LED matrix + current-mode caption ─────────────────────────────
@Composable
private fun HeroCard(
    state: DeviceStateDto?,
    offline: Boolean,
    modifier: Modifier = Modifier,
) {
    val mode = state?.modeEnum ?: Mode.Off
    val voiceColor = state?.voiceColor?.toComposeColor() ?: Anvil.colors.amber
    val videoColor = state?.videoColor?.toComposeColor() ?: Anvil.colors.red
    val blinkRate = state?.blinkRate ?: 1.2f

    val accent = when {
        offline -> Anvil.colors.fg2
        mode == Mode.Voice -> voiceColor
        mode == Mode.Video -> videoColor
        else -> Anvil.colors.fg0
    }
    val (heading, blurb) = when {
        offline -> "Reconnecting" to "// can't reach the device"
        mode == Mode.Off -> "Available" to "// matrix dark · come on in"
        mode == Mode.Voice -> "On a call" to "// solid · audio meeting"
        else -> "On video" to "// pulsing · do not disturb"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Anvil.colors.ink1)
            .border(1.dp, Anvil.colors.ink3, RoundedCornerShape(14.dp))
            .padding(PaddingValues(horizontal = 20.dp, vertical = 22.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LedMatrix(
            mode = mode,
            voiceColor = voiceColor,
            videoColor = videoColor,
            blinkRate = blinkRate,
            offline = offline,
            size = 180.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "CURRENT MODE",
                style = Anvil.type.monoSmall,
                color = Anvil.colors.fg2,
            )
            Text(
                heading,
                style = MaterialTheme.typography.displaySmall,
                color = accent,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                blurb,
                style = Anvil.type.monoItalic,
                color = Anvil.colors.fg2,
            )
        }
    }
}

// ─── Three stacked mode buttons ───────────────────────────────────────────
@Composable
private fun ModeSelector(
    state: DeviceStateDto?,
    onPickMode: (Mode) -> Unit,
) {
    val current = state?.modeEnum ?: Mode.Off
    val voiceColor = state?.voiceColor?.toComposeColor() ?: Anvil.colors.amber
    val videoColor = state?.videoColor?.toComposeColor() ?: Anvil.colors.red

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("// set mode", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
        ModeButton(
            mode = Mode.Off, active = current == Mode.Off,
            onClick = { onPickMode(Mode.Off) },
        )
        ModeButton(
            mode = Mode.Voice, active = current == Mode.Voice,
            voiceColor = voiceColor,
            onClick = { onPickMode(Mode.Voice) },
        )
        ModeButton(
            mode = Mode.Video, active = current == Mode.Video,
            videoColor = videoColor,
            onClick = { onPickMode(Mode.Video) },
        )
    }
}

// ─── Collapsible color picker ─────────────────────────────────────────────
private val VOICE_PALETTE = listOf("#f5b338", "#10b981", "#3a6df0", "#a78bfa", "#f43f5e")
private val VIDEO_PALETTE = listOf("#ef4444", "#f97316", "#ec4899", "#a855f7", "#ffffff")

@Composable
private fun ColorPickerSection(
    state: DeviceStateDto?,
    open: Boolean,
    onToggle: () -> Unit,
    onPickVoice: (String) -> Unit,
    onPickVideo: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Anvil.colors.ink1)
            .border(1.dp, Anvil.colors.ink3, RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(PaddingValues(horizontal = 14.dp, vertical = 12.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "› colors",
                style = Anvil.type.monoMeta,
                color = Anvil.colors.fg1,
                modifier = Modifier.weight(1f),
            )
            Text(
                if (open) "▴" else "▾",
                style = Anvil.type.monoSmall,
                color = Anvil.colors.fg3,
            )
        }
        AnimatedVisibility(visible = open) {
            Column(
                modifier = Modifier.padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ColorRow(
                    label = "voice",
                    colors = VOICE_PALETTE,
                    selected = state?.voiceColor ?: VOICE_PALETTE.first(),
                    onSelect = onPickVoice,
                )
                ColorRow(
                    label = "video",
                    colors = VIDEO_PALETTE,
                    selected = state?.videoColor ?: VIDEO_PALETTE.first(),
                    onSelect = onPickVideo,
                )
            }
        }
    }
}

private fun String.toComposeColor(): Color = try {
    Color(toColorInt())
} catch (_: Exception) {
    Color.White
}
