package com.example.quran.widget.design

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.DpSize
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.layout.fillMaxSize
import com.example.quran.QuranApplication
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.player.PlayerCard
import com.example.quran.widget.player.playerViews
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.quran.widget.appearance.appearance
import com.example.quran.widget.design.drawing.Drawing
import com.example.quran.widget.redraw.WidgetRedraw
import com.example.quran.widget.redraw.rememberRedrawn

/** Exact sizes keep the lettering round on launchers with different grids. Never send a bitmap for every design. */
internal abstract class DrawnWidget(private val kind: WidgetKind) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        WidgetRedraw.listen(context)
        val app = context.applicationContext as QuranApplication
        // The player only needs the surrounding theme and sky once in a Glance session.
        val surroundings = if (kind == WidgetKind.Player) widgetData(context, false) else null
        suspend fun load(): Snapshot {
            val base = surroundings ?: widgetData(context, kind == WidgetKind.Reading)
            val data = if (kind == WidgetKind.Player) {
                val state = withContext(Dispatchers.Main.immediate) {
                    app.widgetPlayback.watchIfPlaced(app.player)
                    app.player.state.value
                }
                base.copy(player = PlayerCard.current(app, state))
            } else {
                WidgetRedraw.scheduleNext(context,kind,base.redraw(kind))
                base
            }
            val look = appearance(context,id,kind)
            val sizes = GlanceAppWidgetManager(context).getAppWidgetSizes(id)
            val metrics = context.resources.displayMetrics
            val share = metrics.widthPixels * metrics.heightPixels / sizes.size.coerceAtLeast(2)
            return Snapshot(data) { size -> app.widgetDrawing.render(kind,data,look,size.width.value,size.height.value,true,
                metrics.density,context.resources.configuration.fontScale,share.coerceAtMost(950000)) }
        }
        val playerId = if (kind == WidgetKind.Player) GlanceAppWidgetManager(context).getAppWidgetId(id) else null
        val first = load()
        provideContent {
            val snapshot = rememberRedrawn(first) { load() }
            val size = LocalSize.current
            val drawing by produceState<Pair<Snapshot, Drawing>?>(null, snapshot, size) {
                val drawn = snapshot.draw(size)
                // Only a face that moves asks for steps. When it is resized to another face, the last step still comes and nothing sets a new one.
                drawn.stepAt?.let { WidgetRedraw.scheduleStep(context, kind, it) }
                value = snapshot to drawn
            }
            drawing?.let { (rendered, art) ->
                val modifier = GlanceModifier.fillMaxSize().appWidgetBackground()
                if (playerId != null) {
                    AndroidRemoteViews(art.playerViews(context, playerId, checkNotNull(rendered.data.player), size), modifier)
                } else {
                    AndroidRemoteViews(art.views(context,size.height.value), modifier
                        .clickable(actionStartActivity(openWidget(context,kind,rendered.data))))
                }
            }
        }
    }

    private class Snapshot(val data: WidgetData, val draw: suspend (DpSize) -> Drawing)
}
