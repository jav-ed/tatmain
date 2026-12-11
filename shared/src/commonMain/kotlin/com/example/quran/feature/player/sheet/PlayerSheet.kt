package com.example.quran.feature.player.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.FAULT_REPORTED
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.SpanProgress
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.controls.UnderlineTabs
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.scrollFade
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.PageNames
import com.example.quran.core.design.scene.window.SceneView

/** What a screen reader offers for pulling the sheet up: the full reader at the ayah that plays. */
const val OPEN_IN_READER = "Open in the reader"

/** The three pages of the sheet: the ayah that is recited with the ones around it, where to go from there, and how it plays. */
private val Pages = listOf("Current ayah", "Go to", "Options")

// The sheet stands at this share of the height that is free, at most this high, so it is as tall under every page and the tabs stay under the finger when it is switched. Where it would be lower than
// PINNED_FROM (a phone on its side) the foot no longer has room to stay in place, and goes to the end of the page, which scrolls.
private const val SHEET_SHARE = 0.86f
private val SHEET_MAX = 780.dp
private val PINNED_FROM = 520.dp

/**
 * The player in full, a sheet that opens from the player bar (feature A1). At the top the name of the surah with where the recitation is, in whose voice (the face of the reciter) and the way to all surahs; pulled up the sheet opens the full reader at the ayah that plays, pulled down it closes (SheetHost). Under them three
 * pages, one tab each. "Current ayah" ([CurrentAyahPage]) follows the recitation: the ayah before, the one that is recited and the one after, drawn by [ayahLens] because the words of the Quran are drawn by the
 * reader's own pieces. "Go to" ([GoToPage]) is the way out of the sheet: to the reader at this ayah, a skip of five or ten ayat and the other surahs (any of them through "Go to a surah", which the sheet changes over to). "Options" ([OptionsPage]) is how it plays: the
 * reciter, speed, repeating each ayah, what happens when the surah ends, the sleep timer and stopping. The foot ([Transport]) is the same under all three, so a recitation is paused or stepped from wherever the listener is.
 * With a [scene] the head stands on the land of the home's picture at this hour ([PlayerHead]); a recording played whole shows it instead in a window on its first page.
 * It acts at once and stays open, like the reading sheet, so a change can be heard behind it. A recitation that plays a whole surah without marks has no ayah to show or to step by: its first page is
 * [WholeSurahPage], which says why and leads on, and the foot is the round button alone.
 */
@Composable
fun PlayerSheet(
    state: PlayerState.Playing,
    surahName: String,
    reciterMark: @Composable (Reciter) -> Unit,
    ayahLens: AyahLens,
    steps: SurahSteps,
    actions: PlayerActions,
    options: PlayerOptions,
    scene: SceneView?,
    modifier: Modifier = Modifier,
) {
    // The sheet opens on what plays now, every time.
    var page by remember { mutableIntStateOf(0) }
    // The ayah the finger is at while it drags the seek bar: the line under the name and the first page show it at once, before the recitation goes there. Null while no finger is on the bar.
    var scrubbed by remember { mutableStateOf<Int?>(null) }
    // The room the page has between the tabs and the foot, in pixels: the first page centres the ayah that is recited in it.
    var viewport by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        val height = minOf(maxHeight * SHEET_SHARE, SHEET_MAX)
        val pinned = height >= PINNED_FROM
        // The frame does not scroll: the name, the tabs and the foot stay in place, and only the page between them scrolls.
        SheetSurface(Modifier.height(height), scrolls = false) {
            // A recording played whole shows the scene in the window of its first page, so its head stays on paper: the same scene twice, one above the other, is one too many.
            PlayerHead(state.reciter, surahName, headline(state, scrubbed), reciterMark, actions.onShowAllSurahs, scene.takeIf { state.following })
            if (state.note != null) NoteLine(state.note) else if (state.reciter.faultReported(state.ayah.surah)) NoteLine(FAULT_REPORTED)
            UnderlineTabs(Pages, page, { page = it })
            // Each page has its own place in the scroll and starts at the top.
            Box(Modifier.weight(1f).fillMaxWidth().onSizeChanged { viewport = it.height }) {
                key(page) {
                    val scroll = rememberScrollState()
                    // A line that the edge of the room cuts through fades out, so a page that goes on reads as one that goes on.
                    Column(Modifier.fillMaxSize().scrollFade(scroll).verticalScroll(scroll).padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        when (page) {
                            0 -> if (state.following) {
                                CurrentAyahPage(state, shown = scrubbed ?: state.ayah.ayah, scrubbing = scrubbed != null, scroll = scroll, viewport = viewport, lens = ayahLens, onOpenReader = actions.onShowInReader)
                            } else {
                                WholeSurahPage(actions, scene)
                            }
                            1 -> GoToPage(state, surahName, steps, actions)
                            else -> OptionsPage(state, options, actions)
                        }
                        if (!pinned) Transport(state, { scrubbed = it }, actions)
                    }
                }
            }
            if (pinned) {
                HairlineDivider()
                Transport(state, { scrubbed = it }, actions)
            }
        }
    }
}

// The line under the surah name: where the recitation is, in a range or a page or a juz with the round it is in. While the finger drags the seek bar it names the ayah under the finger.
// A note at playback on its own line, so the name above it stays as calm as on every other surah: the one QUD's yes asks for (a reported fault), or why a surah plays whole although it should follow along.
@Composable
private fun NoteLine(text: String) {
    val colors = QuranTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        LucideIcon(LucideIcons.CircleAlert, colors.textSecondary, Modifier.padding(top = 1.dp), size = 16.dp)
        NoWidowText(text, QuranTheme.typography.caption, Modifier.weight(1f), color = colors.textSecondary)
    }
}

private fun headline(state: PlayerState.Playing, scrubbed: Int?): String = when {
    scrubbed != null -> "Ayah $scrubbed of ${state.ayahCount}"
    !state.following -> "The whole surah"
    state.span != null -> spanHeadline(state, state.span)
    !state.isRange -> "Ayah ${state.ayah.ayah} of ${state.ayahCount}"
    state.rounds == 1 -> "Ayah ${state.ayah.ayah}, in the range ${state.range.first} to ${state.range.last}"
    else -> "Ayah ${state.ayah.ayah}, in the range ${state.range.first} to ${state.range.last} · round ${state.round} of ${state.rounds}"
}

// "Ayah 5 · Page 12", with the part when the span crosses surahs and the round when it is played more than once.
private fun spanHeadline(state: PlayerState.Playing, progress: SpanProgress): String = buildString {
    append("Ayah ${state.ayah.ayah} · ${progress.span.title}")
    if (progress.span.parts.size > 1) append(", part ${progress.part + 1} of ${progress.span.parts.size}")
    if (progress.rounds > 1) append(" · round ${progress.round} of ${progress.rounds}")
}
