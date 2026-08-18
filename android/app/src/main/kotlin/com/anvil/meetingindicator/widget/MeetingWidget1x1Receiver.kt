package com.anvil.meetingindicator.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Glance receiver for the 1×1 widget. Same [MeetingWidget] class as the
 * other sizes — layout switches on `LocalSize.current`.
 */
class MeetingWidget1x1Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeetingWidget()
}
