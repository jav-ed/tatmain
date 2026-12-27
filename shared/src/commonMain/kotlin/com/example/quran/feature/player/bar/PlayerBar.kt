package com.example.quran.feature.player.bar

import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.player.readerPlace
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.spoken.Heard
import com.example.quran.core.design.marks.LanguageMark
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.glass.frostedBehind
import com.example.quran.core.design.theme.BarStand
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.seek.bar.SlideSeekLens
import com.example.quran.core.design.components.controls.seek.bar.selectorAnchor
import com.example.quran.core.design.components.controls.seek.bar.rememberAyahWords
import com.example.quran.core.design.components.controls.seek.bar.rememberSlideSeek
import com.example.quran.core.design.components.controls.seek.bar.slideSeek
import com.example.quran.core.design.components.loading.loadingLight
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.isLargeText

/**
 * The player at the bottom of every screen while something is loaded, one calm rounded bar that floats above the page: the face of the reciter ([reciterMark]), the name of the surah, which
 * ayah and in whose voice, and the one round button, Play or Pause, inside a gold ring that is how far through the surah (or the page or the juz) the ayah is. It is a card of the theme, or,
 * on a screen with a picture of its own, a piece of glass over the picture ([onStand]); it does not change its shape between the two. A tap on Home opens the reader at the playing ayah. A pull up from anywhere on the bar or a tap on another screen opens the player menu
 * ([PlayerSheet]), which has everything else (the steps by one, five and ten ayat, the other surahs, the reciter, stopping). When playback could not start it says why instead, and only Close
 * is left. [surahName] is the transliterated name of the surah in [state]. It never shows for [PlayerState.Idle].
 *
 * A finger that slides sideways over the words moves the recitation through the ayat of its surah (owner, 2026-12-04): the lens of the ayah slider rises over the bar, the gold ring follows the finger,
 * and [onGoToAyah] is told the ayah where it lets go; a paused recitation stays paused. It is the slider of the player sheet without opening the sheet, so it is there where the sheet has its slider:
 * for a recitation that marks its ayat and plays a surah, not a range, a page or a juz ([slidable]).
 */
@Composable
fun PlayerBar(
    state: PlayerState,
    surahName: String,
    reciterMark: @Composable (Reciter) -> Unit,
    onToggle: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    onOpenReader: ((AyahRef) -> Unit)?,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    /** How the bar stands when the screen above has a picture of its own (the home), see [BarStand]; null on every other screen. */
    onStand: () -> BarStand? = { null },
    onGoToAyah: ((Int) -> Unit)? = null,
    selector: SelectorChoice = SelectorChoice(),
) {
    require(state !is PlayerState.Idle) { "There is no player bar for an idle player" }
    val stand = onStand()
    val palette = rememberBarPalette(stand)
    val typography = QuranTheme.typography
    val card = RoundedCornerShape(CORNER)
    // Glass frosts the picture under it; the card of the theme is opaque and needs no frost.
    val picture = stand?.takeIf { it.ink != null }?.behind
    val seek = if (onGoToAyah != null && state is PlayerState.Playing && state.slidable()) rememberSlideSeek(state.ayah.ayah, 1, state.ayahCount, rememberAyahWords(state.ayahCount), selector.style, onGoToAyah) else null
    // The area under the bar paints the color of the page too, so no strip of another color shows under it at the system navigation bar (on a picture it is the picture that shows there).
    Box(modifier.fillMaxWidth().background(palette.page).navigationBarsPadding(), contentAlignment = Alignment.Center) {
        // The lens of the slide stands over the bar, outside its clip, so the bar is in a box of its own.
        Box(Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s).selectorAnchor(seek)) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(card).frostedBehind(picture).background(palette.fill)
                    .then(if (state is PlayerState.Playing || state is PlayerState.Resting) Modifier.openPlayerOnPull(onOpen) else Modifier)
                    .border(HAIRLINE, Brush.verticalGradient(listOf(palette.edgeTop, palette.edge)), card)
                    .padding(horizontal = Spacing.s, vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The portrait and words are one button. Pause remains an independent control.
                val place = when (state) {
                    is PlayerState.Playing -> state.readerPlace()
                    is PlayerState.Resting -> state.ayah
                    else -> null
                }
                val open = if (place != null) {
                    val label = if (onOpenReader == null) OPEN_MENU else SharedActionsText.openInReader
                    Modifier.clickable(role = Role.Button, onClickLabel = label) {
                        if (onOpenReader != null) onOpenReader(place) else onOpen()
                    }.semantics {
                        if (onOpenReader != null) customActions = listOf(CustomAccessibilityAction(OPEN_MENU) { onOpen(); true })
                    }
                } else Modifier
                Row(Modifier.weight(1f).then(open), verticalAlignment = Alignment.CenterVertically) {
                    when (state) {
                        is PlayerState.Playing -> VoiceMark(state.heard, state.reciter, reciterMark)
                        is PlayerState.Resting -> VoiceMark(state.heard, state.reciter, reciterMark)
                        else -> Unit
                    }
                    Column(Modifier.weight(1f).then(if (seek != null) Modifier.slideSeek(seek) else Modifier).padding(horizontal = Spacing.s, vertical = Spacing.xs)) {
                        when (state) {
                            is PlayerState.Playing -> {
                                // A recitation that cannot say which ayah it is at plays the whole surah.
                                QuranText(surahName, typography.compactEntry.copy(textDirection = TextDirection.ContentOrLtr), color = palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val place = if (state.following) SharedPagesText.ayahOf(state.ayah.ayah, state.ayahCount) else PlayerControlsText.wholeSurah
                                val parts = listOfNotNull(place, PlayerControlsText.loading.takeIf { state.isBuffering && state.isPlaying }, state.span?.span?.title, state.voiceName)
                                BarParts(parts, palette)
                            }
                            // It looks like the same recitation paused, because that is what it is to the listener.
                            is PlayerState.Resting -> {
                                QuranText(surahName, typography.compactEntry.copy(textDirection = TextDirection.ContentOrLtr), color = palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                BarParts(listOfNotNull(SharedPagesText.ayahOf(state.ayah.ayah, state.ayahCount), state.span?.title, state.voiceName), palette)
                            }
                            is PlayerState.Preparing -> {
                                // The light of the app's waiting crosses the words while nothing can be heard yet, and a try that is repeated says so: a wait is never unexplained.
                                Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                                    QuranText(state.retry?.words ?: PlayerControlsText.preparing, typography.body.copy(fontWeight = FontWeight.SemiBold), Modifier.loadingLight(), color = palette.text)
                                    QuranText(if (state.retry == null) state.reciter.name else PlayerControlsText.noAnswer, typography.caption, color = palette.quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            is PlayerState.Problem -> {
                                // Recovery controls get their own row so large text keeps the full message width.
                                QuranText(state.message, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = palette.quiet)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                    if (state.retryable) TextButton("Try again", checkNotNull(onRetry) { "A retryable playback problem needs its retry action" })
                                    IconSymbolButton(LucideIcons.X, PlayerControlsText.close, onClose, tint = palette.quiet)
                                }
                            }
                            PlayerState.Idle -> Unit
                        }
                    }
                }
                when (state) {
                    is PlayerState.Playing -> SymbolButton(if (state.isPlaying) SharedActionsText.pause else SharedActionsText.play, onToggle) {
                        RingPlayButton(state.isPlaying, { seek?.fraction() ?: state.progress }, palette)
                    }
                    is PlayerState.Resting -> SymbolButton(SharedActionsText.play, onToggle) { RingPlayButton(false, { state.progress }, palette) }
                    // Only a problem needs the way out here: a playing recitation is stopped from the full player.
                    is PlayerState.Problem -> Unit
                    is PlayerState.Preparing -> IconSymbolButton(LucideIcons.X, PlayerControlsText.cancel, onClose, tint = palette.quiet)
                    PlayerState.Idle -> Unit
                }
            }
            if (seek != null) SlideSeekLens(seek, selector.background)
        }
    }
}

@Composable
private fun VoiceMark(heard: Heard, reciter: Reciter, reciterMark: @Composable (Reciter) -> Unit) {
    heard.aloneVoice?.let { LanguageMark(it.sign, READER_MARK, round = true) } ?: reciterMark(reciter)
}

// At large text each part takes its own line: one wrapped line would end on the dot between two parts.
@Composable
private fun BarParts(parts: List<String>, palette: BarPalette) {
    val large = isLargeText()
    QuranText(parts.joinToString(if (large) "\n" else " · "), QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = palette.quiet, maxLines = if (large) parts.size + 1 else 2, overflow = TextOverflow.Ellipsis)
}

// Where the player sheet has its ayah slider (Transport), the bar can be slid: a recitation that marks its ayat and plays a surah, with more than one ayah to go to.
private fun PlayerState.Playing.slidable(): Boolean = following && !isRange && span == null && ayahCount > 1

// Half the bar's height at the normal text size, so it is a capsule; a bar that large text has made tall keeps this corner and stays calm.
private val CORNER = 29.dp

private val OPEN_MENU: String get() = PlayerControlsText.openControls

// As wide as the face of a reciter in the bar (App.kt).
private val READER_MARK = 40.dp
