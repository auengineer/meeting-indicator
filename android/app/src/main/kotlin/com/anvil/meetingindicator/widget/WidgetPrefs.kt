package com.anvil.meetingindicator.widget

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Preference keys persisted in each widget's GlanceStateDefinition.
 *
 * Each widget instance gets its own Preferences blob keyed by GlanceId.
 * `configuredMode` is user-set (chosen in the config activity); the rest
 * mirror the latest known device state for fast rendering on tap.
 */
internal object WidgetPrefs {
    /** "voice" or "video" — what tapping a non-active widget will switch to. */
    val ConfiguredMode = stringPreferencesKey("configured_mode")

    /** Last-known device mode: "off" / "voice" / "video". */
    val CurrentMode = stringPreferencesKey("current_mode")

    val VoiceColor = stringPreferencesKey("voice_color")
    val VideoColor = stringPreferencesKey("video_color")

    /** Whether the device was reachable on the last sync. */
    val Online = booleanPreferencesKey("online")

    /** Set to true once the user has completed the config activity. */
    val Configured = booleanPreferencesKey("configured")
}
