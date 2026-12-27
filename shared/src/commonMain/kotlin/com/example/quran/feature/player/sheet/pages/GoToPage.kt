package com.example.quran.feature.player.sheet.pages

import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.rows.JumpRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.feature.player.sheet.PlayerActions
import kotlin.math.abs

/** The skips of the second page: back ten, back five, five on and ten on (feature A16). The step by one is on the foot of the sheet. */
private val SkipSteps = listOf(-10, -5, 5, 10)

/**
 * The second page of the sheet, the way out of it. First the two places a listener goes to most: the reader at the ayah that plays, and the other surahs. The reader is the one card ([ReaderDoor]).
 * Under it the skips by five and ten ayat, then the other surahs: the row that opens "Go to a surah" (next, by place of revelation, any surah and the way to all surahs, one sheet for the reader and the
 * player) as the first quiet row, and the surahs before and after this one. A step that has no surah (the ends of the Quran) is left out.
 */
@Composable
internal fun GoToPage(state: PlayerState.Playing, surahName: String, steps: SurahSteps, actions: PlayerActions) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        // A recitation that cannot say which ayah it is at leads to its surah.
        ReaderDoor(if (state.following) SharedPlacesText.surahAyah(surahName, state.ayah.ayah) else surahName, state.progress, actions.onShowInReader)

        if (state.following) RowGroup(PlayerControlsText.skip) { row { SkipRow(actions.onSkipBy) } }

        val nextTo = listOfNotNull(
            steps.previous?.let { Triple(PlayerControlsText.previousSurah, it, LucideIcons.SkipBack) },
            steps.next?.let { Triple(PlayerControlsText.nextSurah, it, LucideIcons.SkipForward) },
        )
        // It is a quiet row, so the reader's door above stays the strong one (owner, 2026-12-05).
        RowGroup(PlayerControlsText.otherSurahs) {
            row {
                JumpRow(SharedPagesText.goToASurah, PlayerControlsText.otherSurahsLine, null, actions.onGoToASurah, chevron = true, mark = { QuranMark() }, stacked = true)
            }
            nextTo.forEach { (title, surah, icon) -> row { JumpRow(title, "${surah.number}. ${surah.transliteratedName}", icon, { actions.onGoToSurah(surah) }) } }
        }
    }
}

// The four skips side by side, one thin line between them. The name of the group says what they count, so a figure is enough on the button; a screen reader says it in full.
@Composable
private fun SkipRow(onSkipBy: (Int) -> Unit) {
    val colors = QuranTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SkipSteps.forEachIndexed { index, step ->
            if (index > 0) Box(Modifier.width(HAIRLINE).height(24.dp).background(colors.divider))
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .semantics { contentDescription = SharedPlacesText.ayatCount(abs(step)).let { if (step < 0) PlayerControlsText.backBy(it) else PlayerControlsText.forwardBy(it) } }
                    .clickable(role = Role.Button) { onSkipBy(step) },
                contentAlignment = Alignment.Center,
            ) {
                // A figure with its sign reads left to right in any layout ("+10", not "10+").
                QuranText(if (step < 0) "−${-step}" else "+$step", QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), textAlign = TextAlign.Center)
            }
        }
    }
}
