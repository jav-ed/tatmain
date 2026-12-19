package com.example.quran.widget.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.widget.appearance.TimetableLayout

/** Use the actual clock and a diagram of the positions, so no fictitious times enter a preview. */
@Composable
internal fun TimetableChoices(state: PrayerWidgetState, selected: TimetableLayout, choose: (TimetableLayout) -> Unit) {
    val choices = TimetableLayout.entries
    val colors = QuranTheme.colors
    val styles = QuranTheme.typography
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (state !is PrayerWidgetState.Ready || state.next.clock.length>5 || maxWidth < 320.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) {
            SegmentedTabs(choices.map { it.title },selected.ordinal,{ choose(choices[it]) })
            return@BoxWithConstraints
        }
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { option ->
                val active = option == selected
                val ink = if (active) colors.ornamentText else colors.textSecondary
                val shape = RoundedCornerShape(13.dp)
                Column(Modifier.weight(1f).clip(shape).selectable(active, role = Role.RadioButton) { choose(option) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().height(64.dp).clip(shape).background(if(active) colors.background else colors.highlight)
                        .border(1.dp, if(active) ink else colors.divider,shape),contentAlignment = Alignment.Center) {
                        val focus = option == TimetableLayout.Focus
                        val list = option == TimetableLayout.List
                        val shift = if (list) (-10).dp else 0.dp
                        QuranText(state.next.clock, if(focus && state.next.clock.length<=5) styles.entry else styles.label,
                            Modifier.offset(x=shift,y=if(focus || list) 0.dp else (-11).dp),color=ink,maxLines=1)
                        if (!focus) Canvas(Modifier.fillMaxSize()) {
                            val columns = when (option) {
                                TimetableLayout.List -> 1
                                TimetableLayout.Grid -> 3
                                else -> 6
                            }
                            val gap = if(list) 13.dp.toPx() else size.width*.78f / columns
                            val start = if(list) size.width*.79f else size.width*.11f
                            val top = if(list) 13.dp.toPx() else (if(columns==3) 36 else 41).dp.toPx()
                            repeat(6) { i ->
                                drawRoundRect(ink, Offset(start+gap*(i%columns),top+7.dp.toPx()*(i/columns)),
                                    Size(gap*.75f,3.dp.toPx()),CornerRadius(1.dp.toPx()),alpha=if (i==2) 1f else .65f)
                            }
                        }
                    }
                    QuranText(option.title,styles.caption,color=ink)
                }
            }
        }
    }
}
