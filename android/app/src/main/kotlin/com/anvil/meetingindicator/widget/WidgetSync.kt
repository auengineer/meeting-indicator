package com.anvil.meetingindicator.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.anvil.meetingindicator.data.dto.DeviceStateDto
import com.anvil.meetingindicator.model.ConnectionState

/**
 * One-shot push of the latest device state into every active widget's
 * GlanceState. Called from the app's foreground lifecycle whenever the
 * state-sync layer ticks. Widgets in stale state then re-render on the
 * next system update — which we trigger explicitly after writing.
 *
 * When the app isn't running, widgets only refresh on tap (via [ToggleAction]).
 * That's accepted v1 behavior; a WorkManager-backed background refresh can
 * land later if cross-surface lag becomes a problem.
 */
object WidgetSync {

    suspend fun push(
        context: Context,
        state: DeviceStateDto?,
        connection: ConnectionState,
    ) {
        val widget = MeetingWidget()
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(MeetingWidget::class.java)
        if (ids.isEmpty()) return

        val online = connection == ConnectionState.Connected
        ids.forEach { id ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[WidgetPrefs.Online] = online
                    if (state != null) {
                        this[WidgetPrefs.CurrentMode] = state.mode
                        this[WidgetPrefs.VoiceColor] = state.voiceColor
                        this[WidgetPrefs.VideoColor] = state.videoColor
                    }
                }
            }
            widget.update(context, id)
        }
    }
}
