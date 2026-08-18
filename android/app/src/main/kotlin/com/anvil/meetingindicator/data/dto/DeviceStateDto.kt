package com.anvil.meetingindicator.data.dto

import com.anvil.meetingindicator.model.Mode
import kotlinx.serialization.Serializable

/**
 * Wire shape of GET /api/state, per docs/protocol.md §3.2.
 * Field names match the JSON; default values let the JSON parser tolerate
 * older/newer firmware that omits a key.
 */
@Serializable
data class DeviceStateDto(
    val mode: String = "off",
    val voiceColor: String = "#f5b338",
    val videoColor: String = "#ef4444",
    val blinkRate: Float = 1.2f,
    val brightness: Float = 0.6f,
    val deviceName: String = "anvil-meeting",
    val updatedAt: Long = 0L,
    val power: PowerDto? = null,
) {
    val modeEnum: Mode get() = Mode.fromWire(mode)

    /** Apply an optimistic patch locally. Used so the UI snaps before the
     *  server's PUT response lands. */
    fun applyPatch(patch: StatePatch): DeviceStateDto = copy(
        mode = patch.mode ?: mode,
        voiceColor = patch.voiceColor ?: voiceColor,
        videoColor = patch.videoColor ?: videoColor,
        blinkRate = patch.blinkRate ?: blinkRate,
        brightness = patch.brightness ?: brightness,
        deviceName = patch.deviceName ?: deviceName,
    )
}

@Serializable
data class PowerDto(
    val onUsb: Boolean = false,
    val batteryVoltage: Float? = null,
    val batteryPercent: Float? = null,
)
