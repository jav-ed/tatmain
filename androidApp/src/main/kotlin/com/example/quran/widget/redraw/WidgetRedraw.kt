package com.example.quran.widget.redraw

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
     * when the screen is on again. Where the reader allowed exact alarms (asked for the call to prayer) it comes at the minute; without that Android gives it a window
     * of up to ten minutes, and a countdown stands below zero until then.
     */
    fun scheduleNext(context: Context, kind: WidgetKind, utcSeconds: Long?) {
        val alarms = checkNotNull(context.getSystemService(AlarmManager::class.java)) { "This phone has no alarm service to draw the ${kind.name} widget again" }
        val pending = pendingRedraw(context, kind)
        if (utcSeconds == null) {
            alarms.cancel(pending)
            return
        }
        val millis = utcSeconds * 1000
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) alarms.setExact(AlarmManager.RTC, millis, pending)
        else alarms.setWindow(AlarmManager.RTC, millis, INEXACT_WINDOW_MILLIS, pending)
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
        val manager = AppWidgetManager.getInstance(context)
        if (WidgetKind.entries.any { manager.getAppWidgetIds(ComponentName(context, it.receiverClass)).isNotEmpty() }) return
        context.packageManager.setComponentEnabledSetting(ComponentName(context, WidgetRedrawReceiver::class.java), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    }

    // One alarm per kind: the request code keeps them apart. Every alarm reaches the same receiver, which draws all widgets again.
    private fun pendingRedraw(context: Context, kind: WidgetKind): PendingIntent {
        val intent = Intent(context, WidgetRedrawReceiver::class.java).setAction(ACTION_REDRAW)
        return PendingIntent.getBroadcast(context, kind.ordinal, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    const val ACTION_REDRAW = "com.example.quran.widget.REDRAW"
    private const val INEXACT_WINDOW_MILLIS = 60_000L
}
