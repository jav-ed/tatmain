package com.example.quran.feature.home.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.home.HomeSettings
import com.example.quran.feature.home.HomeFace
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.feature.home.restingMarks
import com.example.quran.core.design.scene.SkyNow

// The phone the copy is laid out on, and then drawn smaller: the home lays itself out for a phone, so the copy is that phone seen from further away. A small phone, so the copy is not tall.
private val PHONE_WIDTH = 360.dp
private val PHONE_HEIGHT = 640.dp

// The strips of a typical phone (its status bar, its gesture area), so the copy keeps the room the home keeps on any phone and looks the same on every device.
private val PHONE_INSETS = WindowInsets(top = 28.dp, bottom = 16.dp)

private val CORNER = 12.dp

/**
 * A small copy of the home as it opens now: its picture in the sky of this moment, the day, the pill about the next prayer and the marks at the edges, drawn by the same code as the home
 * ([HomeFace]), so a choice of the page (a slide that brings nothing, the pill or the arrows switched off) shows in it at once. It is [width] wide and as tall as that makes a phone. It
 * stands still, answers no touch (the page puts its own on it) and is no node for a screen reader, which has the rows of the page.
 */
@Composable
internal fun HomeMiniature(settings: HomeSettings, sky: SkyNow, day: DateLines, prayerLine: PrayerLineText, width: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(CORNER)
    Box(modifier.size(width, PHONE_HEIGHT * (width / PHONE_WIDTH)).clip(shape).border(HAIRLINE, QuranTheme.colors.divider, shape).clearAndSetSemantics { }) {
        Box(
            Modifier.layout { measurable, constraints ->
                // The face is laid out on the whole phone and drawn at the scale that makes the phone as wide as the copy.
                val phone = measurable.measure(Constraints.fixed(PHONE_WIDTH.roundToPx(), PHONE_HEIGHT.roundToPx()))
                val scale = constraints.maxWidth / phone.width.toFloat()
                layout(constraints.maxWidth, constraints.maxHeight) {
                    phone.placeWithLayer(0, 0) {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            },
        ) {
            HomeFace(settings.copy(moving = false), sky, day, prayerLine, restingMarks(), atOnce = true, insets = PHONE_INSETS)
        }
    }
}
