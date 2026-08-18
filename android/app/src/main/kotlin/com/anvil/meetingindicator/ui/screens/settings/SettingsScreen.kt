package com.anvil.meetingindicator.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anvil.meetingindicator.MeetingIndicatorApp
import com.anvil.meetingindicator.data.dto.StatePatch
import com.anvil.meetingindicator.ui.components.AppShell
import com.anvil.meetingindicator.ui.components.ColorRow
import com.anvil.meetingindicator.ui.components.SettingsBlock
import com.anvil.meetingindicator.ui.components.SettingsCustomRow
import com.anvil.meetingindicator.ui.components.SettingsRow
import com.anvil.meetingindicator.ui.theme.Anvil
import kotlinx.coroutines.launch

private val VOICE_PALETTE = listOf("#f5b338", "#10b981", "#3a6df0", "#a78bfa", "#f43f5e")
private val VIDEO_PALETTE = listOf("#ef4444", "#f97316", "#ec4899", "#a855f7", "#ffffff")

private const val BLINK_MIN = 0.4f
private const val BLINK_MAX = 3.0f

private val NAME_REGEX = Regex("^[A-Za-z0-9-]{1,32}$")

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onForget: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as MeetingIndicatorApp
    val repo = app.stateRepository
    val scope = rememberCoroutineScope()

    val state by repo.state.collectAsStateWithLifecycle()
    val info by repo.info.collectAsStateWithLifecycle()
    val host by app.hostStore.host.collectAsStateWithLifecycle(initialValue = null)

    AppShell(
        title = "settings",
        subtitle = state?.deviceName ?: info?.deviceName ?: (host ?: "—"),
        actionIcon = Icons.Outlined.Close,
        onActionClick = onBack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            DeviceBlock(
                currentName = state?.deviceName,
                firmwareVersion = info?.firmwareVersion,
                hardware = info?.hardware,
                onCommitName = { newName ->
                    scope.launch { repo.update(StatePatch(deviceName = newName)) }
                },
            )

            NetworkBlock(
                ip = info?.ip ?: host ?: "—",
                mac = info?.mac ?: "—",
                apiVersion = info?.apiVersion,
                onUsb = state?.power?.onUsb,
                batteryPercent = state?.power?.batteryPercent,
            )

            ModesBlock(
                voiceColor = state?.voiceColor ?: VOICE_PALETTE.first(),
                videoColor = state?.videoColor ?: VIDEO_PALETTE.first(),
                blinkRate = state?.blinkRate ?: 1.2f,
                brightness = state?.brightness ?: 0.6f,
                onPickVoice = { scope.launch { repo.update(StatePatch(voiceColor = it)) } },
                onPickVideo = { scope.launch { repo.update(StatePatch(videoColor = it)) } },
                onCommitBlink = { scope.launch { repo.update(StatePatch(blinkRate = it)) } },
                onCommitBrightness = { scope.launch { repo.update(StatePatch(brightness = it)) } },
            )

            ForgetButton(deviceName = state?.deviceName, onForget = onForget)
        }
    }
}

// ─── Blocks ───────────────────────────────────────────────────────────────

@Composable
private fun DeviceBlock(
    currentName: String?,
    firmwareVersion: String?,
    hardware: String?,
    onCommitName: (String) -> Unit,
) {
    SettingsBlock(title = "device", comment = "// the hardware") {
        EditableNameRow(currentName = currentName, onCommit = onCommitName)
        SettingsRow(label = "model", value = hardware ?: "—")
        SettingsRow(
            label = "firmware",
            value = firmwareVersion?.let { "v$it" } ?: "—",
            divider = false,
        )
    }
}

@Composable
private fun NetworkBlock(
    ip: String,
    mac: String,
    apiVersion: Int?,
    onUsb: Boolean?,
    batteryPercent: Float?,
) {
    SettingsBlock(title = "network", comment = "// connection") {
        SettingsRow(label = "ip", value = ip)
        SettingsRow(label = "mac", value = mac)
        SettingsRow(
            label = "api",
            value = apiVersion?.let { "v$it" } ?: "—",
        )
        val powerValue = when {
            onUsb == true && batteryPercent != null ->
                "usb · ${(batteryPercent * 100).toInt()}% batt"
            onUsb == true -> "usb · no batt"
            batteryPercent != null -> "${(batteryPercent * 100).toInt()}% batt"
            else -> "—"
        }
        SettingsRow(label = "power", value = powerValue, divider = false)
    }
}

@Composable
private fun ModesBlock(
    voiceColor: String,
    videoColor: String,
    blinkRate: Float,
    brightness: Float,
    onPickVoice: (String) -> Unit,
    onPickVideo: (String) -> Unit,
    onCommitBlink: (Float) -> Unit,
    onCommitBrightness: (Float) -> Unit,
) {
    SettingsBlock(title = "modes", comment = "// look + feel") {
        SettingsCustomRow {
            ColorRow(
                label = "voice color",
                colors = VOICE_PALETTE,
                selected = voiceColor,
                onSelect = onPickVoice,
            )
        }
        SettingsCustomRow {
            ColorRow(
                label = "video color",
                colors = VIDEO_PALETTE,
                selected = videoColor,
                onSelect = onPickVideo,
            )
        }
        SettingsCustomRow {
            SliderRow(
                label = "blink rate",
                value = blinkRate,
                valueRange = BLINK_MIN..BLINK_MAX,
                format = { "${"%.1f".format(it)} s" },
                onCommit = onCommitBlink,
            )
        }
        SettingsCustomRow(divider = false) {
            SliderRow(
                label = "brightness",
                value = brightness,
                valueRange = 0f..1f,
                format = { "${(it * 100).toInt()} %" },
                onCommit = onCommitBrightness,
            )
        }
    }
}

@Composable
private fun ForgetButton(deviceName: String?, onForget: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, Anvil.colors.red.copy(alpha = 0.4f), shape)
            .clickable(onClick = onForget)
            .padding(PaddingValues(horizontal = 14.dp, vertical = 14.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "$ rm ./device",
                style = Anvil.type.monoCaps,
                color = Anvil.colors.red,
            )
            Text(
                "forget ${deviceName ?: "device"} →",
                style = Anvil.type.monoSmall,
                color = Anvil.colors.red.copy(alpha = 0.7f),
            )
        }
    }
}

// ─── Editable name row ────────────────────────────────────────────────────

@Composable
private fun EditableNameRow(
    currentName: String?,
    onCommit: (String) -> Unit,
) {
    val current = currentName ?: ""
    var draft by remember(current) { mutableStateOf(current) }
    var error by remember { mutableStateOf<String?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    val dirty = draft != current && draft.isNotEmpty()
    val valid = NAME_REGEX.matches(draft)

    SettingsCustomRow {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("name", style = Anvil.type.monoSmall, color = Anvil.colors.fg2)
            OutlinedTextField(
                value = draft,
                onValueChange = { incoming ->
                    draft = incoming
                    error = if (incoming.isEmpty() || NAME_REGEX.matches(incoming)) null
                            else "1–32 chars, [A-Za-z0-9-]"
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (dirty && valid) {
                        onCommit(draft)
                        keyboard?.hide()
                    }
                }),
                isError = error != null,
                supportingText = error?.let {
                    { Text(it, style = Anvil.type.monoSmall, color = Anvil.colors.red) }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Anvil.colors.blue,
                    unfocusedBorderColor = Anvil.colors.ink4,
                    cursorColor = Anvil.colors.blue2,
                    focusedTextColor = Anvil.colors.fg0,
                    unfocusedTextColor = Anvil.colors.fg0,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            if (dirty) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InlineChip(
                        text = "save",
                        enabled = valid,
                        primary = true,
                        onClick = {
                            if (valid) {
                                onCommit(draft)
                                keyboard?.hide()
                            }
                        },
                    )
                    InlineChip(
                        text = "revert",
                        onClick = { draft = current; error = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineChip(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(6.dp)
    val bg = if (primary) Anvil.colors.blue else Anvil.colors.ink2
    val border = if (primary) Anvil.colors.blue else Anvil.colors.ink4
    val fg = if (primary) Anvil.colors.fg0 else Anvil.colors.fg1
    Box(
        modifier = Modifier
            .clip(shape)
            .background(bg.copy(alpha = if (enabled) 1f else 0.4f))
            .border(1.dp, border.copy(alpha = if (enabled) 1f else 0.4f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, style = Anvil.type.monoSmall, color = fg)
    }
}

// ─── Slider row ───────────────────────────────────────────────────────────

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    format: (Float) -> String,
    onCommit: (Float) -> Unit,
) {
    var localValue by remember { mutableFloatStateOf(value) }
    var isDragging by remember { mutableStateOf(false) }

    // Sync external state into the slider only when we're not actively
    // dragging — otherwise incoming polls would yank the thumb back.
    LaunchedEffect(value, isDragging) {
        if (!isDragging) localValue = value
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = Anvil.type.monoSmall, color = Anvil.colors.fg2)
            Text(format(localValue), style = Anvil.type.monoMeta, color = Anvil.colors.fg0)
        }
        Spacer(Modifier.height(2.dp))
        Slider(
            value = localValue,
            onValueChange = {
                isDragging = true
                localValue = it
            },
            onValueChangeFinished = {
                isDragging = false
                onCommit(localValue)
            },
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Anvil.colors.fg0,
                activeTrackColor = Anvil.colors.blue2,
                inactiveTrackColor = Anvil.colors.ink4,
            ),
        )
    }
}
