package com.example.quran.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.theme.PictureInk
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.controls.seek.bar.SlideSeekLens
import com.example.quran.core.design.components.controls.seek.bar.rememberAyahWords
import com.example.quran.core.design.components.controls.seek.bar.rememberSlideSeek
import com.example.quran.core.design.components.controls.seek.bar.slideSeek
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.loading.loadingLight
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.icons.LucideIcons

/**
 * The player at the bottom of every screen while something is loaded, one calm rounded card that floats above the page: the face of the reciter ([reciterMark]), which ayah and in whose
 * voice, and the one round button, Play or Pause. The thin gold line along the bottom of the card is how far through the surah (or the page or the juz) the ayah is. A tap on the card opens the full player
 * ([PlayerSheet]), which has everything else (the steps by one, five and ten ayat, the other surahs, the reciter, stopping). When playback could not start it says why instead, and only Close
 * is left. [surahName] is the transliterated name of the surah in [state]. It never shows for [PlayerState.Idle].
 *
 * A finger that slides sideways over the words moves the recitation through the ayat of its surah (owner, 2026-12-04): the lens of the ayah slider rises over the card, the gold line follows the finger,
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
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    /** The ink of the picture behind the bar when the screen above has one (the home): the bar then stands on the picture in that ink, with no card and no page of the theme. */
    onPicture: () -> PictureInk? = { null },
    onGoToAyah: ((Int) -> Unit)? = null,
) {
    require(state !is PlayerState.Idle) { "There is no player bar for an idle player" }
    val palette = rememberBarPalette(onPicture())
    val typography = QuranTheme.typography
    val card = RoundedCornerShape(CARD_CORNER)
    val seek = if (onGoToAyah != null && state is PlayerState.Playing && state.slidable()) rememberSlideSeek(state.ayah.ayah, 1, state.ayahCount, rememberAyahWords(state.ayahCount), onGoToAyah) else null
    // The area under the card paints the color of the page too, so no strip of another color shows under it at the system navigation bar (on a picture it is the picture that shows there).
    Box(modifier.fillMaxWidth().background(palette.page).navigationBarsPadding(), contentAlignment = Alignment.Center) {
        // The lens of the slide stands over the card, outside its clip, so the card is in a box of its own.
        Box(Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s)) {
            Column(Modifier.fillMaxWidth().clip(card).background(palette.card).border(1.dp, palette.edge, card)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.s, vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state is PlayerState.Playing) Box(Modifier.padding(start = Spacing.xs)) { reciterMark(state.reciter) }
                    // The words open the full player (the skips by five and ten, the other surahs, the reciter).
                    // The slide is put before the tap, so a finger that slides takes the words and a tap still opens the player.
                    Column(modifier = Modifier.weight(1f).then(if (seek != null) Modifier.slideSeek(seek) else Modifier).then(if (state is PlayerState.Playing) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier).padding(horizontal = Spacing.s, vertical = Spacing.xs)) {
                        when (state) {
                            is PlayerState.Playing -> {
                                // A recitation that cannot say which ayah it is at plays the whole surah.
                                QuranText(if (state.following) "$surahName · ayah ${state.ayah.ayah}" else "$surahName · whole surah", typography.body.copy(fontWeight = FontWeight.SemiBold, textDirection = TextDirection.ContentOrLtr), color = palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                QuranText(listOfNotNull("Loading audio".takeIf { state.isBuffering && state.isPlaying }, state.span?.span?.title, state.reciter.name).joinToString(" · "), typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = palette.quiet, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            is PlayerState.Preparing -> {
                                // The light of the app's waiting crosses the words while nothing can be heard yet, and a try that is repeated says so: a wait is never unexplained.
                                Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                                    QuranText(state.retry?.words ?: "Preparing the recitation", typography.body.copy(fontWeight = FontWeight.SemiBold), Modifier.loadingLight(), color = palette.text)
                                    QuranText(if (state.retry == null) state.reciter.name else "The server did not answer", typography.caption, color = palette.quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            is PlayerState.Problem -> {
                                // Recovery controls get their own row so large text keeps the full message width.
                                QuranText(state.message, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = palette.quiet)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                    if (state.retryable) TextButton("Try again", checkNotNull(onRetry) { "A retryable playback problem needs its retry action" })
                                    IconSymbolButton(LucideIcons.X, "Close the player", onClose, tint = palette.quiet)
                                }
                            }
                            PlayerState.Idle -> Unit
                        }
                    }
                    when (state) {
                        is PlayerState.Playing -> SymbolButton(if (state.isPlaying) "Pause" else "Play", onToggle) {
                            Box(Modifier.size(PAUSE_SIZE).clip(CircleShape).background(palette.button), contentAlignment = Alignment.Center) {
                                PlayPauseIcon(state.isPlaying, palette.glyph)
                            }
                        }
                        // Only a problem needs the way out here: a playing recitation is stopped from the full player.
                        is PlayerState.Problem -> Unit
                        is PlayerState.Preparing -> IconSymbolButton(LucideIcons.X, "Cancel the recitation", onClose, tint = palette.quiet)
                        PlayerState.Idle -> Unit
                    }
                }
                // How far through the surah, or through the page or the juz, the ayah is, along the foot of the card; while a finger slides, where the finger is. It is drawn, so a slide composes nothing.
                if (state is PlayerState.Playing) {
                    val fill = palette.fill
                    Box(Modifier.fillMaxWidth().height(PROGRESS_HEIGHT).background(palette.track).drawBehind { drawRect(fill, size = Size(size.width * (seek?.fraction() ?: state.progress), size.height)) })
                }
            }
            if (seek != null) SlideSeekLens(seek)
        }
    }
}

// Where the player sheet has its ayah slider (Transport), the bar can be slid: a recitation that marks its ayat and plays a surah, with more than one ayah to go to.
private fun PlayerState.Playing.slidable(): Boolean = following && !isRange && span == null && ayahCount > 1

private val CARD_CORNER = 18.dp
private val PAUSE_SIZE = 44.dp
private val PROGRESS_HEIGHT = 3.dp
