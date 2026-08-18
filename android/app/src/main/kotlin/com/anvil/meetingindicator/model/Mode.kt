package com.anvil.meetingindicator.model

/**
 * Device operating mode. Matches the `mode` field in docs/protocol.md.
 * Offline / connection state is tracked separately and combined with this
 * at the UI layer (e.g. `LedMatrix(mode = …, offline = true)`).
 */
enum class Mode(val wire: String) {
    Off("off"),
    Voice("voice"),
    Video("video");

    companion object {
        fun fromWire(value: String?): Mode = when (value) {
            "voice" -> Voice
            "video" -> Video
            else -> Off
        }
    }
}
