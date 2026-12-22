package com.example.quran.feature.player.full

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.quran.core.audio.LitWord
import com.example.quran.core.design.backdrop.scene.softVeil
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.scrollFade
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.model.AyahRef
import kotlin.math.roundToInt

/** Draws one ayah for the full view and says how tall its Arabic is, in pixels, so a long one can follow the recitation. */
typealias AyahWords = @Composable (ayah: AyahRef, onArabicHeight: (Int) -> Unit) -> Unit

/**
 * One ayah in the middle of the scene, whole. One that is taller than its room scrolls: where the source times words it follows the word that is recited, a few lines at a time and never word by word,
 * until the listener scrolls it themselves; then it stays theirs until the next ayah.
 */
@Composable
internal fun WordsStage(ayah: AyahRef, word: () -> LitWord?, veil: Color, words: AyahWords) {
    val scroll = rememberScrollState()
    var arabicHeight by remember { mutableIntStateOf(0) }
    var theirs by remember { mutableStateOf(false) }
    LaunchedEffect(scroll) { scroll.interactionSource.interactions.collect { if (it is DragInteraction.Start) theirs = true } }
    val lit by rememberUpdatedState(word)
    val glide = motionSpec<Float>()
    LaunchedEffect(ayah) {
        snapshotFlow { lit()?.takeIf { it.ayah == ayah && !theirs }?.let { it.word * arabicHeight.toFloat() / it.words } }.collect { reached ->
            if (reached == null || scroll.maxValue == 0) return@collect
            val inView = reached - scroll.value
            if (inView > scroll.viewportSize * TURN_AT || inView < 0f) scroll.animateScrollTo((reached - scroll.viewportSize * TURN_TO).roundToInt().coerceIn(0, scroll.maxValue), glide)
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().softVeil(veil).scrollFade(scroll).verticalScroll(scroll), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.l)) { words(ayah) { arabicHeight = it } }
        }
    }
}

// Once the recited word is two thirds down the view, its line goes up to the first quarter.
private const val TURN_AT = .66f
private const val TURN_TO = .25f
