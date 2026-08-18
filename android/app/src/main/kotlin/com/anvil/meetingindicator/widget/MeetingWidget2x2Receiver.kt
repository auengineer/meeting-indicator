package com.anvil.meetingindicator.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Glance receiver for the 2×2 widget. Bound to res/xml/meeting_widget_2x2_info.xml
 * via the manifest's <meta-data> entry.
 */
class MeetingWidget2x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MeetingWidget()
}
