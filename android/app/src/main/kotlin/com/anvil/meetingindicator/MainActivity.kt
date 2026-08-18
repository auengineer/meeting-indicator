package com.anvil.meetingindicator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.anvil.meetingindicator.navigation.AppNav
import com.anvil.meetingindicator.ui.theme.AnvilTheme
import com.anvil.meetingindicator.widget.WidgetSync
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MeetingIndicatorApp

        // Foreground-only lifecycle: polling and widget push both pause when
        // the activity stops, restart when it returns to STARTED.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { app.stateRepository.bind(this) }
                launch {
                    // Mirror live device state into every active widget's
                    // GlanceState so the launcher tile stays in sync with
                    // the app while it's running.
                    combine(
                        app.stateRepository.state,
                        app.stateRepository.connection,
                    ) { state, conn -> state to conn }
                        .collect { (state, conn) ->
                            WidgetSync.push(applicationContext, state, conn)
                        }
                }
            }
        }

        setContent {
            AnvilTheme { AppNav(app) }
        }
    }
}
