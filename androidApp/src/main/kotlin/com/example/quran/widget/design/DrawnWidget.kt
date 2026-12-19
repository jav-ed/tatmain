package com.example.quran.widget.design

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.unit.DpSize
import androidx.glance.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.layout.fillMaxSize
import com.example.quran.QuranApplication
import com.example.quran.widget.WidgetKind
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
        suspend fun load(): Snapshot {
            val data = widgetData(context, kind == WidgetKind.Reading)
            WidgetRedraw.scheduleNext(context,kind,data.redraw(kind))
            val look = appearance(context,id,kind)
            val sizes = GlanceAppWidgetManager(context).getAppWidgetSizes(id)
            val metrics = context.resources.displayMetrics
            val share = metrics.widthPixels * metrics.heightPixels / sizes.size.coerceAtLeast(2)
            return Snapshot(data) { size -> app.widgetDrawing.render(kind,data,look,size.width.value,size.height.value,true,
                metrics.density,context.resources.configuration.fontScale,share.coerceAtMost(950000)) }
        }
        val first = load()
        provideContent {
            val snapshot = rememberRedrawn(first) { load() }
            val size = LocalSize.current
            val drawing by produceState<Drawing?>(null,snapshot,size) { value = snapshot.draw(size) }
            drawing?.let {
                AndroidRemoteViews(it.views(context,size.height.value), GlanceModifier.fillMaxSize().appWidgetBackground()
                    .clickable(actionStartActivity(openWidget(context,kind,snapshot.data))))
            }
        }
    }

    private class Snapshot(val data: WidgetData, val draw: suspend (DpSize) -> Drawing)
}
