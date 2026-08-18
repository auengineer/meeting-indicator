package com.anvil.meetingindicator.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.anvil.meetingindicator.MeetingIndicatorApp
import com.anvil.meetingindicator.data.RetrofitFactory
import com.anvil.meetingindicator.data.dto.StatePatch
import kotlinx.coroutines.flow.firstOrNull

/**
 * Tap action for the widget. Toggles the device between OFF and the
 * widget's configured mode. Read order:
 *
 * 1. Load this widget's prefs (configured mode + last-known state).
 * 2. If not configured, no-op (config activity launches via system path).
 * 3. Determine target mode: OFF if currently active, else configured mode.
 * 4. PUT /api/state. Server returns full state; write it back into prefs.
 * 5. On failure, mark offline.
 *
 * Whole thing has to be fast — the user just tapped a home-screen tile.
 */
class ToggleAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val initialPrefs = androidx.glance.appwidget.state.getAppWidgetState(
            context, PreferencesGlanceStateDefinition, glanceId,
        )
        val configured = initialPrefs[WidgetPrefs.Configured] ?: false
        if (!configured) return  // launcher will open config activity

        val configuredMode = initialPrefs[WidgetPrefs.ConfiguredMode] ?: "voice"
        val currentMode = initialPrefs[WidgetPrefs.CurrentMode] ?: "off"
        val target = if (currentMode == "off") configuredMode else "off"

        val app = context.applicationContext as MeetingIndicatorApp
        val host = app.hostStore.host.firstOrNull()
        val port = app.hostStore.port.firstOrNull() ?: 80
        if (host.isNullOrEmpty()) {
            markOffline(context, glanceId)
            return
        }

        val api = RetrofitFactory.build(host, port)
        try {
            val response = api.putState(StatePatch(mode = target))
            if (response.isSuccessful) {
                response.body()?.let { dto ->
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[WidgetPrefs.CurrentMode] = dto.mode
                            this[WidgetPrefs.VoiceColor] = dto.voiceColor
                            this[WidgetPrefs.VideoColor] = dto.videoColor
                            this[WidgetPrefs.Online] = true
                        }
                    }
                    MeetingWidget().update(context, glanceId)
                    return
                }
            }
            markOffline(context, glanceId)
        } catch (_: Exception) {
            markOffline(context, glanceId)
        }
    }

    private suspend fun markOffline(context: Context, glanceId: GlanceId) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[WidgetPrefs.Online] = false
            }
        }
        MeetingWidget().update(context, glanceId)
    }
}

