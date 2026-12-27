package com.example.quran.feature.surahsheet.rail

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.seek.bar.StepTicker
import com.example.quran.core.design.components.controls.seek.bar.detectScrub
import com.example.quran.core.design.components.controls.seek.lens.Ruler
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.components.controls.seek.lens.ScrubState
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.RevelationPlace
import kotlin.math.abs
import kotlin.math.roundToInt

/** What a screen reader calls the rail of the surahs; the surah it stands at is its state. */
val SURAH_RAIL: String get() = SurahsListText.byNumber

/**
 * The hairline of [SurahRail] with its thumb, one cell of its width for each surah (the thumb stands in the middle of the cell). A tap picks the surah under it; a drag steers it like a seek bar that has a
 * ruler ([detectScrub], [ScrubGear]: going up goes surah by surah), and [onShow] gets the surah the finger lets go at. A finger that comes down on the thumb keeps it and carries on from there. While
 * [shown] is not [current] a ring stands at [current]. A move draws and places the thumb and composes nothing ([ScrubState]).
 */
@Composable
internal fun RailTrack(metadata: QuranMetadata, current: Int, shown: Int, scrub: ScrubState, onShow: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    val count = metadata.surahs.size
    var width by remember { mutableIntStateOf(0) }
    val ticker = remember { StepTicker() }
    val ticks by rememberUpdatedState(rememberTicks())
    val latestShown by rememberUpdatedState(shown)
    val latestShow by rememberUpdatedState(onShow)
    val grabPx = with(density) { GRAB.toPx() }

    fun cell() = width.toFloat() / count
    fun surahAt(x: Float) = (x / cell()).toInt().coerceIn(0, count - 1) + 1
    // Under the finger while it holds the rail, otherwise the surah that is shown. Read by the drawing, the placing of the thumb and the screen reader, never by the composition.
    fun position(): Float = if (scrub.holding) scrub.position else latestShown.toFloat()
    fun centre(position: Float) = (position - 0.5f) * cell()
    fun coarseDpPerStep() = with(density) { cell().toDp().value }

    fun begin(x: Float): Float {
        val start = if (abs(x - centre(latestShown.toFloat())) <= grabPx) latestShown else surahAt(x)
        ticker.reset(start.toFloat(), Ruler.finestUnit(ScrubGear.dpPerStep(0f, coarseDpPerStep())))
        return start.toFloat()
    }

    fun change(position: Float, lift: Float) {
        val liftDp = with(density) { lift.toDp().value }
        scrub.hold(position, liftDp)
        val unit = Ruler.finestUnit(ScrubGear.dpPerStep(ScrubGear.zoom(liftDp), coarseDpPerStep()))
        if (ticker.crossed(position, unit)) ticks.step(fine = unit == 1)
    }

    val thumb by animateDpAsState(if (scrub.holding) HELD_THUMB else THUMB, motionSpec(Motion.QUICK_MILLIS), label = "rail thumb")
    val thumbPx = with(density) { thumb.toPx() }

    Box(
        modifier
            .height(HEIGHT)
            .onSizeChanged { width = it.width }
            .pointerInput(count) { detectTapGestures { latestShow(surahAt(it.x)) } }
            .pointerInput(count) {
                detectScrub(
                    begin = ::begin,
                    steer = { position, dx, lift -> with(density) { ScrubGear.move(position, dx.toDp().value, lift.toDp().value, coarseDpPerStep(), 1, count) } },
                    onChange = ::change,
                    onEnd = { position ->
                        // The surah is told before the finger is let go, so no frame shows the thumb back at the old one.
                        if (position != null) latestShow(position.roundToInt())
                        scrub.release()
                    },
                )
            }
            // A node of its own, with the surah the rail stands at: the sheet around it would swallow it.
            .semantics(mergeDescendants = true) {
                val surah = metadata.surah(position().roundToInt())
                contentDescription = SURAH_RAIL
                stateDescription = SurahsListText.spoken(surah.number, surah.transliteratedName, surah.revelationPlace.placeName)
                progressBarRangeInfo = ProgressBarRangeInfo(surah.number.toFloat(), 1f..count.toFloat())
                setProgress { target -> latestShow(target.roundToInt().coerceIn(1, count)); true }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val middle = size.height / 2
            val step = size.width / count
            val line = LINE.toPx()
            val stretch = STRETCH.toPx()
            drawRoundRect(colors.divider, Offset(0f, middle - line / 2), Size(size.width, line), CornerRadius(line / 2))
            for (surah in metadata.surahs) {
                if (surah.revelationPlace != RevelationPlace.Medinan) continue
                // A touch wider than its cell, so neighbours join without a seam.
                drawRect(colors.ornament, Offset((surah.number - 1) * step, middle - stretch / 2), Size(step + 0.25.dp.toPx(), stretch))
            }
            if (position().roundToInt() != current) {
                val place = Offset((current - 0.5f) * step, middle)
                drawCircle(colors.surface, RING.toPx(), place)
                drawCircle(colors.accent, RING.toPx(), place, style = Stroke(2.dp.toPx()))
            }
        }
        Box(
            Modifier
                .offset { IntOffset((centre(position()) - thumbPx / 2).roundToInt(), 0) }
                .size(thumb)
                .shadow(2.dp, CircleShape)
                .background(colors.surface, CircleShape)
                .padding(THUMB_RIM)
                .background(colors.accent, CircleShape),
        )
    }
}

private val HEIGHT = 44.dp
private val LINE = 2.dp
private val STRETCH = 4.dp
private val RING = 5.dp
private val THUMB = 20.dp
private val HELD_THUMB = 24.dp
private val THUMB_RIM = 3.dp
private val GRAB = 22.dp
