package com.example.quran.feature.player.sheet.pages

import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.feature.player.sheet.pages.heard.HeardChoice
import com.example.quran.feature.player.sheet.pages.heard.WHAT_YOU_HEAR
import com.example.quran.feature.player.sheet.pages.heard.inWords
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.example.quran.feature.player.sheet.countdown
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.PlaybackSpeed
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.sleep.SleepTimer
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.rows.JumpRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.feature.player.sheet.PlayerActions
import kotlinx.coroutines.flow.StateFlow
import com.example.quran.core.contact.report.ReportFacts

/** What the options of the player sheet show and what they do (features A8, A9 and A11), handed in so the sheet itself stays small. */
class PlayerOptions(
    val afterSurah: AfterSurah,
    val onAfterSurah: (AfterSurah) -> Unit,
    val repeatEach: RepeatTimes,
    val onRepeatEach: (RepeatTimes) -> Unit,
    val repeatRange: RepeatTimes,
    val onRepeatRange: (RepeatTimes) -> Unit,
    val speed: PlaybackSpeed,
    val onSpeed: (PlaybackSpeed) -> Unit,
    val sleepTimer: StateFlow<SleepTimer>,
    val onSleepAfter: (minutes: Int) -> Unit,
    val onSleepAtEnd: () -> Unit,
    val onCancelSleep: () -> Unit,
    /** Whether the head stands on the home's picture, or null when that picture is paper and there is nothing to choose. */
    val sceneShown: Boolean? = null,
    /** What is heard, or null where the platform cannot play a translation. */
    val heard: HeardChoice? = null,
    /** What a letter about a mistake says by itself. */
    val report: ReportFacts,
    val onSceneShown: (Boolean) -> Unit = {},
)

/** The minutes the sleep timer offers. */
private val SleepMinutes = listOf(10, 20, 30, 60)

/**
 * The choices that shape how the recitation plays: speed, repeating each ayah, what happens after the surah and the sleep timer. Each is a small gold name over a row of values with the chosen one
 * underlined ([UnderlineTabs]), the way the All surahs page switches its views: every value is in view, a change is one tap, and nothing is drawn as a box.
 */
@Composable
fun PlayerOptionsSection(state: PlayerState.Playing, options: PlayerOptions) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        OptionGroup(PlayerControlsText.speed) { Values(PlaybackSpeed.entries, options.speed, PlaybackSpeed::label, options.onSpeed) }

        // The same controls work for ayah files and verified timed slices. Known recordings without usable timings remain whole-only.
        if (state.following) {
            OptionGroup(PlayerControlsText.eachAyah) { Values(RepeatTimes.entries, options.repeatEach, RepeatTimes::label, options.onRepeatEach) }
            // A range, a page or a juz is chosen in the reader (hold an ayah, then choose a range or Listen to the page or the juz). How often it plays is set here, and the choice counts from the next one.
            OptionGroup(PlayerControlsText.range) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Values(RepeatTimes.entries, options.repeatRange, RepeatTimes::label, options.onRepeatRange)
                    QuranText(PlayerControlsText.rangeHow, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                }
            }
        } else {
            OptionGroup(PlayerControlsText.eachAyah) {
                // The same words as the first page ([WholeSurahPage]): one name for one thing.
                QuranText(PlayerControlsText.cannotRepeat, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            }
        }

        OptionGroup(PlayerControlsText.whenEnds) { Values(AfterSurah.entries, options.afterSurah, AfterSurah::label, options.onAfterSurah) }

        OptionGroup(PlayerControlsText.sleepTimer) { SleepTimerChoice(options) }
    }
}

/**
 * The third page of the sheet, how it plays: the reciter first (it opens the page of the reciters, with what is on the phone and a hearing of each voice, which does not belong in a row of chips that would grow with
 * every voice), then the choices of [PlayerOptionsSection], the switch for the home's picture behind the head, and at the end the way to stop and close the player.
 */
@Composable
internal fun OptionsPage(state: PlayerState.Playing, options: PlayerOptions, actions: PlayerActions, onOpenHeard: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        RowGroup(null) {
            row { JumpRow(PlayerControlsText.reciter, state.reciter.name, LucideIcons.MicVocal, actions.onOpenReciters, chevron = true) }
            if (options.heard != null) row { JumpRow(WHAT_YOU_HEAR, options.heard.inWords(), LucideIcons.Languages, onOpenHeard, chevron = true) }
        }
        PlayerOptionsSection(state, options)
        // The home's picture behind the head is on by default (owner, 2026-12-05); a reader who wants the plain paper turns it off here, where the player is.
        if (options.sceneShown != null) {
            RowGroup(null) { row { SwitchRow(PlayerControlsText.homePicture, options.sceneShown, options.onSceneShown, description = PlayerControlsText.homePictureLine) } }
        }
        TextButton(PlayerControlsText.stopAndClose, actions.onStop, atStart = true)
    }
}

// The sleep timer: the minutes it offers and the end of the surah, none underlined while it is off, then what it will do and a way to cancel it.
@Composable
private fun SleepTimerChoice(options: PlayerOptions) {
    // Only the visible countdown needs second ticks. Keep the player and other pages unsubscribed.
    val timer = options.sleepTimer.collectAsState().value
    val selected = when (timer) {
        SleepTimer.Off -> null
        SleepTimer.AtEndOfSurah -> SleepMinutes.size
        is SleepTimer.Counting -> SleepMinutes.indexOf(timer.minutes).also { check(it >= 0) { "The sleep timer counts ${timer.minutes} minutes, which the player does not offer: $SleepMinutes" } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        UnderlineTabs(SleepMinutes.map { PlayerControlsText.minutes(it) } + PlayerControlsText.endOfSurah, selected, { index -> if (index < SleepMinutes.size) options.onSleepAfter(SleepMinutes[index]) else options.onSleepAtEnd() })
        when (timer) {
            SleepTimer.Off -> Unit
            SleepTimer.AtEndOfSurah -> QuranText(PlayerControlsText.stopsAtEnd, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            is SleepTimer.Counting -> QuranText(PlayerControlsText.pausesIn(countdown(timer.secondsLeft)), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
        if (timer != SleepTimer.Off) TextButton(PlayerControlsText.cancelTimer, options.onCancelSleep, atStart = true)
    }
}

// The values of one choice as tabs, the chosen one underlined.
@Composable
private fun <T> Values(values: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    UnderlineTabs(values.map(label), values.indexOf(selected), { onPick(values[it]) })
}

@Composable
private fun OptionGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
        content()
    }
}
