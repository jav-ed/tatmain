package com.example.quran.core.design.components.loading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.language.words.PlayerQueueText
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.DrawOnIcon
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.ReadingNameText
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.LoaderAction
import com.example.quran.core.download.READING_DONE_WORDS
import com.example.quran.core.download.ReadingLoad
import com.example.quran.core.download.ReadingLoader

/** The first install of the Quran text, for the places that show where it stands. Where nothing installs it (a test of a screen on its own, a preview) it is quiet. */
val LocalReadingLoader = staticCompositionLocalOf { ReadingLoader(MutableStateFlow<ReadingLoad>(ReadingLoad.Quiet)) { } }

/**
 * The bar at the foot of the page while the Quran is being prepared (First run: Project_Manag/Docs/First_Run/loader.md): one calm rounded card, the family of the player card it stands above,
 * with the Bismillah that every loading banner carries, what is happening, the three steps ([LoaderSteps]) and, when it has stopped, why and the one thing to do. It leaves when the text is here.
 * [hidden] keeps it away from the page that is not the place for it (the welcome). [aboveSystemBar] says whether it is the lowest thing on the page, so it keeps clear of the system's navigation bar.
 */
@Composable
fun ReadingLoaderBar(loader: ReadingLoader, onOpenDownloads: () -> Unit, hidden: Boolean, aboveSystemBar: Boolean, modifier: Modifier = Modifier) {
    val load by loader.load.collectAsState()
    // What stays on the bar while it leaves: the last thing it said, not an empty card.
    var last by remember { mutableStateOf<ReadingLoad>(ReadingLoad.Quiet) }
    if (load !is ReadingLoad.Quiet) last = load
    val fade = motionSpec<Float>()
    AnimatedVisibility(
        visible = load !is ReadingLoad.Quiet && !hidden,
        modifier = modifier,
        enter = expandVertically(motionSpec()) + fadeIn(fade),
        exit = shrinkVertically(motionSpec()) + fadeOut(fade),
    ) {
        val colors = QuranTheme.colors
        val card = RoundedCornerShape(CARD_CORNER)
        // The area under the card paints the color of the page too, so no strip of another color shows under it at the system navigation bar.
        Box(Modifier.fillMaxWidth().background(colors.background).then(if (aboveSystemBar) Modifier.navigationBarsPadding() else Modifier), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s)
                    .paper(card).padding(Spacing.m)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                // The room inside the card decides how the steps stand: side by side, or one under the other.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stacked = !stepsFitInARow(maxWidth, LocalDensity.current.fontScale)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        LoaderContent(last, stacked) { action -> if (action == LoaderAction.OpenDownloads) onOpenDownloads() else loader.perform(action) }
                    }
                }
            }
        }
    }
}

/** What the loader says for one [load]: the steps while the text comes, the reason and the one action when it stopped, the thanks when it is here. */
@Composable
internal fun LoaderContent(load: ReadingLoad, stacked: Boolean, onAction: (LoaderAction) -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    when (load) {
        ReadingLoad.Quiet -> Unit
        is ReadingLoad.Working -> {
            val words = typography.body.copy(textDirection = TextDirection.ContentOrLtr)
            val numbers = typography.caption.copy(textDirection = TextDirection.ContentOrLtr)
            if (stacked) {
                // No room beside each other: the Bismillah and the bytes share a line, the words have the next one to themselves.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    QuranText(PlayerQueueText.bismillah, typography.caption, Modifier.loadingLight(), color = colors.ornament)
                    load.numbers?.let { QuranText(it, numbers, color = colors.textSecondary) }
                }
                ReadingNameText(load.step.words, words)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    QuranText(PlayerQueueText.bismillah, typography.caption, Modifier.loadingLight(), color = colors.ornament)
                    ReadingNameText(load.step.words, words, Modifier.weight(1f))
                    load.numbers?.let { QuranText(it, numbers, color = colors.textSecondary) }
                }
            }
            LoaderSteps(load.step, load.fraction, stacked)
        }
        is ReadingLoad.Stopped -> {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                LucideIcon(LucideIcons.CircleAlert, colors.textSecondary, Modifier.padding(top = 2.dp))
                ReadingNameText(load.why, typography.body.copy(textDirection = TextDirection.ContentOrLtr), Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextButton(load.action.word, { onAction(load.action) }) }
        }
        ReadingLoad.Done -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                DrawOnIcon(LucideIcons.Check, colors.accent)
                ReadingNameText(READING_DONE_WORDS, typography.entry.copy(textDirection = TextDirection.ContentOrLtr), color = colors.ornamentText)
            }
            LoaderSteps(running = null, fraction = null, stacked = stacked)
        }
    }
}

private val CARD_CORNER = 18.dp
