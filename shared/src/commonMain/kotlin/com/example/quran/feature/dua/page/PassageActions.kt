package com.example.quran.feature.dua.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.ActionFlow
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaWords

/**
 * What the reader can do with a passage, under a hairline at the foot of its card: hear it, send it out and open it in the reader. [listening] is null where the build has no second player and [onShare] is null
 * where it has nothing to send with (or the Quran is not here yet), and then the buttons that remain stand alone, as they did before. Where the voice cannot start the passage's surah at an ayah a sentence says so
 * in place of the button, and says what to do. A passage that could not be heard says why under the row. [number] is the passage's number in a dua of several, for a screen reader.
 */
@Composable
internal fun PassageActions(listening: PassageListening?, number: Int?, onShare: (() -> Unit)?, onOpenInReader: () -> Unit) {
    val state = listening?.state
    val canListen = listening != null && state != ListenState.Unavailable
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        HairlineDivider()
        // The buttons stand side by side while they fit and the next goes under the first where they do not, and the first of every line begins at the card's edge (ActionFlow pulls it back by the room of a
        // text button). The listen button is pulled back by its own ring's room already, so it carries the rest of that room here: the ring stays at the edge and the flow's pull does not move it.
        val tall = Modifier.heightIn(min = ACTION_HEIGHT)
        ActionFlow(Modifier.fillMaxWidth()) {
            if (listening != null && canListen) {
                ListenButton(listening.state, DuaWords.LISTEN, number, listening.onListen, listening.onPause, listening.onResume, tall.padding(start = Spacing.m))
            }
            if (onShare != null) TextButton(DuaWords.SHARE, onShare, tall)
            TextButton(DuaWords.OPEN_IN_READER, onOpenInReader, tall)
        }
        if (listening != null && state == ListenState.Unavailable) CannotListen(listening.onChooseReciter)
        if (state is ListenState.Failed) QuranText(state.message, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}

// The actions of a passage are at least 56 dp high (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md, details of polish), more than the 44 dp of a plain text button: a thumb finds them under the card.
private val ACTION_HEIGHT = 56.dp
