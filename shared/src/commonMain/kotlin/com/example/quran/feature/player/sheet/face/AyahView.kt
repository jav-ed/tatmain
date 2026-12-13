package com.example.quran.feature.player.sheet.face

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.model.AyahRef

/**
 * What stands on the face of the player for [ayah]: the ayah itself and the one after it, drawn by whoever holds the words of the Quran (the player never imports the reader, so the screens that join the two hand it in,
 * as they hand in the face of the reciter). [onNow] is told where [ayah] stands in the view, its top and its height in pixels, so the face can keep it in view while it is read below the controls.
 */
typealias AyahLens = @Composable (ayah: AyahRef, onNow: (top: Int, height: Int) -> Unit) -> Unit

/**
 * The view of the face that follows the recitation: the ayah that is recited, whole, with its translations and the ayah after it, in the words the reader has chosen. When the recitation goes on to the next ayah the
 * view fades over to it, and while a finger drags the seek bar it shows the ayah under the finger ([shown], [scrubbing]), so the listener sees where the bar will take them before they let go. Two taps on the ayat
 * call [onOpenReader]. Only for a recitation that says which ayah it is at; one that plays a whole surah has [WholeSurahPage] instead.
 */
@Composable
internal fun AyahView(state: PlayerState.Playing, shown: Int, scrubbing: Boolean, lens: AyahLens, onNow: (top: Int, height: Int) -> Unit, onOpenReader: () -> Unit) {
    check(state.following) { "The view of the ayah that is recited needs a recording that says which ayah it is at; a recording played whole has WholeSurahPage: ${state.reciter.id}, ${state.ayah}" }
    val surah = state.ayah.surah
    if (scrubbing) {
        // A finger drags the bar: the view changes at once, with no fade (a finger that drags over many ayat would only see a blur of fades), and it is one view. AnimatedContent keeps the view that goes until its
        // exit is over, even an exit that is none, so a view that changes at every pace of the finger was laid out twice at every one of them, the Arabic and the translations of the ayat each time
        // (Design/Navigation/ayah_Scrubber.md, "What a move costs").
        lens(AyahRef(surah, shown), onNow)
        return
    }
    val fade = motionSpec<Float>()
    AnimatedContent(
        targetState = shown,
        // Two taps on the ayat open the full reader at the ayah that plays, where the eye already is (owner, 2026-12-03); the way down and the doors are for the rest.
        // Only the double tap is listened for, so a single tap, a scroll and a hold are left to the face as before.
        modifier = Modifier.fillMaxWidth().pointerInput(onOpenReader) { detectTapGestures(onDoubleTap = { onOpenReader() }) },
        // The view fades from one ayah to the next. The size does not glide in either: the next ayah may be much longer or shorter, and a glide would move the face under the eye.
        transitionSpec = { (fadeIn(fade) togetherWith fadeOut(fade)).using(null) },
        label = "current ayah",
    ) { number ->
        // Only the ayah that is meant to be shown tells where it stands, not the one that is fading out.
        lens(AyahRef(surah, number)) { top, height -> if (number == shown) onNow(top, height) }
    }
}
