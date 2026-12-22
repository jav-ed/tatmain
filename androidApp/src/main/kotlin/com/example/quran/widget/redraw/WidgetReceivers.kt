package com.example.quran.widget.redraw

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.quran.widget.WidgetKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** A widget as the launcher knows it. The first one placed turns the redraw on, the last one of its kind removed takes its alarm away, see [WidgetRedraw]. */
internal abstract class KindReceiver(private val kind: WidgetKind) : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = kind.make()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetRedraw.listen(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetRedraw.removed(context, kind)
    }
}

/**
 * Draws every widget again: a widget's own alarm, a change of the clock or the time zone, a restart (the system drops the alarms) and an update of the app.
 * Turned off in the manifest and turned on only while a widget is placed, so none of these broadcasts starts the app without a widget. Every intent that reaches it
 * means the same, except a step ([WidgetRedraw.scheduleStep]), which draws its own kind alone.
 */
class WidgetRedrawReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val done = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (intent.action == WidgetRedraw.ACTION_STEP) {
                    val kind = requireNotNull(intent.getStringExtra(WidgetRedraw.EXTRA_KIND)) { "A step names the kind of widget it draws" }
                    WidgetRedraw.refresh(app, WidgetKind.valueOf(kind))
                } else WidgetRedraw.all(app)
            } finally { done.finish() }
        }
    }
}
