package com.example.quran.feature.surahsheet

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.JumpRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SurahInfo
import com.example.quran.feature.surahsheet.rail.SurahRail

/**
 * The one place for moving between surahs (2026-12-11, Design/Navigation/surah_Sheet.md), opened by the name of the surah in the reader or from the player ([door]): the next surah and the next
 * one of the other place of revelation ([surahChoices]), the rail of all 114 ([SurahRail]) and the way to the page of all surahs. [current] is the surah the reader or the listener is in;
 * [onChoose] gets the surah to open or to play.
 */
@Composable
fun SurahSheet(
    metadata: QuranMetadata,
    current: Int,
    door: SurahDoor,
    onChoose: (SurahInfo) -> Unit,
    onAllSurahs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = QuranTheme.typography
    SheetSurface(modifier, verticalArrangement = Arrangement.Top) {
        QuranText(SharedPagesText.goToASurah, typography.title, modifier = Modifier.padding(horizontal = Spacing.s).semantics { heading() })
        // The words are English and name a surah by its number: they read left to right in any layout.
        QuranText(
            door.context(metadata.surah(current)),
            typography.caption.copy(textDirection = TextDirection.ContentOrLtr),
            color = QuranTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = Spacing.s),
        )
        Spacer(Modifier.height(Spacing.m))
        surahChoices(metadata, current).forEachIndexed { index, choice ->
            // One skip sign, on the next surah: the words of the other row say what it is.
            JumpRow(
                choice.title, choice.line, if (index == 0) LucideIcons.SkipForward else null, onClick = { onChoose(checkNotNull(choice.surah) { "A row with no surah ahead was tapped" }) },
                enabled = choice.surah != null, onClickLabel = door.verb,
            )
            HairlineDivider()
        }
        SurahRail(metadata, current, door, onChoose)
        HairlineDivider()
        JumpRow(SharedPagesText.allSurahs, SurahsListText.searchByName, null, onAllSurahs, chevron = true, mark = { QuranMark() })
    }
}
