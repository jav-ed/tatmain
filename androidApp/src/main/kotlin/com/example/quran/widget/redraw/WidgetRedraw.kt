package com.example.quran.widget.redraw

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.example.quran.call.CallAlarms
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.quran.widget.WidgetKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * When the widgets are drawn again: at the moment a widget's picture stops being true (its own alarm: the next prayer time, midnight), after the phone's clock or time
 * zone changes, after a restart and an update of the app, and when the reader leaves the app. Nothing of this runs while no widget is placed: the receiver of the
 * system's broadcasts is turned on with the first widget of any kind and off with the last, and each kind's alarm is taken away with its last widget.
 */
internal object WidgetRedraw {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Draws every placed widget of every kind again with the reader's choices as they are now. Returns at once when no widget is placed. */
    suspend fun all(context: Context) {
        WidgetKind.entries.forEach { refresh(context, it) }
    }

    /** Playback changes redraw only recitation widgets. */
    suspend fun refresh(context: Context, kind: WidgetKind) {
        val manager = GlanceAppWidgetManager(context)
        val widget = kind.make()
        for (id in manager.getGlanceIds(kind.widgetClass)) {
            updateAppWidgetState(context, id) { it[REDRAW_STAMP] = System.nanoTime() }
            widget.update(context, id)
        }
    }

    /** [all] from a place that cannot wait for it, such as an activity that stops. */
    fun request(context: Context) {
        val app = context.applicationContext
        scope.launch { all(app) }
    }

    /**
     * Sets the one alarm of [kind] to [utcSeconds], or takes it away for null. It does not wake the phone: on a dark screen nobody sees the widget, and the alarm comes
     * when the screen is on again. It also comes in Battery saver ([CallAlarms.scheduleRedraw]). Where the reader allowed exact alarms (asked for the call to prayer) it comes at
     * the minute; without that within about ten minutes, in Battery saver within an hour. Only an exact redraw enables the ticking clock.
     */
    fun scheduleNext(context: Context, kind: WidgetKind, utcSeconds: Long?) {
        // One alarm per kind: the slot keeps them apart. Every alarm reaches the same receiver, which draws all widgets again.
        CallAlarms(context).scheduleRedraw(Intent(context, WidgetRedrawReceiver::class.java).setAction(ACTION_REDRAW), kind.ordinal, utcSeconds)
    }

    /**
     * A picture of [kind] moves on at [utcSeconds] although it is still right. It has an alarm of its own: the one of [scheduleNext] stays set beside it, so a step that is
     * late or lost never delays a new prayer or a new day.
     */
    fun scheduleStep(context: Context, kind: WidgetKind, utcSeconds: Long?) {
        CallAlarms(context).scheduleStep(Intent(context, WidgetRedrawReceiver::class.java).setAction(ACTION_STEP).putExtra(EXTRA_KIND, kind.name), kind.ordinal, utcSeconds)
    }

    /**
     * A widget was drawn, so one is placed: the receiver of the clock, restart and update broadcasts listens. Asked on every drawing, not only when the first widget
     * is placed, so an update of the app that renamed the receiver cannot leave it silent while widgets stand on the home screen.
     */
    fun listen(context: Context) {
        val component = ComponentName(context, WidgetRedrawReceiver::class.java)
        if (context.packageManager.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return
        context.packageManager.setComponentEnabledSetting(component, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
    }

    /** The last widget of [kind] was taken away: its alarm goes, and when no widget of any kind is left, nothing of the widgets is left running. */
    fun removed(context: Context, kind: WidgetKind) {
        scheduleNext(context, kind, null)
        scheduleStep(context, kind, null)
        val manager = AppWidgetManager.getInstance(context)
        if (WidgetKind.entries.any { manager.getAppWidgetIds(ComponentName(context, it.receiverClass)).isNotEmpty() }) return
        context.packageManager.setComponentEnabledSetting(ComponentName(context, WidgetRedrawReceiver::class.java), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    }

    const val ACTION_REDRAW = "com.example.quran.widget.REDRAW"
    const val ACTION_STEP = "com.example.quran.widget.STEP"
    const val EXTRA_KIND = "kind"
}
