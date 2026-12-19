package com.example.quran.widget.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.QuranApplication
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.widget.appearance.PaperStyle

@Composable
internal fun PaperChoices(selected: PaperStyle, choose: (PaperStyle) -> Unit) {
    val renderer = (LocalContext.current.applicationContext as QuranApplication).widgetDrawing
    val colors = QuranTheme.colors
    val shape = RoundedCornerShape(14.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 326.dp || LocalDensity.current.fontScale > 1.14f) 2 else 4
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PaperStyle.entries.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { style ->
                        val active = style == selected
                        val ink = if (active) colors.ornamentText else colors.textSecondary
                        Column(
                            Modifier.weight(1f).clip(shape).selectable(active, role = Role.RadioButton) { choose(style) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Canvas(Modifier.fillMaxWidth().height(57.dp).clip(shape)
                                .border(if (active) 2.dp else 1.dp, if (active) ink else colors.divider, shape)) {
                                renderer.paperSample(drawContext.canvas.nativeCanvas, style, colors, size.width, size.height)
                            }
                            QuranText(style.title, QuranTheme.typography.caption, color = ink)
                        }
                    }
                }
            }
        }
    }
}
