package com.example.quran.core.design.components.controls.seek.bar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.seek.lens.SeekRuler
import com.example.quran.core.language.words.SharedControlsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SurahsListText

/** The test tag and description of the seek bar, see [AyahSlider]. The toggle that shows the bar in the reader has a name of its own, close to this one, so a screen reader tells the two apart. */
val AYAH_SLIDER_DESCRIPTION: String get() = SharedControlsText.goToAyah

/**
 * A seek bar over the ayat of a surah (feature A1): from the first ayah to number [count], with its thumb at [ayah]. The bar itself, its tap, its drag and its set-progress action for the
 * screen reader are the shared [SeekBar], which the adhan player uses over the milliseconds of a recording. [onDrag] says which ayah the finger is at while it is down (null when it lets
 * go), so the screen can show that ayah before the final choice: the player sheet shows its page before the recitation goes there, the reader scrolls its text to it. The bar lies in `core` since
 * the reader uses it too (2026-11-07), and a feature never imports another.
 *
 * It is the one bar that has a ruler: Al-Baqarah has 286 ayat on a bar about 330 dp wide, so the finger needs the ayah in large figures and the ayat around it to aim by, and a way to steer finer
 * than the bar by going up ([SeekRuler]). The words of the lens are ours: "Ayah" and "of 286" frame the number, and the hint says what going up does, in the words the app uses for it (ayah by ayah).
 */
@Composable
fun AyahSlider(ayah: Int, count: Int, onSeek: (Int) -> Unit, modifier: Modifier = Modifier, onDrag: (Int?) -> Unit = {}, keepsPlace: Boolean = false) {
    val ruler = rememberAyahWords(count)
    SeekBar({ ayah }, min = 1, max = count, onSeek = onSeek, description = AYAH_SLIDER_DESCRIPTION, stateText = { SharedPagesText.ayahOf(it, count) }, modifier = modifier, onDrag = onDrag, ruler = ruler, keepsPlace = keepsPlace)
}

/** The words of the lens over the ayat of a surah of [count] ayat, one wording wherever a finger steers through ayat (the slider, the slide on the player bar, [SlideSeek], the reader's edge slider). */
@Composable
fun rememberAyahWords(count: Int): SeekRuler = remember(count) { SeekRuler(caption = SharedControlsText.ayah, total = SurahsListText.of(count), hint = SharedControlsText.slideUp) }
