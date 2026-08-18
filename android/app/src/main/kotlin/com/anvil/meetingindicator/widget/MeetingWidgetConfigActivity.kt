package com.anvil.meetingindicator.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.anvil.meetingindicator.model.Mode
import com.anvil.meetingindicator.ui.components.CommandButton
import com.anvil.meetingindicator.ui.theme.Anvil
import com.anvil.meetingindicator.ui.theme.AnvilTheme
import kotlinx.coroutines.launch

/**
 * Shown when the user adds the widget to their home screen. Asks which
 * meeting mode (VOICE or VIDEO) the widget should toggle to.
 *
 * Activity finishes with `RESULT_OK` + the widget id so the launcher places
 * the widget. If the user backs out, `RESULT_CANCELED` (set at onCreate)
 * leaves the widget unplaced.
 */
class MeetingWidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Default to canceled so a stray back press doesn't place an
        // unconfigured widget.
        setResult(Activity.RESULT_CANCELED)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setContent {
            AnvilTheme { ConfigContent(::confirm) }
        }
    }

    private fun confirm(mode: Mode) {
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(applicationContext)
                .getGlanceIdBy(appWidgetId)

            updateAppWidgetState(applicationContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[WidgetPrefs.ConfiguredMode] = mode.wire
                    this[WidgetPrefs.Configured] = true
                    if (this[WidgetPrefs.CurrentMode] == null) {
                        this[WidgetPrefs.CurrentMode] = "off"
                    }
                }
            }
            MeetingWidget().update(applicationContext, glanceId)

            setResult(
                Activity.RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
            )
            finish()
        }
    }
}

@Composable
private fun ConfigContent(onConfirm: (Mode) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Anvil.colors.ink0)
            .padding(horizontal = 24.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("// widget · pairing", style = Anvil.type.monoComment, color = Anvil.colors.fg2)
        Text(
            "Pick the meeting mode\nthis tile flips to.",
            style = MaterialTheme.typography.displaySmall,
            color = Anvil.colors.fg0,
        )
        Spacer(Modifier.height(8.dp))
        CommandButton(
            text = "./voice",
            primary = true,
            fullWidth = true,
            onClick = { onConfirm(Mode.Voice) },
        )
        CommandButton(
            text = "./video",
            fullWidth = true,
            onClick = { onConfirm(Mode.Video) },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "// changeable later — settings > forget this widget",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg3,
        )
    }
}
