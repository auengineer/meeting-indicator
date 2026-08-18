package com.anvil.meetingindicator.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Glance receiver for the 4×1 widget. Shares the [MeetingWidget] class with
 * the 2×2 receiver — the widget itself picks layout based on `LocalSize`.
 */
class MeetingWidget4x1Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeetingWidget()
}
