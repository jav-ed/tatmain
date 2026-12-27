package com.example.quran.feature.reader.actions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.CANNOT_START_AT_AYAH
import com.example.quran.core.design.components.controls.RingMark
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderActionsText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText

/**
 * The four ways to listen from an ayah (feature A8) as one strip at the top of the sheet: from this ayah on, this ayah alone, the page it is on, the juz it is in. Each is a play button in the thin
 * ring of the play buttons of the lists with a short word under it, so the four stand side by side where they used to be four rows that looked alike and pushed everything else down. A screen reader
 * and the tests find a button by the whole sentence ("Listen to page 6"), the word under it is for the eye. A voice that cannot start at an ayah (a recording in one file whose times are missing or do not fit) can
 * play none of the four: the strip then offers the surah from its start and the way to another voice, with the reason, so no choice is shown that would only end in a refusal.
 */
@Composable
internal fun ListenStrip(facts: AyahSheetFacts, actions: AyahSheetActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        QuranText(SharedActionsText.listen, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
        if (facts.startsAtAyah) {
            Row(Modifier.fillMaxWidth()) {
                ListenChoice(ReaderActionsText.fromHere, ReaderActionsText.listenFromAyah, actions.onPlayFromHere, Modifier.weight(1f))
                ListenChoice(ReaderActionsText.thisAyah, ReaderActionsText.listenAyahOnly, actions.onPlayThisOnly, Modifier.weight(1f))
                ListenChoice(SharedPagesText.page(facts.page), ReaderActionsText.listenToPage(facts.page), actions.onPlayPage, Modifier.weight(1f))
                ListenChoice(SharedPlacesText.juzNumber(facts.juz), ReaderActionsText.listenToJuz(facts.juz), actions.onPlayJuz, Modifier.weight(1f))
            }
        } else {
            RowGroup(title = null) {
                // The same two ways as the first page of the player sheet for such a recording, with the same words.
                row { MenuRow(ReaderActionsText.listenFromStart, CANNOT_START_AT_AYAH, actions.onPlayFromHere, icon = LucideIcons.PlayFilled) }
                row { MenuRow(ReaderActionsText.anotherReciter, ReaderActionsText.ayahByAyah, actions.onChooseReciter, icon = LucideIcons.MicVocal) }
            }
        }
    }
}

@Composable
private fun ListenChoice(word: String, description: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    Column(
        modifier = modifier
            .clip(ControlStyle.compact)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        RingMark(size = CHOICE_RING) { LucideIcon(LucideIcons.PlayFilled, colors.accent, size = IconSize.inline) }
        QuranText(word, QuranTheme.typography.caption, color = colors.text)
    }
}

private val CHOICE_RING = 44.dp
