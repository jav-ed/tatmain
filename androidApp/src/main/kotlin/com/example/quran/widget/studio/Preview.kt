package com.example.quran.widget.studio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.quran.QuranApplication
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.widget.WidgetKind
import com.example.quran.widget.design.WidgetSize
import com.example.quran.widget.appearance.Appearance
import com.example.quran.widget.design.WidgetData
import com.example.quran.widget.design.drawing.Drawing

@Composable
internal fun Preview(data: WidgetData, kind: WidgetKind, look: Appearance, size: WidgetSize, modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as QuranApplication
    val density = LocalDensity.current
    val ready = readyPlaces()
    val thumbnail = look.scene(data.home)?.let { !ready.has(it) } == true
    // A changed ayah must not re-render the gallery's landscape, timetable and calendar.
    val input = if (kind == WidgetKind.Player) data else data.copy(player = null)
    val art by produceState<Drawing?>(null,input,kind,look,size,density,thumbnail) {
        value = app.widgetDrawing.render(kind,data,look,size.width,size.height,false,density.density,density.fontScale,thumbnail=thumbnail)
    }
    val frame = modifier.aspectRatio(size.ratio).border(.6.dp,QuranTheme.colors.divider,RoundedCornerShape((2800/minOf(size.width,size.height)).toInt().coerceAtMost(49)))
    val shown = art
    if (shown != null) Image(shown.bitmap.asImageBitmap(),shown.description,frame,contentScale=ContentScale.FillBounds)
    else Box(frame.background(QuranTheme.colors.surface,RoundedCornerShape(20.dp)))
}
