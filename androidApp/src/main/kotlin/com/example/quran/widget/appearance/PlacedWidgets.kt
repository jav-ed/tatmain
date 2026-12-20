package com.example.quran.widget.appearance

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.WidgetSize
import com.example.quran.widget.design.sizes
import kotlin.math.abs
import com.example.quran.widget.redraw.REDRAW_STAMP
import kotlinx.coroutines.*
import java.util.UUID

internal data class Placement(val kind: WidgetKind, val id: Int, val look: Appearance, val preview: WidgetSize = kind.sizes.first())
private val DESIGN = stringPreferencesKey("design")
private const val PIN = "widget_design"

internal suspend fun appearance(context: Context, id: GlanceId, kind: WidgetKind): Appearance {
    val saved = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[DESIGN]
    return if (saved == null) Appearance.initial(kind) else Appearance.decode(saved)
}

internal suspend fun placements(context: Context): List<Placement> {
    val manager = GlanceAppWidgetManager(context)
    return WidgetKind.entries.flatMap { kind ->
        manager.getGlanceIds(kind.widgetClass).map { id ->
            // The narrower orientation is usually portrait. No cell count is assumed from the launcher.
            val bounds = manager.getAppWidgetSizes(id).filter { it.height.value > 0 && it.width.value > 0 }.minByOrNull { it.width.value }
            checkNotNull(bounds) { "Launcher supplied no valid size for $kind widget $id" }
            val preview = kind.sizes.minBy {
                abs(it.width - bounds.width.value) + abs(it.height - bounds.height.value)
            }
            Placement(kind,manager.getAppWidgetId(id),appearance(context,id,kind),preview)
        }
    }
}

internal suspend fun saveAppearance(context: Context, placed: Placement) {
    val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(placed.id)
    check(info?.provider == ComponentName(context, placed.kind.receiverClass)) {
        "Widget ${placed.id} no longer belongs to ${placed.kind}. Open My widgets again."
    }
    val id = GlanceAppWidgetManager(context).getGlanceIdBy(placed.id)
    updateAppWidgetState(context, id) {
        it[DESIGN] = placed.look.encode()
        it[REDRAW_STAMP] = System.currentTimeMillis()
    }
    placed.kind.make().update(context, id)
}

// Only a successful system pin supplies an id. A cancelled request never alters any other copy.
internal fun requestPlacement(context: Context, kind: WidgetKind, design: Appearance, preview: RemoteViews? = null): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT < 26 || !manager.isRequestPinAppWidgetSupported) return false
    val intent = Intent(context, WidgetPinned::class.java).setAction(UUID.randomUUID().toString())
        .putExtra(PIN, design.encode()).putExtra("kind", kind.name)
    val flags = PendingIntent.FLAG_ONE_SHOT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
    val success = PendingIntent.getBroadcast(context, 0, intent, flags)
    val extras = Bundle().apply { if (preview != null) putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, preview) }
    return manager.requestPinAppWidget(ComponentName(context, kind.receiverClass), extras, success)
}

internal class WidgetPinned : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val placed = Placement(WidgetKind.valueOf(requireNotNull(intent.getStringExtra("kind"))),
            intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID),
            Appearance.decode(requireNotNull(intent.getStringExtra(PIN))))
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { saveAppearance(context, placed) } finally { pending.finish() }
        }
    }
}
