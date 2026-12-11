package com.example.quran.feature.player.sheet

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.model.AyahRef

/**
 * What stands on the first page of the sheet for [ayah]: the ayah before it, the ayah itself and the one after it, drawn by whoever holds the words of the Quran (the player never imports the reader, so the
 * screens that join the two hand it in, as they hand in the face of the reciter). [onNow] is told where [ayah] stands in the page, its top and its height in pixels, so the page can keep it in view.
 */
typealias AyahLens = @Composable (ayah: AyahRef, onNow: (top: Int, height: Int) -> Unit) -> Unit

// At least this much of the ayah before stays above the ayah that is recited, and of the ayah after it below, when the page is scrolled to it, so the eye sees that it has come from somewhere and goes on.
private val PEEK = 28.dp

/**
 * The first page of the sheet, the one that follows the recitation: the ayah that is recited, with the one before and the one after it, in the words the reader has chosen. When the recitation goes on to the next ayah the
 * view fades over to it, and while a finger drags the seek bar it shows the ayah under the finger ([shown], [scrubbing]), so the listener sees where the bar will take them before they let go. The three are taller
 * than the room [viewport] (pixels) gives them more often than not: the page is then scrolled to [shown], in the middle with some of its neighbours above and below, or, when it is longer than the room, at its
 * beginning, and it stays under the listener's own finger afterwards. Two taps on the ayat call [onOpenReader]. Only for a recitation that says which ayah it is at; one that plays a whole surah has [WholeSurahPage] instead.
 */
@Composable
internal fun CurrentAyahPage(state: PlayerState.Playing, shown: Int, scrubbing: Boolean, scroll: ScrollState, viewport: Int, lens: AyahLens, onOpenReader: () -> Unit) {
    check(state.following) { "The page of the ayah that is recited needs a recording that says which ayah it is at; a recording played whole has WholeSurahPage: ${state.reciter.id}, ${state.ayah}" }
    val surah = state.ayah.surah
    var nowTop by remember { mutableIntStateOf(0) }
    var nowHeight by remember { mutableIntStateOf(0) }
    val peek = with(LocalDensity.current) { PEEK.roundToPx() }
    // At once and not glided: the view fades over to the new ayah, and a glide under that would move the old one while it goes. The room is read when the effect runs and is no key of it, but that it is
    // known is: a room that changes later (the line "Loading audio" under the page comes and goes) must not take the page out of the listener's hands.
    LaunchedEffect(shown, nowTop, nowHeight, viewport > 0) { scroll.scrollTo(scrollTarget(nowTop, nowHeight, viewport, peek)) }
    if (scrubbing) {
        // A finger drags the bar: the page changes at once, with no fade (a finger that drags over many ayat would only see a blur of fades), and it is one page. AnimatedContent keeps the page that goes until its
        // exit is over, even an exit that is none, so a page that changes at every pace of the finger was laid out twice at every one of them, the Arabic and the translations of three ayat each time
        // (Design/Navigation/ayah_Scrubber.md, "What a move costs").
        lens(AyahRef(surah, shown)) { top, height ->
            nowTop = top
            nowHeight = height
        }
        return
    }
    val fade = motionSpec<Float>()
    AnimatedContent(
        targetState = shown,
        // Two taps on the ayat open the full reader at the ayah that plays, where the eye already is (owner, 2026-12-03); the expand button in the header is the same for those who do not know it.
        // Only the double tap is listened for, so a single tap, a scroll and a hold are left to the page as before.
        modifier = Modifier.fillMaxWidth().pointerInput(onOpenReader) { detectTapGestures(onDoubleTap = { onOpenReader() }) },
        // The view fades from one ayah to the next. The size does not glide in either: the next ayah may be much longer or shorter, and a glide would move the page under the eye.
        transitionSpec = { (fadeIn(fade) togetherWith fadeOut(fade)).using(null) },
        label = "current ayah",
    ) { number ->
        // Only the ayah that is meant to be shown tells where it stands, not the one that is fading out.
        lens(AyahRef(surah, number)) { top, height ->
            if (number == shown) {
                nowTop = top
                nowHeight = height
            }
        }
    }
}

// The ayah that is recited in the middle of the room, with as much of the ones around it above and below as fits, when it fits with a little of each; longer than that, at its beginning, with a little of
// the ayah before above it. The page does not scroll below zero, so the first ayah of a surah (none before it) stands at the top.
private fun scrollTarget(top: Int, height: Int, viewport: Int, peek: Int): Int =
    if (height + 2 * peek > viewport) (top - peek).coerceAtLeast(0) else (top - (viewport - height) / 2).coerceAtLeast(0)
